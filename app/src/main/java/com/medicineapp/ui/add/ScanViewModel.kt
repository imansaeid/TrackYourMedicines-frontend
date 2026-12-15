package com.medicineapp.ui.add

import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.AiSaveRequest
import com.medicineapp.data.network.ApiResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

sealed interface ScanState {
    data object Ready : ScanState
    data object Reading : ScanState
    data object Identifying : ScanState
    data class Result(
        val name: String,
        val ingredient: String?,
        val confidence: String?,
        val saving: Boolean = false,
        val errorRes: Int? = null
    ) : ScanState
    data class Failed(val messageRes: Int) : ScanState
}

data class ScannedMedicine(val catalogId: Int, val name: String, val ingredient: String?)

/**
 * Camera photo → ML Kit on-device text recognition → backend Gemini "identify-medicine"
 * → result card → find it in the catalog (or save the AI result as a new catalog entry).
 */
class ScanViewModel : ViewModel() {
    private val repo = MediTrackApp.graph.medicineRepository

    private val _state = MutableStateFlow<ScanState>(ScanState.Ready)
    val state: StateFlow<ScanState> = _state
    private val _picked = Channel<ScannedMedicine>(Channel.BUFFERED)
    val picked = _picked.receiveAsFlow()

    fun reset() { _state.value = ScanState.Ready }

    fun processBitmap(bitmap: Bitmap) {
        _state.value = ScanState.Reading
        viewModelScope.launch {
            val base64 = bitmapToBase64(bitmap)
            val text = com.medicineapp.util.OcrHelper.readText(bitmap)   // backup if the AI is busy
            identify(base64, text)
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        // A full camera photo is 3-5 MB; 1280 px is plenty for reading a box and is much faster for the AI
        val maxSide = 1280
        val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        val small = if (scale < 1f)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        else bitmap
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private suspend fun identify(imageBase64: String, scannedText: String? = null) {
        _state.value = ScanState.Identifying
        // AI service busy (503): quietly try again, the user just keeps seeing "identifying..."
        var res0 = repo.identify(text = scannedText, imageBase64 = imageBase64)
        repeat(2) { attempt ->
            if (res0 is ApiResult.Error && (res0 as ApiResult.Error).code == 503) {
                kotlinx.coroutines.delay(2000L * (attempt + 1))
                res0 = repo.identify(text = scannedText, imageBase64 = imageBase64)
            }
        }
        val r = res0
        when (r) {
            is ApiResult.Success -> {
                val name = r.data.standardName?.trim()
                if (name.isNullOrEmpty() || name.equals("unknown", true)) {
                    _state.value = ScanState.Failed(R.string.scan_not_found)
                } else {
                    _state.value = ScanState.Result(name, r.data.activeIngredient?.trim()?.ifEmpty { null }, r.data.confidence)
                }
            }
            ApiResult.NetworkError -> _state.value = ScanState.Failed(R.string.error_network)
            is ApiResult.Error -> _state.value = ScanState.Failed(if (r.code == 503) R.string.error_ai_busy else R.string.scan_not_found)
        }
    }

    /** "Use this medicine": match the catalog first, otherwise save the AI result to the catalog. */
    fun useResult() {
        val res = _state.value as? ScanState.Result ?: return
        _state.value = res.copy(saving = true, errorRes = null)
        viewModelScope.launch {
            val match = (repo.search(res.name) as? ApiResult.Success)?.data?.let { list ->
                list.firstOrNull { it.name.equals(res.name, ignoreCase = true) }
                    ?: list.firstOrNull { it.name.startsWith(res.name, ignoreCase = true) }
            }
            if (match != null) {
                _picked.send(ScannedMedicine(match.catalogId, match.name, match.activeIngredient ?: res.ingredient))
                return@launch
            }
            when (val saved = repo.aiSave(AiSaveRequest(res.name, res.ingredient ?: res.name))) {
                is ApiResult.Success -> _picked.send(ScannedMedicine(saved.data.catalogId, saved.data.name, res.ingredient))
                ApiResult.NetworkError -> _state.value = res.copy(saving = false, errorRes = R.string.error_network)
                is ApiResult.Error -> _state.value = res.copy(saving = false, errorRes = R.string.error_generic)
            }
        }
    }

    override fun onCleared() { }
}
