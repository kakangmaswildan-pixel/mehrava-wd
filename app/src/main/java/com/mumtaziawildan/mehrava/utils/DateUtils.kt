package com.mumtaziawildan.mehrava.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    fun formatDate(timeMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("in", "ID"))
        return sdf.format(Date(timeMillis))
    }
}