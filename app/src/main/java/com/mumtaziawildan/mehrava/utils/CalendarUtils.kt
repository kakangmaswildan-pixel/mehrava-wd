package com.mumtaziawildan.mehrava.utils

import com.mumtaziawildan.mehrava.data.model.CalendarDayItem
import com.mumtaziawildan.mehrava.data.model.VendorCalendarLog
import java.time.LocalDate
import java.time.YearMonth

object CalendarUtils {

    fun generateMonthDays(
        yearMonth: YearMonth,
        logs: List<VendorCalendarLog>,
        defaultMaxQuota: Int
    ): List<CalendarDayItem> {
        val daysList = mutableListOf<CalendarDayItem>()
        val today = LocalDate.now()
        val logMap = logs.associateBy { it.eventDate }

        val firstDayOfMonth = yearMonth.atDay(1)
        val dayOfWeekOffset = (firstDayOfMonth.dayOfWeek.value % 7)

        repeat(dayOfWeekOffset) {
            daysList.add(CalendarDayItem(date = null))
        }

        val daysInMonth = yearMonth.lengthOfMonth()
        for (day in 1..daysInMonth) {
            val currentDate = yearMonth.atDay(day)
            val dateString = currentDate.toString()

            daysList.add(
                CalendarDayItem(
                    date = currentDate,
                    log = logMap[dateString],
                    defaultMaxQuota = defaultMaxQuota,
                    isPastDate = currentDate.isBefore(today)
                )
            )
        }

        return daysList
    }
}
