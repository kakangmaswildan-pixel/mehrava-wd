package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus

/**
 * Pure Kotlin helper for searching, filtering, and sorting bookings.
 */
object OrderFilterUtils {

    enum class StatusFilter(val label: String, val statuses: Set<String>?) {
        ALL("Semua", null),
        PENDING("Menunggu", setOf(BookingStatus.PENDING.name)),
        ACCEPTED("Diterima", setOf(BookingStatus.ACCEPTED.name, BookingStatus.CONFIRMED.name)),
        IN_PROGRESS("Berlangsung", setOf(BookingStatus.IN_PROGRESS.name)),
        COMPLETED("Selesai", setOf(BookingStatus.COMPLETED.name)),
        CLOSED("Dibatalkan/Ditolak", setOf(BookingStatus.CANCELLED.name, BookingStatus.REJECTED.name))
    }

    fun filterAndSort(
        bookings: List<Booking>,
        query: String,
        statusFilter: StatusFilter = StatusFilter.ALL,
        newestFirst: Boolean = true
    ): List<Booking> {
        val trimmedQuery = query.trim()

        val filtered = bookings.filter { booking ->
            val matchesStatus = statusFilter.statuses?.contains(booking.status) ?: true
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                booking.serviceName.contains(trimmedQuery, ignoreCase = true) ||
                    booking.clientName.contains(trimmedQuery, ignoreCase = true) ||
                    booking.eventLocation.contains(trimmedQuery, ignoreCase = true) ||
                    booking.eventDate.contains(trimmedQuery, ignoreCase = true) ||
                    booking.bookingId.takeLast(6).contains(trimmedQuery, ignoreCase = true)
            }
            matchesStatus && matchesQuery
        }

        return if (newestFirst) {
            filtered.sortedByDescending { it.createdAt }
        } else {
            filtered.sortedBy { it.createdAt }
        }
    }
}
