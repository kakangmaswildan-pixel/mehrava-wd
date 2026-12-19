package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    val favoriteId: String = "",
    val userId: String = "",
    val targetType: String = TYPE_SERVICE, // STORE, SERVICE, PORTFOLIO
    val targetId: String = "",
    val storeId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val price: Double = 0.0,
    val collectionName: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_STORE = "STORE"
        const val TYPE_SERVICE = "SERVICE"
        const val TYPE_PORTFOLIO = "PORTFOLIO"

        fun buildFavoriteId(userId: String, targetType: String, targetId: String): String {
            return "${userId.trim()}_${targetType.trim().uppercase()}_${targetId.trim()}"
        }
    }
}
