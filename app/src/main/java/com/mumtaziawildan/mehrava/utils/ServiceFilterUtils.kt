package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Service

/**
 * Pure Kotlin helper for searching, filtering, and sorting wedding services.
 */
object ServiceFilterUtils {

    enum class SortOption(val label: String) {
        LATEST("Terbaru"),
        PRICE_LOW_HIGH("Harga Terendah"),
        PRICE_HIGH_LOW("Harga Tertinggi"),
        NAME_ASC("Nama A-Z"),
        RATING_HIGH("Rating Tertinggi")
    }

    enum class RatingFilter(val label: String, val minRating: Double) {
        ALL("Semua Rating", 0.0),
        FOUR_PLUS("★ 4.0+", 4.0),
        FOUR_FIVE_PLUS("★ 4.5+", 4.5)
    }

    enum class LocationFilter(val label: String, val keyword: String?) {
        ALL("Semua Lokasi", null),
        BIREUEN("Bireuen", "bireuen"),
        LHOKSEUMAWE("Lhokseumawe", "lhokseumawe")
    }

    enum class PriceFilter(val label: String, val minPrice: Double, val maxPrice: Double) {
        ALL("Semua Harga", 0.0, Double.MAX_VALUE),
        UNDER_5M("< Rp 5 Jt", 0.0, 5_000_000.0),
        BETWEEN_5M_15M("Rp 5 - 15 Jt", 5_000_000.0, 15_000_000.0),
        BETWEEN_15M_30M("Rp 15 - 30 Jt", 15_000_000.0, 30_000_000.0),
        OVER_30M("> Rp 30 Jt", 30_000_000.0, Double.MAX_VALUE)
    }

    fun filterAndSort(
        services: List<Service>,
        query: String,
        locationFilter: LocationFilter = LocationFilter.ALL,
        sortOption: SortOption = SortOption.LATEST,
        priceFilter: PriceFilter = PriceFilter.ALL,
        ratingFilter: RatingFilter = RatingFilter.ALL,
        storeRatings: Map<String, Double> = emptyMap()
    ): List<Service> {
        val trimmedQuery = query.trim()

        val filtered = services.filter { service ->
            val matchesLocation = locationFilter.keyword?.let { kw ->
                service.location.contains(kw, ignoreCase = true) ||
                    service.description.contains(kw, ignoreCase = true)
            } ?: true

            val matchesPrice = when (priceFilter) {
                PriceFilter.ALL -> true
                PriceFilter.UNDER_5M -> service.price < priceFilter.maxPrice
                PriceFilter.OVER_30M -> service.price >= priceFilter.minPrice
                else -> service.price >= priceFilter.minPrice && service.price < priceFilter.maxPrice
            }

            val storeRating = storeRatings[service.storeId] ?: 0.0
            val matchesRating = storeRating >= ratingFilter.minRating

            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                service.name.contains(trimmedQuery, ignoreCase = true) ||
                    service.vendorName.contains(trimmedQuery, ignoreCase = true) ||
                    service.category.contains(trimmedQuery, ignoreCase = true) ||
                    service.location.contains(trimmedQuery, ignoreCase = true)
            }

            matchesLocation && matchesPrice && matchesRating && matchesQuery
        }

        return when (sortOption) {
            SortOption.LATEST -> filtered.sortedByDescending { it.createdAt }
            SortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.price }
            SortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.price }
            SortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            SortOption.RATING_HIGH -> filtered.sortedByDescending { storeRatings[it.storeId] ?: 0.0 }
        }
    }

    fun filterAndSortStores(
        stores: List<com.mumtaziawildan.mehrava.data.model.Store>,
        query: String,
        selectedCategory: String = "",
        locationFilter: LocationFilter = LocationFilter.ALL,
        sortOption: SortOption = SortOption.LATEST,
        ratingFilter: RatingFilter = RatingFilter.ALL
    ): List<com.mumtaziawildan.mehrava.data.model.Store> {
        val trimmedQuery = query.trim()

        val filtered = stores.filter { store ->
            val matchesCategory = selectedCategory.isBlank() ||
                store.category.equals(selectedCategory, ignoreCase = true)

            val matchesLocation = locationFilter.keyword?.let { kw ->
                store.city.contains(kw, ignoreCase = true) ||
                    store.address.contains(kw, ignoreCase = true) ||
                    store.serviceArea.contains(kw, ignoreCase = true)
            } ?: true

            val matchesRating = store.ratingAvg >= ratingFilter.minRating

            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                store.name.contains(trimmedQuery, ignoreCase = true) ||
                    store.ownerName.contains(trimmedQuery, ignoreCase = true) ||
                    store.tagline.contains(trimmedQuery, ignoreCase = true) ||
                    store.category.contains(trimmedQuery, ignoreCase = true) ||
                    store.city.contains(trimmedQuery, ignoreCase = true) ||
                    store.address.contains(trimmedQuery, ignoreCase = true) ||
                    store.serviceArea.contains(trimmedQuery, ignoreCase = true) ||
                    store.promoHeadline.contains(trimmedQuery, ignoreCase = true)
            }

            matchesCategory && matchesLocation && matchesRating && matchesQuery
        }

        return when (sortOption) {
            SortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            SortOption.RATING_HIGH -> filtered.sortedByDescending { it.ratingAvg }
            else -> filtered.sortedByDescending { it.createdAt }
        }
    }
}
