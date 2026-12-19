package com.mumtaziawildan.mehrava.data.model

enum class PaymentStatus {
    UNPAID,
    DP_PENDING_VERIFICATION,
    DP_PAID,
    REMAINING_DUE,
    FINAL_PENDING_VERIFICATION,
    FULLY_PAID,
    PAYMENT_REJECTED
}
