package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class Category(
    val categoryId: String = "",
    val name: String = "",
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)
