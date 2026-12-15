package com.mumtaziawildan.mehrava.data.remote

import com.mumtaziawildan.mehrava.utils.ImageCompressor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseStorageServiceTest {

    @Test
    fun `isConfigured validates url, key, and bucket`() {
        assertFalse(SupabaseStorageService.isConfigured("", "key", "mehrava-services"))
        assertFalse(SupabaseStorageService.isConfigured("https://YOUR_PROJECT_REF.supabase.co", "key", "mehrava-services"))
        assertFalse(SupabaseStorageService.isConfigured("https://abc.supabase.co", "", "mehrava-services"))
        assertFalse(SupabaseStorageService.isConfigured("https://abc.supabase.co", "YOUR_SUPABASE_ANON_PUBLIC_KEY", "mehrava-services"))
        assertTrue(SupabaseStorageService.isConfigured("https://abc.supabase.co", "eyJhbGciOi...", "mehrava-services"))
    }

    @Test
    fun `buildObjectPath and URL builders produce valid Supabase Storage paths`() {
        val objectPath = SupabaseStorageService.buildObjectPath("vendor/123", "photo.jpg")
        assertEquals("services/vendor123/photo.jpg", objectPath)

        val uploadUrl = SupabaseStorageService.buildUploadUrl(
            "https://abc.supabase.co/",
            "mehrava-services",
            objectPath
        )
        assertEquals(
            "https://abc.supabase.co/storage/v1/object/mehrava-services/services/vendor123/photo.jpg",
            uploadUrl
        )

        val publicUrl = SupabaseStorageService.buildPublicUrl(
            "https://abc.supabase.co/",
            "mehrava-services",
            objectPath
        )
        assertEquals(
            "https://abc.supabase.co/storage/v1/object/public/mehrava-services/services/vendor123/photo.jpg",
            publicUrl
        )
    }

    @Test
    fun `calculateInSampleSize scales large images cleanly`() {
        assertEquals(1, ImageCompressor.calculateInSampleSize(1000, 800, 1280))
        assertEquals(2, ImageCompressor.calculateInSampleSize(4000, 3000, 1280))
    }
}
