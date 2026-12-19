package com.mumtaziawildan.mehrava.data.model

import java.time.LocalDate

enum class CalendarViewMode {
    CLIENT,
    VENDOR
}

data class CalendarDayItem(
    val date: LocalDate?,
    val log: VendorCalendarLog? = null,
    val defaultMaxQuota: Int = 1,
    val isPastDate: Boolean = false
)
