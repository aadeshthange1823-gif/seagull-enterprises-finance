package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

data class EncodedPhoto(
    val base64: String,
    val mimeType: String,
    val sizeBytes: Long
)

object PhotoUtils {
    private const val MAX_DIMENSION_PX = 820
    private const val MAX_ENCODED_RAW_BYTES = 280_000 // ~373 KB base64, safely under 450 KB rule cap

    fun createCameraImageUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "visit_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun compressAndEncodeUri(context: Context, uri: Uri): Result<EncodedPhoto> {
        return try {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            if (mime != "image/jpeg" && mime != "image/png" && mime != "image/jpg" && mime != "image/webp") {
                return Result.failure(IllegalArgumentException("Only JPEG, PNG, or WEBP photos are supported."))
            }

            // Decode bounds first to prevent OOM
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return Result.failure(IllegalArgumentException("Could not read image dimensions."))
            }

            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val original = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return Result.failure(IllegalArgumentException("Unable to open selected image."))

            val scaled = scaleDown(original, MAX_DIMENSION_PX)
            val baos = ByteArrayOutputStream()
            var quality = 78
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            while (baos.size() > MAX_ENCODED_RAW_BYTES && quality > 30) {
                baos.reset()
                quality -= 10
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            }
            if (scaled !== original) original.recycle()
            val bytes = baos.toByteArray()
            scaled.recycle()

            if (bytes.size > 340_000) {
                return Result.failure(IllegalArgumentException("Photo is still too large after compression. Please pick a smaller image."))
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            Result.success(
                EncodedPhoto(
                    base64 = b64,
                    mimeType = "image/jpeg",
                    sizeBytes = bytes.size.toLong()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = max(w, h)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(bitmap, 0, 0, w, h, matrix, true)
    }
}
