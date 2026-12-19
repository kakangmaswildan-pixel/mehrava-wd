package com.mumtaziawildan.mehrava.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Downscales and compresses user-selected images to JPEG before uploading
 * so uploads stay fast and within free-tier storage limits.
 */
object ImageCompressor {

    fun compressToJpeg(
        context: Context,
        imageUri: Uri,
        maxDimension: Int = 1280,
        quality: Int = 80
    ): ByteArray {
        val resolver = context.contentResolver

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        resolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw IllegalArgumentException("Gagal membuka file gambar yang dipilih.")

        val sampleSize = calculateInSampleSize(
            boundsOptions.outWidth,
            boundsOptions.outHeight,
            maxDimension
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val decoded = resolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalArgumentException("Format gambar tidak dapat dibaca.")

        val scaled = scaleDownIfNeeded(decoded, maxDimension)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)

        if (scaled !== decoded) {
            scaled.recycle()
        }
        decoded.recycle()

        return output.toByteArray()
    }

    internal fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        if (width <= 0 || height <= 0) return inSampleSize

        var halfWidth = width / 2
        var halfHeight = height / 2
        while (halfWidth / inSampleSize >= maxDimension || halfHeight / inSampleSize >= maxDimension) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longestSide = max(bitmap.width, bitmap.height)
        if (longestSide <= maxDimension || longestSide <= 0) {
            return bitmap
        }
        val ratio = maxDimension.toFloat() / longestSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
