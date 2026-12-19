package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.Store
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

    @Test
    fun `filterAndSortStores searches across name, owner, promo, and filters by category and location`() {
        val stores = listOf(
            Store(
                storeId = "st1",
                name = "Atelier Bireuen",
                ownerName = "Rina Putri",
                category = "Decoration",
                city = "Bireuen",
                promoHeadline = "Gratis Photobooth",
                createdAt = 100L
            ),
            Store(
                storeId = "st2",
                name = "Cahaya Lens",
                ownerName = "Andi Pratama",
                category = "Photography & Video",
                city = "Lhokseumawe",
                serviceArea = "Lhokseumawe & Aceh Utara",
                createdAt = 300L
            )
        )

        val byOwner = ServiceFilterUtils.filterAndSortStores(stores, query = "rina")
        assertEquals(listOf("st1"), byOwner.map { it.storeId })

        val byPromo = ServiceFilterUtils.filterAndSortStores(stores, query = "photobooth")
        assertEquals(listOf("st1"), byPromo.map { it.storeId })

        val byLocationAndCategory = ServiceFilterUtils.filterAndSortStores(
            stores = stores,
            query = "",
            selectedCategory = "Photography & Video",
            locationFilter = ServiceFilterUtils.LocationFilter.LHOKSEUMAWE
        )
        assertEquals(listOf("st2"), byLocationAndCategory.map { it.storeId })

        val nameSorted = ServiceFilterUtils.filterAndSortStores(
            stores = stores,
            query = "",
            sortOption = ServiceFilterUtils.SortOption.NAME_ASC
        )
        assertEquals(listOf("st1", "st2"), nameSorted.map { it.storeId })
    }

    @Test
    fun `filterAndSort filters by RatingFilter and sorts by RATING_HIGH using storeRatings`() {
        val ratings = mapOf(
            "store_s1" to 4.8,
            "store_s2" to 3.9,
            "store_s3" to 4.2
        )
        val servicesWithStores = listOf(
            sampleServices[0].copy(storeId = "store_s1"),
            sampleServices[1].copy(storeId = "store_s2"),
            sampleServices[2].copy(storeId = "store_s3")
        )

        val fourPlus = ServiceFilterUtils.filterAndSort(
            services = servicesWithStores,
            query = "",
            ratingFilter = ServiceFilterUtils.RatingFilter.FOUR_PLUS,
            storeRatings = ratings
        )
        assertEquals(listOf("s3", "s1"), fourPlus.map { it.serviceId })

        val fourFivePlus = ServiceFilterUtils.filterAndSort(
            services = servicesWithStores,
            query = "",
            ratingFilter = ServiceFilterUtils.RatingFilter.FOUR_FIVE_PLUS,
            storeRatings = ratings
        )
        assertEquals(listOf("s1"), fourFivePlus.map { it.serviceId })

        val ratingHighSorted = ServiceFilterUtils.filterAndSort(
            services = servicesWithStores,
            query = "",
            sortOption = ServiceFilterUtils.SortOption.RATING_HIGH,
            storeRatings = ratings
        )
        assertEquals(listOf("s1", "s3", "s2"), ratingHighSorted.map { it.serviceId })
    }

    @Test
    fun `filterAndSortStores filters by rating and sorts by RATING_HIGH`() {
        val stores = listOf(
            Store(storeId = "st1", name = "Store A", ratingAvg = 4.8),
            Store(storeId = "st2", name = "Store B", ratingAvg = 3.5),
            Store(storeId = "st3", name = "Store C", ratingAvg = 4.3)
        )

        val filteredFourPlus = ServiceFilterUtils.filterAndSortStores(
            stores = stores,
            query = "",
            ratingFilter = ServiceFilterUtils.RatingFilter.FOUR_PLUS
        )
        assertEquals(listOf("st1", "st3"), filteredFourPlus.map { it.storeId })

        val sortedRatingHigh = ServiceFilterUtils.filterAndSortStores(
            stores = stores,
            query = "",
            sortOption = ServiceFilterUtils.SortOption.RATING_HIGH
        )
        assertEquals(listOf("st1", "st3", "st2"), sortedRatingHigh.map { it.storeId })
    }
}
