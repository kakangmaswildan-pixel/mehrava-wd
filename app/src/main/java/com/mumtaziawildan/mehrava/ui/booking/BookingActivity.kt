package com.mumtaziawildan.mehrava.ui.booking

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityBookingBinding
import com.mumtaziawildan.mehrava.ui.map.MapPickerActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.BookingValidator
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.DateUtils
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class BookingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(this) }

    private var serviceId: String = ""
    private var serviceName: String = ""
    private var vendorId: String = ""
    private var vendorName: String = ""
    private var servicePrice: Double = 0.0

    private var currentClientId: String = ""
    private var currentClientName: String = ""
    private var isProfileReady: Boolean = false
    private var isSubmitting: Boolean = false

    private val mapPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val location = result.data?.getStringExtra("SELECTED_LOCATION")
            if (!location.isNullOrEmpty()) {
                binding.etEventLocation.setText(location, false)
                binding.etEventLocation.error = null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        currentClientId = currentUser.uid
        currentClientName = currentUser.displayName.orEmpty().ifBlank {
            currentUser.email?.substringBefore("@").orEmpty()
        }

        serviceId = intent.getStringExtra("SERVICE_ID") ?: ""
        serviceName = intent.getStringExtra("SERVICE_NAME") ?: ""
        vendorId = intent.getStringExtra("VENDOR_ID") ?: ""
        vendorName = intent.getStringExtra("VENDOR_NAME") ?: ""
        servicePrice = intent.getDoubleExtra("SERVICE_PRICE", 0.0)

        val participantCheck = BookingValidator.validateParticipants(currentClientId, vendorId, serviceId)
        if (!participantCheck.isValid) {
            Toast.makeText(this, participantCheck.errorMessage, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupListeners()
        observeViewModel()
        updateSubmitAvailability()

        authViewModel.loadUserProfile(currentClientId)
    }

    private fun setupUI() {
        binding.tvServiceName.text = serviceName
        binding.tvVendorName.text = "Oleh: $vendorName"
        binding.tvPrice.text = CurrencyUtils.formatRupiah(servicePrice)

        // Setup Real-time Autocomplete Location Search
        LocationAutocompleteHelper.setupAutocomplete(
            context = this,
            scope = lifecycleScope,
            autoCompleteTextView = binding.etEventLocation,
            textInputLayout = binding.tilEventLocation,
            onMapIconClicked = {
                val intent = Intent(this, MapPickerActivity::class.java)
                mapPickerLauncher.launch(intent)
            }
        )
    }

    private fun setupListeners() {
        binding.etEventDate.setOnClickListener {
            val constraints = CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.now())
                .build()

            val datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Pilih Tanggal Acara")
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                .setCalendarConstraints(constraints)
                .build()

            datePicker.addOnPositiveButtonClickListener { selectionMillis ->
                binding.etEventDate.error = null
                binding.etEventDate.setText(DateUtils.formatDate(selectionMillis))
            }

            datePicker.show(supportFragmentManager, "DATE_PICKER")
        }

        binding.btnSubmitBooking.setOnClickListener {
            if (!isProfileReady || isSubmitting) return@setOnClickListener

            val eventDate = binding.etEventDate.text.toString().trim()
            val eventLocation = binding.etEventLocation.text.toString().trim()
            val note = binding.etNote.text.toString().trim()

            val dateResult = BookingValidator.validateEventDate(eventDate)
            if (!dateResult.isValid) {
                binding.etEventDate.error = dateResult.errorMessage
                return@setOnClickListener
            }

            val locationResult = BookingValidator.validateEventLocation(eventLocation)
            if (!locationResult.isValid) {
                binding.etEventLocation.error = locationResult.errorMessage
                binding.etEventLocation.requestFocus()
                return@setOnClickListener
            }

            val noteResult = BookingValidator.validateNote(note)
            if (!noteResult.isValid) {
                binding.etNote.error = noteResult.errorMessage
                binding.etNote.requestFocus()
                return@setOnClickListener
            }

            val booking = Booking(
                clientId = currentClientId,
                clientName = currentClientName.ifBlank { "Client" },
                vendorId = vendorId,
                serviceId = serviceId,
                serviceName = serviceName,
                servicePrice = servicePrice,
                eventDate = eventDate,
                eventLocation = eventLocation,
                note = note,
                status = BookingStatus.PENDING.name
            )

            bookingViewModel.createBooking(booking)
        }
    }

    private fun observeViewModel() {
        authViewModel.profileState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> isProfileReady = false
                is Resource.Success -> {
                    if (resource.data.fullName.isNotBlank()) {
                        currentClientName = resource.data.fullName
                    }
                    isProfileReady = true
                }
                is Resource.Error -> isProfileReady = true
            }
            updateSubmitAvailability()
        }

        bookingViewModel.isCreateLoading.observe(this) { loading ->
            isSubmitting = loading
            updateSubmitAvailability()
        }

        bookingViewModel.createEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(this, "Pesanan berhasil dibuat!", Toast.LENGTH_LONG).show()
                    finish()
                }
                is Resource.Error -> {
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun updateSubmitAvailability() {
        val waitingProfile = !isProfileReady
        binding.progressBar.visibility = if (waitingProfile || isSubmitting) View.VISIBLE else View.GONE
        binding.btnSubmitBooking.isEnabled = !waitingProfile && !isSubmitting
    }
}