package com.medicineapp.util

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Reads the printed (Latin) text on a medicine box on the phone itself.
 * Sent with the photo so the server still has something to go on when the AI service is busy.
 */
object OcrHelper {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun readText(bitmap: Bitmap): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { cont.resume(it.text.takeIf { t -> t.isNotBlank() }?.take(2000)) }
                .addOnFailureListener { cont.resume(null) }
        }.onFailure { cont.resume(null) }
    }
}
