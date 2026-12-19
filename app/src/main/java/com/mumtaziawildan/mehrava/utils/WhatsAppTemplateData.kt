package com.mumtaziawildan.mehrava.utils

data class WhatsAppTemplateData(
    val vendorName: String,
    val packageName: String,
    val packagePrice: Double = 0.0,
    val eventDate: String = "",
    val eventLocation: String = ""
)
