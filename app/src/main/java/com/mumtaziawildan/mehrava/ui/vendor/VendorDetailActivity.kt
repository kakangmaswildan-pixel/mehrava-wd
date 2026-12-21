package com.mumtaziawildan.mehrava.ui.vendor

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
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.databinding.ActivityVendorDetailBinding
import com.mumtaziawildan.mehrava.databinding.DialogImagePreviewBinding
import com.mumtaziawildan.mehrava.databinding.DialogRequestQuotationBinding
import com.mumtaziawildan.mehrava.databinding.ItemReviewCardBinding
import com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity
import com.mumtaziawildan.mehrava.ui.service.AddEditServiceActivity
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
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

class VendorDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVendorDetailBinding
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(this) }
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private val quotationViewModel: QuotationViewModel by viewModels { ViewModelFactory(this) }

    private var storeId: String = ""
    private var currentUid: String = ""
    private var currentStore: Store? = null
    private var isSaved: Boolean = false
    private var activeTab: Int = TAB_OVERVIEW
    private var hasPausedOnce: Boolean = false
    private var hasServices: Boolean = false
    private var hasPortfolios: Boolean = false
    private var hasReviews: Boolean = false
    private var catalogCount: Int = 0
    private lateinit var serviceAdapter: ServiceAdapter
    private lateinit var portfolioAdapter: PortfolioAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val authUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        currentUid = authUser.uid

        enableEdgeToEdge()
        binding = ActivityVendorDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.applyTopInset(binding.topOverlayBar)
        EdgeToEdgeHelper.applyBottomNavInset(binding.bottomVendorBar)

        storeId = intent.getStringExtra(EXTRA_STORE_ID).orEmpty()
        activeTab = intent.getIntExtra(EXTRA_INITIAL_TAB, TAB_OVERVIEW).coerceIn(TAB_OVERVIEW, TAB_REVIEWS)

        binding.btnBack.setOnClickListener { finish() }

        if (storeId.isBlank()) {
            showError(getString(R.string.invalid_store_id))
            return
        }

        serviceAdapter = ServiceAdapter(
            isVendorMode = false,
            onItemClick = { svc ->
                startActivity(
                    Intent(this, ServiceDetailActivity::class.java)
                        .putExtra(ServiceDetailActivity.EXTRA_SERVICE_ID, svc.serviceId)
                )
            }
        )
        binding.rvStoreServices.layoutManager = GridLayoutManager(this, 2)
        binding.rvStoreServices.adapter = serviceAdapter

        portfolioAdapter = PortfolioAdapter(
            isDeleteMode = false,
            onItemClick = { item ->
                val caption = listOfNotNull(
                    item.caption.takeIf { it.isNotBlank() },
                    item.category.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                showFullscreenImage(item.mediaUrl, caption.ifBlank { currentStore?.name.orEmpty() })
            }
        )
        binding.rvStorePortfolio.layoutManager = GridLayoutManager(this, 2)
        binding.rvStorePortfolio.adapter = portfolioAdapter

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = switchTab(tab.position)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        if (activeTab != TAB_OVERVIEW) {
            binding.tabLayout.getTabAt(activeTab)?.select()
        }

        binding.ivCover.setOnClickListener {
            val s = currentStore ?: return@setOnClickListener
            if (s.coverUrl.isNotBlank()) showFullscreenImage(s.coverUrl, s.name)
        }
        binding.ivLogo.setOnClickListener {
            val s = currentStore ?: return@setOnClickListener
            if (s.logoUrl.isNotBlank()) showFullscreenImage(s.logoUrl, s.name)
        }
        binding.ivPromoBanner.setOnClickListener {
            val s = currentStore ?: return@setOnClickListener
            if (s.promoBannerUrl.isNotBlank()) {
                val caption = s.promoHeadline.ifBlank { s.effectivePromoBadge() }
                showFullscreenImage(s.promoBannerUrl, caption)
            }
        }

        binding.btnEditStore.setOnClickListener { openEditStore() }
        binding.btnFavorite.setOnClickListener { toggleFavorite() }
        binding.btnShare.setOnClickListener { shareStore() }
        binding.btnContact.setOnClickListener { contactVendor() }
        binding.btnWhatsapp.setOnClickListener { openWhatsapp(promoMode = false) }
        binding.btnClaimPromoWa.setOnClickListener { openWhatsapp(promoMode = true) }
        binding.btnRequestQuotation.setOnClickListener { showRequestQuotationDialog() }
        binding.btnInstagram.setOnClickListener { openInstagram() }
        binding.btnTiktok.setOnClickListener { openTiktok() }
        binding.btnFacebook.setOnClickListener { openExternalUrl(currentStore?.facebookUrl) }
        binding.btnWebsite.setOnClickListener { openExternalUrl(currentStore?.websiteUrl) }
        binding.btnEmail.setOnClickListener { openEmail() }

        binding.btnAddCatalogInStore.setOnClickListener {
            startActivity(
                Intent(this, AddEditServiceActivity::class.java)
                    .putExtra(AddEditServiceActivity.EXTRA_STORE_ID, storeId)
            )
        }
        binding.btnManageGalleryInStore.setOnClickListener {
            ThemePreferenceManager.setActiveStoreId(this, storeId)
            startActivity(Intent(this, PortfolioManageActivity::class.java))
        }

        binding.btnBottomCatalog.setOnClickListener {
            binding.tabLayout.getTabAt(TAB_CATALOG)?.select()
            binding.scrollContent.post {
                binding.scrollContent.smoothScrollTo(0, binding.tabLayout.top)
            }
        }
        binding.btnBottomWhatsapp.setOnClickListener {
            val s = currentStore ?: return@setOnClickListener
            if (s.ownerId == currentUid) {
                openEditStore()
            } else {
                openWhatsapp(promoMode = false)
            }
        }

        binding.errorState.btnRetry.setOnClickListener { marketplaceViewModel.loadStoreDetail(storeId) }

        observeData()
        marketplaceViewModel.loadStoreDetail(storeId)
        serviceViewModel.loadServicesByStore(storeId, includeInactive = false)
        marketplaceViewModel.loadStorePortfolios(storeId)
        marketplaceViewModel.loadStoreReviews(storeId)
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
        if (hasPausedOnce && storeId.isNotBlank()) {
            marketplaceViewModel.loadStoreDetail(storeId)
            val isOwner = currentStore?.ownerId == currentUid
            serviceViewModel.loadServicesByStore(storeId, includeInactive = isOwner)
            marketplaceViewModel.loadStorePortfolios(storeId)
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

    private fun switchTab(pos: Int) {
        activeTab = pos
        val isOwner = currentStore?.ownerId == currentUid
        binding.sectionOverview.visibility = if (pos == TAB_OVERVIEW) View.VISIBLE else View.GONE

        binding.btnAddCatalogInStore.visibility = if (pos == TAB_CATALOG && isOwner) View.VISIBLE else View.GONE
        binding.rvStoreServices.visibility = if (pos == TAB_CATALOG && hasServices) View.VISIBLE else View.GONE
        binding.tvServicesEmpty.visibility = if (pos == TAB_CATALOG && !hasServices) View.VISIBLE else View.GONE

        binding.btnManageGalleryInStore.visibility = if (pos == TAB_GALLERY && isOwner) View.VISIBLE else View.GONE
        binding.rvStorePortfolio.visibility = if (pos == TAB_GALLERY && hasPortfolios) View.VISIBLE else View.GONE
        binding.tvPortfolioEmpty.visibility = if (pos == TAB_GALLERY && !hasPortfolios) View.VISIBLE else View.GONE

        binding.containerReviews.visibility = if (pos == TAB_REVIEWS && hasReviews) View.VISIBLE else View.GONE
        binding.tvReviewsEmpty.visibility = if (pos == TAB_REVIEWS && !hasReviews) View.VISIBLE else View.GONE
    }

    private fun observeData() {
        marketplaceViewModel.storeDetail.observe(this) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.scrollContent.visibility = View.VISIBLE
                    bindStore(res.data)
                    if (res.data.ownerId == currentUid) {
                        serviceViewModel.loadServicesByStore(storeId, includeInactive = true)
                    }
                    switchTab(activeTab)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    showError(res.message)
                }
            }
        }

        serviceViewModel.storeServices.observe(this) { res ->
            if (res is Resource.Success) {
                hasServices = res.data.isNotEmpty()
                catalogCount = res.data.size
                binding.tvStatCatalog.text = catalogCount.toString()
                serviceAdapter.submitList(res.data)
                if (activeTab == TAB_CATALOG) switchTab(TAB_CATALOG)
            }
        }

        marketplaceViewModel.portfolios.observe(this) { res ->
            if (res is Resource.Success) {
                hasPortfolios = res.data.isNotEmpty()
                portfolioAdapter.submitList(res.data)
                if (activeTab == TAB_GALLERY) switchTab(TAB_GALLERY)
            }
        }

        marketplaceViewModel.reviews.observe(this) { res ->
            if (res is Resource.Success) {
                bindReviews(res.data)
            }
        }

        marketplaceViewModel.favorites.observe(this) { res ->
            if (res is Resource.Success) {
                isSaved = res.data.any { it.targetType == FavoriteItem.TYPE_STORE && it.targetId == storeId }
                updateFavoriteIcon()
            }
        }

        marketplaceViewModel.favoriteToggleEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            if (res is Resource.Success) {
                isSaved = res.data
                updateFavoriteIcon()
                Snackbar.make(binding.root, if (isSaved) R.string.saved_added else R.string.saved_removed, Snackbar.LENGTH_SHORT).show()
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

    private fun bindStore(store: Store) {
        currentStore = store
        val isOwner = store.ownerId == currentUid

        binding.btnEditStore.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.btnFavorite.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.btnRequestQuotation.visibility = if (isOwner) View.GONE else View.VISIBLE

        binding.tvStoreName.text = store.name
        val ratingLabel = if (store.reviewCount > 0) {
            getString(R.string.review_rating_badge, store.ratingAvg, store.reviewCount)
        } else null
        binding.tvStoreMeta.text = listOfNotNull(
            store.category.takeIf { it.isNotBlank() },
            store.city.ifBlank { store.address }.takeIf { it.isNotBlank() },
            ratingLabel
        ).joinToString(" • ")

        if (store.tagline.isNotBlank()) {
            binding.tvStoreTagline.text = store.tagline
            binding.tvStoreTagline.visibility = View.VISIBLE
        } else {
            binding.tvStoreTagline.visibility = View.GONE
        }

        // Promo Banner Card
        if (store.hasPromo()) {
            binding.cardPromoBanner.visibility = View.VISIBLE
            val badgeText = store.effectivePromoBadge()
            val hasImg = store.promoBannerUrl.isNotBlank()
            if (hasImg) {
                binding.framePromoImage.visibility = View.VISIBLE
                binding.tvPromoBadgeOverlay.text = badgeText
                binding.tvPromoBadgeInline.visibility = View.GONE
                Glide.with(this)
                    .load(store.promoBannerUrl)
                    .placeholder(R.drawable.img_hero_wedding)
                    .centerCrop()
                    .into(binding.ivPromoBanner)
            } else {
                binding.framePromoImage.visibility = View.GONE
                binding.tvPromoBadgeInline.visibility = View.VISIBLE
                binding.tvPromoBadgeInline.text = badgeText
            }
            binding.tvPromoHeadline.text = store.promoHeadline.ifBlank {
                getString(R.string.vendor_promo_default_headline)
            }
            if (store.promoDescription.isNotBlank()) {
                binding.tvPromoDescription.visibility = View.VISIBLE
                binding.tvPromoDescription.text = store.promoDescription
            } else {
                binding.tvPromoDescription.visibility = View.GONE
            }
            binding.btnClaimPromoWa.visibility = if (store.effectiveWhatsapp().isNotBlank() && !isOwner) {
                View.VISIBLE
            } else {
                View.GONE
            }
        } else {
            binding.cardPromoBanner.visibility = View.GONE
        }

        // Stats Strip
        binding.tvStatRating.text = if (store.reviewCount > 0) {
            String.format(Locale.US, "★ %.1f", store.ratingAvg)
        } else {
            "Baru"
        }
        binding.tvStatCompleted.text = store.completedBookingCount.toString()
        binding.tvStatCatalog.text = catalogCount.toString()
        binding.tvStatSince.text = if (store.establishedYear > 0) store.establishedYear.toString() else "-"

        // Vendor Profile & Facilities
        val hasOwner = store.ownerName.isNotBlank()
        val hasExp = store.yearsExperience > 0
        if (hasOwner || hasExp) {
            binding.rowOwnerExperience.visibility = View.VISIBLE
            binding.tvOwnerInfo.text = if (hasOwner) {
                getString(R.string.vendor_owner_prefix, store.ownerName)
            } else {
                ""
            }
            binding.tvOwnerInfo.visibility = if (hasOwner) View.VISIBLE else View.GONE
            if (hasExp) {
                binding.tvExperienceBadge.visibility = View.VISIBLE
                binding.tvExperienceBadge.text = getString(R.string.vendor_experience_badge, store.yearsExperience)
            } else {
                binding.tvExperienceBadge.visibility = View.GONE
            }
        } else {
            binding.rowOwnerExperience.visibility = View.GONE
        }

        binding.tvDescription.text = store.description.ifBlank { "-" }
        if (store.facilitiesHighlights.isNotBlank()) {
            binding.tvFacilitiesLabel.visibility = View.VISIBLE
            binding.tvFacilities.visibility = View.VISIBLE
            binding.tvFacilities.text = store.facilitiesHighlights
        } else {
            binding.tvFacilitiesLabel.visibility = View.GONE
            binding.tvFacilities.visibility = View.GONE
        }

        binding.tvHours.text = store.operatingHours.ifBlank { "-" }
        val leadDays = store.minBookingLeadDays.coerceAtLeast(1)
        binding.tvMinLeadTime.text = getString(R.string.store_lead_time_format, leadDays)

        // Location
        binding.tvAddress.text = store.address.ifBlank { store.city.ifBlank { "-" } }
        val hasStoreLocation = binding.tvAddress.text.toString() != "-" || (store.latitude != 0.0 && store.longitude != 0.0)
        binding.cardMapPreview.visibility = if (hasStoreLocation) View.VISIBLE else View.GONE
        if (hasStoreLocation) {
            val lat = store.latitude
            val lng = store.longitude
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
                    googleMap.addMarker(MarkerOptions().position(target).title(store.name))
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(target, 15f))
                }
            } catch (_: Exception) {
                binding.cardMapPreview.visibility = View.GONE
            }

            binding.cardMapPreview.setOnClickListener { openMaps() }
            binding.mapOverlay.setOnClickListener { openMaps() }
        }
        if (store.serviceArea.isNotBlank()) {
            binding.tvServiceAreaRow.visibility = View.VISIBLE
            binding.tvServiceArea.text = store.serviceArea
        } else {
            binding.tvServiceAreaRow.visibility = View.GONE
        }

        // CS WhatsApp & Social Media
        val hasWa = store.effectiveWhatsapp().isNotBlank()
        binding.cardCsWhatsapp.visibility = if (hasWa) View.VISIBLE else View.GONE

        var socialCount = 0
        if (store.instagramHandle.isNotBlank()) {
            socialCount++
            binding.btnInstagram.visibility = View.VISIBLE
            val handle = store.instagramHandle.trim().let { if (it.startsWith("@")) it else "@$it" }
            binding.btnInstagram.text = "${getString(R.string.vendor_instagram_label)} • $handle"
        } else {
            binding.btnInstagram.visibility = View.GONE
        }

        if (store.tiktokHandle.isNotBlank()) {
            socialCount++
            binding.btnTiktok.visibility = View.VISIBLE
            val handle = store.tiktokHandle.trim().let { if (it.startsWith("@")) it else "@$it" }
            binding.btnTiktok.text = "${getString(R.string.vendor_tiktok_label)} • $handle"
        } else {
            binding.btnTiktok.visibility = View.GONE
        }

        if (store.facebookUrl.isNotBlank()) {
            socialCount++
            binding.btnFacebook.visibility = View.VISIBLE
            binding.btnFacebook.text = "${getString(R.string.vendor_facebook_label)} • ${store.facebookUrl.trim()}"
        } else {
            binding.btnFacebook.visibility = View.GONE
        }

        if (store.websiteUrl.isNotBlank()) {
            socialCount++
            binding.btnWebsite.visibility = View.VISIBLE
            binding.btnWebsite.text = "${getString(R.string.vendor_website_label)} • ${store.websiteUrl.trim()}"
        } else {
            binding.btnWebsite.visibility = View.GONE
        }

        if (store.email.isNotBlank()) {
            socialCount++
            binding.btnEmail.visibility = View.VISIBLE
            binding.btnEmail.text = "${getString(R.string.vendor_email_label)} • ${store.email.trim()}"
        } else {
            binding.btnEmail.visibility = View.GONE
        }

        if (store.contactPhone.isNotBlank()) {
            socialCount++
            binding.btnContact.visibility = View.VISIBLE
            binding.btnContact.text = "${getString(R.string.vendor_phone_label)} • ${store.contactPhone.trim()}"
        } else {
            binding.btnContact.visibility = View.GONE
        }

        binding.tvNoSocialHint.visibility = if (!hasWa && socialCount == 0) View.VISIBLE else View.GONE

        if (store.bankName.isNotBlank() && store.bankAccountHolder.isNotBlank()) {
            binding.tvVerifiedBankBadge.visibility = View.VISIBLE
            binding.tvVerifiedBankBadge.text = getString(
                R.string.store_verified_bank_badge,
                store.bankName,
                store.bankAccountHolder
            )
        } else {
            binding.tvVerifiedBankBadge.visibility = View.GONE
        }

        // Sticky Bottom Bar
        if (isOwner) {
            binding.bottomVendorBar.visibility = View.VISIBLE
            binding.btnBottomCatalog.setText(R.string.vendor_tab_catalog)
            binding.btnBottomWhatsapp.setText(R.string.vendor_edit_store_cta)
            binding.btnBottomWhatsapp.setIconResource(R.drawable.ic_edit)
        } else {
            binding.bottomVendorBar.visibility = View.VISIBLE
            binding.btnBottomCatalog.setText(R.string.vendor_view_catalog_cta)
            binding.btnBottomWhatsapp.setText(R.string.vendor_cs_whatsapp_cta)
            binding.btnBottomWhatsapp.setIconResource(R.drawable.ic_chat)
            binding.btnBottomWhatsapp.visibility = if (hasWa) View.VISIBLE else View.GONE
        }

        Glide.with(this).load(store.coverUrl.ifBlank { null })
            .placeholder(R.drawable.img_hero_wedding).error(R.drawable.img_hero_wedding)
            .centerCrop().into(binding.ivCover)
        Glide.with(this).load(store.logoUrl.ifBlank { null })
            .placeholder(R.drawable.img_launcher_monogram).error(R.drawable.img_launcher_monogram)
            .centerCrop().into(binding.ivLogo)
    }

    private fun bindReviews(reviews: List<Review>) {
        hasReviews = reviews.isNotEmpty()
        binding.containerReviews.removeAllViews()
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id"))
        reviews.forEach { review ->
            val card = ItemReviewCardBinding.inflate(layoutInflater, binding.containerReviews, false)
            card.tvReviewerName.text = review.clientName.ifBlank { getString(R.string.client_fallback) }
            card.tvReviewRating.text = getString(R.string.review_stars_format, review.rating)
            card.tvReviewDate.text = if (review.createdAt > 0L) dateFmt.format(Date(review.createdAt)) else ""
            card.tvReviewComment.text = review.comment
            card.tvReviewComment.visibility = if (review.comment.isNotBlank()) View.VISIBLE else View.GONE
            binding.containerReviews.addView(card.root)
        }
        if (activeTab == TAB_REVIEWS) switchTab(TAB_REVIEWS)
    }

    private fun openEditStore() {
        startActivity(
            Intent(this, StoreFormActivity::class.java)
                .putExtra(StoreFormActivity.EXTRA_STORE_ID, storeId)
        )
    }

    private fun showFullscreenImage(url: String, caption: String) {
        if (url.isBlank()) return
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val previewBinding = DialogImagePreviewBinding.inflate(layoutInflater)
        dialog.setContentView(previewBinding.root)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        Glide.with(this)
            .load(url)
            .placeholder(R.drawable.img_hero_wedding)
            .error(R.drawable.img_hero_wedding)
            .fitCenter()
            .into(previewBinding.ivFullscreenPreview)
        if (caption.isNotBlank()) {
            previewBinding.tvFullscreenCaption.text = caption
            previewBinding.tvFullscreenCaption.visibility = View.VISIBLE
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
        val store = currentStore ?: return
        val uid = authViewModel.getCurrentUser()?.uid ?: return
        marketplaceViewModel.toggleFavorite(
            FavoriteItem(
                userId = uid,
                targetType = FavoriteItem.TYPE_STORE,
                targetId = store.storeId,
                storeId = store.storeId,
                title = store.name,
                subtitle = "${store.category} • ${store.city.ifBlank { store.address }}",
                imageUrl = store.coverUrl.ifBlank { store.logoUrl }
            )
        )
    }

    private fun shareStore() {
        val store = currentStore ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${store.name} (${store.category}) — ${store.address}")
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share)))
    }

    private fun openMaps() {
        val addr = currentStore?.address?.ifBlank { currentStore?.city }.orEmpty()
        if (addr.isBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(addr)}")))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.maps_unavailable, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openWhatsapp(promoMode: Boolean) {
        val store = currentStore ?: return
        val raw = store.effectiveWhatsapp().trim()
        if (raw.isBlank()) return
        val digits = raw.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("62") -> digits
            else -> digits
        }
        if (normalized.isBlank()) return

        val message = if (promoMode) {
            getString(
                R.string.promo_wa_greeting,
                store.name,
                store.promoHeadline.ifBlank { store.effectivePromoBadge() }
            )
        } else {
            getString(R.string.cs_wa_greeting, store.name)
        }

        try {
            val uri = Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.error_occurred, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openInstagram() {
        val raw = currentStore?.instagramHandle?.trim().orEmpty()
        if (raw.isBlank()) return
        val url = if (raw.startsWith("http://") || raw.startsWith("https://")) {
            raw
        } else {
            "https://instagram.com/${raw.removePrefix("@")}"
        }
        openExternalUrl(url)
    }

    private fun openTiktok() {
        val raw = currentStore?.tiktokHandle?.trim().orEmpty()
        if (raw.isBlank()) return
        val url = if (raw.startsWith("http://") || raw.startsWith("https://")) {
            raw
        } else {
            "https://www.tiktok.com/@${raw.removePrefix("@")}"
        }
        openExternalUrl(url)
    }

    private fun openExternalUrl(rawUrl: String?) {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isBlank()) return
        val url = if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "https://$clean"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.error_occurred, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openEmail() {
        val email = currentStore?.email?.trim().orEmpty()
        if (email.isBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.error_occurred, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun contactVendor() {
        val phone = currentStore?.contactPhone?.trim().orEmpty()
        if (phone.isBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        } catch (_: Exception) {
            Snackbar.make(binding.root, R.string.error_occurred, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showRequestQuotationDialog() {
        val store = currentStore ?: return
        val dialog = MaterialAlertDialogBuilder(this)
        val dialogBinding = DialogRequestQuotationBinding.inflate(layoutInflater)
        dialog.setView(dialogBinding.root)
        dialogBinding.tvSubtitle.text = getString(R.string.vendor_by, store.name)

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
                vendorId = store.ownerId,
                storeId = store.storeId,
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
                vendorId = store.ownerId,
                storeId = store.storeId,
                storeName = store.name,
                serviceId = "",
                serviceName = "",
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
        binding.bottomVendorBar.visibility = View.GONE
        binding.errorState.root.visibility = View.VISIBLE
        binding.errorState.tvErrorMessage.text = message
    }

    companion object {
        const val EXTRA_STORE_ID = "extra_store_id"
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        const val TAB_OVERVIEW = 0
        const val TAB_CATALOG = 1
        const val TAB_GALLERY = 2
        const val TAB_REVIEWS = 3
    }
}
