package com.mumtaziawildan.mehrava.ui.service

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.ActivityAddEditServiceBinding
import com.mumtaziawildan.mehrava.ui.map.MapPickerActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.utils.ServiceValidator
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class AddEditServiceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditServiceBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(this) }

    private var selectedImageUri: Uri? = null
    private var existingService: Service? = null
    private var currentVendorName: String = ""
    private var currentVendorId: String = ""
    private var isEditMode: Boolean = false
    private var isProfileReady: Boolean = false
    private var isDetailReady: Boolean = false
    private var isSaving: Boolean = false

    // Android Photo Picker Launcher
    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            Glide.with(this).load(uri).into(binding.ivServicePreview)
        }
    }

    private val requestMediaPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchPhotoPicker()
        } else {
            Toast.makeText(this, R.string.permission_media_denied, Toast.LENGTH_LONG).show()
        }
    }

    private val mapPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val location = result.data?.getStringExtra("SELECTED_LOCATION")
            if (!location.isNullOrEmpty()) {
                binding.etLocation.setText(location, false)
                binding.etLocation.error = null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        currentVendorId = currentUser.uid
        currentVendorName = currentUser.displayName.orEmpty().ifBlank {
            currentUser.email?.substringBefore("@").orEmpty()
        }

        binding = ActivityAddEditServiceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.getString(KEY_SELECTED_IMAGE_URI)?.let { savedUri ->
            val parsedUri = Uri.parse(savedUri)
            selectedImageUri = parsedUri
            Glide.with(this).load(parsedUri).into(binding.ivServicePreview)
        }

        val serviceId = intent.getStringExtra("SERVICE_ID") ?: ""
        isEditMode = serviceId.isNotEmpty()
        isDetailReady = !isEditMode

        setupCategoryDropdown()
        setupListeners()
        observeViewModel()
        updateFormAvailability()

        if (savedInstanceState == null || authViewModel.profileState.value !is Resource.Success) {
            authViewModel.loadUserProfile(currentVendorId)
        }
        if (isEditMode) {
            binding.tvTitle.text = getString(R.string.edit_service)
            if (savedInstanceState == null || serviceViewModel.serviceDetail.value !is Resource.Success) {
                serviceViewModel.loadServiceDetail(serviceId)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        selectedImageUri?.let { uri ->
            outState.putString(KEY_SELECTED_IMAGE_URI, uri.toString())
        }
    }

    private fun setupCategoryDropdown() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Constants.CATEGORIES)
        binding.actCategory.setAdapter(adapter)

        // Setup Real-time Autocomplete Location Search
        LocationAutocompleteHelper.setupAutocomplete(
            context = this,
            scope = lifecycleScope,
            autoCompleteTextView = binding.etLocation,
            textInputLayout = binding.tilLocation,
            onMapIconClicked = {
                val intent = Intent(this, MapPickerActivity::class.java)
                mapPickerLauncher.launch(intent)
            }
        )
    }

    private fun setupListeners() {
        binding.btnPickPhoto.setOnClickListener {
            requestGalleryPermissionAndPickPhoto()
        }

        binding.btnSave.setOnClickListener {
            if (!isDetailReady || !isProfileReady || isSaving) return@setOnClickListener

            val name = binding.etServiceName.text.toString().trim()
            val category = binding.actCategory.text.toString().trim()
            val priceStr = binding.etPrice.text.toString().trim()
            val location = binding.etLocation.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()

            val nameResult = ServiceValidator.validateName(name)
            if (!nameResult.isValid) {
                binding.etServiceName.error = nameResult.errorMessage
                binding.etServiceName.requestFocus()
                return@setOnClickListener
            }

            val categoryResult = ServiceValidator.validateCategory(category)
            if (!categoryResult.isValid) {
                binding.actCategory.error = categoryResult.errorMessage
                binding.actCategory.requestFocus()
                return@setOnClickListener
            }

            val priceResult = ServiceValidator.validatePrice(priceStr)
            if (!priceResult.isValid) {
                binding.etPrice.error = priceResult.errorMessage
                binding.etPrice.requestFocus()
                return@setOnClickListener
            }

            val locationResult = ServiceValidator.validateLocation(location)
            if (!locationResult.isValid) {
                binding.etLocation.error = locationResult.errorMessage
                binding.etLocation.requestFocus()
                return@setOnClickListener
            }

            val descriptionResult = ServiceValidator.validateDescription(description)
            if (!descriptionResult.isValid) {
                binding.etDescription.error = descriptionResult.errorMessage
                binding.etDescription.requestFocus()
                return@setOnClickListener
            }

            if (selectedImageUri != null && !NetworkUtils.isNetworkAvailable(this)) {
                Toast.makeText(
                    this,
                    "Tidak ada koneksi internet untuk mengunggah foto. Periksa jaringan Anda atau simpan tanpa mengubah foto.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            val price = priceStr.toDouble()
            val safeVendorName = currentVendorName.ifBlank { "Vendor" }

            val serviceToSave = (existingService ?: Service()).copy(
                vendorId = currentVendorId,
                vendorName = safeVendorName,
                name = name,
                category = category,
                price = price,
                location = location,
                description = description
            )

            serviceViewModel.saveService(serviceToSave, selectedImageUri)
        }
    }

    private fun observeViewModel() {
        authViewModel.profileState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    isProfileReady = false
                }
                is Resource.Success -> {
                    if (resource.data.fullName.isNotBlank()) {
                        currentVendorName = resource.data.fullName
                    }
                    isProfileReady = true
                }
                is Resource.Error -> {
                    isProfileReady = true
                }
            }
            updateFormAvailability()
        }

        serviceViewModel.serviceDetail.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    isDetailReady = false
                }
                is Resource.Success -> {
                    val service = resource.data
                    existingService = service
                    isDetailReady = true
                    binding.apply {
                        etServiceName.setText(service.name)
                        actCategory.setText(service.category, false)
                        etPrice.setText(service.price.toLong().toString())
                        etLocation.setText(service.location, false)
                        etDescription.setText(service.description)

                        Glide.with(this@AddEditServiceActivity)
                            .load(selectedImageUri ?: service.imageUrl.ifEmpty { R.drawable.ic_image_placeholder })
                            .placeholder(R.drawable.ic_image_placeholder)
                            .into(ivServicePreview)
                    }
                }
                is Resource.Error -> {
                    isDetailReady = false
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                    finish()
                }
            }
            updateFormAvailability()
        }

        serviceViewModel.isSaveLoading.observe(this) { loading ->
            isSaving = loading
            updateFormAvailability()
        }

        serviceViewModel.saveEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(this, R.string.service_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> {
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun requestGalleryPermissionAndPickPhoto() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            launchPhotoPicker()
        } else {
            requestMediaPermissionLauncher.launch(permission)
        }
    }

    private fun launchPhotoPicker() {
        pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun updateFormAvailability() {
        val isLoadingInitial = !isProfileReady || !isDetailReady
        binding.progressBar.visibility = if (isLoadingInitial || isSaving) View.VISIBLE else View.GONE
        binding.btnSave.isEnabled = !isLoadingInitial && !isSaving
        binding.btnPickPhoto.isEnabled = !isSaving
    }

    companion object {
        private const val KEY_SELECTED_IMAGE_URI = "key_selected_image_uri"
    }
}