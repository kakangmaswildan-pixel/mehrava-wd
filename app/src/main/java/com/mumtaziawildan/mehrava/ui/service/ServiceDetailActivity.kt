package com.mumtaziawildan.mehrava.ui.service

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.databinding.ActivityServiceDetailBinding
import com.mumtaziawildan.mehrava.databinding.DialogImagePreviewBinding
import com.mumtaziawildan.mehrava.databinding.DialogRequestQuotationBinding
import com.mumtaziawildan.mehrava.databinding.ItemReviewCardBinding
import com.mumtaziawildan.mehrava.ui.booking.BookingActivity
import com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity
import com.mumtaziawildan.mehrava.ui.vendor.PortfolioAdapter
import com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.PaymentCalculator
import com.mumtaziawildan.mehrava.utils.QuotationValidator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.QuotationViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

class ServiceDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityServiceDetailBinding
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(this) }
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private val quotationViewModel: QuotationViewModel by viewModels { ViewModelFactory(this) }

    private var currentService: Service? = null
    private var currentStore: Store? = null
    private var loadedStoreContextId: String = ""
    private var serviceId: String = ""
    private var currentUid: String = ""
    private var isSaved: Boolean = false
    private var hasPausedOnce: Boolean = false

    private lateinit var portfolioAdapter: PortfolioAdapter
    private lateinit var otherServicesAdapter: ServiceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val authUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        currentUid = authUser.uid

        enableEdgeToEdge()
        binding = ActivityServiceDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.applyTopInset(binding.topOverlayBar)
        EdgeToEdgeHelper.applyBottomNavInset(binding.bottomBookingBar)

        serviceId = intent.getStringExtra(EXTRA_SERVICE_ID).orEmpty()
        binding.btnBack.setOnClickListener { finish() }

        if (serviceId.isBlank()) {
            showError(getString(R.string.invalid_service_id))
            return
        }

        setupCarousels()

        binding.errorState.btnRetry.setOnClickListener { serviceViewModel.loadServiceDetail(serviceId) }
        binding.btnShare.setOnClickListener { shareService() }
        binding.btnFavorite.setOnClickListener { toggleFavorite() }
        binding.btnViewStore.setOnClickListener { openStoreProfile() }
        binding.cardStoreProfile.setOnClickListener { openStoreProfile() }
        binding.btnViewAllReviews.setOnClickListener { openStoreProfile() }
        binding.btnWhatsappStore.setOnClickListener { openWhatsappInquiry() }
        binding.ivHero.setOnClickListener {
            val s = currentService ?: return@setOnClickListener
            showFullscreenImage(s.imageUrl, s.name)
        }
        binding.btnRequestQuotation.setOnClickListener { showRequestQuotationDialog() }
        binding.btnBookNow.setOnClickListener {
            val service = currentService ?: return@setOnClickListener
            if (currentUid == service.vendorId) {
                openEditCatalog(service)
            } else {
                openBooking(service)
            }
        }

        observeData()
        serviceViewModel.loadServiceDetail(serviceId)
        marketplaceViewModel.loadFavorites(currentUid)
        binding.mapView.onCreate(savedInstanceState)
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
        hasPausedOnce = true
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        if (hasPausedOnce && serviceId.isNotBlank()) {
            serviceViewModel.loadServiceDetail(serviceId)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        binding.mapView.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }

    private fun setupCarousels() {
        val density = resources.displayMetrics.density
        portfolioAdapter = PortfolioAdapter(
            isDeleteMode = false,
            cardWidthPx = (160 * density).toInt(),
            onItemClick = { item ->
                showFullscreenImage(item.mediaUrl, item.caption.ifBlank { item.storeName })
            }
        )
        binding.rvRelatedPortfolio.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvRelatedPortfolio.adapter = portfolioAdapter

        otherServicesAdapter = ServiceAdapter(
            isVendorMode = false,
            cardWidthPx = (196 * density).toInt(),
            onItemClick = { other ->
                val intent = Intent(this, ServiceDetailActivity::class.java)
                    .putExtra(EXTRA_SERVICE_ID, other.serviceId)
                startActivity(intent)
            }
        )
        binding.rvOtherServices.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvOtherServices.adapter = otherServicesAdapter
    }

    private fun observeData() {
        serviceViewModel.serviceDetail.observe(this) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.scrollContent.visibility = View.INVISIBLE
                    binding.bottomBookingBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    binding.scrollContent.visibility = View.VISIBLE
                    binding.bottomBookingBar.visibility = View.VISIBLE
                    bindService(res.data)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    showError(res.message)
                }
            }
        }

        marketplaceViewModel.storeDetail.observe(this) { res ->
            if (res is Resource.Success) {
                bindStoreInfo(res.data)
            }
        }

        marketplaceViewModel.portfolios.observe(this) { res ->
            if (res is Resource.Success) {
                val items = res.data
                binding.sectionPortfolio.visibility = if (items.isNotEmpty()) View.VISIBLE else View.GONE
                portfolioAdapter.submitList(items)
            }
        }

        serviceViewModel.storeServices.observe(this) { res ->
            if (res is Resource.Success) {
                val siblings = res.data.filter { it.serviceId != serviceId }
                binding.sectionOtherServices.visibility = if (siblings.isNotEmpty()) View.VISIBLE else View.GONE
                otherServicesAdapter.submitList(siblings)
            }
        }

        marketplaceViewModel.reviews.observe(this) { res ->
            if (res is Resource.Success) {
                bindReviewsPreview(res.data)
            }
        }

        marketplaceViewModel.favorites.observe(this) { res ->
            if (res is Resource.Success) {
                isSaved = res.data.any { it.targetType == FavoriteItem.TYPE_SERVICE && it.targetId == serviceId }
                updateFavoriteIcon()
            }
        }

        marketplaceViewModel.favoriteToggleEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            if (res is Resource.Success) {
                isSaved = res.data
                updateFavoriteIcon()
                Snackbar.make(
                    binding.root,
                    if (isSaved) R.string.saved_added else R.string.saved_removed,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }

        quotationViewModel.requestEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Snackbar.make(binding.root, R.string.quotation_request_sent, Snackbar.LENGTH_LONG)
                        .setAction(R.string.view_detail) {
                            startActivity(
                                Intent(this, QuotationListActivity::class.java)
                                    .putExtra(QuotationListActivity.EXTRA_IS_VENDOR, false)
                            )
                        }.show()
                }
                is Resource.Error -> {
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun bindService(service: Service) {
        currentService = service
        binding.tvCategoryBadge.text = service.category
        binding.tvDraftBadge.visibility = if (service.isActive) View.GONE else View.VISIBLE
        binding.tvServiceName.text = service.name

        val displayStoreName = service.storeName.ifBlank {
            service.vendorName.ifBlank { getString(R.string.vendor_fallback) }
        }
        binding.tvVendorName.text = displayStoreName
        if (currentStore == null) {
            binding.tvStoreSubmeta.text = listOfNotNull(
                service.category.takeIf { it.isNotBlank() },
                service.location.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        }

        val dpPercent = if (service.dpPercent in 1..100) service.dpPercent else Constants.DEFAULT_DP_PERCENT
        val remainingPercent = max(0, 100 - dpPercent)
        val dpAmount = PaymentCalculator.calculateDp(service.price, dpPercent)
        val remainingAmount = max(0.0, service.price - dpAmount)
        val leadDays = service.preparationLeadDays.coerceAtLeast(1)

        val formattedPrice = CurrencyUtils.formatRupiah(service.price)
        val unit = service.priceUnit.trim()
        val priceDisplay = if (unit.isNotBlank() && !unit.equals("Paket", ignoreCase = true)) {
            getString(R.string.price_with_unit, formattedPrice, unit)
        } else {
            formattedPrice
        }

        binding.tvPriceHero.text = priceDisplay
        binding.tvPriceBottom.text = priceDisplay
        val dpSummary = getString(R.string.dp_info_full, dpPercent, CurrencyUtils.formatRupiah(dpAmount))
        binding.tvDpInfo.text = "$dpSummary • ${getString(R.string.lead_days_chip, leadDays)}"
        binding.tvBottomDpHint.text = dpSummary

        // Bento Grid
        binding.tvBentoDp.text = getString(R.string.dp_chip, dpPercent)
        binding.tvBentoLead.text = getString(R.string.lead_days_chip, leadDays)
        binding.tvBentoDuration.text = service.durationText.ifBlank { getString(R.string.catalog_flexible_duration) }
        binding.tvBentoCapacity.text = service.capacityInfo.ifBlank { getString(R.string.catalog_custom_capacity) }

        // Transparent Payment Breakdown
        binding.tvSchemeDp.text = getString(
            R.string.catalog_dp_scheme_value,
            dpPercent,
            CurrencyUtils.formatRupiah(dpAmount)
        )
        binding.tvSchemeRemaining.text = getString(
            R.string.catalog_remaining_scheme_value,
            remainingPercent,
            CurrencyUtils.formatRupiah(remainingAmount)
        )
        if (currentStore == null) {
            binding.tvBankTrustNote.text = getString(R.string.catalog_direct_bank_generic)
        }

        // Body & Details
        binding.tvLocation.text = service.location.ifBlank { "-" }
        val hasLocation = service.location.isNotBlank() || (service.latitude != 0.0 && service.longitude != 0.0)
        binding.cardMapPreview.visibility = if (hasLocation) View.VISIBLE else View.GONE
        if (hasLocation) {
            val lat = service.latitude
            val lng = service.longitude
            try {
                com.google.android.gms.maps.MapsInitializer.initialize(applicationContext, com.google.android.gms.maps.MapsInitializer.Renderer.LATEST, null)
                binding.mapView.getMapAsync { googleMap ->
                    googleMap.uiSettings.isMapToolbarEnabled = false
                    googleMap.uiSettings.isZoomControlsEnabled = false
                    googleMap.uiSettings.isScrollGesturesEnabled = false
                    googleMap.uiSettings.isZoomGesturesEnabled = false
                    googleMap.uiSettings.isRotateGesturesEnabled = false

                    val target = if (lat != 0.0 && lng != 0.0) {
                        LatLng(lat, lng)
                    } else {
                        LatLng(3.1833, 96.65)
                    }
                    googleMap.addMarker(MarkerOptions().position(target).title(service.name))
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(target, 15f))
                }
            } catch (_: Exception) {
                binding.cardMapPreview.visibility = View.GONE
            }

            binding.cardMapPreview.setOnClickListener { openLocationInMaps() }
            binding.mapOverlay.setOnClickListener { openLocationInMaps() }
        }

        binding.tvDescription.text = service.description.ifBlank { "-" }
        binding.tvCancellationPolicy.text = service.cancellationPolicy.ifBlank {
            getString(R.string.default_cancellation_policy)
        }

        if (service.specifications.isNotBlank()) {
            binding.cardSpecs.visibility = View.VISIBLE
            binding.tvSpecifications.text = service.specifications
        } else {
            binding.cardSpecs.visibility = View.GONE
        }

        if (service.inclusions.isNotBlank()) {
            binding.cardInclusions.visibility = View.VISIBLE
            binding.tvInclusions.text = service.inclusions
        } else {
            binding.cardInclusions.visibility = View.GONE
        }

        if (service.exclusions.isNotBlank()) {
            binding.cardExclusions.visibility = View.VISIBLE
            binding.tvExclusions.text = service.exclusions
        } else {
            binding.cardExclusions.visibility = View.GONE
        }

        if (service.bonusInfo.isNotBlank()) {
            binding.cardBonus.visibility = View.VISIBLE
            binding.tvBonus.text = service.bonusInfo
        } else {
            binding.cardBonus.visibility = View.GONE
        }

        Glide.with(this)
            .load(service.imageUrl.ifBlank { null })
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .centerCrop()
            .into(binding.ivHero)

        val isOwner = currentUid.isNotBlank() && currentUid == service.vendorId
        binding.btnBookNow.setText(if (isOwner) R.string.catalog_edit_own else R.string.book_now)
        binding.btnBookNow.isEnabled = currentUid.isNotBlank()
        binding.btnRequestQuotation.visibility = if (isOwner) View.GONE else View.VISIBLE

        if (service.storeId.isNotBlank() && loadedStoreContextId != service.storeId) {
            loadedStoreContextId = service.storeId
            marketplaceViewModel.loadStoreDetail(service.storeId)
            marketplaceViewModel.loadStorePortfolios(service.storeId)
            marketplaceViewModel.loadStoreReviews(service.storeId)
            serviceViewModel.loadServicesByStore(service.storeId, includeInactive = false)
        } else if (service.storeId.isBlank()) {
            binding.btnViewStore.visibility = View.GONE
        }
    }

    private fun bindStoreInfo(store: Store) {
        currentStore = store
        binding.tvVendorName.text = store.name
        binding.btnViewStore.visibility = View.VISIBLE

        val sinceLabel = if (store.establishedYear > 0) {
            getString(R.string.store_since_format, store.establishedYear)
        } else null
        binding.tvStoreSubmeta.text = listOfNotNull(
            store.category.takeIf { it.isNotBlank() },
            store.city.ifBlank { store.address }.takeIf { it.isNotBlank() },
            sinceLabel
        ).joinToString(" • ")

        if (store.tagline.isNotBlank()) {
            binding.tvStoreTagline.text = store.tagline
            binding.tvStoreTagline.visibility = View.VISIBLE
        } else {
            binding.tvStoreTagline.visibility = View.GONE
        }

        if (store.reviewCount > 0) {
            val badge = getString(R.string.review_rating_badge, store.ratingAvg, store.reviewCount)
            binding.tvHeroRatingBadge.text = badge
            binding.tvHeroRatingBadge.visibility = View.VISIBLE
            binding.tvStoreRatingPill.text = String.format(Locale.US, "★ %.1f", store.ratingAvg)
            binding.tvStoreRatingPill.visibility = View.VISIBLE
        } else {
            binding.tvHeroRatingBadge.visibility = View.GONE
            binding.tvStoreRatingPill.visibility = View.GONE
        }

        binding.tvBankTrustNote.text = if (store.bankName.isNotBlank() && store.bankAccountHolder.isNotBlank()) {
            getString(R.string.catalog_direct_bank_trust, store.bankName, store.bankAccountHolder)
        } else {
            getString(R.string.catalog_direct_bank_generic)
        }

        if (store.serviceArea.isNotBlank()) {
            binding.tvServiceArea.text = getString(R.string.catalog_service_area_prefix, store.serviceArea)
            binding.tvServiceArea.visibility = View.VISIBLE
        } else {
            binding.tvServiceArea.visibility = View.GONE
        }

        val isOwner = currentUid.isNotBlank() && currentUid == store.ownerId
        binding.btnWhatsappStore.visibility =
            if (!isOwner && store.effectiveWhatsapp().isNotBlank()) View.VISIBLE else View.GONE

        Glide.with(this)
            .load(store.logoUrl.ifBlank { null })
            .placeholder(R.drawable.img_launcher_monogram)
            .error(R.drawable.img_launcher_monogram)
            .centerCrop()
            .into(binding.ivStoreLogo)
    }

    private fun bindReviewsPreview(reviews: List<Review>) {
        binding.sectionReviews.visibility = if (reviews.isNotEmpty()) View.VISIBLE else View.GONE
        binding.containerReviews.removeAllViews()
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id"))
        reviews.take(3).forEach { review ->
            val card = ItemReviewCardBinding.inflate(layoutInflater, binding.containerReviews, false)
            card.tvReviewerName.text = review.clientName.ifBlank { getString(R.string.client_fallback) }
            card.tvReviewRating.text = getString(R.string.review_stars_format, review.rating)
            card.tvReviewDate.text = if (review.createdAt > 0L) dateFmt.format(Date(review.createdAt)) else ""
            card.tvReviewComment.text = review.comment
            card.tvReviewComment.visibility = if (review.comment.isNotBlank()) View.VISIBLE else View.GONE
            binding.containerReviews.addView(card.root)
        }
    }

    private fun showFullscreenImage(imageUrl: String, caption: String) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val previewBinding = DialogImagePreviewBinding.inflate(layoutInflater)
        dialog.setContentView(previewBinding.root)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )

        Glide.with(this)
            .load(imageUrl.ifBlank { null })
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .fitCenter()
            .into(previewBinding.ivFullscreenPreview)

        if (caption.isNotBlank()) {
            previewBinding.tvFullscreenCaption.text = caption
            previewBinding.tvFullscreenCaption.visibility = View.VISIBLE
        } else {
            previewBinding.tvFullscreenCaption.visibility = View.GONE
        }

        previewBinding.btnClosePreview.setOnClickListener { dialog.dismiss() }
        previewBinding.ivFullscreenPreview.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun updateFavoriteIcon() {
        binding.btnFavorite.setImageResource(if (isSaved) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
        binding.btnFavorite.setColorFilter(
            ContextCompat.getColor(this, if (isSaved) R.color.status_rejected else R.color.white)
        )
    }

    private fun toggleFavorite() {
        val service = currentService ?: return
        val uid = authViewModel.getCurrentUser()?.uid ?: return
        marketplaceViewModel.toggleFavorite(
            FavoriteItem(
                userId = uid,
                targetType = FavoriteItem.TYPE_SERVICE,
                targetId = service.serviceId,
                storeId = service.storeId,
                title = service.name,
                subtitle = service.storeName.ifBlank { service.vendorName.ifBlank { service.location } },
                imageUrl = service.imageUrl,
                price = service.price
            )
        )
    }

    private fun shareService() {
        val service = currentService ?: return
        val storeOrVendor = currentStore?.name?.ifBlank { null } ?: service.storeName.ifBlank { service.vendorName }
        val shareText = "${service.name} — ${CurrencyUtils.formatRupiah(service.price)}\n$storeOrVendor • ${service.location}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share)))
    }

    private fun openLocationInMaps() {
        val location = currentService?.location?.trim().orEmpty()
        if (location.isBlank()) return
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(location)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, uri)
        try {
            startActivity(mapIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(location)}")
            )
            try {
                startActivity(webIntent)
            } catch (_: Exception) {
                Snackbar.make(binding.root, R.string.maps_unavailable, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun openWhatsappInquiry() {
        val store = currentStore ?: return
        val service = currentService ?: return
        val raw = store.effectiveWhatsapp().trim()
        if (raw.isBlank()) return
        val digits = raw.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("62") -> digits
            else -> digits
        }
        if (normalized.isBlank()) return
        val greeting = getString(R.string.catalog_whatsapp_greeting, store.name, service.name)
        val url = "https://wa.me/$normalized?text=${Uri.encode(greeting)}"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.error_occurred, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openStoreProfile() {
        val storeId = currentService?.storeId.orEmpty()
        if (storeId.isBlank()) return
        val intent = Intent(this, VendorDetailActivity::class.java)
        intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, storeId)
        startActivity(intent)
    }

    private fun openEditCatalog(service: Service) {
        val intent = Intent(this, AddEditServiceActivity::class.java).apply {
            putExtra(AddEditServiceActivity.EXTRA_SERVICE_ID, service.serviceId)
            putExtra(AddEditServiceActivity.EXTRA_STORE_ID, service.storeId)
        }
        startActivity(intent)
    }

    private fun openBooking(service: Service) {
        val intent = Intent(this, BookingActivity::class.java).apply {
            putExtra(BookingActivity.EXTRA_SERVICE_ID, service.serviceId)
            putExtra(BookingActivity.EXTRA_SERVICE_NAME, service.name)
            putExtra(BookingActivity.EXTRA_SERVICE_PRICE, service.price)
            putExtra(BookingActivity.EXTRA_VENDOR_ID, service.vendorId)
            putExtra(BookingActivity.EXTRA_STORE_ID, service.storeId)
            putExtra(BookingActivity.EXTRA_STORE_NAME, currentStore?.name?.ifBlank { null } ?: service.storeName.ifBlank { service.vendorName })
            putExtra(BookingActivity.EXTRA_DP_PERCENT, if (service.dpPercent in 1..100) service.dpPercent else Constants.DEFAULT_DP_PERCENT)
        }
        startActivity(intent)
    }

    private fun showRequestQuotationDialog() {
        val service = currentService ?: return
        val dialog = MaterialAlertDialogBuilder(this)
        val dialogBinding = DialogRequestQuotationBinding.inflate(layoutInflater)
        dialog.setView(dialogBinding.root)

        val storeTitle = currentStore?.name?.ifBlank { null }
            ?: service.storeName.ifBlank {
                service.vendorName.ifBlank { getString(R.string.vendor_fallback) }
            }
        dialogBinding.tvSubtitle.text = "${service.name} • $storeTitle"

        if (service.location.isNotBlank()) {
            dialogBinding.etEventLocation.setText(service.location)
        }
        if (service.price > 0.0) {
            dialogBinding.etBudget.setText(service.price.toLong().toString())
        }

        val cal = Calendar.getInstance()
        val dateListener = {
            val d = DatePickerDialog(
                this,
                { _, year, month, day ->
                    cal.set(year, month, day)
                    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    dialogBinding.etEventDate.setText(fmt)
                    dialogBinding.tilEventDate.error = null
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
            d.datePicker.minDate = System.currentTimeMillis()
            d.show()
        }
        dialogBinding.etEventDate.setOnClickListener { dateListener() }
        dialogBinding.tilEventDate.setEndIconOnClickListener { dateListener() }

        val alertDialog = dialog.create()

        dialogBinding.btnSubmitRequest.setOnClickListener {
            val date = dialogBinding.etEventDate.text?.toString()?.trim().orEmpty()
            val location = dialogBinding.etEventLocation.text?.toString()?.trim().orEmpty()
            val guests = dialogBinding.etGuests.text?.toString()?.toIntOrNull() ?: 0
            val budget = dialogBinding.etBudget.text?.toString()?.toDoubleOrNull() ?: 0.0
            val requirements = dialogBinding.etRequirements.text?.toString()?.trim().orEmpty()

            val validation = QuotationValidator.validateRequest(
                clientId = currentUid,
                vendorId = service.vendorId,
                storeId = service.storeId,
                eventDate = date,
                eventLocation = location,
                guestEstimate = guests,
                budgetEstimate = budget,
                requirements = requirements
            )
            if (!validation.isValid) {
                Snackbar.make(dialogBinding.root, validation.errorMessage.orEmpty(), Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = authViewModel.getCurrentUser()
            val quote = VendorQuotation(
                clientId = currentUid,
                clientName = user?.displayName?.ifBlank { getString(R.string.client_fallback) } ?: getString(R.string.client_fallback),
                vendorId = service.vendorId,
                storeId = service.storeId,
                storeName = storeTitle,
                serviceId = service.serviceId,
                serviceName = service.name,
                eventDate = date,
                eventLocation = location,
                guestEstimate = guests,
                budgetEstimate = budget,
                clientRequirements = requirements
            )
            quotationViewModel.requestQuotation(quote)
            alertDialog.dismiss()
        }

        alertDialog.show()
    }

    private fun showError(message: String) {
        binding.scrollContent.visibility = View.GONE
        binding.bottomBookingBar.visibility = View.GONE
        binding.errorState.root.visibility = View.VISIBLE
        binding.errorState.tvErrorMessage.text = message
    }

    companion object {
        const val EXTRA_SERVICE_ID = "extra_service_id"
    }
}