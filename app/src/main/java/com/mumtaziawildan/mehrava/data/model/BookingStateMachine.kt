package com.mumtaziawildan.mehrava.data.model

/**
 * Centralized domain rules enforcing valid state transitions for bookings and payments.
 */
object BookingStateMachine {

    private val allowedBookingTransitions: Map<BookingStatus, Set<BookingStatus>> = mapOf(
        BookingStatus.PENDING to setOf(
            BookingStatus.ACCEPTED,
            BookingStatus.REJECTED,
            BookingStatus.CANCELLED
        ),
        BookingStatus.ACCEPTED to setOf(
            BookingStatus.CONFIRMED,
            BookingStatus.CANCELLED
        ),
        BookingStatus.CONFIRMED to setOf(
            BookingStatus.IN_PROGRESS,
            BookingStatus.CANCELLED,
            BookingStatus.COMPLETED
        ),
        BookingStatus.IN_PROGRESS to setOf(
            BookingStatus.COMPLETED,
            BookingStatus.CANCELLED
        ),
        BookingStatus.REJECTED to emptySet(),
        BookingStatus.CANCELLED to emptySet(),
        BookingStatus.COMPLETED to emptySet()
    )

    private val allowedPaymentTransitions: Map<PaymentStatus, Set<PaymentStatus>> = mapOf(
        PaymentStatus.UNPAID to setOf(
            PaymentStatus.DP_PENDING_VERIFICATION,
            PaymentStatus.FINAL_PENDING_VERIFICATION
        ),
        PaymentStatus.DP_PENDING_VERIFICATION to setOf(
            PaymentStatus.DP_PAID,
            PaymentStatus.PAYMENT_REJECTED
        ),
        PaymentStatus.DP_PAID to setOf(
            PaymentStatus.REMAINING_DUE,
            PaymentStatus.FINAL_PENDING_VERIFICATION
        ),
        PaymentStatus.REMAINING_DUE to setOf(
            PaymentStatus.FINAL_PENDING_VERIFICATION
        ),
        PaymentStatus.FINAL_PENDING_VERIFICATION to setOf(
            PaymentStatus.FULLY_PAID,
            PaymentStatus.PAYMENT_REJECTED
        ),
        PaymentStatus.PAYMENT_REJECTED to setOf(
            PaymentStatus.DP_PENDING_VERIFICATION,
            PaymentStatus.FINAL_PENDING_VERIFICATION
        ),
        PaymentStatus.FULLY_PAID to emptySet()
    )

    fun parseBookingStatus(raw: String?): BookingStatus? =
        BookingStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }

    fun parsePaymentStatus(raw: String?): PaymentStatus? =
        PaymentStatus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }

    fun canTransitionBooking(fromRaw: String?, toRaw: String?): Boolean {
        val from = parseBookingStatus(fromRaw) ?: return false
        val to = parseBookingStatus(toRaw) ?: return false
        return from == to || (allowedBookingTransitions[from]?.contains(to) == true)
    }

    fun canTransitionPayment(fromRaw: String?, toRaw: String?): Boolean {
        val from = parsePaymentStatus(fromRaw) ?: return false
        val to = parsePaymentStatus(toRaw) ?: return false
        return from == to || (allowedPaymentTransitions[from]?.contains(to) == true)
    }

    fun auditTimestampFieldFor(status: BookingStatus): String? = when (status) {
        BookingStatus.ACCEPTED -> "acceptedAt"
        BookingStatus.CONFIRMED -> "confirmedAt"
        BookingStatus.IN_PROGRESS -> "inProgressAt"
        BookingStatus.COMPLETED -> "completedAt"
        BookingStatus.CANCELLED, BookingStatus.REJECTED -> "cancelledAt"
        BookingStatus.PENDING -> null
    }

    fun slotStatusForBooking(status: BookingStatus): String? = when (status) {
        BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS, BookingStatus.COMPLETED ->
            AvailabilitySlot.STATUS_BOOKED
        BookingStatus.ACCEPTED, BookingStatus.PENDING ->
            AvailabilitySlot.STATUS_PENDING
        BookingStatus.CANCELLED, BookingStatus.REJECTED ->
            AvailabilitySlot.STATUS_AVAILABLE
    }
}
