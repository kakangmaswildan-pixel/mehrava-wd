package com.mumtaziawildan.mehrava.data.remote

import com.mumtaziawildan.mehrava.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PlaceSuggestion(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
    val fullText: String
) {
    override fun toString(): String = fullText
}

data class PlaceDetails(
    val placeId: String,
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double
)

sealed class PlacesAutocompleteResult {
    data class Success(val suggestions: List<PlaceSuggestion>) : PlacesAutocompleteResult()
    data object KeyMissing : PlacesAutocompleteResult()
    data class Error(val message: String, val code: Int? = null) : PlacesAutocompleteResult()
}

sealed class PlaceDetailsResult {
    data class Success(val details: PlaceDetails) : PlaceDetailsResult()
    data object KeyMissing : PlaceDetailsResult()
    data class Error(val message: String, val code: Int? = null) : PlaceDetailsResult()
}

object GooglePlacesService {

    private const val AUTOCOMPLETE_URL = "https://places.googleapis.com/v1/places:autocomplete"
    private const val PLACE_DETAILS_BASE_URL = "https://places.googleapis.com/v1/places/"
    private const val AUTOCOMPLETE_FIELD_MASK =
        "suggestions.placePrediction.placeId,suggestions.placePrediction.text,suggestions.placePrediction.structuredFormat"
    private const val DETAILS_FIELD_MASK = "id,formattedAddress,location"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    fun hasValidApiKey(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotEmpty() && !key.startsWith("YOUR_", ignoreCase = true)
    }

    suspend fun autocomplete(
        query: String,
        sessionToken: String
    ): PlacesAutocompleteResult = withContext(Dispatchers.IO) {
        if (!hasValidApiKey()) {
            return@withContext PlacesAutocompleteResult.KeyMissing
        }
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext PlacesAutocompleteResult.Success(emptyList())
        }

        val payload = JSONObject().apply {
            put("input", trimmed)
            put("languageCode", "id")
            put("includedRegionCodes", JSONArray().put("id"))
            put("sessionToken", sessionToken)
        }

        val request = Request.Builder()
            .url(AUTOCOMPLETE_URL)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Content-Type", "application/json")
            .addHeader("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY.trim())
            .addHeader("X-Goog-FieldMask", AUTOCOMPLETE_FIELD_MASK)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext PlacesAutocompleteResult.Error(
                        message = parseErrorMessage(rawBody, "HTTP ${response.code}"),
                        code = response.code
                    )
                }
                val suggestions = parseSuggestions(rawBody)
                PlacesAutocompleteResult.Success(suggestions)
            }
        } catch (e: IOException) {
            PlacesAutocompleteResult.Error(e.message ?: "Network error")
        } catch (e: Exception) {
            PlacesAutocompleteResult.Error(e.message ?: "Unexpected error")
        }
    }

    suspend fun fetchPlaceDetails(
        placeId: String,
        sessionToken: String
    ): PlaceDetailsResult = withContext(Dispatchers.IO) {
        if (!hasValidApiKey()) {
            return@withContext PlaceDetailsResult.KeyMissing
        }
        val encodedId = URLEncoder.encode(placeId, Charsets.UTF_8.name())
        val encodedToken = URLEncoder.encode(sessionToken, Charsets.UTF_8.name())
        val url = "$PLACE_DETAILS_BASE_URL$encodedId?languageCode=id&sessionToken=$encodedToken"

        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY.trim())
            .addHeader("X-Goog-FieldMask", DETAILS_FIELD_MASK)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext PlaceDetailsResult.Error(
                        message = parseErrorMessage(rawBody, "HTTP ${response.code}"),
                        code = response.code
                    )
                }
                val details = parsePlaceDetails(rawBody, placeId)
                    ?: return@withContext PlaceDetailsResult.Error("Invalid place details response")
                PlaceDetailsResult.Success(details)
            }
        } catch (e: IOException) {
            PlaceDetailsResult.Error(e.message ?: "Network error")
        } catch (e: Exception) {
            PlaceDetailsResult.Error(e.message ?: "Unexpected error")
        }
    }

    internal fun parseSuggestions(json: String): List<PlaceSuggestion> {
        if (json.isBlank()) return emptyList()
        val root = JSONObject(json)
        val array = root.optJSONArray("suggestions") ?: return emptyList()
        val result = ArrayList<PlaceSuggestion>(array.length())
        for (i in 0 until array.length()) {
            val prediction = array.optJSONObject(i)?.optJSONObject("placePrediction") ?: continue
            val placeId = prediction.optString("placeId").orEmpty()
            if (placeId.isEmpty()) continue

            val fullText = prediction.optJSONObject("text")?.optString("text").orEmpty()
            val structured = prediction.optJSONObject("structuredFormat")
            val primaryText = structured?.optJSONObject("mainText")?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?: fullText
            val secondaryText = structured?.optJSONObject("secondaryText")?.optString("text").orEmpty()
            val displayFull = fullText.ifBlank {
                if (secondaryText.isNotBlank()) "$primaryText, $secondaryText" else primaryText
            }
            result.add(
                PlaceSuggestion(
                    placeId = placeId,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    fullText = displayFull
                )
            )
        }
        return result
    }

    internal fun parsePlaceDetails(json: String, fallbackPlaceId: String): PlaceDetails? {
        if (json.isBlank()) return null
        val root = JSONObject(json)
        val location = root.optJSONObject("location") ?: return null
        val lat = location.optDouble("latitude", Double.NaN)
        val lng = location.optDouble("longitude", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) return null
        return PlaceDetails(
            placeId = root.optString("id").ifBlank { fallbackPlaceId },
            formattedAddress = root.optString("formattedAddress").orEmpty(),
            latitude = lat,
            longitude = lng
        )
    }

    private fun parseErrorMessage(rawBody: String, fallback: String): String {
        return try {
            val msg = JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
            msg.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }
}
