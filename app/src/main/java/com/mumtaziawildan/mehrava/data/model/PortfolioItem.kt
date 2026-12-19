package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class PortfolioItem(
    val portfolioId: String = "",
    val storeId: String = "",
    val vendorId: String = "",
    val storeName: String = "",
    val categoryId: String = "",
    val category: String = "",
    val mediaUrl: String = "",
    val caption: String = "",
    val sortOrder: Int = 0,
    val status: String = STATUS_ACTIVE,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_ARCHIVED = "ARCHIVED"
    }
}
