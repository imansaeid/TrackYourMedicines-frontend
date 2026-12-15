package com.medicineapp.ui.scan

import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.Medicine
import com.medicineapp.data.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

sealed interface ScanInfoState {
    data object Ready : ScanInfoState
    data object Reading : ScanInfoState
    data object Identifying : ScanInfoState
    data class Found(val medicine: Medicine) : ScanInfoState
    data class Failed(val messageRes: Int) : ScanInfoState
}

class ScanInfoViewModel : ViewModel() {
    private val repo = MediTrackApp.graph.medicineRepository

    private val _state = MutableStateFlow<ScanInfoState>(ScanInfoState.Ready)
    val state: StateFlow<ScanInfoState> = _state

    fun reset() { _state.value = ScanInfoState.Ready }

    fun processBitmap(bitmap: Bitmap) {
        _state.value = ScanInfoState.Reading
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
        _state.value = ScanInfoState.Identifying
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
                    _state.value = ScanInfoState.Failed(R.string.scan_not_found)
                    return
                }
                // Search the catalog for full medicine info
                val searchResult = repo.search(name)
                val medicine = (searchResult as? ApiResult.Success)?.data?.let { list ->
                    list.firstOrNull { it.name.equals(name, ignoreCase = true) }
                        ?: list.firstOrNull { it.name.startsWith(name, ignoreCase = true) }
                        ?: list.firstOrNull()
                }
                if (medicine != null) {
                    _state.value = ScanInfoState.Found(medicine)
                } else {
                    _state.value = ScanInfoState.Failed(R.string.scan_info_not_found)
                }
            }
            ApiResult.NetworkError -> _state.value = ScanInfoState.Failed(R.string.error_network)
            is ApiResult.Error -> _state.value = ScanInfoState.Failed(if (r.code == 503) R.string.error_ai_busy else R.string.scan_not_found)
        }
    }

    override fun onCleared() { }
}
