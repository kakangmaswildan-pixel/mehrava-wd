package com.mumtaziawildan.mehrava.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingValidatorTest {

    @Test
    fun `validateEventDate and validateEventLocation reject empty and oversized values`() {
        assertFalse(BookingValidator.validateEventDate("").isValid)
        assertTrue(BookingValidator.validateEventDate("2026-12-20").isValid)

        assertFalse(BookingValidator.validateEventLocation("").isValid)
        assertFalse(BookingValidator.validateEventLocation("a".repeat(201)).isValid)
        assertTrue(BookingValidator.validateEventLocation("Gedung ACC Lhokseumawe").isValid)
    }

    @Test
    fun `validateNote allows empty note and rejects oversized note`() {
        assertTrue(BookingValidator.validateNote("").isValid)
        assertFalse(BookingValidator.validateNote("n".repeat(1001)).isValid)
        assertTrue(BookingValidator.validateNote("Tema warna ivory & champagne").isValid)
    }

    @Test
    fun `validateParticipants blocks missing ids and self booking`() {
        assertFalse(BookingValidator.validateParticipants("", "v1", "s1").isValid)
        assertFalse(BookingValidator.validateParticipants("c1", "", "s1").isValid)
        assertFalse(BookingValidator.validateParticipants("c1", "v1", "").isValid)
        assertFalse(BookingValidator.validateParticipants("same-uid", "same-uid", "s1").isValid)
        assertTrue(BookingValidator.validateParticipants("client-1", "vendor-1", "service-1").isValid)
    }
}
