package com.mumtaziawildan.mehrava.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityMapPickerBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MapPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapPickerBinding
    private lateinit var googleMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var suggestionAdapter: LocationSuggestionAdapter

    private var selectedLatLng: LatLng? = null
    private var selectedAddressText: String = ""
    private var currentMarker: Marker? = null
    private var searchJob: Job? = null

    // Default fallback location (Lhokseumawe, Aceh / Indonesia)
    private val defaultIndonesiaLocation = LatLng(5.1801, 97.1507)

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
            permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false) -> {
                enableUserLocation()
            }
            else -> {
                Toast.makeText(this, "Izin lokasi ditolak. Anda tetap dapat mencari atau mengetuk peta untuk memilih lokasi.", Toast.LENGTH_LONG).show()
                moveCameraToDefault()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupSearchInput()

        binding.btnConfirmLocation.setOnClickListener {
            if (selectedAddressText.isNotEmpty()) {
                val intent = Intent().apply {
                    putExtra("SELECTED_LOCATION", selectedAddressText)
                    selectedLatLng?.let { latLng ->
                        putExtra("LATITUDE", latLng.latitude)
                        putExtra("LONGITUDE", latLng.longitude)
                    }
                }
                setResult(RESULT_OK, intent)
                finish()
            } else {
                Toast.makeText(this, "Silakan pilih titik lokasi di peta terlebih dahulu", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSearchInput() {
        suggestionAdapter = LocationSuggestionAdapter { address ->
            val latLng = LatLng(address.latitude, address.longitude)
            val fullAddress = address.getAddressLine(0) ?: "${address.latitude}, ${address.longitude}"
            
            binding.cardSuggestions.visibility = View.GONE
            binding.etSearchLocation.setText(fullAddress, false)
            binding.etSearchLocation.clearFocus()

            updateMarkerUI(latLng, fullAddress)
        }
        binding.rvSuggestions.adapter = suggestionAdapter

        binding.etSearchLocation.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim()
                if (query.length >= 3) {
                    searchJob?.cancel()
                    searchJob = lifecycleScope.launch {
                        delay(400) // Debounce typing
                        searchLocationByName(query)
                    }
                } else {
                    binding.cardSuggestions.visibility = View.GONE
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.etSearchLocation.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.etSearchLocation.text.toString().trim()
                if (query.isNotEmpty()) {
                    searchLocationByName(query, pickFirst = true)
                }
                true
            } else {
                false
            }
        }
    }

    private fun searchLocationByName(query: String, pickFirst: Boolean = false) {
        val geocoder = Geocoder(this, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                geocoder.getFromLocationName(query, 5, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        runOnUiThread {
                            handleSearchResult(addresses, pickFirst)
                        }
                    }
                    override fun onError(errorMessage: String?) {
                        runOnUiThread {
                            binding.cardSuggestions.visibility = View.GONE
                        }
                    }
                })
            } catch (_: Exception) {
                binding.cardSuggestions.visibility = View.GONE
            }
        } else {
            @Suppress("DEPRECATION")
            try {
                val addresses = geocoder.getFromLocationName(query, 5)
                handleSearchResult(addresses.orEmpty(), pickFirst)
            } catch (_: Exception) {
                binding.cardSuggestions.visibility = View.GONE
            }
        }
    }

    private fun handleSearchResult(addresses: List<Address>, pickFirst: Boolean) {
        if (addresses.isNotEmpty()) {
            if (pickFirst) {
                val topAddress = addresses[0]
                val latLng = LatLng(topAddress.latitude, topAddress.longitude)
                val fullAddress = topAddress.getAddressLine(0) ?: "${topAddress.latitude}, ${topAddress.longitude}"
                binding.cardSuggestions.visibility = View.GONE
                updateMarkerUI(latLng, fullAddress)
            } else {
                binding.cardSuggestions.visibility = View.VISIBLE
                suggestionAdapter.submitList(addresses)
            }
        } else {
            binding.cardSuggestions.visibility = View.GONE
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap.uiSettings.isZoomControlsEnabled = true

        moveCameraToDefault()
        checkLocationPermission()

        googleMap.setOnMapClickListener { latLng ->
            binding.cardSuggestions.visibility = View.GONE
            setMarker(latLng)
        }
    }

    private fun moveCameraToDefault() {
        if (::googleMap.isInitialized && selectedLatLng == null) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultIndonesiaLocation, 12f))
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            enableUserLocation()
        } else {
            locationPermissionRequest.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableUserLocation() {
        try {
            googleMap.isMyLocationEnabled = true
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null && selectedLatLng == null) {
                    val latLng = LatLng(location.latitude, location.longitude)
                    googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                }
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun setMarker(latLng: LatLng) {
        selectedLatLng = latLng
        currentMarker?.remove()

        fetchAddressAndDisplay(latLng)
    }

    private fun fetchAddressAndDisplay(latLng: LatLng) {
        val fallbackFormatted = String.format(Locale.US, "Lat: %.5f, Lng: %.5f", latLng.latitude, latLng.longitude)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val geocoder = Geocoder(this, Locale.getDefault())
                geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        runOnUiThread {
                            val addressName = if (addresses.isNotEmpty()) {
                                addresses[0].getAddressLine(0) ?: fallbackFormatted
                            } else {
                                fallbackFormatted
                            }
                            updateMarkerUI(latLng, addressName)
                        }
                    }

                    override fun onError(errorMessage: String?) {
                        runOnUiThread {
                            updateMarkerUI(latLng, fallbackFormatted)
                        }
                    }
                })
            } catch (_: Exception) {
                updateMarkerUI(latLng, fallbackFormatted)
            }
        } else {
            @Suppress("DEPRECATION")
            val addressName = try {
                val geocoder = Geocoder(this, Locale.getDefault())
                val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                if (!addresses.isNullOrEmpty()) {
                    addresses[0].getAddressLine(0) ?: fallbackFormatted
                } else {
                    fallbackFormatted
                }
            } catch (_: Exception) {
                fallbackFormatted
            }
            updateMarkerUI(latLng, addressName)
        }
    }

    private fun updateMarkerUI(latLng: LatLng, addressName: String) {
        selectedLatLng = latLng
        selectedAddressText = addressName
        currentMarker?.remove()
        currentMarker = googleMap.addMarker(
            MarkerOptions()
                .position(latLng)
                .title("Lokasi Acara")
                .snippet(addressName)
        )
        currentMarker?.showInfoWindow()

        binding.tvSelectedLocation.text = addressName
        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
    }
}