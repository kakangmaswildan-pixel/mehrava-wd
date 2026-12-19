package com.mumtaziawildan.mehrava.ui.booking

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.PaymentStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.ActivityBookingBinding
import com.mumtaziawildan.mehrava.ui.map.MapPickerActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.BookingValidator
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.LocalNotificationHelper
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.PaymentCalculator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BookingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingBinding
    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(this) }
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }

    private var serviceId = ""
    private var serviceName = ""
    private var servicePrice = 0.0
    private var vendorId = ""
    private var storeId = ""
    private var storeName = ""
    private var dpPercent = Constants.DEFAULT_DP_PERCENT
    private var quotationId = ""
    private var loadedStore: Store? = null
    private var locationAutocomplete: LocationAutocompleteHelper? = null
    private var eventPlaceId: String = ""
    private var eventLatitude: Double = 0.0
    private var eventLongitude: Double = 0.0

    private val mapLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val address = result.data?.getStringExtra(MapPickerActivity.EXTRA_ADDRESS)
                ?: result.data?.getStringExtra("SELECTED_LOCATION").orEmpty()
            eventLatitude = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LAT, 0.0) ?: 0.0
            eventLongitude = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LNG, 0.0) ?: 0.0
            eventPlaceId = ""
            if (address.isNotBlank()) {
                locationAutocomplete?.setTextSilently(address, keepCursorAtEnd = true)
                    ?: binding.etEventLocation.setText(address)
            }
        }
    }

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed gracefully regardless of decision
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        serviceId = intent.getStringExtra(EXTRA_SERVICE_ID).orEmpty()
        serviceName = intent.getStringExtra(EXTRA_SERVICE_NAME).orEmpty()
        servicePrice = intent.getDoubleExtra(EXTRA_SERVICE_PRICE, 0.0)
        vendorId = intent.getStringExtra(EXTRA_VENDOR_ID).orEmpty()
        storeId = intent.getStringExtra(EXTRA_STORE_ID).orEmpty()
        storeName = intent.getStringExtra(EXTRA_STORE_NAME).orEmpty()
        dpPercent = intent.getIntExtra(EXTRA_DP_PERCENT, Constants.DEFAULT_DP_PERCENT).coerceIn(10, 100)
        quotationId = intent.getStringExtra(EXTRA_QUOTATION_ID).orEmpty()

        val prefillDate = intent.getStringExtra(EXTRA_EVENT_DATE).orEmpty()
        val prefillLocation = intent.getStringExtra(EXTRA_EVENT_LOCATION).orEmpty()
        val prefillNote = intent.getStringExtra(EXTRA_NOTE).orEmpty()

        binding.toolbar.setNavigationOnClickListener { finish() }

        if (prefillDate.isNotBlank()) binding.etEventDate.setText(prefillDate)
        if (prefillLocation.isNotBlank()) binding.etEventLocation.setText(prefillLocation)
        if (prefillNote.isNotBlank()) binding.etNote.setText(prefillNote)
        if (quotationId.isNotBlank()) {
            binding.tvStepIndicator.text = getString(R.string.booking_from_quote_banner)
        }

        val dpAmount = PaymentCalculator.calculateDp(servicePrice, dpPercent)
        val remaining = PaymentCalculator.calculateRemaining(servicePrice, dpAmount)

        binding.tvServiceName.text = serviceName
        binding.tvStoreName.text = storeName.ifBlank { getString(R.string.vendor_fallback) }
        binding.tvTotalPrice.text = CurrencyUtils.formatRupiah(servicePrice)
        binding.tvDpLabel.text = getString(R.string.dp_amount_label, dpPercent)
        binding.tvDpAmount.text = CurrencyUtils.formatRupiah(dpAmount)
        binding.tvRemainingAmount.text = CurrencyUtils.formatRupiah(remaining)

        binding.etEventDate.setOnClickListener { showDatePicker() }
        binding.tilEventDate.setEndIconOnClickListener { showDatePicker() }
        binding.etEventLocation.doAfterTextChanged { binding.tilEventLocation.error = null }
        locationAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etEventLocation,
            fetchDetailsOnSelect = true,
            onPlaceDetailsSelected = { details ->
                eventPlaceId = details.placeId
                eventLatitude = details.latitude
                eventLongitude = details.longitude
            },
            onStatusMessage = { msg ->
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        )
        binding.btnPickFromMap.setOnClickListener {
            mapLauncher.launch(Intent(this, MapPickerActivity::class.java))
        }

        binding.btnSubmitBooking.setOnClickListener {
            validateAndConfirm(user.uid, user.displayName.orEmpty(), dpAmount, remaining)
        }

        observeData()
        if (storeId.isNotBlank()) {
            marketplaceViewModel.loadStoreDetail(storeId)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LocalNotificationHelper.canPostNotifications(this)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        val dialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                cal.set(year, month, dayOfMonth)
                val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                binding.etEventDate.setText(formatted)
                binding.tilEventDate.error = null
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun validateAndConfirm(
        clientId: String,
        clientName: String,
        dpAmount: Double,
        remainingAmount: Double
    ) {
        val eventDate = binding.etEventDate.text?.toString()?.trim().orEmpty()
        val eventLocation = binding.etEventLocation.text?.toString()?.trim().orEmpty()
        val note = binding.etNote.text?.toString()?.trim().orEmpty()

        val dateRes = BookingValidator.validateEventDate(eventDate)
        val locRes = BookingValidator.validateEventLocation(eventLocation)
        binding.tilEventDate.error = dateRes.errorMessage
        binding.tilEventLocation.error = locRes.errorMessage
        if (!dateRes.isValid || !locRes.isValid) return

        if (!binding.cbAgreeBooking.isChecked) {
            Snackbar.make(binding.root, R.string.terms_required, Snackbar.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.btnSubmitBooking.isEnabled = false
            val hasConflict = bookingViewModel.hasDateConflict(storeId, vendorId, eventDate)
            binding.progressBar.visibility = View.GONE
            binding.btnSubmitBooking.isEnabled = true

            if (hasConflict) {
                binding.tilEventDate.error = getString(R.string.date_unavailable_error)
                Snackbar.make(binding.root, R.string.date_unavailable_error, Snackbar.LENGTH_LONG).show()
                return@launch
            }

            MaterialAlertDialogBuilder(this@BookingActivity)
                .setTitle(R.string.confirm_booking_dialog_title)
                .setMessage(R.string.confirm_booking_dialog_msg)
                .setPositiveButton(R.string.yes) { _, _ ->
                    val booking = Booking(
                        clientId = clientId,
                        clientName = clientName.ifBlank { getString(R.string.client_fallback) },
                        vendorId = vendorId,
                        storeId = storeId,
                        storeName = loadedStore?.name?.ifBlank { storeName } ?: storeName,
                        serviceId = serviceId,
                        serviceName = serviceName,
                        servicePrice = servicePrice,
                        dpPercent = dpPercent,
                        dpAmount = dpAmount,
                        remainingAmount = remainingAmount,
                        bankNameSnapshot = loadedStore?.bankName.orEmpty(),
                        bankAccountNumberSnapshot = loadedStore?.bankAccountNumber.orEmpty(),
                        bankAccountHolderSnapshot = loadedStore?.bankAccountHolder.orEmpty(),
                        eventDate = eventDate,
                        eventLocation = eventLocation,
                        eventPlaceId = eventPlaceId,
                        eventLatitude = eventLatitude,
                        eventLongitude = eventLongitude,
                        note = note,
                        quotationId = quotationId,
                        status = BookingStatus.PENDING.name,
                        paymentStatus = PaymentStatus.UNPAID.name
                    )
                    bookingViewModel.createBooking(booking)
                }
                .setNegativeButton(R.string.no, null)
                .show()
        }
    }

    private fun observeData() {
        marketplaceViewModel.storeDetail.observe(this) { res ->
            if (res is Resource.Success) {
                loadedStore = res.data
                binding.tvStoreName.text = res.data.name
            }
        }

        bookingViewModel.isCreateLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSubmitBooking.isEnabled = !loading
        }

        bookingViewModel.createEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    LocalNotificationHelper.showTransactionNotification(
                        this,
                        getString(R.string.create_booking),
                        getString(R.string.booking_success)
                    )
                    Toast.makeText(this, R.string.booking_success, Toast.LENGTH_LONG).show()
                    finish()
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        const val EXTRA_SERVICE_ID = "extra_service_id"
        const val EXTRA_SERVICE_NAME = "extra_service_name"
        const val EXTRA_SERVICE_PRICE = "extra_service_price"
        const val EXTRA_VENDOR_ID = "extra_vendor_id"
        const val EXTRA_STORE_ID = "extra_store_id"
        const val EXTRA_STORE_NAME = "extra_store_name"
        const val EXTRA_DP_PERCENT = "extra_dp_percent"
        const val EXTRA_QUOTATION_ID = "extra_quotation_id"
        const val EXTRA_EVENT_DATE = "extra_event_date"
        const val EXTRA_EVENT_LOCATION = "extra_event_location"
        const val EXTRA_NOTE = "extra_note"
    }
}