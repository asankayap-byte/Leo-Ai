package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AttachmentStorage"
private const val MAX_DIMENSION_PX = 1280
private const val JPEG_QUALITY = 82

class AttachmentStorage(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "attachments").apply { if (!exists()) mkdirs() }

    suspend fun saveResizedImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeDownsampledBitmap(uri, MAX_DIMENSION_PX) ?: return@withContext null
            val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
            }
            bitmap.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save local attachment", e)
            null
        }
    }

    suspend fun loadBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load local attachment bitmap", e)
            null
        }
    }

    suspend fun deleteAttachment(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        try {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == dir.absolutePath) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete attachment $path", e)
        }
    }

    suspend fun deleteAllAttachments() = withContext(Dispatchers.IO) {
        try {
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to wipe attachment directory", e)
        }
    }

    suspend fun totalBytes(): Long = withContext(Dispatchers.IO) {
        if (!dir.exists()) return@withContext 0L
        dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun decodeDownsampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val largest = max(decoded.width, decoded.height)
        if (largest <= maxDim) return decoded

        val scale = maxDim.toFloat() / largest.toFloat()
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }
}
