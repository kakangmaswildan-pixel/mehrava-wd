package com.mumtaziawildan.mehrava.utils

import com.google.firebase.FirebaseApiNotAvailableException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

/**
 * Maps Firebase Auth, Firestore, and network exceptions to clear Indonesian messages.
 */
object AuthErrorMapper {

    enum class AuthAction {
        LOGIN,
        REGISTER,
        RESET_PASSWORD,
        PROFILE
    }

    fun mapError(throwable: Throwable?, action: AuthAction = AuthAction.LOGIN): String {
        if (throwable == null) return defaultMessage(action)

        // Traverse cause chain to catch specific exceptions even if wrapped by Recaptcha or Tasks
        var current: Throwable? = throwable
        while (current != null) {
            when (current) {
                is FirebaseAuthUserCollisionException -> {
                    return "Email sudah terdaftar. Silakan masuk atau gunakan Lupa Kata Sandi."
                }
                is FirebaseAuthWeakPasswordException -> {
                    return "Kata sandi terlalu lemah. Gunakan minimal 6 karakter kombinasi huruf dan angka."
                }
                is FirebaseAuthInvalidUserException -> {
                    return mapAuthCode(current.errorCode, action, current.message)
                }
                is FirebaseAuthInvalidCredentialsException -> {
                    return mapAuthCode(current.errorCode, action, current.message)
                }
                is FirebaseAuthException -> {
                    return mapAuthCode(current.errorCode, action, current.message)
                }
                is FirebaseNetworkException -> {
                    return "Tidak ada koneksi internet. Periksa jaringan Anda dan coba lagi."
                }
                is FirebaseTooManyRequestsException -> {
                    return "Terlalu banyak percobaan. Silakan tunggu beberapa saat sebelum mencoba lagi."
                }
                is FirebaseApiNotAvailableException -> {
                    return "Layanan Google Play tidak tersedia di perangkat ini."
                }
                is FirebaseFirestoreException -> {
                    return mapFirestoreError(current)
                }
            }

            val msg = current.message.orEmpty()
            if (msg.contains("already in use", ignoreCase = true) ||
                msg.contains("EMAIL_EXISTS", ignoreCase = true) ||
                msg.contains("already exists", ignoreCase = true)
            ) {
                return "Email sudah terdaftar. Silakan masuk atau gunakan Lupa Kata Sandi."
            }
            if (msg.contains("credential is incorrect", ignoreCase = true) ||
                msg.contains("auth credential is incorrect", ignoreCase = true) ||
                msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true)
            ) {
                return "Email atau kata sandi salah. Periksa kembali kata sandi Anda, gunakan Lupa Kata Sandi, atau masuk dengan Google jika akun terhubung ke Google."
            }
            current = current.cause
        }

        return mapByMessageFallback(throwable.message, action)
    }

    fun mapAuthCode(
        errorCode: String?,
        action: AuthAction = AuthAction.LOGIN,
        rawMessage: String? = null
    ): String {
        return when (errorCode) {
            "ERROR_INVALID_EMAIL" -> "Format email tidak valid."
            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_INVALID_LOGIN_CREDENTIALS" ->
                "Email atau kata sandi salah. Periksa kembali kata sandi Anda, gunakan Lupa Kata Sandi, atau masuk dengan Google jika akun terhubung ke Google."
            "ERROR_USER_NOT_FOUND" -> "Akun dengan email tersebut tidak ditemukan. Silakan periksa email atau daftar akun baru."
            "ERROR_USER_DISABLED" -> "Akun ini telah dinonaktifkan. Hubungi administrator."
            "ERROR_EMAIL_ALREADY_IN_USE",
            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL",
            "EMAIL_EXISTS" -> "Email sudah terdaftar. Silakan masuk atau gunakan Lupa Kata Sandi."
            "ERROR_WEAK_PASSWORD" -> "Kata sandi terlalu lemah. Minimal 6 karakter."
            "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan gagal. Coba lagi beberapa menit lagi."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Metode login Email/Kata Sandi belum diaktifkan di server."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Koneksi internet bermasalah. Silakan coba lagi."
            "ERROR_USER_TOKEN_EXPIRED",
            "ERROR_REQUIRES_RECENT_LOGIN" -> "Sesi Anda telah berakhir. Silakan masuk kembali."
            else -> mapByMessageFallback(rawMessage, action)
        }
    }

    private fun mapFirestoreError(exception: FirebaseFirestoreException): String {
        return when (exception.code.name) {
            "PERMISSION_DENIED" ->
                "Akses data profil ditolak oleh server. Pastikan konfigurasi keamanan sesuai."
            "UNAVAILABLE",
            "DEADLINE_EXCEEDED" ->
                "Server sedang tidak dapat dijangkau. Periksa koneksi internet Anda."
            "NOT_FOUND" ->
                "Data profil pengguna tidak ditemukan."
            else ->
                "Gagal mengakses data profil pengguna. Silakan coba lagi."
        }
    }

    private fun mapByMessageFallback(message: String?, action: AuthAction): String {
        val msg = message.orEmpty()
        return when {
            msg.contains("API key not valid", ignoreCase = true) ||
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                msg.contains("FirebaseApp", ignoreCase = true) ->
                "Konfigurasi Firebase belum valid. Pastikan google-services.json asli telah terpasang."
            msg.contains("network", ignoreCase = true) ||
                msg.contains("timeout", ignoreCase = true) ||
                msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Koneksi internet tidak stabil atau terputus. Silakan coba lagi."
            msg.contains("already in use", ignoreCase = true) ||
                msg.contains("already exists", ignoreCase = true) ||
                msg.contains("EMAIL_EXISTS", ignoreCase = true) ->
                "Email sudah terdaftar. Silakan masuk atau gunakan Lupa Kata Sandi."
            msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                msg.contains("credential is incorrect", ignoreCase = true) ||
                msg.contains("auth credential is incorrect", ignoreCase = true) ->
                "Email atau kata sandi salah. Periksa kembali kata sandi Anda, gunakan Lupa Kata Sandi, atau masuk dengan Google jika akun terhubung ke Google."
            msg.contains("user not found", ignoreCase = true) ->
                "Akun dengan email tersebut tidak ditemukan. Silakan periksa email atau daftar akun baru."
            msg.contains("weak", ignoreCase = true) && msg.contains("password", ignoreCase = true) ->
                "Kata sandi terlalu lemah. Gunakan minimal 6 karakter kombinasi huruf dan angka."
            msg.contains("badly formatted", ignoreCase = true) ||
                msg.contains("INVALID_EMAIL", ignoreCase = true) ->
                "Format email tidak valid. Periksa kembali alamat email Anda."
            msg.contains("TOO_MANY_ATTEMPTS", ignoreCase = true) ||
                msg.contains("too many requests", ignoreCase = true) ->
                "Terlalu banyak percobaan gagal. Silakan tunggu beberapa saat."
            else -> defaultMessage(action)
        }
    }

    private fun defaultMessage(action: AuthAction): String {
        return when (action) {
            AuthAction.LOGIN -> "Login gagal. Periksa email, kata sandi, dan koneksi Anda."
            AuthAction.REGISTER -> "Registrasi gagal. Silakan periksa data Anda dan coba lagi."
            AuthAction.RESET_PASSWORD -> "Gagal mengirim email reset kata sandi. Silakan coba lagi."
            AuthAction.PROFILE -> "Gagal memuat data profil pengguna."
        }
    }
}
