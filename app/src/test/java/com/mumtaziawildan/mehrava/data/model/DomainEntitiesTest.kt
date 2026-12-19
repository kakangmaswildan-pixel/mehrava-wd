package com.mumtaziawildan.mehrava.data.model

import com.mumtaziawildan.mehrava.utils.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEntitiesTest {

    @Test
    fun `BookingStateMachine enforces valid booking lifecycle transitions`() {
        assertTrue(BookingStateMachine.canTransitionBooking("PENDING", "ACCEPTED"))
        assertTrue(BookingStateMachine.canTransitionBooking("PENDING", "REJECTED"))
        assertTrue(BookingStateMachine.canTransitionBooking("PENDING", "CANCELLED"))
        assertTrue(BookingStateMachine.canTransitionBooking("ACCEPTED", "CONFIRMED"))
        assertTrue(BookingStateMachine.canTransitionBooking("CONFIRMED", "IN_PROGRESS"))
        assertTrue(BookingStateMachine.canTransitionBooking("IN_PROGRESS", "COMPLETED"))

        assertFalse(BookingStateMachine.canTransitionBooking("COMPLETED", "PENDING"))
        assertFalse(BookingStateMachine.canTransitionBooking("CANCELLED", "CONFIRMED"))
        assertFalse(BookingStateMachine.canTransitionBooking("REJECTED", "ACCEPTED"))
        assertFalse(BookingStateMachine.canTransitionBooking("PENDING", "COMPLETED"))
    }

    @Test
    fun `BookingStateMachine enforces valid payment transitions and slot sync`() {
        assertTrue(BookingStateMachine.canTransitionPayment("UNPAID", "DP_PENDING_VERIFICATION"))
        assertTrue(BookingStateMachine.canTransitionPayment("DP_PENDING_VERIFICATION", "DP_PAID"))
        assertTrue(BookingStateMachine.canTransitionPayment("DP_PAID", "FINAL_PENDING_VERIFICATION"))
        assertTrue(BookingStateMachine.canTransitionPayment("FINAL_PENDING_VERIFICATION", "FULLY_PAID"))
        assertTrue(BookingStateMachine.canTransitionPayment("PAYMENT_REJECTED", "DP_PENDING_VERIFICATION"))

        assertFalse(BookingStateMachine.canTransitionPayment("FULLY_PAID", "DP_PENDING_VERIFICATION"))
        assertEquals("confirmedAt", BookingStateMachine.auditTimestampFieldFor(BookingStatus.CONFIRMED))
        assertEquals(AvailabilitySlot.STATUS_BOOKED, BookingStateMachine.slotStatusForBooking(BookingStatus.CONFIRMED))
        assertEquals(AvailabilitySlot.STATUS_AVAILABLE, BookingStateMachine.slotStatusForBooking(BookingStatus.CANCELLED))
    }

    @Test
    fun `Deterministic IDs and category slugs remain stable`() {
        assertEquals("store1_2026-12-30", AvailabilitySlot.buildSlotId("store1", "vendor1", "2026-12-30"))
        assertEquals("vendor1_2026-12-30", AvailabilitySlot.buildSlotId("", "vendor1", "2026-12-30"))
        assertEquals("u1_SERVICE_s9", FavoriteItem.buildFavoriteId("u1", "service", "s9"))
        assertEquals("photography-video", Constants.categoryIdFor("Photography & Video"))
        assertEquals("wedding-services", Constants.categoryIdFor("Wedding Services"))
        assertTrue(Constants.generateBookingCode().startsWith("MHR-"))
    }

    @Test
    fun `Soft-delete lifecycle and GeoLocation helpers handle legacy documents cleanly`() {
        val legacyStore = Store(isPublished = true, status = "", deletedAt = null)
        assertFalse(legacyStore.isArchived())
        assertEquals(ListingStatus.PUBLISHED, legacyStore.effectiveStatus())

        val archivedStore = Store(isPublished = false, status = ListingStatus.ARCHIVED.name, deletedAt = 1234L)
        assertTrue(archivedStore.isArchived())

        val service = Service(price = 15_000_000.0, location = "Bireuen", latitude = 5.2, longitude = 96.7)
        assertEquals(15_000_000L, service.priceRupiah())
        assertEquals("Paket", service.priceUnit)
        assertEquals(7, service.preparationLeadDays)
        assertTrue(service.toGeoLocation().hasCoordinates())
        assertFalse(GeoLocation(address = "Manual only").hasCoordinates())
    }

    @Test
    fun `Vendor onboarding flags and store whatsapp fallback work as expected`() {
        val freshClient = User(uid = "u1", role = User.ROLE_CLIENT, hasVendorAccess = false, vendorOnboarded = false)
        assertFalse(freshClient.canAccessVendorStudio())
        assertTrue(freshClient.needsVendorOnboarding())

        val onboardedVendor = User(uid = "u2", role = User.ROLE_CLIENT, hasVendorAccess = true, vendorOnboarded = true)
        assertTrue(onboardedVendor.canAccessVendorStudio())
        assertFalse(onboardedVendor.needsVendorOnboarding())

        val storeWithPhoneOnly = Store(contactPhone = "081234567890", whatsappNumber = "")
        assertEquals("081234567890", storeWithPhoneOnly.effectiveWhatsapp())

        val storeWithDedicatedWa = Store(contactPhone = "081234567890", whatsappNumber = "085200001111")
        assertEquals("085200001111", storeWithDedicatedWa.effectiveWhatsapp())
        assertEquals(1, Constants.MAX_STORES_PER_ACCOUNT)
    }

    @Test
    fun `Store promo helpers and FavoriteItem storeId behave cleanly`() {
        val noPromo = Store(name = "Studio A")
        assertFalse(noPromo.hasPromo())
        assertEquals("PROMO", noPromo.effectivePromoBadge())

        val withBannerOnly = Store(promoBannerUrl = "https://example.com/banner.jpg", promoBadge = "  ")
        assertTrue(withBannerOnly.hasPromo())
        assertEquals("PROMO", withBannerOnly.effectivePromoBadge())

        val withCustomPromo = Store(
            promoHeadline = "Cashback 10%",
            promoBadge = "HEMAT 10%",
            ownerName = "Wildan",
            yearsExperience = 5
        )
        assertTrue(withCustomPromo.hasPromo())
        assertEquals("HEMAT 10%", withCustomPromo.effectivePromoBadge())

        val fav = FavoriteItem(
            targetType = FavoriteItem.TYPE_PORTFOLIO,
            targetId = "p1",
            storeId = "st1"
        )
        assertEquals("st1", fav.storeId)
    }
}
