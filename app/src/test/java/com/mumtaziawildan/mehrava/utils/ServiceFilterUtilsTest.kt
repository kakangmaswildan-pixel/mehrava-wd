package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceFilterUtilsTest {

    private val sampleServices = listOf(
        Service(
            serviceId = "s1",
            vendorName = "Veory Studio",
            name = "Paket Foto Prewedding",
            category = "Photography",
            price = 4500000.0,
            location = "Banda Sakti, Lhokseumawe",
            createdAt = 100L
        ),
        Service(
            serviceId = "s2",
            vendorName = "Yayaya Makeup",
            name = "Rias Pengantin Akad",
            category = "Makeup Artist",
            price = 2800000.0,
            location = "Kota Juang, Bireuen",
            createdAt = 300L
        ),
        Service(
            serviceId = "s3",
            vendorName = "Bunda Nifah Pelaminan",
            name = "Dekorasi Pelaminan Adat",
            category = "Decoration",
            price = 8500000.0,
            location = "Geulanggang Teungoh, Bireuen",
            createdAt = 200L
        )
    )

    @Test
    fun `filterAndSort searches across name, vendor, category, and location`() {
        val byLocation = ServiceFilterUtils.filterAndSort(sampleServices, "lhokseumawe")
        assertEquals(1, byLocation.size)
        assertEquals("s1", byLocation.first().serviceId)

        val byVendor = ServiceFilterUtils.filterAndSort(sampleServices, "yayaya")
        assertEquals(1, byVendor.size)
        assertEquals("s2", byVendor.first().serviceId)

        val empty = ServiceFilterUtils.filterAndSort(sampleServices, "bandung")
        assertTrue(empty.isEmpty())
    }

    @Test
    fun `filterAndSort filters by LocationFilter and sorts by price and name`() {
        val bireuenLowToHigh = ServiceFilterUtils.filterAndSort(
            services = sampleServices,
            query = "",
            locationFilter = ServiceFilterUtils.LocationFilter.BIREUEN,
            sortOption = ServiceFilterUtils.SortOption.PRICE_LOW_HIGH
        )
        assertEquals(listOf("s2", "s3"), bireuenLowToHigh.map { it.serviceId })

        val highToLow = ServiceFilterUtils.filterAndSort(
            services = sampleServices,
            query = "",
            sortOption = ServiceFilterUtils.SortOption.PRICE_HIGH_LOW
        )
        assertEquals(listOf("s3", "s1", "s2"), highToLow.map { it.serviceId })

        val nameAsc = ServiceFilterUtils.filterAndSort(
            services = sampleServices,
            query = "",
            sortOption = ServiceFilterUtils.SortOption.NAME_ASC
        )
        assertEquals(listOf("s3", "s1", "s2"), nameAsc.map { it.serviceId })
    }
}
