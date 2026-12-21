package com.mumtaziawildan.mehrava.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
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
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.remote.GooglePlacesService
import com.mumtaziawildan.mehrava.databinding.ActivityMapPickerBinding
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import java.util.Locale

class MapPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityMapPickerBinding
    private var googleMap: GoogleMap? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var hasMapsKey: Boolean = false
    private var selectedLatLng: LatLng? = null
    private var selectedAddressText: String = ""
    private var currentMarker: Marker? = null
    private var mapSearchAutocomplete: LocationAutocompleteHelper? = null
    private var manualAutocomplete: LocationAutocompleteHelper? = null

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false) -> {
                if (hasMapsKey) enableUserLocationOnMap() else fetchCurrentGpsLocation()
            }
            else -> {
                Toast.makeText(this, R.string.map_permission_denied, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityMapPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        hasMapsKey = GooglePlacesService.hasValidApiKey()

        if (hasMapsKey) {
            runCatching {
                com.google.android.gms.maps.MapsInitializer.initialize(applicationContext, com.google.android.gms.maps.MapsInitializer.Renderer.LATEST, null)
            }
            binding.mapContainer.visibility = View.VISIBLE
            binding.cardMapSearch.visibility = View.VISIBLE
            binding.layoutFallback.visibility = View.GONE
            setupMapSearchAutocomplete()
            try {
                if (savedInstanceState == null) {
                    val mapFragment = SupportMapFragment.newInstance()
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.mapContainer, mapFragment)
                        .commit()
                    mapFragment.getMapAsync(this)
                } else {
                    (supportFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment)
                        ?.getMapAsync(this)
                }
            } catch (_: Exception) {
                setupFallbackPicker()
            }
        } else {
            setupFallbackPicker()
        }

        binding.btnConfirmLocation.setOnClickListener {
            val finalAddress = selectedAddressText.trim()
                .ifBlank { binding.etManualAddress.text?.toString()?.trim().orEmpty() }
            if (finalAddress.isNotEmpty()) {
                val intent = Intent().apply {
                    putExtra(EXTRA_ADDRESS, finalAddress)
                    putExtra("SELECTED_LOCATION", finalAddress)
                    putExtra(EXTRA_LAT, selectedLatLng?.latitude ?: 0.0)
                    putExtra(EXTRA_LNG, selectedLatLng?.longitude ?: 0.0)
                }
                setResult(RESULT_OK, intent)
                finish()
            } else {
                Toast.makeText(this, R.string.map_picker_select_first, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupMapSearchAutocomplete() {
        mapSearchAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etMapSearch,
            fetchDetailsOnSelect = true,
            onPlaceSelected = { address, lat, lng ->
                selectedAddressText = address
                binding.tvSelectedLocation.text = address
                if (lat != null && lng != null) {
                    setMarker(LatLng(lat, lng), overrideAddress = address, zoomLevel = 16f)
                }
            },
            onStatusMessage = { msg ->
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        )
    }

    private fun setupFallbackPicker() {
        binding.mapContainer.visibility = View.GONE
        binding.cardMapSearch.visibility = View.GONE
        binding.layoutFallback.visibility = View.VISIBLE
        binding.tvSelectedLocation.setText(R.string.manual_address_hint)

        binding.etManualAddress.doAfterTextChanged { text ->
            val value = text?.toString()?.trim().orEmpty()
            selectedAddressText = value
            binding.tvSelectedLocation.text = value.ifBlank { getString(R.string.manual_address_hint) }
        }

        manualAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etManualAddress,
            fetchDetailsOnSelect = true,
            onPlaceSelected = { address, lat, lng ->
                selectedAddressText = address
                binding.tvSelectedLocation.text = address
                if (lat != null && lng != null) {
                    selectedLatLng = LatLng(lat, lng)
                }
            },
            onStatusMessage = null
        )

        binding.btnUseGps.setOnClickListener {
            if (hasLocationPermission()) {
                fetchCurrentGpsLocation()
            } else {
                locationPermissionRequest.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isZoomControlsEnabled = true
        val topPaddingPx = (84 * resources.displayMetrics.density).toInt()
        map.setPadding(0, topPaddingPx, 0, 0)
        if (hasLocationPermission()) {
            enableUserLocationOnMap()
        } else {
            locationPermissionRequest.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
        map.setOnMapClickListener { latLng -> setMarker(latLng) }
    }

    @SuppressLint("MissingPermission")
    private fun enableUserLocationOnMap() {
        val map = googleMap ?: return
        try {
            map.isMyLocationEnabled = true
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f))
                }
            }
        } catch (_: SecurityException) {
            // Gracefully ignore
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentGpsLocation() {
        binding.tvSelectedLocation.setText(R.string.gps_fetching)
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        val latLng = LatLng(location.latitude, location.longitude)
                        selectedLatLng = latLng
                        val address = getAddressFromLatLng(latLng)
                        selectedAddressText = address
                        manualAutocomplete?.setTextSilently(address, keepCursorAtEnd = true)
                            ?: binding.etManualAddress.setText(address)
                        binding.tvSelectedLocation.text = address
                    } else {
                        binding.tvSelectedLocation.setText(R.string.gps_unavailable)
                    }
                }
                .addOnFailureListener {
                    binding.tvSelectedLocation.setText(R.string.gps_unavailable)
                }
        } catch (_: SecurityException) {
            binding.tvSelectedLocation.setText(R.string.map_permission_denied)
        }
    }

    private fun setMarker(
        latLng: LatLng,
        overrideAddress: String? = null,
        zoomLevel: Float? = null
    ) {
        val map = googleMap ?: return
        selectedLatLng = latLng
        currentMarker?.remove()

        val addressName = overrideAddress?.takeIf { it.isNotBlank() } ?: getAddressFromLatLng(latLng)
        selectedAddressText = addressName

        currentMarker = map.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(getString(R.string.map_marker_title))
                .snippet(addressName)
        )
        currentMarker?.showInfoWindow()
        binding.tvSelectedLocation.text = addressName
        if (zoomLevel != null) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, zoomLevel))
        } else {
            map.animateCamera(CameraUpdateFactory.newLatLng(latLng))
        }
    }

    @Suppress("DEPRECATION")
    private fun getAddressFromLatLng(latLng: LatLng): String {
        val fallback = String.format(Locale.US, "Lat: %.5f, Lng: %.5f", latLng.latitude, latLng.longitude)
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            } else {
                geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            }
            addresses?.firstOrNull()?.getAddressLine(0) ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
    }
}