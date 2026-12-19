package com.mumtaziawildan.mehrava.utils

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.LifecycleCoroutineScope
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.remote.GooglePlacesService
import com.mumtaziawildan.mehrava.data.remote.PlaceDetails
import com.mumtaziawildan.mehrava.data.remote.PlaceDetailsResult
import com.mumtaziawildan.mehrava.data.remote.PlaceSuggestion
import com.mumtaziawildan.mehrava.data.remote.PlacesAutocompleteResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Attaches debounced Google Places API (New) autocomplete to any [AutoCompleteTextView].
 * Keeps manual typing fully functional if MAPS_API_KEY is missing or network requests fail.
 */
class LocationAutocompleteHelper(
    private val context: Context,
    private val scope: LifecycleCoroutineScope,
    private val inputView: AutoCompleteTextView,
    private val minChars: Int = 2,
    private val debounceMs: Long = 350L,
    private val fetchDetailsOnSelect: Boolean = false,
    private val onPlaceSelected: ((address: String, lat: Double?, lng: Double?) -> Unit)? = null,
    private val onPlaceDetailsSelected: ((PlaceDetails) -> Unit)? = null,
    private val onStatusMessage: ((String) -> Unit)? = null
) {

    private val adapter = PlaceSuggestionAdapter(context)
    private var searchJob: Job? = null
    private var detailsJob: Job? = null
    private var sessionToken: String = newSessionToken()
    private var isProgrammaticUpdate = false
    private var lastCommittedText: String = ""
    private var notifiedKeyMissing = false
    private var notifiedError = false

    init {
        inputView.threshold = minChars
        inputView.setDropDownBackgroundDrawable(
            ColorDrawable(ContextCompat.getColor(context, R.color.mehrava_surface_elevated))
        )
        inputView.setAdapter(adapter)

        inputView.setOnItemClickListener { _, _, position, _ ->
            val suggestion = adapter.getItem(position) ?: return@setOnItemClickListener
            val tokenForDetails = sessionToken
            sessionToken = newSessionToken()
            searchJob?.cancel()

            lastCommittedText = suggestion.fullText.trim()
            setTextSilently(suggestion.fullText, keepCursorAtEnd = true)

            if (fetchDetailsOnSelect) {
                detailsJob?.cancel()
                detailsJob = scope.launch {
                    when (val result = GooglePlacesService.fetchPlaceDetails(suggestion.placeId, tokenForDetails)) {
                        is PlaceDetailsResult.Success -> {
                            val details = result.details
                            val resolvedAddress = details.formattedAddress.ifBlank { suggestion.fullText }
                            lastCommittedText = resolvedAddress.trim()
                            setTextSilently(resolvedAddress, keepCursorAtEnd = true)
                            onPlaceDetailsSelected?.invoke(details)
                            onPlaceSelected?.invoke(resolvedAddress, details.latitude, details.longitude)
                        }
                        is PlaceDetailsResult.KeyMissing -> {
                            onPlaceSelected?.invoke(suggestion.fullText, null, null)
                        }
                        is PlaceDetailsResult.Error -> {
                            onPlaceSelected?.invoke(suggestion.fullText, null, null)
                            notifyErrorOnce()
                        }
                    }
                }
            } else {
                onPlaceSelected?.invoke(suggestion.fullText, null, null)
            }
        }

        inputView.doAfterTextChanged { editable ->
            if (isProgrammaticUpdate) return@doAfterTextChanged
            val query = editable?.toString()?.trim().orEmpty()
            searchJob?.cancel()

            if (query == lastCommittedText && query.isNotEmpty()) {
                return@doAfterTextChanged
            }
            if (query.length < minChars) {
                adapter.updateItems(emptyList())
                inputView.dismissDropDown()
                return@doAfterTextChanged
            }

            if (!GooglePlacesService.hasValidApiKey()) {
                if (!notifiedKeyMissing) {
                    notifiedKeyMissing = true
                    onStatusMessage?.invoke(context.getString(R.string.places_key_missing_hint))
                }
                return@doAfterTextChanged
            }

            searchJob = scope.launch {
                delay(debounceMs)
                try {
                    when (val result = GooglePlacesService.autocomplete(query, sessionToken)) {
                        is PlacesAutocompleteResult.Success -> {
                            notifiedError = false
                            adapter.updateItems(result.suggestions)
                            if (result.suggestions.isNotEmpty() && inputView.isAttachedToWindow && inputView.hasFocus()) {
                                inputView.showDropDown()
                            } else {
                                inputView.dismissDropDown()
                            }
                        }
                        is PlacesAutocompleteResult.KeyMissing -> {
                            if (!notifiedKeyMissing) {
                                notifiedKeyMissing = true
                                onStatusMessage?.invoke(context.getString(R.string.places_key_missing_hint))
                            }
                        }
                        is PlacesAutocompleteResult.Error -> {
                            adapter.updateItems(emptyList())
                            inputView.dismissDropDown()
                            notifyErrorOnce()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    adapter.updateItems(emptyList())
                    inputView.dismissDropDown()
                    notifyErrorOnce()
                }
            }
        }
    }

    /**
     * Programmatically updates the input text without triggering a Google Places query.
     */
    fun setTextSilently(text: String, keepCursorAtEnd: Boolean = false) {
        searchJob?.cancel()
        isProgrammaticUpdate = true
        lastCommittedText = text.trim()
        inputView.setText(text, false)
        if (keepCursorAtEnd) {
            inputView.setSelection(text.length)
        }
        inputView.dismissDropDown()
        isProgrammaticUpdate = false
    }

    fun clearPending() {
        searchJob?.cancel()
        detailsJob?.cancel()
    }

    private fun notifyErrorOnce() {
        if (!notifiedError) {
            notifiedError = true
            onStatusMessage?.invoke(context.getString(R.string.places_api_error_hint))
        }
    }

    private fun newSessionToken(): String = UUID.randomUUID().toString()

    private class PlaceSuggestionAdapter(context: Context) :
        ArrayAdapter<PlaceSuggestion>(context, R.layout.item_place_suggestion, mutableListOf()) {

        private val inflater = LayoutInflater.from(context)
        private val items = mutableListOf<PlaceSuggestion>()

        private val passThroughFilter = object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                return FilterResults().apply {
                    values = items.toList()
                    count = items.size
                }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                notifyDataSetChanged()
            }

            override fun convertResultToString(resultValue: Any?): CharSequence {
                return (resultValue as? PlaceSuggestion)?.fullText ?: ""
            }
        }

        fun updateItems(newItems: List<PlaceSuggestion>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): PlaceSuggestion? = items.getOrNull(position)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: inflater.inflate(R.layout.item_place_suggestion, parent, false)
            val suggestion = getItem(position)
            val tvPrimary = view.findViewById<TextView>(R.id.tvPrimary)
            val tvSecondary = view.findViewById<TextView>(R.id.tvSecondary)

            tvPrimary.text = suggestion?.primaryText.orEmpty()
            val secondary = suggestion?.secondaryText.orEmpty()
            tvSecondary.text = secondary
            tvSecondary.visibility = if (secondary.isNotBlank()) View.VISIBLE else View.GONE
            return view
        }

        override fun getFilter(): Filter = passThroughFilter
    }
}
