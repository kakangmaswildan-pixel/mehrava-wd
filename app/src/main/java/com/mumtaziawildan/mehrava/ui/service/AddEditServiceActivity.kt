package com.mumtaziawildan.mehrava.ui.service

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.ActivityAddEditServiceBinding
import com.mumtaziawildan.mehrava.ui.vendor.StoreFormActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.utils.ServiceValidator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class AddEditServiceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditServiceBinding
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(this) }
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }

    private var serviceId: String = ""
    private var requestedStoreId: String = ""
    private var existingService: Service? = null
    private var ownerStores: List<Store> = emptyList()
    private var selectedStore: Store? = null
    private var promptedCreateStore: Boolean = false
    private var selectedImageUri: Uri? = null
    private var locationAutocomplete: LocationAutocompleteHelper? = null
    private var pickedPlaceId: String = ""
    private var pickedLat: Double = 0.0
    private var pickedLng: Double = 0.0

    // Zero-permission Android Photo Picker (Play Policy compliant)
    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            binding.ivServicePreview.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityAddEditServiceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        serviceId = intent.getStringExtra(EXTRA_SERVICE_ID).orEmpty()
        requestedStoreId = intent.getStringExtra(EXTRA_STORE_ID).orEmpty()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setTitle(if (serviceId.isBlank()) R.string.add_service else R.string.edit_service)
        binding.btnDelete.visibility = if (serviceId.isBlank()) View.GONE else View.VISIBLE

        val catAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Constants.CATEGORIES)
        binding.actvCategory.setAdapter(catAdapter)
        binding.actvCategory.setOnItemClickListener { _, _, _, _ ->
            val cat = binding.actvCategory.text?.toString().orEmpty()
            binding.tilSpecs.helperText = Constants.specificationHintForCategory(cat)
        }

        val unitAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Constants.PRICE_UNITS)
        binding.actvPriceUnit.setAdapter(unitAdapter)
        binding.actvPriceUnit.setText(Constants.PRICE_UNITS.first(), false)

        binding.etName.doAfterTextChanged { binding.tilName.error = null }
        binding.actvCategory.doAfterTextChanged { binding.tilCategory.error = null }
        binding.etPrice.doAfterTextChanged { binding.tilPrice.error = null }
        binding.etDpPercent.doAfterTextChanged { binding.tilDpPercent.error = null }
        binding.etLeadDays.doAfterTextChanged { binding.tilLeadDays.error = null }
        binding.etLocation.doAfterTextChanged { binding.tilLocation.error = null }
        binding.etDescription.doAfterTextChanged { binding.tilDescription.error = null }

        locationAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etLocation,
            fetchDetailsOnSelect = true,
            onPlaceDetailsSelected = { details ->
                pickedPlaceId = details.placeId
                pickedLat = details.latitude
                pickedLng = details.longitude
            },
            onStatusMessage = { msg ->
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        )

        val launchPicker = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnSelectPhoto.setOnClickListener { launchPicker() }
        binding.cardImage.setOnClickListener { launchPicker() }

        binding.btnSave.setOnClickListener { saveService(user.uid, user.displayName.orEmpty()) }
        binding.btnDelete.setOnClickListener { confirmDelete() }

        observeViewModel()
        marketplaceViewModel.loadOwnerStores(user.uid)
        if (serviceId.isNotBlank()) {
            serviceViewModel.loadServiceDetail(serviceId)
        }
    }

    private fun observeViewModel() {
        marketplaceViewModel.ownerStores.observe(this) { res ->
            if (res is Resource.Success) {
                ownerStores = res.data
                bindStoreOptions()
            }
        }

        serviceViewModel.serviceDetail.observe(this) { res ->
            if (res is Resource.Success) {
                val s = res.data
                existingService = s
                binding.etName.setText(s.name)
                binding.actvCategory.setText(s.category, false)
                binding.tilSpecs.helperText = Constants.specificationHintForCategory(s.category)
                binding.etPrice.setText(s.price.toLong().toString())
                binding.actvPriceUnit.setText(s.priceUnit.ifBlank { Constants.PRICE_UNITS.first() }, false)
                binding.etDpPercent.setText(s.dpPercent.toString())
                binding.etDuration.setText(s.durationText)
                binding.etCapacity.setText(s.capacityInfo)
                binding.etLeadDays.setText(s.preparationLeadDays.coerceAtLeast(1).toString())
                locationAutocomplete?.setTextSilently(s.location) ?: binding.etLocation.setText(s.location)
                pickedPlaceId = s.placeId
                pickedLat = s.latitude
                pickedLng = s.longitude
                binding.etSpecs.setText(s.specifications)
                binding.etInclusions.setText(s.inclusions)
                binding.etExclusions.setText(s.exclusions)
                binding.etBonus.setText(s.bonusInfo)
                binding.etDescription.setText(s.description)
                binding.etCancellation.setText(s.cancellationPolicy)
                binding.switchActive.isChecked = s.isActive
                Glide.with(this)
                    .load(s.imageUrl.ifBlank { null })
                    .placeholder(R.drawable.img_service_placeholder)
                    .error(R.drawable.img_service_placeholder)
                    .centerCrop()
                    .into(binding.ivServicePreview)
                bindStoreOptions()
            }
        }

        serviceViewModel.isSaveLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSave.isEnabled = !loading
            binding.btnDelete.isEnabled = !loading
        }

        serviceViewModel.saveEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Toast.makeText(this, R.string.service_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        serviceViewModel.deleteEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Toast.makeText(this, R.string.service_deleted, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun bindStoreOptions() {
        if (ownerStores.isEmpty()) {
            if (serviceId.isBlank() && !promptedCreateStore) {
                promptedCreateStore = true
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.create_store_first_title)
                    .setMessage(R.string.create_store_first_msg)
                    .setPositiveButton(R.string.create_store) { _, _ ->
                        startActivity(
                            Intent(this, StoreFormActivity::class.java)
                                .putExtra(StoreFormActivity.EXTRA_STORE_COUNT, 0)
                        )
                    }
                    .setNegativeButton(R.string.close, null)
                    .show()
            }
            return
        }

        val isSingleStore = ownerStores.size == 1
        if (isSingleStore) {
            binding.tilStore.endIconMode = TextInputLayout.END_ICON_NONE
            binding.tilStore.helperText = getString(R.string.single_store_bound_helper)
            binding.actvStore.isEnabled = false
            binding.actvStore.setAdapter(null)
            binding.actvStore.setOnItemClickListener(null)
        } else {
            binding.tilStore.endIconMode = TextInputLayout.END_ICON_DROPDOWN_MENU
            binding.tilStore.helperText = null
            binding.actvStore.isEnabled = true
            val labels = ownerStores.map { "${it.name} (${it.category})" }
            val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, labels)
            binding.actvStore.setAdapter(adapter)
            binding.actvStore.setOnItemClickListener { _, _, position, _ ->
                val chosen = ownerStores.getOrNull(position) ?: return@setOnItemClickListener
                applySelectedStore(chosen, overwriteDefaults = serviceId.isBlank())
            }
        }

        val targetId = listOf(
            selectedStore?.storeId.orEmpty(),
            existingService?.storeId.orEmpty(),
            requestedStoreId,
            ThemePreferenceManager.getActiveStoreId(this)
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val matched = ownerStores.firstOrNull { it.storeId == targetId } ?: ownerStores.first()
        applySelectedStore(matched, overwriteDefaults = false)
    }

    private fun applySelectedStore(store: Store, overwriteDefaults: Boolean) {
        selectedStore = store
        binding.tilStore.error = null
        binding.actvStore.setText("${store.name} (${store.category})", false)
        ThemePreferenceManager.setActiveStoreId(this, store.storeId)

        if (serviceId.isBlank()) {
            val currentLoc = binding.etLocation.text?.toString()?.trim().orEmpty()
            if (overwriteDefaults || currentLoc.isBlank()) {
                val storeAddr = store.address.ifBlank { store.city }
                if (storeAddr.isNotBlank()) {
                    locationAutocomplete?.setTextSilently(storeAddr) ?: binding.etLocation.setText(storeAddr)
                    pickedPlaceId = store.placeId
                    pickedLat = store.latitude
                    pickedLng = store.longitude
                }
            }
            if (binding.actvCategory.text.isNullOrBlank() && store.category.isNotBlank()) {
                binding.actvCategory.setText(store.category, false)
                binding.tilSpecs.helperText = Constants.specificationHintForCategory(store.category)
            }
        }
    }

    private fun saveService(vendorId: String, displayName: String) {
        val store = selectedStore
        if (store == null && serviceId.isBlank()) {
            binding.tilStore.error = getString(R.string.store_required_for_catalog)
            return
        }

        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val category = binding.actvCategory.text?.toString()?.trim().orEmpty()
        val priceText = binding.etPrice.text?.toString()?.trim().orEmpty()
        val priceUnit = binding.actvPriceUnit.text?.toString()?.trim()?.ifBlank { Constants.PRICE_UNITS.first() }
            ?: Constants.PRICE_UNITS.first()
        val dpRawText = binding.etDpPercent.text?.toString()?.trim().orEmpty()
        val leadDaysText = binding.etLeadDays.text?.toString()?.trim().orEmpty()
        val location = binding.etLocation.text?.toString()?.trim().orEmpty()
        val description = binding.etDescription.text?.toString()?.trim().orEmpty()

        val nameVal = ServiceValidator.validateName(name)
        val catVal = ServiceValidator.validateCategory(category)
        val priceVal = ServiceValidator.validatePrice(priceText)
        val dpVal = ServiceValidator.validateDpPercent(dpRawText)
        val leadVal = ServiceValidator.validateLeadDays(leadDaysText)
        val locVal = ServiceValidator.validateLocation(location)
        val descVal = ServiceValidator.validateDetailedDescription(description)

        binding.tilName.error = nameVal.errorMessage
        binding.tilCategory.error = catVal.errorMessage
        binding.tilPrice.error = priceVal.errorMessage
        binding.tilDpPercent.error = dpVal.errorMessage
        binding.tilLeadDays.error = leadVal.errorMessage
        binding.tilLocation.error = locVal.errorMessage
        binding.tilDescription.error = descVal.errorMessage

        if (!nameVal.isValid || !catVal.isValid || !priceVal.isValid || !dpVal.isValid ||
            !leadVal.isValid || !locVal.isValid || !descVal.isValid
        ) {
            return
        }

        if (selectedImageUri != null && !NetworkUtils.isNetworkAvailable(this)) {
            Snackbar.make(binding.root, R.string.no_internet_upload, Snackbar.LENGTH_LONG).show()
            return
        }

        val dpPercent = (dpRawText.toIntOrNull() ?: Constants.DEFAULT_DP_PERCENT).coerceIn(10, 100)
        val leadDays = (leadDaysText.toIntOrNull() ?: store?.minBookingLeadDays ?: 7).coerceIn(1, 365)
        val resolvedStoreId = store?.storeId ?: existingService?.storeId.orEmpty()
        val resolvedStoreName = store?.name ?: existingService?.storeName.orEmpty()

        val service = Service(
            serviceId = serviceId,
            storeId = resolvedStoreId,
            vendorId = vendorId,
            vendorName = resolvedStoreName.ifBlank { existingService?.vendorName?.ifBlank { displayName } ?: displayName },
            storeName = resolvedStoreName,
            name = name,
            categoryId = Constants.categoryIdFor(category),
            category = category,
            price = priceText.toDoubleOrNull() ?: 0.0,
            priceUnit = priceUnit,
            dpPercent = dpPercent,
            durationText = binding.etDuration.text?.toString()?.trim().orEmpty(),
            capacityInfo = binding.etCapacity.text?.toString()?.trim().orEmpty(),
            preparationLeadDays = leadDays,
            description = description,
            specifications = binding.etSpecs.text?.toString()?.trim().orEmpty(),
            inclusions = binding.etInclusions.text?.toString()?.trim().orEmpty(),
            exclusions = binding.etExclusions.text?.toString()?.trim().orEmpty(),
            bonusInfo = binding.etBonus.text?.toString()?.trim().orEmpty(),
            cancellationPolicy = binding.etCancellation.text?.toString()?.trim().orEmpty(),
            imageUrl = existingService?.imageUrl.orEmpty(),
            location = location,
            placeId = pickedPlaceId,
            latitude = pickedLat,
            longitude = pickedLng,
            isActive = binding.switchActive.isChecked,
            createdAt = existingService?.createdAt ?: System.currentTimeMillis()
        )
        serviceViewModel.saveService(service, selectedImageUri)
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_service)
            .setMessage(R.string.confirm_delete_service)
            .setPositiveButton(R.string.delete) { _, _ ->
                serviceViewModel.deleteService(serviceId)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    companion object {
        const val EXTRA_SERVICE_ID = "extra_service_id"
        const val EXTRA_STORE_ID = "extra_store_id"
    }
}