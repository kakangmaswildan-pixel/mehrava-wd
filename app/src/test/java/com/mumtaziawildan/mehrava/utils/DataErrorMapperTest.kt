package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageException
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class DataErrorMapperTest {

    @Test
    fun `mapFirestoreCode maps permission and index errors clearly in Indonesian`() {
        assertTrue(
            DataErrorMapper.mapFirestoreCode("PERMISSION_DENIED", DataErrorMapper.DataAction.SAVE_SERVICE)
                .contains("Vendor", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapFirestoreCode("PERMISSION_DENIED", DataErrorMapper.DataAction.CREATE_BOOKING)
                .contains("Client", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapFirestoreCode("FAILED_PRECONDITION", DataErrorMapper.DataAction.LOAD_SERVICES)
                .contains("index", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapFirestoreCode("UNAVAILABLE", DataErrorMapper.DataAction.LOAD_BOOKINGS)
                .contains("internet", ignoreCase = true)
        )
    }

    @Test
    fun `mapSupabaseStorageStatus translates status codes clearly`() {
        assertTrue(
            DataErrorMapper.mapSupabaseStorageStatus(SupabaseStorageException.STATUS_CONFIG_MISSING)
                .contains("local.properties", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapSupabaseStorageStatus(403)
                .contains("RLS", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapSupabaseStorageStatus(404)
                .contains("Bucket", ignoreCase = true)
        )
        assertTrue(
            DataErrorMapper.mapSupabaseStorageStatus(413)
                .contains("5 MB", ignoreCase = true)
        )
    }

    @Test
    fun `mapError handles IOException, network fallback, and null throwable`() {
        val ioMsg = DataErrorMapper.mapError(
            IOException("broken pipe"),
            DataErrorMapper.DataAction.SAVE_SERVICE
        )
        assertTrue(ioMsg.contains("Koneksi terputus", ignoreCase = true))

        val networkMsg = DataErrorMapper.mapError(
            Exception("Unable to resolve host"),
            DataErrorMapper.DataAction.LOAD_SERVICES
        )
        assertTrue(networkMsg.contains("internet", ignoreCase = true))

        val defaultDeleteMsg = DataErrorMapper.mapError(
            null,
            DataErrorMapper.DataAction.DELETE_SERVICE
        )
        assertTrue(defaultDeleteMsg.contains("menghapus layanan", ignoreCase = true))
    }
}
