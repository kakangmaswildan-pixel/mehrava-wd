package com.mumtaziawildan.mehrava.utils

import com.google.firebase.firestore.PropertyName
import com.mumtaziawildan.mehrava.data.model.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceValidatorTest {

    @Test
    fun `validateName enforces non-empty and max length`() {
        assertFalse(ServiceValidator.validateName("").isValid)
        assertFalse(ServiceValidator.validateName("   ").isValid)
        assertFalse(ServiceValidator.validateName("a".repeat(121)).isValid)
        assertTrue(ServiceValidator.validateName("Paket Foto Akad").isValid)
    }

    @Test
    fun `validateCategory rejects blank category`() {
        assertFalse(ServiceValidator.validateCategory("").isValid)
        assertTrue(ServiceValidator.validateCategory("Photography").isValid)
    }

    @Test
    fun `validatePrice rejects empty, non-numeric, zero, negative, and excessive prices`() {
        assertFalse(ServiceValidator.validatePrice("").isValid)
        assertFalse(ServiceValidator.validatePrice("abc").isValid)
        assertFalse(ServiceValidator.validatePrice("0").isValid)
        assertFalse(ServiceValidator.validatePrice("-50000").isValid)
        assertFalse(ServiceValidator.validatePrice("20000000000").isValid)
        assertTrue(ServiceValidator.validatePrice("5500000").isValid)
    }

    @Test
    fun `validateLocation and validateDescription enforce bounds`() {
        assertFalse(ServiceValidator.validateLocation("").isValid)
        assertFalse(ServiceValidator.validateLocation("x".repeat(201)).isValid)
        assertTrue(ServiceValidator.validateLocation("Lhokseumawe").isValid)

        assertTrue(ServiceValidator.validateDescription("").isValid)
        assertFalse(ServiceValidator.validateDescription("d".repeat(3001)).isValid)
    }

    @Test
    fun `Service isActive preserves exact Firestore PropertyName`() {
        val getter = Service::class.java.getMethod("isActive")
        val setter = Service::class.java.getMethod("setActive", Boolean::class.javaPrimitiveType)
        val getterAnnotation = getter.getAnnotation(PropertyName::class.java)
        val setterAnnotation = setter.getAnnotation(PropertyName::class.java)
        assertNotNull(getterAnnotation)
        assertNotNull(setterAnnotation)
        assertEquals("isActive", getterAnnotation?.value)
        assertEquals("isActive", setterAnnotation?.value)
    }
}
