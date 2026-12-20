package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Zero-permission local image helper that copies images selected via Android Photo Picker
 * into app-private internal storage and safely downsamples them for crisp, OOM-free display.
 */
object LocalImageStorage {
    private const val ATTACHMENTS_DIR = "attachments"
    private const val AVATAR_DIR = "profile"

    suspend fun savePickedImage(
        context: Context,
        uri: Uri,
        subdir: String = ATTACHMENTS_DIR,
        maxDimensionPx: Int = 1440,
        jpegQuality: Int = 84,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, subdir).apply { mkdirs() }
            val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimensionPx, maxDimensionPx)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }

            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val scaled = scaleDownIfNeeded(decoded, maxDimensionPx)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
            }
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveProfileAvatar(context: Context, uri: Uri): String? =
        savePickedImage(context, uri, subdir = AVATAR_DIR, maxDimensionPx = 512, jpegQuality = 88)

    suspend fun decodeBitmap(filePath: String?, maxDimensionPx: Int = 900): Bitmap? =
        withContext(Dispatchers.IO) {
            if (filePath.isNullOrBlank()) return@withContext null
            val file = File(filePath)
            if (!file.exists()) return@withContext null
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(
                        boundsOpts.outWidth,
                        boundsOpts.outHeight,
                        maxDimensionPx,
                        maxDimensionPx,
                    )
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            }.getOrNull()
        }

    fun deleteFileQuietly(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        runCatching { File(filePath).delete() }
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim || largest == 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
