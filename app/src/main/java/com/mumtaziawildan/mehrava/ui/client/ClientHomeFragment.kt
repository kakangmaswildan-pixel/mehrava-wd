package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.PortfolioItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.FragmentClientHomeBinding
import com.mumtaziawildan.mehrava.ui.notification.NotificationActivity
import com.mumtaziawildan.mehrava.ui.service.CategoryAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.ui.vendor.PortfolioAdapter
import com.mumtaziawildan.mehrava.ui.vendor.StoreAdapter
import com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ClientHomeFragment : Fragment() {

    private var _binding: FragmentClientHomeBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val serviceViewModel: ServiceViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var serviceAdapter: ServiceAdapter
    private lateinit var promoStoreAdapter: StoreAdapter
    private lateinit var storeAdapter: StoreAdapter
    private lateinit var portfolioAdapter: PortfolioAdapter
    private var selectedCategory: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentClientHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        selectedCategory = savedInstanceState?.getString(KEY_SELECTED_CATEGORY).orEmpty()

        val currentUser = authViewModel.getCurrentUser()
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
        binding.tvGreeting.text = if (displayName != null) {
            getString(R.string.hello_user, displayName)
        } else {
            getString(R.string.find_wedding_service)
        }

        setupClicks()
        setupLists()
        observeData()

        if (serviceViewModel.services.value == null) {
            loadServices()
        }
        if (marketplaceViewModel.publishedStores.value == null) {
            marketplaceViewModel.loadPublishedStores()
        }
        if (marketplaceViewModel.portfolios.value == null) {
            marketplaceViewModel.loadAllPortfolios()
        }
        currentUser?.uid?.let { uid ->
            if (marketplaceViewModel.favorites.value == null) {
                marketplaceViewModel.loadFavorites(uid)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_CATEGORY, selectedCategory)
    }

    private fun setupClicks() {
        binding.btnSaved.setOnClickListener {
            startActivity(Intent(requireContext(), SavedActivity::class.java))
        }
        binding.btnNotifications.setOnClickListener {
            startActivity(
                Intent(requireContext(), NotificationActivity::class.java)
                    .putExtra(NotificationActivity.EXTRA_IS_VENDOR, false)
            )
        }
        binding.cardSearchBar.setOnClickListener {
            (activity as? ClientMainActivity)?.navigateToExplore(selectedCategory)
        }
        binding.btnExploreHero.setOnClickListener {
            (activity as? ClientMainActivity)?.navigateToExplore()
        }
        binding.cardBudgetPlanner.setOnClickListener {
            (activity as? ClientMainActivity)?.navigateToBudget()
        }
        binding.btnSeeAllServices.setOnClickListener {
            (activity as? ClientMainActivity)?.navigateToExplore(selectedCategory)
        }
        binding.btnSeeAllStores.setOnClickListener {
            (activity as? ClientMainActivity)?.navigateToExplore(
                category = selectedCategory,
                initialMode = ExploreFragment.MODE_STORES
            )
        }
        binding.errorState.btnRetry.setOnClickListener {
            loadServices()
            marketplaceViewModel.loadPublishedStores()
            marketplaceViewModel.loadAllPortfolios()
        }
    }

    private fun setupLists() {
        val allLabel = getString(R.string.cat_all)
        val categories = listOf(allLabel) + Constants.CATEGORIES
        val categoryAdapter = CategoryAdapter(categories) { chosen ->
            selectedCategory = if (chosen == allLabel) "" else chosen
            loadServices()
        }
        binding.rvCategories.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvCategories.adapter = categoryAdapter
        if (selectedCategory.isNotBlank()) categoryAdapter.selectCategory(selectedCategory)

        val density = resources.displayMetrics.density
        promoStoreAdapter = StoreAdapter(
            showPublishBadge = false,
            cardWidthPx = (264 * density).toInt(),
            onClick = { store ->
                val intent = Intent(requireContext(), VendorDetailActivity::class.java)
                intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, store.storeId)
                startActivity(intent)
            }
        )
        binding.rvPromoStores.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvPromoStores.adapter = promoStoreAdapter

        storeAdapter = StoreAdapter(
            showPublishBadge = false,
            cardWidthPx = (240 * density).toInt(),
            onClick = { store ->
                val intent = Intent(requireContext(), VendorDetailActivity::class.java)
                intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, store.storeId)
                startActivity(intent)
            }
        )
        binding.rvFeaturedStores.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvFeaturedStores.adapter = storeAdapter

        portfolioAdapter = PortfolioAdapter(
            isDeleteMode = false,
            cardWidthPx = (160 * density).toInt(),
            onItemClick = { item -> openStoreFromPortfolio(item) },
            onActionClick = { item -> togglePortfolioFavorite(item) }
        )
        binding.rvInspiration.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvInspiration.adapter = portfolioAdapter

        serviceAdapter = ServiceAdapter(
            isVendorMode = false,
            onItemClick = { service -> openServiceDetail(service) },
            onFavoriteClick = { service -> toggleServiceFavorite(service) }
        )
        binding.rvServices.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvServices.adapter = serviceAdapter
    }

    private fun loadServices() {
        if (selectedCategory.isBlank()) {
            serviceViewModel.loadAllServices()
        } else {
            serviceViewModel.loadServicesByCategory(selectedCategory)
        }
    }

    private fun observeData() {
        serviceViewModel.services.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    val list = res.data
                    serviceAdapter.submitList(list)
                    binding.rvServices.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.setText(R.string.no_services_found)
                    binding.emptyState.tvEmptySubtitle.text = getString(R.string.find_wedding_service)
                    binding.emptyState.btnEmptyAction.visibility = if (selectedCategory.isNotBlank()) View.VISIBLE else View.GONE
                    binding.emptyState.btnEmptyAction.setOnClickListener {
                        selectedCategory = ""
                        loadServices()
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.rvServices.visibility = View.GONE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.VISIBLE
                    binding.errorState.tvErrorMessage.text = res.message
                }
            }
        }

        marketplaceViewModel.publishedStores.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                val promoStores = res.data.filter { it.hasPromo() }.take(8)
                promoStoreAdapter.submitList(promoStores)
                val promoVis = if (promoStores.isEmpty()) View.GONE else View.VISIBLE
                binding.layoutPromoStoresHeader.visibility = promoVis
                binding.rvPromoStores.visibility = promoVis

                val stores = res.data.take(8)
                storeAdapter.submitList(stores)
                val vis = if (stores.isEmpty()) View.GONE else View.VISIBLE
                binding.layoutFeaturedHeader.visibility = vis
                binding.rvFeaturedStores.visibility = vis
            } else if (res is Resource.Error) {
                binding.layoutPromoStoresHeader.visibility = View.GONE
                binding.rvPromoStores.visibility = View.GONE
                binding.layoutFeaturedHeader.visibility = View.GONE
                binding.rvFeaturedStores.visibility = View.GONE
            }
        }

        marketplaceViewModel.portfolios.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                val items = res.data.take(10)
                portfolioAdapter.submitList(items)
                val vis = if (items.isEmpty()) View.GONE else View.VISIBLE
                binding.tvInspirationTitle.visibility = vis
                binding.rvInspiration.visibility = vis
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
            } else if (res is Resource.Error) {
                Snackbar.make(binding.root, res.message, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun openServiceDetail(service: Service) {
        val intent = Intent(requireContext(), ServiceDetailActivity::class.java)
        intent.putExtra(ServiceDetailActivity.EXTRA_SERVICE_ID, service.serviceId)
        startActivity(intent)
    }

    private fun openStoreFromPortfolio(item: PortfolioItem) {
        if (item.storeId.isBlank()) return
        val intent = Intent(requireContext(), VendorDetailActivity::class.java).apply {
            putExtra(VendorDetailActivity.EXTRA_STORE_ID, item.storeId)
            putExtra(VendorDetailActivity.EXTRA_INITIAL_TAB, VendorDetailActivity.TAB_GALLERY)
        }
        startActivity(intent)
    }

    private fun toggleServiceFavorite(service: Service) {
        val uid = authViewModel.getCurrentUser()?.uid ?: return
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

    private fun togglePortfolioFavorite(item: PortfolioItem) {
        val uid = authViewModel.getCurrentUser()?.uid ?: return
        marketplaceViewModel.toggleFavorite(
            FavoriteItem(
                userId = uid,
                targetType = FavoriteItem.TYPE_PORTFOLIO,
                targetId = item.portfolioId,
                storeId = item.storeId,
                title = item.caption.ifBlank { item.category },
                subtitle = item.storeName,
                imageUrl = item.mediaUrl
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_SELECTED_CATEGORY = "selected_category"
    }
}