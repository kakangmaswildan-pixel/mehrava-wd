package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.FragmentExploreBinding
import com.mumtaziawildan.mehrava.ui.service.CategoryAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.ServiceFilterUtils
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(requireContext()) }
    private lateinit var serviceAdapter: ServiceAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var locationAdapter: CategoryAdapter

    private var fullServiceList: List<Service> = emptyList()
    private var currentQuery: String = ""
    private var selectedCategory: String = "Semua"
    private var selectedLocation: ServiceFilterUtils.LocationFilter = ServiceFilterUtils.LocationFilter.ALL
    private var selectedSort: ServiceFilterUtils.SortOption = ServiceFilterUtils.SortOption.LATEST

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupSearchAndSort()
        observeData()

        serviceViewModel.loadAllServices()
    }

    private fun setupRecyclerViews() {
        val categories = listOf("Semua") + Constants.CATEGORIES
        categoryAdapter = CategoryAdapter(categories, selectedCategory) { category ->
            selectedCategory = category
            if (category == "Semua") {
                serviceViewModel.loadAllServices()
            } else {
                serviceViewModel.loadServicesByCategory(category)
            }
        }
        binding.rvCategories.adapter = categoryAdapter

        val locations = ServiceFilterUtils.LocationFilter.entries.map { it.label }
        locationAdapter = CategoryAdapter(locations, selectedLocation.label) { label ->
            selectedLocation = ServiceFilterUtils.LocationFilter.entries
                .firstOrNull { it.label == label } ?: ServiceFilterUtils.LocationFilter.ALL
            applyFilters()
        }
        binding.rvLocations.adapter = locationAdapter

        serviceAdapter = ServiceAdapter { service ->
            val intent = Intent(requireContext(), ServiceDetailActivity::class.java).apply {
                putExtra("SERVICE_ID", service.serviceId)
            }
            startActivity(intent)
        }

        binding.rvServices.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvServices.adapter = serviceAdapter
    }

    private fun setupSearchAndSort() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentQuery = query.orEmpty()
                applyFilters()
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentQuery = newText.orEmpty()
                applyFilters()
                return true
            }
        })

        binding.btnSort.setOnClickListener { anchor ->
            val popup = PopupMenu(requireContext(), anchor)
            ServiceFilterUtils.SortOption.entries.forEachIndexed { index, option ->
                popup.menu.add(0, index, index, option.label)
            }
            popup.setOnMenuItemClickListener { item ->
                selectedSort = ServiceFilterUtils.SortOption.entries[item.itemId]
                binding.btnSort.text = selectedSort.label
                applyFilters()
                true
            }
            popup.show()
        }

        binding.layoutEmpty.btnResetFilter.setOnClickListener {
            resetFilters()
        }
    }

    private fun resetFilters() {
        currentQuery = ""
        binding.searchView.setQuery("", false)
        binding.searchView.clearFocus()

        selectedLocation = ServiceFilterUtils.LocationFilter.ALL
        locationAdapter.selectCategory(selectedLocation.label)

        selectedSort = ServiceFilterUtils.SortOption.LATEST
        binding.btnSort.text = selectedSort.label

        if (selectedCategory != "Semua") {
            selectedCategory = "Semua"
            categoryAdapter.selectCategory("Semua")
            serviceViewModel.loadAllServices()
        } else {
            applyFilters()
        }
    }

    private fun applyFilters() {
        val filtered = ServiceFilterUtils.filterAndSort(
            services = fullServiceList,
            query = currentQuery,
            locationFilter = selectedLocation,
            sortOption = selectedSort
        )

        if (filtered.isEmpty()) {
            val hasActiveFilter = currentQuery.isNotBlank() ||
                selectedCategory != "Semua" ||
                selectedLocation != ServiceFilterUtils.LocationFilter.ALL
            binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
            binding.layoutEmpty.tvEmptyMessage.text = if (currentQuery.isNotBlank()) {
                "Layanan untuk \"${currentQuery.trim()}\" tidak ditemukan."
            } else if (hasActiveFilter) {
                getString(R.string.no_search_results)
            } else {
                getString(R.string.no_services_found)
            }
            binding.layoutEmpty.btnResetFilter.visibility = if (hasActiveFilter) View.VISIBLE else View.GONE
        } else {
            binding.layoutEmpty.layoutEmpty.visibility = View.GONE
        }
        serviceAdapter.submitList(filtered)
    }

    private fun observeData() {
        serviceViewModel.services.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    fullServiceList = resource.data
                    applyFilters()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    if (fullServiceList.isEmpty()) {
                        binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
                        binding.layoutEmpty.tvEmptyMessage.text = resource.message
                        binding.layoutEmpty.btnResetFilter.visibility = View.GONE
                    }
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
