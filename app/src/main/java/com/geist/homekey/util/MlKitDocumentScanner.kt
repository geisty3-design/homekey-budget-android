package com.geist.homekey.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume

object MlKitDocumentScanner {

    fun createTempCameraCaptureUri(context: Context, prefix: String = "scan"): Pair<File, Uri> {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }

    /**
     * Copies and downscales a picked or captured image into permanent app-private storage (`filesDir/media/`)
     * so receipt photos and home tour photos survive cache cleanups and reboots.
     */
    suspend fun persistMediaCopy(
        context: Context,
        sourceUri: Uri,
        prefix: String = "media",
        maxDimensionPx: Int = 1600,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
            val destFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }

            val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxSide / (sampleSize * 2) >= maxDimensionPx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }

            if (decoded != null) {
                FileOutputStream(destFile).use { out ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                decoded.recycle()
                destFile.absolutePath
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { out -> input.copyTo(out) }
                }
                if (destFile.length() > 0L) destFile.absolutePath else null
            }
        }.getOrNull()
    }

    fun resolveViewableUri(context: Context, storedPathOrUri: String): Uri? {
        if (storedPathOrUri.isBlank()) return null
        return runCatching {
            if (storedPathOrUri.startsWith("content://") || storedPathOrUri.startsWith("file://")) {
                Uri.parse(storedPathOrUri)
            } else {
                val file = File(storedPathOrUri)
                if (!file.exists()) return null
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }.getOrNull()
    }

    /**
     * Runs on-device Google ML Kit Latin Text Recognition on [imageUri] with zero cloud upload.
     */
    suspend fun recognizeTextFromUri(
        context: Context,
        imageUri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val image = InputImage.fromFilePath(context, imageUri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                suspendCancellableCoroutine<String> { cont ->
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            // Sort blocks top-to-bottom so receipt totals and LE sections read in visual order
                            val orderedLines = visionText.textBlocks
                                .flatMap { it.lines }
                                .sortedWith(
                                    compareBy<com.google.mlkit.vision.text.Text.Line> { it.boundingBox?.top ?: 0 }
                                        .thenBy { it.boundingBox?.left ?: 0 }
                                )
                                .joinToString("\n") { it.text }
                            val finalText = orderedLines.ifBlank { visionText.text }
                            if (cont.isActive) cont.resume(finalText)
                        }
                        .addOnFailureListener { err ->
                            if (cont.isActive) cont.resumeWith(Result.failure(err))
                        }
                }
            } finally {
                runCatching { recognizer.close() }
            }
        }
    }
}
