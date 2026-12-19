package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class VendorCalendarLog(
    val eventDate: String = "", // "YYYY-MM-DD"
    val storeId: String = "",
    val vendorId: String = "",
    val maxQuota: Int = 1,
    val bookedCount: Int = 0,
    val holdCount: Int = 0,
    val isBlockedManual: Boolean = false
)
