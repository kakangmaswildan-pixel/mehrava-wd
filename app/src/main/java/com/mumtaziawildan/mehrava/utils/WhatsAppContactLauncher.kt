package com.mumtaziawildan.mehrava.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

class WhatsAppContactLauncher(private val context: Context) {

    fun openWhatsApp(phoneNumber: String, message: String): Boolean {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        val normalizedNumber = when {
            digitsOnly.startsWith("08") -> "628" + digitsOnly.substring(2)
            digitsOnly.startsWith("8") -> "628" + digitsOnly.substring(1)
            else -> digitsOnly
        }

        if (normalizedNumber.isBlank()) {
            Toast.makeText(context, "Nomor kontak vendor tidak valid", Toast.LENGTH_SHORT).show()
            return false
        }

        val encodedMessage = Uri.encode(message)
        val whatsappUri = Uri.parse("https://wa.me/$normalizedNumber?text=$encodedMessage")

        val intent = Intent(Intent.ACTION_VIEW, whatsappUri).apply {
            setPackage("com.whatsapp")
        }

        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            // Fallback: Open in browser
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, whatsappUri)
                context.startActivity(browserIntent)
                true
            } catch (ex: Exception) {
                Toast.makeText(context, "WhatsApp atau Browser tidak tersedia di perangkat ini", Toast.LENGTH_LONG).show()
                false
            }
        }
    }
}
