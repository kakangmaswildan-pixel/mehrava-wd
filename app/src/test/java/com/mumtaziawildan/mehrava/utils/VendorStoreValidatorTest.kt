package com.mumtaziawildan.mehrava.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorStoreValidatorTest {

    @Test
    fun `store limit per account is capped at 1`() {
        assertEquals(1, Constants.MAX_STORES_PER_ACCOUNT)
        assertTrue(Constants.PRICE_UNITS.contains("Paket"))
        assertTrue(Constants.PRICE_UNITS.contains("Orang / Pax"))
    }

    @Test
    fun `vendor onboarding validators enforce business, owner, phone, city, bio, and experience`() {
        assertFalse(VendorStoreValidator.validateBusinessName("AB").isValid)
        assertTrue(VendorStoreValidator.validateBusinessName("Maharani Wedding Gallery").isValid)

        assertFalse(VendorStoreValidator.validateOwnerTitle("A").isValid)
        assertTrue(VendorStoreValidator.validateOwnerTitle("Cut Putri").isValid)

        assertFalse(VendorStoreValidator.validateContactPhone("123").isValid)
        assertTrue(VendorStoreValidator.validateContactPhone("081234567890").isValid)

        assertFalse(VendorStoreValidator.validateCity("BA").isValid)
        assertTrue(VendorStoreValidator.validateCity("Banda Aceh").isValid)

        assertFalse(VendorStoreValidator.validateBio("Terlalu pendek").isValid)
        assertTrue(VendorStoreValidator.validateBio("Spesialis dekorasi dan tata rias pernikahan adat & modern sejak 2018.").isValid)

        assertTrue(VendorStoreValidator.validateYearsExperience("").isValid)
        assertFalse(VendorStoreValidator.validateYearsExperience("abc").isValid)
        assertFalse(VendorStoreValidator.validateYearsExperience("90").isValid)
        assertTrue(VendorStoreValidator.validateYearsExperience("6").isValid)
    }

    @Test
    fun `store validators enforce informative store details`() {
        assertFalse(VendorStoreValidator.validateStoreName("XY").isValid)
        assertTrue(VendorStoreValidator.validateStoreName("Maharani Dekorasi").isValid)

        assertFalse(VendorStoreValidator.validateStoreCategory("").isValid)
        assertTrue(VendorStoreValidator.validateStoreCategory("Decoration").isValid)

        assertFalse(VendorStoreValidator.validateStoreDescription("Deskripsi singkat").isValid)
        assertTrue(
            VendorStoreValidator.validateStoreDescription(
                "Menyediakan paket dekorasi pelaminan elegan dengan bunga segar dan pencahayaan hangat."
            ).isValid
        )

        assertFalse(VendorStoreValidator.validateStoreAddress("Jln").isValid)
        assertTrue(VendorStoreValidator.validateStoreAddress("Jl. Merdeka No. 12, Bireuen").isValid)

        assertFalse(VendorStoreValidator.validateOperatingHours("09").isValid)
        assertTrue(VendorStoreValidator.validateOperatingHours("09:00 - 18:00").isValid)

        assertTrue(VendorStoreValidator.validateEstablishedYear("").isValid)
        assertFalse(VendorStoreValidator.validateEstablishedYear("1900").isValid)
        assertTrue(VendorStoreValidator.validateEstablishedYear("2019").isValid)

        assertTrue(VendorStoreValidator.validateLeadDays("").isValid)
        assertFalse(VendorStoreValidator.validateLeadDays("0").isValid)
        assertTrue(VendorStoreValidator.validateLeadDays("14").isValid)
    }

    @Test
    fun `service detailed catalog validators enforce DP, lead days, and detailed description`() {
        assertFalse(ServiceValidator.validateDetailedDescription("Pendek").isValid)
        assertTrue(
            ServiceValidator.validateDetailedDescription(
                "Paket lengkap dokumentasi akad dan resepsi dengan dua fotografer profesional."
            ).isValid
        )

        assertTrue(ServiceValidator.validateDpPercent("").isValid)
        assertFalse(ServiceValidator.validateDpPercent("5").isValid)
        assertFalse(ServiceValidator.validateDpPercent("120").isValid)
        assertTrue(ServiceValidator.validateDpPercent("30").isValid)

        assertTrue(ServiceValidator.validateLeadDays("").isValid)
        assertFalse(ServiceValidator.validateLeadDays("0").isValid)
        assertTrue(ServiceValidator.validateLeadDays("7").isValid)
    }

    @Test
    fun `promo headline validator allows empty when no promo extras and enforces length when promo extras exist`() {
        assertTrue(VendorStoreValidator.validatePromoHeadline("", hasPromoExtras = false).isValid)
        assertFalse(VendorStoreValidator.validatePromoHeadline("", hasPromoExtras = true).isValid)
        assertFalse(VendorStoreValidator.validatePromoHeadline("Disk", hasPromoExtras = true).isValid)
        assertTrue(VendorStoreValidator.validatePromoHeadline("Diskon 20% Booking Bulan Ini", hasPromoExtras = true).isValid)
        assertFalse(VendorStoreValidator.validatePromoHeadline("a".repeat(121), hasPromoExtras = false).isValid)
    }
}
