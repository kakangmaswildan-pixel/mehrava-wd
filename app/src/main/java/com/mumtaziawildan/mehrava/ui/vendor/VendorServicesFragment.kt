package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.FragmentVendorServicesBinding
import com.mumtaziawildan.mehrava.ui.service.AddEditServiceActivity
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorServicesFragment : Fragment() {

    private var _binding: FragmentVendorServicesBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val serviceViewModel: ServiceViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var serviceAdapter: ServiceAdapter
    private var allVendorServices: List<Service> = emptyList()
    private var selectedStoreFilterId: String = ""

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVendorServicesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = authViewModel.getCurrentUser()?.uid ?: return

        serviceAdapter = ServiceAdapter(
            isVendorMode = true,
            onItemClick = { openEditService(it) },
            onEditClick = { openEditService(it) },
            onDeleteClick = { confirmDelete(it) }
        )
        binding.rvServices.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvServices.adapter = serviceAdapter

        binding.fabAddService.setOnClickListener {
            val intent = Intent(requireContext(), AddEditServiceActivity::class.java)
            val preselected = selectedStoreFilterId.ifBlank { ThemePreferenceManager.getActiveStoreId(requireContext()) }
            if (preselected.isNotBlank()) {
                intent.putExtra(AddEditServiceActivity.EXTRA_STORE_ID, preselected)
            }
            startActivity(intent)
        }
        binding.btnPortfolio.setOnClickListener {
            startActivity(Intent(requireContext(), PortfolioManageActivity::class.java))
        }
        binding.btnAvailability.setOnClickListener {
            startActivity(Intent(requireContext(), AvailabilityActivity::class.java))
        }
        binding.errorState.btnRetry.setOnClickListener { serviceViewModel.loadVendorServices(uid) }

        marketplaceViewModel.ownerStores.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                renderStoreChips(res.data)
            }
        }

        serviceViewModel.vendorServices.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    allVendorServices = res.data
                    applyStoreFilter()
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

        serviceViewModel.deleteEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Snackbar.make(binding.root, R.string.service_deleted, Snackbar.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        marketplaceViewModel.loadOwnerStores(uid)
        serviceViewModel.loadVendorServices(uid)
    }

    private fun renderStoreChips(stores: List<Store>) {
        if (stores.size <= 1) {
            if (stores.size == 1) {
                ThemePreferenceManager.setActiveStoreId(requireContext(), stores.first().storeId)
            }
            binding.scrollStoreChips.visibility = View.GONE
            selectedStoreFilterId = ""
            applyStoreFilter()
            return
        }

        binding.scrollStoreChips.visibility = View.VISIBLE
        binding.cgStoreFilter.removeAllViews()

        if (selectedStoreFilterId.isNotBlank() && stores.none { it.storeId == selectedStoreFilterId }) {
            selectedStoreFilterId = ""
        }

        val allChip = Chip(requireContext()).apply {
            id = View.generateViewId()
            text = getString(R.string.all_stores)
            isCheckable = true
            isChecked = selectedStoreFilterId.isBlank()
            setOnClickListener {
                selectedStoreFilterId = ""
                applyStoreFilter()
            }
        }
        binding.cgStoreFilter.addView(allChip)

        stores.forEach { store ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = store.name
                isCheckable = true
                isChecked = selectedStoreFilterId == store.storeId
                setOnClickListener {
                    selectedStoreFilterId = store.storeId
                    ThemePreferenceManager.setActiveStoreId(requireContext(), store.storeId)
                    applyStoreFilter()
                }
            }
            binding.cgStoreFilter.addView(chip)
        }
    }

    private fun applyStoreFilter() {
        val filtered = if (selectedStoreFilterId.isBlank()) {
            allVendorServices
        } else {
            allVendorServices.filter { it.storeId == selectedStoreFilterId }
        }
        serviceAdapter.submitList(filtered)
        binding.rvServices.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        binding.emptyState.root.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyState.tvEmptyTitle.setText(R.string.no_services_found)
        binding.emptyState.tvEmptySubtitle.setText(R.string.empty_stores_subtitle)
        binding.emptyState.btnEmptyAction.visibility = View.GONE
    }

    private fun openEditService(service: Service) {
        val intent = Intent(requireContext(), AddEditServiceActivity::class.java)
        intent.putExtra(AddEditServiceActivity.EXTRA_SERVICE_ID, service.serviceId)
        startActivity(intent)
    }

    private fun confirmDelete(service: Service) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_service)
            .setMessage(R.string.confirm_delete_service)
            .setPositiveButton(R.string.delete) { _, _ ->
                serviceViewModel.deleteService(service.serviceId)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
