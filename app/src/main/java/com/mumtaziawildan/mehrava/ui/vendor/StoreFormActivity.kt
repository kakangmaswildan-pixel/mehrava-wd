package com.mumtaziawildan.mehrava.ui.vendor

import android.app.Activity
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
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.ActivityStoreFormBinding
import com.mumtaziawildan.mehrava.ui.map.MapPickerActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.utils.VendorStoreValidator
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class StoreFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStoreFormBinding
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    private var storeId: String = ""
    private var currentStoreCount: Int = 0
    private var existingStore: Store? = null
    private var logoUri: Uri? = null
    private var coverUri: Uri? = null
    private var promoBannerUri: Uri? = null
    private var promoBannerRemoved: Boolean = false
    private var pickedLat: Double = 0.0
    private var pickedLng: Double = 0.0
    private var pickedPlaceId: String = ""
    private var addressAutocomplete: LocationAutocompleteHelper? = null

    private val pickLogoLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            logoUri = uri
            binding.ivLogoPreview.setImageURI(uri)
        }
    }

    private val pickCoverLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coverUri = uri
            binding.ivCoverPreview.setImageURI(uri)
        }
    }

    private val pickPromoLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            promoBannerUri = uri
            promoBannerRemoved = false
            binding.ivPromoPreview.setImageURI(uri)
            updatePromoPreviewVisibility()
        }
    }

    private val mapLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val address = result.data?.getStringExtra(MapPickerActivity.EXTRA_ADDRESS).orEmpty()
            pickedLat = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LAT, 0.0) ?: 0.0
            pickedLng = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LNG, 0.0) ?: 0.0
            if (address.isNotBlank()) {
                addressAutocomplete?.setTextSilently(address, keepCursorAtEnd = true)
                    ?: binding.etAddress.setText(address)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityStoreFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        storeId = intent.getStringExtra(EXTRA_STORE_ID).orEmpty()
        currentStoreCount = intent.getIntExtra(EXTRA_STORE_COUNT, 0)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setTitle(if (storeId.isBlank()) R.string.create_store else R.string.edit_store)

        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Constants.CATEGORIES)
        binding.actvCategory.setAdapter(adapter)

        binding.etName.doAfterTextChanged { binding.tilName.error = null }
        binding.etOwnerName.doAfterTextChanged { binding.tilOwnerName.error = null }
        binding.etYearsExperience.doAfterTextChanged { binding.tilYearsExperience.error = null }
        binding.actvCategory.doAfterTextChanged { binding.tilCategory.error = null }
        binding.etDescription.doAfterTextChanged { binding.tilDescription.error = null }
        binding.etAddress.doAfterTextChanged { binding.tilAddress.error = null }
        binding.etPhone.doAfterTextChanged { binding.tilPhone.error = null }
        binding.etWhatsapp.doAfterTextChanged { binding.tilWhatsapp.error = null }
        binding.etHours.doAfterTextChanged { binding.tilHours.error = null }
        binding.etEstablishedYear.doAfterTextChanged { binding.tilEstablishedYear.error = null }
        binding.etMinLeadDays.doAfterTextChanged { binding.tilMinLeadDays.error = null }
        binding.etPromoHeadline.doAfterTextChanged {
            binding.tilPromoHeadline.error = null
            updatePromoPreviewVisibility()
        }
        binding.etPromoBadge.doAfterTextChanged { updatePromoPreviewVisibility() }
        binding.etPromoDescription.doAfterTextChanged { updatePromoPreviewVisibility() }

        addressAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etAddress,
            fetchDetailsOnSelect = true,
            onPlaceDetailsSelected = { details ->
                pickedPlaceId = details.placeId
                pickedLat = details.latitude
                pickedLng = details.longitude
            },
            onPlaceSelected = { _, lat, lng ->
                if (lat != null && lng != null) {
                    pickedLat = lat
                    pickedLng = lng
                }
            },
            onStatusMessage = { msg ->
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        )

        val pickLogoAction = View.OnClickListener {
            pickLogoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnPickLogo.setOnClickListener(pickLogoAction)
        binding.ivLogoPreview.setOnClickListener(pickLogoAction)

        val pickCoverAction = View.OnClickListener {
            pickCoverLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnPickCover.setOnClickListener(pickCoverAction)
        binding.cardCoverPicker.setOnClickListener(pickCoverAction)

        val pickPromoAction = View.OnClickListener {
            pickPromoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnPickPromo.setOnClickListener(pickPromoAction)
        binding.cardPromoPicker.setOnClickListener(pickPromoAction)

        binding.btnClearPromo.setOnClickListener {
            promoBannerUri = null
            promoBannerRemoved = true
            binding.ivPromoPreview.setImageDrawable(null)
            binding.etPromoBadge.setText("")
            binding.etPromoHeadline.setText("")
            binding.etPromoDescription.setText("")
            binding.tilPromoHeadline.error = null
            updatePromoPreviewVisibility()
        }

        binding.btnPickMap.setOnClickListener {
            mapLauncher.launch(Intent(this, MapPickerActivity::class.java))
        }
        binding.btnSave.setOnClickListener { saveStore(user.uid) }

        observeData()
        if (storeId.isNotBlank()) {
            marketplaceViewModel.loadStoreDetail(storeId)
        } else {
            authViewModel.loadUserProfile(user.uid)
        }
    }

    private fun updatePromoPreviewVisibility() {
        val hasRemotePromoImg = !promoBannerRemoved && !existingStore?.promoBannerUrl.isNullOrBlank()
        val hasImage = promoBannerUri != null || hasRemotePromoImg
        binding.ivPromoPreview.visibility = if (hasImage) View.VISIBLE else View.GONE
        binding.layoutPromoPlaceholder.visibility = if (hasImage) View.GONE else View.VISIBLE

        val hasAnyPromoText = !binding.etPromoBadge.text.isNullOrBlank() ||
            !binding.etPromoHeadline.text.isNullOrBlank() ||
            !binding.etPromoDescription.text.isNullOrBlank()
        binding.btnClearPromo.visibility = if (hasImage || hasAnyPromoText) View.VISIBLE else View.GONE
    }

    private fun observeData() {
        authViewModel.profileState.observe(this) { res ->
            if (storeId.isBlank() && res is Resource.Success) {
                val u = res.data
                if (binding.etName.text.isNullOrBlank() && u.vendorBusinessName.isNotBlank()) {
                    binding.etName.setText(u.vendorBusinessName)
                }
                if (binding.etOwnerName.text.isNullOrBlank()) {
                    binding.etOwnerName.setText(u.vendorOwnerTitle.ifBlank { u.fullName })
                }
                if (binding.etYearsExperience.text.isNullOrBlank() && u.vendorYearsExperience > 0) {
                    binding.etYearsExperience.setText(u.vendorYearsExperience.toString())
                }
                if (binding.etDescription.text.isNullOrBlank() && u.vendorBio.isNotBlank()) {
                    binding.etDescription.setText(u.vendorBio)
                }
                if (binding.etPhone.text.isNullOrBlank()) {
                    binding.etPhone.setText(u.vendorContactPhone.ifBlank { u.phone })
                }
                if (binding.etWhatsapp.text.isNullOrBlank()) {
                    binding.etWhatsapp.setText(u.vendorContactPhone.ifBlank { u.phone })
                }
                if (binding.etEmail.text.isNullOrBlank()) {
                    binding.etEmail.setText(u.email)
                }
                if (binding.etAddress.text.isNullOrBlank() && u.vendorCity.isNotBlank()) {
                    addressAutocomplete?.setTextSilently(u.vendorCity) ?: binding.etAddress.setText(u.vendorCity)
                }
                if (binding.etServiceArea.text.isNullOrBlank() && u.vendorCity.isNotBlank()) {
                    binding.etServiceArea.setText(u.vendorCity)
                }
                if (binding.etInstagram.text.isNullOrBlank() && u.vendorInstagram.isNotBlank()) {
                    binding.etInstagram.setText(u.vendorInstagram)
                }
                if (binding.ivLogoPreview.tag == null && u.photoUrl.isNotBlank()) {
                    Glide.with(this).load(u.photoUrl).placeholder(R.drawable.img_launcher_monogram).into(binding.ivLogoPreview)
                }
            }
        }

        marketplaceViewModel.storeDetail.observe(this) { res ->
            if (res is Resource.Success) {
                val s = res.data
                existingStore = s
                binding.etName.setText(s.name)
                binding.etTagline.setText(s.tagline)
                binding.etOwnerName.setText(s.ownerName)
                if (s.yearsExperience > 0) binding.etYearsExperience.setText(s.yearsExperience.toString())
                binding.actvCategory.setText(s.category, false)
                if (s.establishedYear > 0) binding.etEstablishedYear.setText(s.establishedYear.toString())
                binding.etDescription.setText(s.description)
                binding.etFacilities.setText(s.facilitiesHighlights)
                binding.etMinLeadDays.setText(s.minBookingLeadDays.coerceAtLeast(1).toString())
                addressAutocomplete?.setTextSilently(s.address) ?: binding.etAddress.setText(s.address)
                binding.etServiceArea.setText(s.serviceArea)
                binding.etPhone.setText(s.contactPhone)
                binding.etWhatsapp.setText(s.whatsappNumber)
                binding.etEmail.setText(s.email)
                binding.etHours.setText(s.operatingHours)
                binding.etInstagram.setText(s.instagramHandle)
                binding.etTiktok.setText(s.tiktokHandle)
                binding.etFacebook.setText(s.facebookUrl)
                binding.etWebsite.setText(s.websiteUrl)
                binding.etBankName.setText(s.bankName)
                binding.etBankAccount.setText(s.bankAccountNumber)
                binding.etBankHolder.setText(s.bankAccountHolder)
                binding.switchPublished.isChecked = s.isPublished
                binding.etPromoBadge.setText(s.promoBadge)
                binding.etPromoHeadline.setText(s.promoHeadline)
                binding.etPromoDescription.setText(s.promoDescription)
                pickedLat = s.latitude
                pickedLng = s.longitude
                pickedPlaceId = s.placeId

                Glide.with(this).load(s.coverUrl.ifBlank { null }).placeholder(R.drawable.img_hero_wedding).into(binding.ivCoverPreview)
                Glide.with(this).load(s.logoUrl.ifBlank { null }).placeholder(R.drawable.img_launcher_monogram).into(binding.ivLogoPreview)
                if (s.promoBannerUrl.isNotBlank() && !promoBannerRemoved) {
                    Glide.with(this).load(s.promoBannerUrl).centerCrop().into(binding.ivPromoPreview)
                }
                updatePromoPreviewVisibility()
            }
        }

        marketplaceViewModel.isActionLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSave.isEnabled = !loading
        }

        marketplaceViewModel.storeSaveEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    ThemePreferenceManager.setActiveStoreId(this, res.data.storeId)
                    Toast.makeText(this, R.string.store_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun saveStore(ownerId: String) {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val tagline = binding.etTagline.text?.toString()?.trim().orEmpty()
        val ownerName = binding.etOwnerName.text?.toString()?.trim().orEmpty()
        val yearsRaw = binding.etYearsExperience.text?.toString()?.trim().orEmpty()
        val category = binding.actvCategory.text?.toString()?.trim().orEmpty()
        val yearRaw = binding.etEstablishedYear.text?.toString()?.trim().orEmpty()
        val description = binding.etDescription.text?.toString()?.trim().orEmpty()
        val facilities = binding.etFacilities.text?.toString()?.trim().orEmpty()
        val leadDaysRaw = binding.etMinLeadDays.text?.toString()?.trim().orEmpty()
        val address = binding.etAddress.text?.toString()?.trim().orEmpty()
        val serviceArea = binding.etServiceArea.text?.toString()?.trim().orEmpty()
        val phoneRaw = binding.etPhone.text?.toString()?.trim().orEmpty()
        val waRaw = binding.etWhatsapp.text?.toString()?.trim().orEmpty()
        val hours = binding.etHours.text?.toString()?.trim().orEmpty()
        val promoBadge = binding.etPromoBadge.text?.toString()?.trim().orEmpty()
        val promoHeadline = binding.etPromoHeadline.text?.toString()?.trim().orEmpty()
        val promoDescription = binding.etPromoDescription.text?.toString()?.trim().orEmpty()

        val hasPromoImage = promoBannerUri != null || (!promoBannerRemoved && !existingStore?.promoBannerUrl.isNullOrBlank())
        val hasPromoExtras = hasPromoImage || promoBadge.isNotBlank() || promoDescription.isNotBlank()

        val nameRes = VendorStoreValidator.validateStoreName(name)
        val ownerRes = VendorStoreValidator.validateOwnerTitle(ownerName)
        val yearsRes = VendorStoreValidator.validateYearsExperience(yearsRaw)
        val catRes = VendorStoreValidator.validateStoreCategory(category)
        val yearRes = VendorStoreValidator.validateEstablishedYear(yearRaw)
        val descRes = VendorStoreValidator.validateStoreDescription(description)
        val leadRes = VendorStoreValidator.validateLeadDays(leadDaysRaw)
        val addrRes = VendorStoreValidator.validateStoreAddress(address)
        val waRes = if (waRaw.isNotBlank()) VendorStoreValidator.validateContactPhone(waRaw) else VendorStoreValidator.validateContactPhone(phoneRaw)
        val phoneRes = if (phoneRaw.isNotBlank()) VendorStoreValidator.validateContactPhone(phoneRaw) else waRes
        val hoursRes = VendorStoreValidator.validateOperatingHours(hours)
        val promoRes = VendorStoreValidator.validatePromoHeadline(promoHeadline, hasPromoExtras)

        binding.tilName.error = nameRes.errorMessage
        binding.tilOwnerName.error = ownerRes.errorMessage
        binding.tilYearsExperience.error = yearsRes.errorMessage
        binding.tilCategory.error = catRes.errorMessage
        binding.tilEstablishedYear.error = yearRes.errorMessage
        binding.tilDescription.error = descRes.errorMessage
        binding.tilMinLeadDays.error = leadRes.errorMessage
        binding.tilAddress.error = addrRes.errorMessage
        binding.tilWhatsapp.error = if (waRaw.isNotBlank() || phoneRaw.isBlank()) waRes.errorMessage else null
        binding.tilPhone.error = if (phoneRaw.isNotBlank()) phoneRes.errorMessage else null
        binding.tilHours.error = hoursRes.errorMessage
        binding.tilPromoHeadline.error = promoRes.errorMessage

        if (!nameRes.isValid || !ownerRes.isValid || !yearsRes.isValid || !catRes.isValid ||
            !yearRes.isValid || !descRes.isValid || !leadRes.isValid || !addrRes.isValid ||
            !waRes.isValid || !phoneRes.isValid || !hoursRes.isValid || !promoRes.isValid
        ) {
            return
        }

        val normalizedWa = AuthValidator.normalizePhone(waRaw.ifBlank { phoneRaw })
        val normalizedPhone = AuthValidator.normalizePhone(phoneRaw.ifBlank { waRaw })
        val existingPromoBannerUrl = if (promoBannerRemoved) "" else existingStore?.promoBannerUrl.orEmpty()

        val store = Store(
            storeId = storeId,
            ownerId = ownerId,
            name = name,
            tagline = tagline,
            ownerName = ownerName,
            yearsExperience = yearsRaw.toIntOrNull() ?: 0,
            categoryId = Constants.categoryIdFor(category),
            category = category,
            description = description,
            facilitiesHighlights = facilities,
            establishedYear = yearRaw.toIntOrNull() ?: 0,
            logoUrl = existingStore?.logoUrl.orEmpty(),
            coverUrl = existingStore?.coverUrl.orEmpty(),
            promoBannerUrl = existingPromoBannerUrl,
            promoBadge = promoBadge,
            promoHeadline = promoHeadline,
            promoDescription = promoDescription,
            address = address,
            city = address.substringAfterLast(",").trim().ifBlank { address },
            serviceArea = serviceArea,
            placeId = pickedPlaceId,
            latitude = pickedLat,
            longitude = pickedLng,
            contactPhone = normalizedPhone,
            whatsappNumber = normalizedWa,
            email = binding.etEmail.text?.toString()?.trim().orEmpty(),
            instagramHandle = binding.etInstagram.text?.toString()?.trim().orEmpty(),
            tiktokHandle = binding.etTiktok.text?.toString()?.trim().orEmpty(),
            facebookUrl = binding.etFacebook.text?.toString()?.trim().orEmpty(),
            websiteUrl = binding.etWebsite.text?.toString()?.trim().orEmpty(),
            operatingHours = hours,
            minBookingLeadDays = (leadDaysRaw.toIntOrNull() ?: 7).coerceIn(1, 365),
            bankName = binding.etBankName.text?.toString()?.trim().orEmpty(),
            bankAccountNumber = binding.etBankAccount.text?.toString()?.trim().orEmpty(),
            bankAccountHolder = binding.etBankHolder.text?.toString()?.trim().orEmpty(),
            ratingAvg = existingStore?.ratingAvg ?: 0.0,
            reviewCount = existingStore?.reviewCount ?: 0,
            completedBookingCount = existingStore?.completedBookingCount ?: 0,
            isPublished = binding.switchPublished.isChecked,
            createdAt = existingStore?.createdAt ?: System.currentTimeMillis()
        )
        marketplaceViewModel.saveStore(
            store = store,
            logoUri = logoUri,
            coverUri = coverUri,
            promoBannerUri = promoBannerUri,
            currentStoreCount = currentStoreCount
        )
    }

    companion object {
        const val EXTRA_STORE_ID = "extra_store_id"
        const val EXTRA_STORE_COUNT = "extra_store_count"
    }
}
