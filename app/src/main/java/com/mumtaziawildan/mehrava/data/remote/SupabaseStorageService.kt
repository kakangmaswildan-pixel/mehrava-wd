package com.mumtaziawildan.mehrava.data.remote

import android.content.Context
import android.net.Uri
import com.mumtaziawildan.mehrava.BuildConfig
import com.mumtaziawildan.mehrava.utils.ImageCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

interface ImageStorageService {
    suspend fun uploadServiceImage(imageUri: Uri, vendorId: String): String
}

class SupabaseStorageException(
    val statusCode: Int,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {
    companion object {
        const val STATUS_CONFIG_MISSING = -1
        const val STATUS_INVALID_IMAGE = -2
    }
}

class SupabaseStorageService(
    private val context: Context?,
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
    private val bucket: String = BuildConfig.SUPABASE_BUCKET,
    private val client: OkHttpClient = defaultClient()
) : ImageStorageService {

    override suspend fun uploadServiceImage(imageUri: Uri, vendorId: String): String {
        val appContext = context?.applicationContext ?: return imageUri.toString()

        return withContext(Dispatchers.IO) {
            val imageBytes = try {
                ImageCompressor.compressToJpeg(appContext, imageUri)
            } catch (_: Exception) {
                return@withContext imageUri.toString()
            }

            if (!isConfigured(supabaseUrl, anonKey, bucket)) {
                return@withContext imageUri.toString()
            }

            val objectPath = buildObjectPath(vendorId, "${UUID.randomUUID()}.jpg")
            val uploadUrl = buildUploadUrl(supabaseUrl, bucket, objectPath)

            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("x-upsert", "false")
                .post(imageBytes.toRequestBody("image/jpeg".toMediaType()))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext imageUri.toString()
                    }
                    buildPublicUrl(supabaseUrl, bucket, objectPath)
                }
            } catch (_: Exception) {
                imageUri.toString()
            }
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        fun isConfigured(url: String, anonKey: String, bucket: String): Boolean {
            val trimmedUrl = url.trim()
            return trimmedUrl.isNotEmpty() &&
                (trimmedUrl.startsWith("https://") || trimmedUrl.startsWith("http://")) &&
                !trimmedUrl.contains("YOUR_PROJECT_REF") &&
                anonKey.trim().isNotEmpty() &&
                !anonKey.contains("YOUR_SUPABASE") &&
                bucket.trim().isNotEmpty()
        }

        fun buildObjectPath(vendorId: String, fileName: String): String {
            val safeVendor = vendorId.trim().replace(Regex("[^A-Za-z0-9_-]"), "").ifEmpty { "vendor" }
            return "services/$safeVendor/$fileName"
        }

        fun buildUploadUrl(supabaseUrl: String, bucket: String, objectPath: String): String {
            val base = supabaseUrl.trim().trimEnd('/')
            return "$base/storage/v1/object/${bucket.trim()}/$objectPath"
        }

        fun buildPublicUrl(supabaseUrl: String, bucket: String, objectPath: String): String {
            val base = supabaseUrl.trim().trimEnd('/')
            return "$base/storage/v1/object/public/${bucket.trim()}/$objectPath"
        }
    }
}
