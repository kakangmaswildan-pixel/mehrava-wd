package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep

@Keep
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = ROLE_CLIENT, // CLIENT or VENDOR
    val phone: String = "",
    val photoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val ROLE_CLIENT = "CLIENT"
        const val ROLE_VENDOR = "VENDOR"
    }
}
