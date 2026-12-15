package com.medicineapp.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.medicineapp.MediTrackApp
import com.medicineapp.R
import com.medicineapp.data.models.Medicine
import com.medicineapp.data.network.ApiResult
import com.medicineapp.util.LocaleHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface ScanInfoState {
    data object Ready : ScanInfoState
    data object Reading : ScanInfoState
    data object Identifying : ScanInfoState
    data class Found(val medicine: Medicine) : ScanInfoState
    data class Failed(val messageRes: Int) : ScanInfoState
}

class ScanInfoViewModel : ViewModel() {
    private val repo = MediTrackApp.graph.medicineRepository
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private val _state = MutableStateFlow<ScanInfoState>(ScanInfoState.Ready)
    val state: StateFlow<ScanInfoState> = _state

    fun reset() { _state.value = ScanInfoState.Ready }

    fun process(image: InputImage) {
        _state.value = ScanInfoState.Reading
        viewModelScope.launch {
            val text = recognize(image)?.trim().orEmpty()
            if (text.length < 3) {
                _state.value = ScanInfoState.Failed(R.string.scan_no_text)
                return@launch
            }
            identify(text)
        }
    }

    private suspend fun recognize(image: InputImage): String? = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { cont.resume(it.text) }
            .addOnFailureListener { cont.resume(null) }
    }

    private suspend fun identify(text: String) {
        _state.value = ScanInfoState.Identifying
        val lang = when (LocaleHelper.current()) { "ar" -> "arabic"; "tr" -> "turkish"; else -> "english" }
        when (val r = repo.identify(text.take(1500), lang)) {
            is ApiResult.Success -> {
                val name = r.data.standardName?.trim()
                if (name.isNullOrEmpty() || name.equals("unknown", true)) {
                    _state.value = ScanInfoState.Failed(R.string.scan_not_found)
                    return
                }
                // Build Medicine from Gemini data directly — no DB lookup needed
                val geminiMedicine = com.medicineapp.data.models.Medicine(
                    catalogId = 0,
                    name = name,
                    activeIngredient = r.data.activeIngredient,
                    strength = r.data.strength,
                    form = r.data.form,
                    description = r.data.description,
                    conflictsWith = null,
                    interactionSeverity = null,
                    interactionDescription = null
                )
                // Try DB first for richer data; fall back to Gemini result
                val searchResult = repo.search(name)
                val dbMedicine = (searchResult as? ApiResult.Success)?.data?.let { list ->
                    list.firstOrNull { it.name.equals(name, ignoreCase = true) }
                        ?: list.firstOrNull { it.name.startsWith(name, ignoreCase = true) }
                        ?: list.firstOrNull()
                }
                _state.value = ScanInfoState.Found(dbMedicine ?: geminiMedicine)
            }
            ApiResult.NetworkError -> _state.value = ScanInfoState.Failed(R.string.error_network)
            is ApiResult.Error -> _state.value = ScanInfoState.Failed(R.string.scan_not_found)
        }
    }

    override fun onCleared() {
        recognizer.close()
    }
}
