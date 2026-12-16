package com.mumtaziawildan.mehrava.utils

import android.R
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

object LocationAutocompleteHelper {

    private val indonesianCities = listOf(
        "Lhokseumawe, Aceh",
        "Bireuen, Aceh",
        "Banda Aceh, Aceh",
        "Aceh Utara, Aceh",
        "Langsa, Aceh",
        "Medan, Sumatera Utara",
        "Padang, Sumatera Barat",
        "Pekanbaru, Riau",
        "Palembang, Sumatera Selatan",
        "Jakarta Pusat, DKI Jakarta",
        "Jakarta Selatan, DKI Jakarta",
        "Bandung, Jawa Barat",
        "Bogor, Jawa Barat",
        "Semarang, Jawa Tengah",
        "Yogyakarta, D.I. Yogyakarta",
        "Surabaya, Jawa Timur",
        "Denpasar, Bali",
        "Makassar, Sulawesi Selatan"
    )

    fun setupAutocomplete(
        context: Context,
        scope: CoroutineScope,
        autoCompleteTextView: AutoCompleteTextView,
        textInputLayout: TextInputLayout? = null,
        onMapIconClicked: (() -> Unit)? = null
    ) {
        val adapter = ArrayAdapter(
            context,
            R.layout.simple_dropdown_item_1line,
            mutableListOf<String>()
        )
        autoCompleteTextView.setAdapter(adapter)

        textInputLayout?.setEndIconOnClickListener {
            onMapIconClicked?.invoke()
        }

        var searchJob: Job? = null

        autoCompleteTextView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim()
                if (query.length >= 2) {
                    searchJob?.cancel()
                    searchJob = scope.launch {
                        delay(300) // Debounce typing
                        val suggestions = fetchAddressSuggestions(context, query)
                        withContext(Dispatchers.Main) {
                            adapter.clear()
                            adapter.addAll(suggestions)
                            adapter.notifyDataSetChanged()
                            if (suggestions.isNotEmpty() && autoCompleteTextView.hasFocus()) {
                                autoCompleteTextView.showDropDown()
                            }
                        }
                    }
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private suspend fun fetchAddressSuggestions(context: Context, query: String): List<String> = withContext(Dispatchers.IO) {
        val results = mutableListOf<String>()

        // Add matching predefined Indonesian cities first for instant responsiveness
        val matchingCities = indonesianCities.filter { it.contains(query, ignoreCase = true) }
        results.addAll(matchingCities)

        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Async geocoding handled safely
                val addresses = geocoder.getFromLocationName(query, 5)
                addresses?.forEach { address ->
                    val line = address.getAddressLine(0)
                    if (!line.isNullOrBlank() && !results.contains(line)) {
                        results.add(line)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(query, 5)
                addresses?.forEach { address ->
                    val line = address.getAddressLine(0)
                    if (!line.isNullOrBlank() && !results.contains(line)) {
                        results.add(line)
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to matching cities if network is unavailable
        }

        return@withContext results.distinct()
    }
}
