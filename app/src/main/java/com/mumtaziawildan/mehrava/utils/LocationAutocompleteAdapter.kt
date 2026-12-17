package com.mumtaziawildan.mehrava.utils

import android.R
import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Filter
import android.widget.Filterable
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import java.util.concurrent.TimeUnit

class LocationAutocompleteAdapter(
    context: Context
) : ArrayAdapter<String>(context, R.layout.simple_dropdown_item_1line), Filterable {

    private var suggestions: List<String> = emptyList()
    private val placesClient = if (Places.isInitialized()) Places.createClient(context) else null
    private val sessionToken = AutocompleteSessionToken.newInstance()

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

    override fun getCount(): Int = suggestions.size

    override fun getItem(position: Int): String? = suggestions.getOrNull(position)

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val results = FilterResults()
                if (constraint.isNullOrBlank() || constraint.length < 2) {
                    results.values = emptyList<String>()
                    results.count = 0
                    return results
                }

                val query = constraint.toString().trim()
                val list = mutableListOf<String>()

                // Add matching predefined cities first
                val matchingCities = indonesianCities.filter { it.contains(query, ignoreCase = true) }
                list.addAll(matchingCities)

                // Query Google Places Autocomplete API
                if (placesClient != null) {
                    try {
                        val request = FindAutocompletePredictionsRequest.builder()
                            .setSessionToken(sessionToken)
                            .setCountries("ID")
                            .setQuery(query)
                            .build()

                        val task = placesClient.findAutocompletePredictions(request)
                        val response = Tasks.await(task, 3, TimeUnit.SECONDS)
                        response?.autocompletePredictions?.forEach { prediction ->
                            val fullText = prediction.getFullText(null).toString()
                            if (!list.contains(fullText)) {
                                list.add(fullText)
                            }
                        }
                    } catch (_: Exception) {
                        // Fallback if network or Places API fails
                    }
                }

                val distinctList = list.distinct()
                results.values = distinctList
                results.count = distinctList.size
                return results
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                if (results != null && results.count > 0) {
                    suggestions = results.values as List<String>
                    notifyDataSetChanged()
                } else {
                    suggestions = emptyList()
                    notifyDataSetInvalidated()
                }
            }
        }
    }
}
