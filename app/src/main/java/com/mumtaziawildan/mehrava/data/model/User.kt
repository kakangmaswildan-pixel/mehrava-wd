package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = ROLE_CLIENT, // CLIENT or VENDOR
    val phone: String = "",
    val photoUrl: String = "",
    val authProvider: String = PROVIDER_PASSWORD, // PASSWORD or GOOGLE
    val hasVendorAccess: Boolean = false,
    val vendorOnboarded: Boolean = false,
    val vendorBusinessName: String = "",
    val vendorOwnerTitle: String = "",
    val vendorContactPhone: String = "",
    val vendorCity: String = "",
    val vendorBio: String = "",
    val vendorYearsExperience: Int = 0,
    val vendorInstagram: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = 0L
) {
    fun canAccessVendorStudio(): Boolean = hasVendorAccess || role == ROLE_VENDOR

    fun needsVendorOnboarding(): Boolean = !vendorOnboarded

    companion object {
        const val ROLE_CLIENT = "CLIENT"
        const val ROLE_VENDOR = "VENDOR"
        const val PROVIDER_PASSWORD = "PASSWORD"
        const val PROVIDER_GOOGLE = "GOOGLE"
    }
}
