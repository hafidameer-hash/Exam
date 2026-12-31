package com.example.service

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.get
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object OcrProcessor {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeText(bitmap: Bitmap): String {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return ""
        return suspendCancellableCoroutine { cont ->
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) {
                        cont.resume(visionText.text.trim())
                    }
                }
                .addOnFailureListener { error ->
                    if (cont.isActive) {
                        cont.resumeWithException(error)
                    }
                }
        }
    }

    /**
     * Sebagian versi Android mengembalikan bitmap hitam penuh untuk jendela FLAG_SECURE
     * alih-alih kode error. Sampling ringan memastikan pendeteksian cepat di memori.
     */
    fun isLikelySecureBlackBitmap(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return true
        val stepX = (w / 12).coerceAtLeast(1)
        val stepY = (h / 12).coerceAtLeast(1)
        var total = 0
        var blackOrTransparent = 0
        var y = stepY / 2
        while (y < h) {
            var x = stepX / 2
            while (x < w) {
                val px = bitmap[x, y]
                val a = Color.alpha(px)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                total++
                if (a < 10 || (r <= 2 && g <= 2 && b <= 2)) {
                    blackOrTransparent++
                }
                x += stepX
            }
            y += stepY
        }
        return total > 0 && blackOrTransparent == total
    }
}
