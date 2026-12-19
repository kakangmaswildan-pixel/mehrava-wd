package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.Category
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object Constants {
    const val COLLECTION_USERS = "users"
    const val COLLECTION_CATEGORIES = "categories"
    const val COLLECTION_STORES = "stores"
    const val COLLECTION_SERVICES = "services"
    const val COLLECTION_PORTFOLIOS = "portfolios"
    const val COLLECTION_AVAILABILITY = "availability"
    const val COLLECTION_FAVORITES = "favorites"
    const val COLLECTION_BOOKINGS = "bookings"
    const val COLLECTION_PAYMENTS = "payments"
    const val COLLECTION_REVIEWS = "reviews"
    const val COLLECTION_NOTIFICATIONS = "notifications"
    const val COLLECTION_QUOTATIONS = "vendorQuotations"

    const val MAX_STORES_PER_ACCOUNT = 1
    const val DEFAULT_DP_PERCENT = 30

    val PRICE_UNITS: List<String> = listOf(
        "Paket",
        "Orang / Pax",
        "Hari",
        "Jam",
        "Pcs",
        "Sesi"
    )

    val CATEGORIES_MASTER: List<Category> = listOf(
        Category("venue", "Venue", 1),
        Category("decoration", "Decoration", 2),
        Category("photography-video", "Photography & Video", 3),
        Category("makeup-beauty", "Makeup & Beauty", 4),
        Category("fashion-attire", "Fashion & Attire", 5),
        Category("catering-food", "Catering & Food", 6),
        Category("entertainment", "Entertainment", 7),
        Category("accessories", "Accessories", 8),
        Category("transportation", "Transportation", 9),
        Category("wedding-services", "Wedding Services", 10)
    )

    val CATEGORIES: List<String> = CATEGORIES_MASTER.map { it.name }

    fun categoryIdFor(categoryName: String): String {
        val trimmed = categoryName.trim()
        CATEGORIES_MASTER.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }?.let {
            return it.categoryId
        }
        return trimmed.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
    }

    fun generateBookingCode(timestampMillis: Long = System.currentTimeMillis()): String {
        val monthStamp = SimpleDateFormat("yyyyMM", Locale.US).format(Date(timestampMillis))
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4).uppercase(Locale.US)
        return "MHR-$monthStamp-$suffix"
    }

    fun specificationHintForCategory(category: String): String = when (category) {
        "Photography & Video" -> "Contoh: 8 jam liputan, 2 fotografer, 300+ foto edit, album eksklusif"
        "Makeup & Beauty" -> "Contoh: Pengantin + 2 ibu, flawless makeup, 1x touch-up, hairdo/hijabdo"
        "Decoration" -> "Contoh: Pelaminan 8m, bunga segar, pencahayaan warm, akad + resepsi"
        "Catering & Food" -> "Contoh: 500 porsi prasmanan, 5 menu utama, 2 gubukan, dessert corner"
        "Venue" -> "Contoh: Kapasitas 800 tamu, durasi 6 jam, ruang rias AC, parkir luas"
        "Fashion & Attire" -> "Contoh: Sepasang busana akad & resepsi, termasuk fitting & aksesori"
        "Entertainment" -> "Contoh: Akustik 4 personel, MC profesional, sound system 5.000 watt"
        "Accessories" -> "Contoh: Minimum 100 pcs, desain custom nama & tanggal, pita satin"
        "Transportation" -> "Contoh: Mobil mewah + supir + dekorasi bunga kap depan, 10 jam"
        else -> "Contoh: Rincian fasilitas, durasi, kapasitas, atau syarat utama paket"
    }
}