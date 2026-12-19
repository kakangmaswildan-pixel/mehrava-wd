package com.mumtaziawildan.mehrava.utils

import org.junit.Assert.assertTrue
import org.junit.Test

class AuthErrorMapperTest {

    @Test
    fun `mapError translates network and credential fallback messages to Indonesian`() {
        val networkMessage = AuthErrorMapper.mapError(
            Exception("Unable to resolve host firestore.googleapis.com"),
            AuthErrorMapper.AuthAction.LOGIN
        )
        assertTrue(networkMessage.contains("Koneksi internet", ignoreCase = true))

        val credentialMessage = AuthErrorMapper.mapError(
            Exception("INVALID_LOGIN_CREDENTIALS"),
            AuthErrorMapper.AuthAction.LOGIN
        )
        assertTrue(credentialMessage.contains("Email atau kata sandi salah", ignoreCase = true))

        val suppliedCredMessage = AuthErrorMapper.mapError(
            Exception("The supplied auth credential is incorrect, malformed or has expired."),
            AuthErrorMapper.AuthAction.LOGIN
        )
        assertTrue(suppliedCredMessage.contains("Email atau kata sandi salah", ignoreCase = true))
    }

    @Test
    fun `mapError catches email collision in wrapped exception or message`() {
        val emailInUseMessage = AuthErrorMapper.mapError(
            Exception("The email address is already in use by another account."),
            AuthErrorMapper.AuthAction.REGISTER
        )
        assertTrue(emailInUseMessage.contains("Email sudah terdaftar", ignoreCase = true))

        val wrappedEmailInUse = AuthErrorMapper.mapError(
            RuntimeException("Task failed", Exception("EMAIL_EXISTS")),
            AuthErrorMapper.AuthAction.REGISTER
        )
        assertTrue(wrappedEmailInUse.contains("Email sudah terdaftar", ignoreCase = true))
    }

    @Test
    fun `mapAuthCode translates common Firebase Auth error codes clearly`() {
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_INVALID_CREDENTIAL")
                .contains("Email atau kata sandi salah", ignoreCase = true)
        )
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_EMAIL_ALREADY_IN_USE")
                .contains("Email sudah terdaftar", ignoreCase = true)
        )
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_USER_DISABLED")
                .contains("dinonaktifkan", ignoreCase = true)
        )
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_WEAK_PASSWORD")
                .contains("terlalu lemah", ignoreCase = true)
        )
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_TOO_MANY_REQUESTS")
                .contains("Terlalu banyak percobaan", ignoreCase = true)
        )
        assertTrue(
            AuthErrorMapper.mapAuthCode("ERROR_USER_TOKEN_EXPIRED")
                .contains("Sesi Anda telah berakhir", ignoreCase = true)
        )
    }

    @Test
    fun `mapError detects invalid Firebase configuration fallback and null default`() {
        val configMessage = AuthErrorMapper.mapError(
            Exception("API key not valid. Please pass a valid API key."),
            AuthErrorMapper.AuthAction.REGISTER
        )
        assertTrue(configMessage.contains("google-services.json", ignoreCase = true))

        val defaultResetMessage = AuthErrorMapper.mapError(
            null,
            AuthErrorMapper.AuthAction.RESET_PASSWORD
        )
        assertTrue(defaultResetMessage.contains("reset kata sandi", ignoreCase = true))
    }
}
