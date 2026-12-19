package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.DialogExploreFilterBinding
import com.mumtaziawildan.mehrava.databinding.FragmentExploreBinding
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.ui.vendor.StoreAdapter
import com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.ServiceFilterUtils
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val serviceViewModel: ServiceViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var serviceAdapter: ServiceAdapter
    private lateinit var storeAdapter: StoreAdapter

    private var allServices: List<Service> = emptyList()
    private var allStores: List<Store> = emptyList()
    private var exploreMode: String = MODE_SERVICES
    private var selectedCategory: String = ""
    private var currentQuery: String = ""
    private var locationFilter: ServiceFilterUtils.LocationFilter = ServiceFilterUtils.LocationFilter.ALL
    private var priceFilter: ServiceFilterUtils.PriceFilter = ServiceFilterUtils.PriceFilter.ALL
    private var ratingFilter: ServiceFilterUtils.RatingFilter = ServiceFilterUtils.RatingFilter.ALL
    private var sortOption: ServiceFilterUtils.SortOption = ServiceFilterUtils.SortOption.LATEST
    private var isListMode: Boolean = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        exploreMode = savedInstanceState?.getString(KEY_MODE)
            ?: arguments?.getString(ARG_MODE)
            ?: MODE_SERVICES
        selectedCategory = savedInstanceState?.getString(KEY_CATEGORY)
            ?: arguments?.getString(ARG_CATEGORY).orEmpty()
        currentQuery = savedInstanceState?.getString(KEY_QUERY)
            ?: arguments?.getString(ARG_QUERY).orEmpty()
        isListMode = savedInstanceState?.getBoolean(KEY_LIST_MODE) ?: false
        savedInstanceState?.getString(KEY_LOCATION_FILTER)?.let { saved ->
            locationFilter = runCatching { ServiceFilterUtils.LocationFilter.valueOf(saved) }
                .getOrDefault(ServiceFilterUtils.LocationFilter.ALL)
        }
        savedInstanceState?.getString(KEY_PRICE_FILTER)?.let { saved ->
            priceFilter = runCatching { ServiceFilterUtils.PriceFilter.valueOf(saved) }
                .getOrDefault(ServiceFilterUtils.PriceFilter.ALL)
        }
        savedInstanceState?.getString(KEY_RATING_FILTER)?.let { saved ->
            ratingFilter = runCatching { ServiceFilterUtils.RatingFilter.valueOf(saved) }
                .getOrDefault(ServiceFilterUtils.RatingFilter.ALL)
        }
        savedInstanceState?.getString(KEY_SORT_OPTION)?.let { saved ->
            sortOption = runCatching { ServiceFilterUtils.SortOption.valueOf(saved) }
                .getOrDefault(ServiceFilterUtils.SortOption.LATEST)
        }

        setupControls()
        observeData()

        if (currentQuery.isNotBlank()) binding.etSearch.setText(currentQuery)
        binding.cgExploreMode.check(
            if (exploreMode == MODE_STORES) R.id.chipModeStores else R.id.chipModeServices
        )
        applyLayoutMode()
        updateFilterBadge()

        serviceViewModel.loadAllServices()
        marketplaceViewModel.loadPublishedStores()
        authViewModel.getCurrentUser()?.uid?.let { uid ->
            if (marketplaceViewModel.favorites.value == null) marketplaceViewModel.loadFavorites(uid)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_MODE, exploreMode)
        outState.putString(KEY_CATEGORY, selectedCategory)
        outState.putString(KEY_QUERY, currentQuery)
        outState.putBoolean(KEY_LIST_MODE, isListMode)
        outState.putString(KEY_LOCATION_FILTER, locationFilter.name)
        outState.putString(KEY_PRICE_FILTER, priceFilter.name)
        outState.putString(KEY_RATING_FILTER, ratingFilter.name)
        outState.putString(KEY_SORT_OPTION, sortOption.name)
    }

    private fun setupControls() {
        serviceAdapter = ServiceAdapter(
            isVendorMode = false,
            onItemClick = { service ->
                val intent = Intent(requireContext(), ServiceDetailActivity::class.java)
                intent.putExtra(ServiceDetailActivity.EXTRA_SERVICE_ID, service.serviceId)
                startActivity(intent)
            },
            onFavoriteClick = { service ->
                val uid = authViewModel.getCurrentUser()?.uid ?: return@ServiceAdapter
                marketplaceViewModel.toggleFavorite(
                    FavoriteItem(
                        userId = uid,
                        targetType = FavoriteItem.TYPE_SERVICE,
                        targetId = service.serviceId,
                        storeId = service.storeId,
                        title = service.name,
                        subtitle = service.vendorName.ifBlank { service.location },
                        imageUrl = service.imageUrl,
                        price = service.price
                    )
                )
            }
        )

        storeAdapter = StoreAdapter(
            showPublishBadge = false,
            cardWidthPx = null,
            onClick = { store ->
                startActivity(
                    Intent(requireContext(), VendorDetailActivity::class.java)
                        .putExtra(VendorDetailActivity.EXTRA_STORE_ID, store.storeId)
                )
            }
        )

        binding.cgExploreMode.setOnCheckedStateChangeListener { _, checkedIds ->
            val nextMode = if (checkedIds.firstOrNull() == R.id.chipModeStores) MODE_STORES else MODE_SERVICES
            if (nextMode != exploreMode) {
                exploreMode = nextMode
                applyLayoutMode()
                applyFilters()
            }
        }

        binding.btnToggleLayout.setOnClickListener {
            isListMode = !isListMode
            applyLayoutMode()
        }

        binding.btnFilter.setOnClickListener { showFilterBottomSheet() }

        binding.btnQuickReset.setOnClickListener {
            resetFilters(clearQuery = false)
        }

        binding.etSearch.doAfterTextChanged { text ->
            currentQuery = text?.toString().orEmpty()
            applyFilters()
        }

        binding.emptyState.btnEmptyAction.setText(R.string.reset_filter)
        binding.emptyState.btnEmptyAction.setOnClickListener {
            resetFilters(clearQuery = true)
        }

        binding.errorState.btnRetry.setOnClickListener {
            if (exploreMode == MODE_STORES) {
                marketplaceViewModel.loadPublishedStores()
            } else {
                serviceViewModel.loadAllServices()
            }
        }
    }

    private fun resetFilters(clearQuery: Boolean) {
        selectedCategory = ""
        locationFilter = ServiceFilterUtils.LocationFilter.ALL
        priceFilter = ServiceFilterUtils.PriceFilter.ALL
        sortOption = ServiceFilterUtils.SortOption.LATEST
        if (clearQuery) {
            currentQuery = ""
            binding.etSearch.setText("")
        }
        applyFilters()
    }

    private fun applyLayoutMode() {
        if (exploreMode == MODE_STORES) {
            binding.btnToggleLayout.visibility = View.GONE
            binding.rvResults.layoutManager = LinearLayoutManager(requireContext())
            binding.rvResults.adapter = storeAdapter
        } else {
            binding.btnToggleLayout.visibility = View.VISIBLE
            serviceAdapter.isListLayout = isListMode
            binding.rvResults.layoutManager = if (isListMode) {
                LinearLayoutManager(requireContext())
            } else {
                GridLayoutManager(requireContext(), 2)
            }
            binding.rvResults.adapter = serviceAdapter
            binding.btnToggleLayout.setImageResource(if (isListMode) R.drawable.ic_grid else R.drawable.ic_list)
            binding.btnToggleLayout.contentDescription = getString(
                if (isListMode) R.string.toggle_view_grid else R.string.toggle_view_list
            )
        }
    }

    private fun showFilterBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = DialogExploreFilterBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.setBackgroundColor(Color.TRANSPARENT)
            bottomSheet?.let { sheet ->
                BottomSheetBehavior.from(sheet).apply {
                    skipCollapsed = true
                    state = BottomSheetBehavior.STATE_EXPANDED
                }
            }
        }

        val allLabel = getString(R.string.cat_all)
        val categories = listOf("" to allLabel) + Constants.CATEGORIES.map { it to it }
        val categoryChipIds = mutableMapOf<Int, String>()
        var allChipId = View.NO_ID
        var selectedChipId = View.NO_ID

        categories.forEach { (value, label) ->
            val chip = layoutInflater.inflate(
                R.layout.item_filter_chip,
                sheetBinding.cgCategory,
                false
            ) as Chip
            val chipId = View.generateViewId()
            chip.id = chipId
            chip.text = label
            categoryChipIds[chipId] = value
            if (value.isEmpty()) allChipId = chipId
            if (value.equals(selectedCategory, ignoreCase = true)) selectedChipId = chipId
            sheetBinding.cgCategory.addView(chip)
        }
        sheetBinding.cgCategory.check(if (selectedChipId != View.NO_ID) selectedChipId else allChipId)

        sheetBinding.cgSort.check(
            when (sortOption) {
                ServiceFilterUtils.SortOption.PRICE_LOW_HIGH -> R.id.chipSortPriceLow
                ServiceFilterUtils.SortOption.PRICE_HIGH_LOW -> R.id.chipSortPriceHigh
                ServiceFilterUtils.SortOption.NAME_ASC -> R.id.chipSortName
                ServiceFilterUtils.SortOption.RATING_HIGH -> R.id.chipSortRatingHigh
                ServiceFilterUtils.SortOption.LATEST -> R.id.chipSortLatest
            }
        )

        sheetBinding.cgRating.check(
            when (ratingFilter) {
                ServiceFilterUtils.RatingFilter.FOUR_PLUS -> R.id.chipRating4Plus
                ServiceFilterUtils.RatingFilter.FOUR_FIVE_PLUS -> R.id.chipRating45Plus
                ServiceFilterUtils.RatingFilter.ALL -> R.id.chipRatingAll
            }
        )

        sheetBinding.cgLocation.check(
            when (locationFilter) {
                ServiceFilterUtils.LocationFilter.BIREUEN -> R.id.chipLocBireuen
                ServiceFilterUtils.LocationFilter.LHOKSEUMAWE -> R.id.chipLocLhokseumawe
                ServiceFilterUtils.LocationFilter.ALL -> R.id.chipLocAll
            }
        )

        sheetBinding.cgPrice.check(
            when (priceFilter) {
                ServiceFilterUtils.PriceFilter.UNDER_5M -> R.id.chipPriceUnder5m
                ServiceFilterUtils.PriceFilter.BETWEEN_5M_15M -> R.id.chipPrice5m15m
                ServiceFilterUtils.PriceFilter.BETWEEN_15M_30M -> R.id.chipPrice15m30m
                ServiceFilterUtils.PriceFilter.OVER_30M -> R.id.chipPriceOver30m
                ServiceFilterUtils.PriceFilter.ALL -> R.id.chipPriceAll
            }
        )

        sheetBinding.btnClose.setOnClickListener { dialog.dismiss() }

        sheetBinding.btnResetFilter.setOnClickListener {
            resetFilters(clearQuery = false)
            dialog.dismiss()
        }

        sheetBinding.btnApplyFilter.setOnClickListener {
            sortOption = when (sheetBinding.cgSort.checkedChipId) {
                R.id.chipSortPriceLow -> ServiceFilterUtils.SortOption.PRICE_LOW_HIGH
                R.id.chipSortPriceHigh -> ServiceFilterUtils.SortOption.PRICE_HIGH_LOW
                R.id.chipSortName -> ServiceFilterUtils.SortOption.NAME_ASC
                R.id.chipSortRatingHigh -> ServiceFilterUtils.SortOption.RATING_HIGH
                else -> ServiceFilterUtils.SortOption.LATEST
            }
            ratingFilter = when (sheetBinding.cgRating.checkedChipId) {
                R.id.chipRating4Plus -> ServiceFilterUtils.RatingFilter.FOUR_PLUS
                R.id.chipRating45Plus -> ServiceFilterUtils.RatingFilter.FOUR_FIVE_PLUS
                else -> ServiceFilterUtils.RatingFilter.ALL
            }
            selectedCategory = categoryChipIds[sheetBinding.cgCategory.checkedChipId].orEmpty()
            locationFilter = when (sheetBinding.cgLocation.checkedChipId) {
                R.id.chipLocBireuen -> ServiceFilterUtils.LocationFilter.BIREUEN
                R.id.chipLocLhokseumawe -> ServiceFilterUtils.LocationFilter.LHOKSEUMAWE
                else -> ServiceFilterUtils.LocationFilter.ALL
            }
            priceFilter = when (sheetBinding.cgPrice.checkedChipId) {
                R.id.chipPriceUnder5m -> ServiceFilterUtils.PriceFilter.UNDER_5M
                R.id.chipPrice5m15m -> ServiceFilterUtils.PriceFilter.BETWEEN_5M_15M
                R.id.chipPrice15m30m -> ServiceFilterUtils.PriceFilter.BETWEEN_15M_30M
                R.id.chipPriceOver30m -> ServiceFilterUtils.PriceFilter.OVER_30M
                else -> ServiceFilterUtils.PriceFilter.ALL
            }
            applyFilters()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun activeFilterCount(): Int {
        var count = 0
        if (selectedCategory.isNotBlank()) count++
        if (locationFilter != ServiceFilterUtils.LocationFilter.ALL) count++
        if (ratingFilter != ServiceFilterUtils.RatingFilter.ALL) count++
        if (priceFilter != ServiceFilterUtils.PriceFilter.ALL) count++
        if (sortOption != ServiceFilterUtils.SortOption.LATEST) count++
        return count
    }

    private fun updateFilterBadge() {
        val count = activeFilterCount()
        val hasActive = count > 0
        binding.tvFilterBadge.visibility = if (hasActive) View.VISIBLE else View.GONE
        binding.tvFilterBadge.text = count.toString()
        binding.btnQuickReset.visibility = if (hasActive) View.VISIBLE else View.GONE
        val tintColor = ContextCompat.getColor(
            requireContext(),
            if (hasActive) R.color.mehrava_primary else R.color.mehrava_text_primary
        )
        ImageViewCompat.setImageTintList(binding.btnFilter, ColorStateList.valueOf(tintColor))
        binding.btnFilter.contentDescription = if (hasActive) {
            getString(R.string.filter_active_desc, count)
        } else {
            getString(R.string.filter_title)
        }
    }

    private fun observeData() {
        serviceViewModel.services.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    if (exploreMode == MODE_SERVICES) {
                        binding.progressBar.visibility = View.VISIBLE
                        binding.errorState.root.visibility = View.GONE
                        binding.emptyState.root.visibility = View.GONE
                    }
                }
                is Resource.Success -> {
                    allServices = res.data
                    if (exploreMode == MODE_SERVICES) {
                        binding.progressBar.visibility = View.GONE
                        binding.errorState.root.visibility = View.GONE
                        applyFilters()
                    }
                }
                is Resource.Error -> {
                    if (exploreMode == MODE_SERVICES) {
                        binding.progressBar.visibility = View.GONE
                        binding.rvResults.visibility = View.GONE
                        binding.emptyState.root.visibility = View.GONE
                        binding.errorState.root.visibility = View.VISIBLE
                        binding.errorState.tvErrorMessage.text = res.message
                    }
                }
            }
        }

        marketplaceViewModel.publishedStores.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    if (exploreMode == MODE_STORES) {
                        binding.progressBar.visibility = View.VISIBLE
                        binding.errorState.root.visibility = View.GONE
                        binding.emptyState.root.visibility = View.GONE
                    }
                }
                is Resource.Success -> {
                    allStores = res.data
                    if (exploreMode == MODE_STORES) {
                        binding.progressBar.visibility = View.GONE
                        binding.errorState.root.visibility = View.GONE
                        applyFilters()
                    }
                }
                is Resource.Error -> {
                    if (exploreMode == MODE_STORES) {
                        binding.progressBar.visibility = View.GONE
                        binding.rvResults.visibility = View.GONE
                        binding.emptyState.root.visibility = View.GONE
                        binding.errorState.root.visibility = View.VISIBLE
                        binding.errorState.tvErrorMessage.text = res.message
                    }
                }
            }
        }

        marketplaceViewModel.favorites.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                serviceAdapter.favoriteIds = res.data
                    .filter { it.targetType == FavoriteItem.TYPE_SERVICE }
                    .map { it.targetId }
                    .toSet()
            }
        }

        marketplaceViewModel.favoriteToggleEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            if (res is Resource.Success) {
                Snackbar.make(
                    binding.root,
                    if (res.data) R.string.saved_added else R.string.saved_removed,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun applyFilters() {
        updateFilterBadge()
        val storeRatings = allStores.associate { it.storeId to it.ratingAvg }
        if (exploreMode == MODE_STORES) {
            val results = ServiceFilterUtils.filterAndSortStores(
                stores = allStores,
                query = currentQuery,
                selectedCategory = selectedCategory,
                locationFilter = locationFilter,
                sortOption = sortOption,
                ratingFilter = ratingFilter
            )
            storeAdapter.submitList(results)
            binding.tvResultCount.text = getString(R.string.results_count, results.size)
            if (results.isEmpty()) {
                binding.rvResults.visibility = View.GONE
                binding.emptyState.root.visibility = View.VISIBLE
                binding.emptyState.tvEmptyTitle.text = if (currentQuery.isNotBlank()) {
                    getString(R.string.no_search_results, currentQuery)
                } else {
                    getString(R.string.no_stores_found)
                }
                binding.emptyState.btnEmptyAction.visibility = View.VISIBLE
            } else {
                binding.rvResults.visibility = View.VISIBLE
                binding.emptyState.root.visibility = View.GONE
            }
        } else {
            val byCat = if (selectedCategory.isBlank()) allServices else {
                allServices.filter { it.category.equals(selectedCategory, ignoreCase = true) }
            }
            val results = ServiceFilterUtils.filterAndSort(
                services = byCat,
                query = currentQuery,
                locationFilter = locationFilter,
                sortOption = sortOption,
                priceFilter = priceFilter,
                ratingFilter = ratingFilter,
                storeRatings = storeRatings
            )
            serviceAdapter.submitList(results)
            binding.tvResultCount.text = getString(R.string.results_count, results.size)

            if (results.isEmpty()) {
                binding.rvResults.visibility = View.GONE
                binding.emptyState.root.visibility = View.VISIBLE
                binding.emptyState.tvEmptyTitle.text = if (currentQuery.isNotBlank()) {
                    getString(R.string.no_search_results, currentQuery)
                } else {
                    getString(R.string.no_services_found)
                }
                binding.emptyState.btnEmptyAction.visibility = View.VISIBLE
            } else {
                binding.rvResults.visibility = View.VISIBLE
                binding.emptyState.root.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val MODE_SERVICES = "services"
        const val MODE_STORES = "stores"
        private const val ARG_CATEGORY = "arg_category"
        private const val ARG_QUERY = "arg_query"
        private const val ARG_MODE = "arg_mode"
        private const val KEY_MODE = "key_mode"
        private const val KEY_CATEGORY = "key_category"
        private const val KEY_QUERY = "key_query"
        private const val KEY_LIST_MODE = "key_list_mode"
        private const val KEY_LOCATION_FILTER = "key_location_filter"
        private const val KEY_PRICE_FILTER = "key_price_filter"
        private const val KEY_RATING_FILTER = "key_rating_filter"
        private const val KEY_SORT_OPTION = "key_sort_option"

        fun newInstance(
            category: String = "",
            query: String = "",
            initialMode: String = MODE_SERVICES
        ): ExploreFragment {
            return ExploreFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_CATEGORY, category)
                    putString(ARG_QUERY, query)
                    putString(ARG_MODE, initialMode)
                }
            }
        }
    }
}
