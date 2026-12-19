package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class Service(
    val serviceId: String = "",
    val storeId: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val storeName: String = "",
    val name: String = "",
    val categoryId: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val priceUnit: String = "Paket",
    val dpPercent: Int = 30,
    val durationText: String = "",
    val capacityInfo: String = "",
    val preparationLeadDays: Int = 7,
    val description: String = "",
    val specifications: String = "",
    val inclusions: String = "",
    val exclusions: String = "",
    val bonusInfo: String = "",
    val cancellationPolicy: String = "",
    val imageUrl: String = "",
    val location: String = "",
    val placeId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = ServiceStatus.ACTIVE.name,
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
) {
    fun priceRupiah(): Long = price.roundToLong().coerceAtLeast(0L)

    fun toGeoLocation(): GeoLocation = GeoLocation(
        address = location,
        placeId = placeId,
        latitude = latitude,
        longitude = longitude
    )

    fun effectiveStatus(): ServiceStatus = ServiceStatus.fromValue(status, fallbackActive = isActive)

    fun isArchived(): Boolean = deletedAt != null || effectiveStatus() == ServiceStatus.ARCHIVED
}
