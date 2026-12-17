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
import java.io.IOException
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
        if (!isConfigured(supabaseUrl, anonKey, bucket)) {
            throw SupabaseStorageException(
                SupabaseStorageException.STATUS_CONFIG_MISSING,
                "Konfigurasi Supabase Storage (SUPABASE_URL / SUPABASE_ANON_KEY) belum diatur di local.properties."
            )
        }
        val appContext = context?.applicationContext
            ?: throw SupabaseStorageException(
                SupabaseStorageException.STATUS_INVALID_IMAGE,
                "Context aplikasi tidak tersedia untuk membaca gambar."
            )

        return withContext(Dispatchers.IO) {
            val imageBytes = try {
                ImageCompressor.compressToJpeg(appContext, imageUri)
            } catch (e: Exception) {
                throw SupabaseStorageException(
                    SupabaseStorageException.STATUS_INVALID_IMAGE,
                    e.message ?: "Gagal memproses gambar yang dipilih.",
                    e
                )
            }

            val objectPath = buildObjectPath(vendorId, "${UUID.randomUUID()}.jpg")
            val uploadUrl = buildUploadUrl(supabaseUrl, bucket, objectPath)

            // Use PUT method with x-upsert true for reliable Supabase Storage uploads
            val request = Request.Builder()
                .url(uploadUrl)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("x-upsert", "true")
                .put(imageBytes.toRequestBody("image/jpeg".toMediaType()))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val rawBody = response.body?.string().orEmpty()
                        val errorMsg = if (response.code == 403) {
                            "Upload ditolak (403 Forbidden). Pastikan Policy RLS Supabase Storage untuk 'mehrava-services' sudah diaktifkan untuk INSERT/PUBLIC."
                        } else {
                            rawBody.ifBlank { response.message }
                        }
                        throw SupabaseStorageException(
                            response.code,
                            errorMsg
                        )
                    }
                    buildPublicUrl(supabaseUrl, bucket, objectPath)
                }
            } catch (e: SupabaseStorageException) {
                throw e
            } catch (e: IOException) {
                throw SupabaseStorageException(
                    -3,
                    "Kesalahan jaringan saat mengunggah foto: ${e.localizedMessage}",
                    e
                )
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
