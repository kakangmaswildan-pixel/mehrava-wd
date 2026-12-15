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
        NAME_ASC("Nama A-Z")
    }

    enum class LocationFilter(val label: String, val keyword: String?) {
        ALL("Semua Lokasi", null),
        BIREUEN("Bireuen", "bireuen"),
        LHOKSEUMAWE("Lhokseumawe", "lhokseumawe")
    }

    fun filterAndSort(
        services: List<Service>,
        query: String,
        locationFilter: LocationFilter = LocationFilter.ALL,
        sortOption: SortOption = SortOption.LATEST
    ): List<Service> {
        val trimmedQuery = query.trim()

        val filtered = services.filter { service ->
            val matchesLocation = locationFilter.keyword?.let { kw ->
                service.location.contains(kw, ignoreCase = true) ||
                    service.description.contains(kw, ignoreCase = true)
            } ?: true

            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                service.name.contains(trimmedQuery, ignoreCase = true) ||
                    service.vendorName.contains(trimmedQuery, ignoreCase = true) ||
                    service.category.contains(trimmedQuery, ignoreCase = true) ||
                    service.location.contains(trimmedQuery, ignoreCase = true)
            }

            matchesLocation && matchesQuery
        }

        return when (sortOption) {
            SortOption.LATEST -> filtered.sortedByDescending { it.createdAt }
            SortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.price }
            SortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.price }
            SortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
        }
    }
}
