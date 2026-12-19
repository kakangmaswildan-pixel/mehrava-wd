package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class Store(
    val storeId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val tagline: String = "",
    val ownerName: String = "",
    val yearsExperience: Int = 0,
    val categoryId: String = "",
    val category: String = "",
    val description: String = "",
    val facilitiesHighlights: String = "",
    val establishedYear: Int = 0,
    val logoUrl: String = "",
    val coverUrl: String = "",
    val promoBannerUrl: String = "",
    val promoBadge: String = "",
    val promoHeadline: String = "",
    val promoDescription: String = "",
    val address: String = "",
    val city: String = "",
    val serviceArea: String = "",
    val placeId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val contactPhone: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val instagramHandle: String = "",
    val tiktokHandle: String = "",
    val facebookUrl: String = "",
    val websiteUrl: String = "",
    val operatingHours: String = "09:00 - 18:00",
    val minBookingLeadDays: Int = 7,
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankAccountHolder: String = "",
    val ratingAvg: Double = 0.0,
    val reviewCount: Int = 0,
    val completedBookingCount: Int = 0,
    val status: String = ListingStatus.PUBLISHED.name,
    @get:PropertyName("isPublished")
    @set:PropertyName("isPublished")
    var isPublished: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
) {
    fun toGeoLocation(): GeoLocation = GeoLocation(
        address = address,
        city = city,
        placeId = placeId,
        latitude = latitude,
        longitude = longitude
    )

    fun effectiveWhatsapp(): String = whatsappNumber.ifBlank { contactPhone }

    fun hasPromo(): Boolean = promoBannerUrl.isNotBlank() || promoHeadline.isNotBlank() || promoDescription.isNotBlank()

    fun effectivePromoBadge(): String = promoBadge.trim().ifBlank { "PROMO" }

    fun effectiveStatus(): ListingStatus = ListingStatus.fromValue(status, fallbackPublished = isPublished)

    fun isArchived(): Boolean = deletedAt != null || effectiveStatus() == ListingStatus.ARCHIVED
}
