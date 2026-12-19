package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Keep
@Serializable
data class ChatRoom(
    val id: String = "",
    @SerialName("client_id") val clientId: String = "",
    @SerialName("vendor_id") val vendorId: String = "",
    @SerialName("booking_id") val bookingId: String? = null,
    @SerialName("last_message") val lastMessage: String? = null,
    @SerialName("last_message_at") val lastMessageAt: String? = null
)
