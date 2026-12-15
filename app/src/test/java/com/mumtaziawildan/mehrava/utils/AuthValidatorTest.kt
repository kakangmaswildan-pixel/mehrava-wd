package com.mumtaziawildan.mehrava.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `validateFullName rejects blank and too short names`() {
        assertFalse(AuthValidator.validateFullName("").isValid)
        assertFalse(AuthValidator.validateFullName("   ").isValid)
        assertFalse(AuthValidator.validateFullName("A").isValid)
        assertTrue(AuthValidator.validateFullName("Wildan Pratama").isValid)
    }

    @Test
    fun `validateEmail validates format accurately`() {
        assertFalse(AuthValidator.validateEmail("").isValid)
        assertFalse(AuthValidator.validateEmail("bukan-email").isValid)
        assertFalse(AuthValidator.validateEmail("user@domain").isValid)
        assertTrue(AuthValidator.validateEmail("user@mehrava.com").isValid)
        assertTrue(AuthValidator.validateEmail("  user.name+1@gmail.com  ").isValid)
    }

    @Test
    fun `validatePhone validates Indonesian phone formats and normalizes separators`() {
        assertFalse(AuthValidator.validatePhone("").isValid)
        assertFalse(AuthValidator.validatePhone("12345").isValid)
        assertTrue(AuthValidator.validatePhone("0812 3456 7890").isValid)
        assertTrue(AuthValidator.validatePhone("+62812-3456-7890").isValid)
        assertEquals("+6281234567890", AuthValidator.normalizePhone(" +62812-3456 7890 "))
    }

    @Test
    fun `validateRegisterPassword enforces minimum length and non-whitespace`() {
        assertFalse(AuthValidator.validateRegisterPassword("").isValid)
        assertFalse(AuthValidator.validateRegisterPassword("12345").isValid)
        assertFalse(AuthValidator.validateRegisterPassword("      ").isValid)
        assertTrue(AuthValidator.validateRegisterPassword("secret123").isValid)
    }

    @Test
    fun `validateConfirmPassword checks equality`() {
        assertFalse(AuthValidator.validateConfirmPassword("secret123", "").isValid)
        assertFalse(AuthValidator.validateConfirmPassword("secret123", "secret124").isValid)
        assertTrue(AuthValidator.validateConfirmPassword("secret123", "secret123").isValid)
    }

    @Test
    fun `Event delivers content only once`() {
        val event = Event("error-message")
        assertEquals("error-message", event.peekContent())
        assertEquals("error-message", event.getContentIfNotHandled())
        assertNull(event.getContentIfNotHandled())
        assertEquals("error-message", event.peekContent())
    }
}
