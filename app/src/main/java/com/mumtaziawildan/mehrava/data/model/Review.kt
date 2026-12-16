package com.mumtaziawildan.mehrava.data.model

data class Review(
    val reviewId: String = "",
    val bookingId: String = "",
    val serviceId: String = "",
    val vendorId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val rating: Double = 5.0,
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
