package com.mumtaziawildan.mehrava.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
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

        try {
            resolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
        } catch (_: Exception) {
            try {
                resolver.openFileDescriptor(imageUri, "r")?.use { pfd ->
                    BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, boundsOptions)
                }
            } catch (ex: Exception) {
                throw IllegalArgumentException("Gagal membuka file gambar: ${ex.localizedMessage}")
            }
        }

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            val bitmap = loadBitmapDirectly(context, imageUri)
            val scaled = scaleDownIfNeeded(bitmap, maxDimension)
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
            if (scaled !== bitmap) bitmap.recycle()
            scaled.recycle()
            return output.toByteArray()
        }

        val sampleSize = calculateInSampleSize(
            boundsOptions.outWidth,
            boundsOptions.outHeight,
            maxDimension
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }

        val decoded = try {
            resolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: loadBitmapDirectly(context, imageUri)
        } catch (_: Exception) {
            loadBitmapDirectly(context, imageUri)
        } ?: throw IllegalArgumentException("Format gambar tidak dapat dibaca atau file rusak.")

        val rotated = rotateIfRequired(context, imageUri, decoded)
        val scaled = scaleDownIfNeeded(rotated, maxDimension)
        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)

        if (scaled !== rotated && scaled !== decoded) {
            scaled.recycle()
        }
        if (rotated !== decoded) {
            rotated.recycle()
        }
        decoded.recycle()

        return output.toByteArray()
    }

    private fun loadBitmapDirectly(context: Context, uri: Uri): Bitmap {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: throw IllegalArgumentException("Stream gambar kosong.")
        } catch (e: Exception) {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
            } ?: throw IllegalArgumentException("Tidak dapat memuat bitmap dari URI: ${e.localizedMessage}")
        }
    }

    private fun rotateIfRequired(context: Context, imageUri: Uri, bitmap: Bitmap): Bitmap {
        val degrees = getRotationDegrees(context, imageUri)
        if (degrees == 0) return bitmap

        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun getRotationDegrees(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val exif = ExifInterface(inputStream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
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
