package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.FragmentVendorServicesBinding
import com.mumtaziawildan.mehrava.ui.service.AddEditServiceActivity
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.ServiceFilterUtils
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorServicesFragment : Fragment() {

    private var _binding: FragmentVendorServicesBinding? = null
    private val binding get() = _binding!!

    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(requireContext()) }

    private lateinit var serviceAdapter: ServiceAdapter
    private var currentVendorId: String = ""
    private var fullVendorServices: List<Service> = emptyList()
    private var currentQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVendorServicesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        currentVendorId = currentUser.uid

        setupAdapter()
        setupListeners()
        observeData()

        serviceViewModel.loadVendorServices(currentVendorId)
    }

    private fun setupAdapter() {
        serviceAdapter = ServiceAdapter { service ->
            val options = arrayOf("Edit Layanan", "Hapus Layanan")
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(service.name)
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> {
                            val intent = Intent(requireContext(), AddEditServiceActivity::class.java).apply {
                                putExtra("SERVICE_ID", service.serviceId)
                            }
                            startActivity(intent)
                        }
                        1 -> {
                            MaterialAlertDialogBuilder(requireContext())
                                .setTitle(R.string.delete_service)
                                .setMessage(R.string.confirm_delete_service)
                                .setPositiveButton(R.string.yes) { _, _ ->
                                    serviceViewModel.deleteService(service.serviceId)
                                }
                                .setNegativeButton(R.string.no, null)
                                .show()
                        }
                    }
                }
                .show()
        }

        binding.rvVendorServices.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvVendorServices.adapter = serviceAdapter
    }

    private fun setupListeners() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentQuery = query.orEmpty()
                applyFilter()
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentQuery = newText.orEmpty()
                applyFilter()
                return true
            }
        })

        binding.layoutEmpty.btnResetFilter.setOnClickListener {
            currentQuery = ""
            binding.searchView.setQuery("", false)
            binding.searchView.clearFocus()
            applyFilter()
        }

        binding.fabAddService.setOnClickListener {
            val intent = Intent(requireContext(), AddEditServiceActivity::class.java)
            startActivity(intent)
        }
    }

    private fun applyFilter() {
        val filtered = ServiceFilterUtils.filterAndSort(
            services = fullVendorServices,
            query = currentQuery
        )
        if (filtered.isEmpty()) {
            val hasQuery = currentQuery.isNotBlank()
            binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
            binding.layoutEmpty.tvEmptyMessage.text = if (hasQuery) {
                "Layanan untuk \"${currentQuery.trim()}\" tidak ditemukan."
            } else {
                getString(R.string.no_services_found)
            }
            binding.layoutEmpty.btnResetFilter.visibility = if (hasQuery) View.VISIBLE else View.GONE
        } else {
            binding.layoutEmpty.layoutEmpty.visibility = View.GONE
        }
        serviceAdapter.submitList(filtered)
    }

    private fun observeData() {
        serviceViewModel.vendorServices.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    fullVendorServices = resource.data
                    applyFilter()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    if (fullVendorServices.isEmpty()) {
                        binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
                        binding.layoutEmpty.tvEmptyMessage.text = resource.message
                        binding.layoutEmpty.btnResetFilter.visibility = View.GONE
                    }
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        serviceViewModel.isDeleteLoading.observe(viewLifecycleOwner) { isDeleting ->
            binding.progressBar.visibility = if (isDeleting) View.VISIBLE else View.GONE
        }

        serviceViewModel.deleteEvent.observe(viewLifecycleOwner) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(requireContext(), R.string.service_deleted, Toast.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
                }
                is Resource.Loading -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
