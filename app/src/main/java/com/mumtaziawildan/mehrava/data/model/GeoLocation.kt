package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class GeoLocation(
    val address: String = "",
    val city: String = "",
    val placeId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    fun hasCoordinates(): Boolean = latitude != 0.0 || longitude != 0.0
}
