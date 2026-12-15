package com.mumtaziawildan.mehrava.utils

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageException
import java.io.IOException

/**
 * Maps Firestore, Supabase Storage, and network exceptions to clear Indonesian messages.
 */
object DataErrorMapper {

    enum class DataAction {
        LOAD_SERVICES,
        SAVE_SERVICE,
        DELETE_SERVICE,
        LOAD_BOOKINGS,
        CREATE_BOOKING,
        UPDATE_BOOKING
    }

    fun mapError(throwable: Throwable?, action: DataAction): String {
        if (throwable == null) return defaultMessage(action)

        return when (throwable) {
            is FirebaseNetworkException -> {
                "Tidak ada koneksi internet. Periksa jaringan Anda dan coba lagi."
            }
            is FirebaseFirestoreException -> {
                mapFirestoreCode(throwable.code.name, action)
            }
            is SupabaseStorageException -> {
                mapSupabaseStorageStatus(throwable.statusCode, throwable.message)
            }
            is IOException -> {
                "Koneksi terputus saat menghubungi server. Periksa internet Anda dan coba lagi."
            }
            else -> {
                mapMessageFallback(throwable.message, action)
            }
        }
    }

    fun mapFirestoreCode(codeName: String?, action: DataAction): String {
        return when (codeName) {
            "PERMISSION_DENIED" -> when (action) {
                DataAction.SAVE_SERVICE, DataAction.DELETE_SERVICE ->
                    "Izin ditolak. Pastikan Anda masuk sebagai Vendor pemilik layanan."
                DataAction.CREATE_BOOKING ->
                    "Izin ditolak. Pastikan Anda masuk sebagai Client dan data pesanan valid."
                DataAction.UPDATE_BOOKING ->
                    "Izin ditolak untuk mengubah status pesanan ini."
                else ->
                    "Akses data ditolak. Silakan masuk kembali."
            }
            "UNAUTHENTICATED" -> "Sesi Anda telah berakhir. Silakan masuk kembali."
            "FAILED_PRECONDITION" -> "Konfigurasi index database sedang disiapkan atau belum sesuai."
            "NOT_FOUND" -> "Data yang diminta tidak ditemukan atau sudah dihapus."
            "UNAVAILABLE",
            "DEADLINE_EXCEEDED" -> "Koneksi ke server bermasalah. Periksa internet Anda dan coba lagi."
            else -> defaultMessage(action)
        }
    }

    fun mapSupabaseStorageStatus(statusCode: Int, rawMessage: String? = null): String {
        return when (statusCode) {
            SupabaseStorageException.STATUS_CONFIG_MISSING ->
                "Konfigurasi Supabase Storage (SUPABASE_URL / SUPABASE_ANON_KEY) belum diisi di local.properties."
            SupabaseStorageException.STATUS_INVALID_IMAGE ->
                rawMessage ?: "Gagal memproses gambar yang dipilih. Pilih file gambar lain."
            401, 403 ->
                "Upload foto ditolak oleh kebijakan keamanan (RLS) Supabase Storage."
            404 ->
                "Bucket Supabase Storage tidak ditemukan. Pastikan bucket publik telah dibuat."
            409 ->
                "Konflik nama file di Supabase Storage. Silakan coba simpan ulang."
            413 ->
                "Ukuran foto melebihi batas maksimal 5 MB."
            in 500..599 ->
                "Server Supabase Storage sedang mengalami gangguan. Silakan coba beberapa saat lagi."
            else ->
                "Gagal mengunggah foto ke Supabase Storage (kode $statusCode). Coba lagi atau simpan tanpa foto."
        }
    }

    private fun mapMessageFallback(message: String?, action: DataAction): String {
        val msg = message.orEmpty()
        return when {
            msg.contains("network", ignoreCase = true) ||
                msg.contains("timeout", ignoreCase = true) ||
                msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Koneksi internet tidak stabil atau terputus. Silakan coba lagi."
            else -> defaultMessage(action)
        }
    }

    private fun defaultMessage(action: DataAction): String {
        return when (action) {
            DataAction.LOAD_SERVICES -> "Gagal memuat daftar layanan. Silakan coba lagi."
            DataAction.SAVE_SERVICE -> "Gagal menyimpan layanan. Silakan coba lagi."
            DataAction.DELETE_SERVICE -> "Gagal menghapus layanan. Silakan coba lagi."
            DataAction.LOAD_BOOKINGS -> "Gagal memuat daftar pesanan. Silakan coba lagi."
            DataAction.CREATE_BOOKING -> "Gagal membuat pesanan. Silakan coba lagi."
            DataAction.UPDATE_BOOKING -> "Gagal memperbarui status pesanan. Silakan coba lagi."
        }
    }
}
