package com.mumtaziawildan.mehrava.data.model

enum class ListingStatus {
    DRAFT,
    PUBLISHED,
    HIDDEN,
    ARCHIVED;

    companion object {
        fun fromValue(raw: String?, fallbackPublished: Boolean = true): ListingStatus {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: if (fallbackPublished) PUBLISHED else HIDDEN
        }
    }
}

enum class ServiceStatus {
    DRAFT,
    ACTIVE,
    ARCHIVED;

    companion object {
        fun fromValue(raw: String?, fallbackActive: Boolean = true): ServiceStatus {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: if (fallbackActive) ACTIVE else DRAFT
        }
    }
}
