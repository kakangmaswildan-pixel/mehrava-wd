package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderFilterUtilsTest {

    private val sampleBookings = listOf(
        Booking(
            bookingId = "order-000001",
            clientName = "Wildan",
            serviceName = "Foto Prewedding",
            eventDate = "2026-12-25",
            eventLocation = "Lhokseumawe",
            status = BookingStatus.PENDING.name,
            createdAt = 100L
        ),
        Booking(
            bookingId = "order-000002",
            clientName = "Aulia",
            serviceName = "Dekorasi Pelaminan",
            eventDate = "2027-01-10",
            eventLocation = "Bireuen",
            status = BookingStatus.ACCEPTED.name,
            createdAt = 300L
        ),
        Booking(
            bookingId = "order-000003",
            clientName = "Rizky",
            serviceName = "Catering Pesta",
            eventDate = "2026-12-30",
            eventLocation = "Lhokseumawe",
            status = BookingStatus.CANCELLED.name,
            createdAt = 200L
        )
    )

    @Test
    fun `filterAndSort filters bookings by query across service, client, location, date, and ID`() {
        assertEquals(1, OrderFilterUtils.filterAndSort(sampleBookings, "Bireuen").size)
        assertEquals(1, OrderFilterUtils.filterAndSort(sampleBookings, "2026-12-25").size)
        assertEquals(1, OrderFilterUtils.filterAndSort(sampleBookings, "000002").size)
        assertTrue(OrderFilterUtils.filterAndSort(sampleBookings, "tidak-ada").isEmpty())
    }

    @Test
    fun `filterAndSort filters by StatusFilter and orders newest first`() {
        val allNewest = OrderFilterUtils.filterAndSort(sampleBookings, "")
        assertEquals(listOf("order-000002", "order-000003", "order-000001"), allNewest.map { it.bookingId })

        val closedOnly = OrderFilterUtils.filterAndSort(
            sampleBookings,
            "",
            statusFilter = OrderFilterUtils.StatusFilter.CLOSED
        )
        assertEquals(listOf("order-000003"), closedOnly.map { it.bookingId })
    }
}
