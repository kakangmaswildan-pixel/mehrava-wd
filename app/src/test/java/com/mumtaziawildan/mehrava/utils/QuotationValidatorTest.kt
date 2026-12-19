package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotationValidatorTest {

    @Test
    fun `validateRequest validates client, vendor, date, location, and requirements`() {
        val selfRequest = QuotationValidator.validateRequest(
            clientId = "user_1",
            vendorId = "user_1",
            storeId = "store_1",
            eventDate = "2026-12-31",
            eventLocation = "Banda Aceh",
            guestEstimate = 200,
            budgetEstimate = 15000000.0,
            requirements = "Paket lengkap pelaminan dan rias"
        )
        assertFalse(selfRequest.isValid)

        val emptyDate = QuotationValidator.validateRequest(
            clientId = "user_1",
            vendorId = "vendor_2",
            storeId = "store_1",
            eventDate = "",
            eventLocation = "Banda Aceh",
            guestEstimate = 200,
            budgetEstimate = 15000000.0,
            requirements = "Paket lengkap pelaminan dan rias"
        )
        assertFalse(emptyDate.isValid)

        val emptyRequirements = QuotationValidator.validateRequest(
            clientId = "user_1",
            vendorId = "vendor_2",
            storeId = "store_1",
            eventDate = "2026-12-31",
            eventLocation = "Banda Aceh",
            guestEstimate = 200,
            budgetEstimate = 15000000.0,
            requirements = ""
        )
        assertFalse(emptyRequirements.isValid)

        val valid = QuotationValidator.validateRequest(
            clientId = "user_1",
            vendorId = "vendor_2",
            storeId = "store_1",
            eventDate = "2026-12-31",
            eventLocation = "Banda Aceh",
            guestEstimate = 200,
            budgetEstimate = 15000000.0,
            requirements = "Paket lengkap pelaminan adat Aceh dan rias pengantin"
        )
        assertTrue(valid.isValid)
    }

    @Test
    fun `validateVendorQuote validates price and dp percent`() {
        val invalidPrice = QuotationValidator.validateVendorQuote(
            quotedPrice = 0.0,
            quotedDpPercent = 30,
            vendorNotes = "Catatan"
        )
        assertFalse(invalidPrice.isValid)

        val invalidDp = QuotationValidator.validateVendorQuote(
            quotedPrice = 12000000.0,
            quotedDpPercent = 150,
            vendorNotes = "Catatan"
        )
        assertFalse(invalidDp.isValid)

        val valid = QuotationValidator.validateVendorQuote(
            quotedPrice = 12000000.0,
            quotedDpPercent = 30,
            vendorNotes = "Sudah termasuk fitting 2x dan transport area Bireuen"
        )
        assertTrue(valid.isValid)
    }

    @Test
    fun `VendorQuotation state transitions enforce strict finite state machine`() {
        assertTrue(VendorQuotation.canTransition(VendorQuotation.STATUS_REQUESTED, VendorQuotation.STATUS_QUOTED))
        assertTrue(VendorQuotation.canTransition(VendorQuotation.STATUS_REQUESTED, VendorQuotation.STATUS_DECLINED))
        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_REQUESTED, VendorQuotation.STATUS_CONVERTED))

        assertTrue(VendorQuotation.canTransition(VendorQuotation.STATUS_QUOTED, VendorQuotation.STATUS_ACCEPTED))
        assertTrue(VendorQuotation.canTransition(VendorQuotation.STATUS_QUOTED, VendorQuotation.STATUS_DECLINED))
        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_QUOTED, VendorQuotation.STATUS_REQUESTED))

        assertTrue(VendorQuotation.canTransition(VendorQuotation.STATUS_ACCEPTED, VendorQuotation.STATUS_CONVERTED))
        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_ACCEPTED, VendorQuotation.STATUS_QUOTED))

        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_CONVERTED, VendorQuotation.STATUS_ACCEPTED))
        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_CONVERTED, VendorQuotation.STATUS_DECLINED))

        assertFalse(VendorQuotation.canTransition(VendorQuotation.STATUS_DECLINED, VendorQuotation.STATUS_QUOTED))
    }
}
