package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentClientHomeBinding
import com.mumtaziawildan.mehrava.ui.service.CategoryAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceAdapter
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ClientHomeFragment : Fragment() {

    private var _binding: FragmentClientHomeBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(requireContext()) }
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(requireContext()) }

    private lateinit var serviceAdapter: ServiceAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentClientHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        observeData()

        val currentUser = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        authViewModel.loadUserProfile(currentUser.uid)

        serviceViewModel.loadAllServices()
    }

    private fun setupRecyclerViews() {
        val categories = listOf("Semua") + Constants.CATEGORIES
        binding.rvCategories.adapter = CategoryAdapter(categories) { selectedCategory ->
            if (selectedCategory == "Semua") {
                serviceViewModel.loadAllServices()
            } else {
                serviceViewModel.loadServicesByCategory(selectedCategory)
            }
        }

        serviceAdapter = ServiceAdapter { service ->
            val intent = Intent(requireContext(), ServiceDetailActivity::class.java).apply {
                putExtra("SERVICE_ID", service.serviceId)
            }
            startActivity(intent)
        }

        binding.rvRecommended.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvRecommended.adapter = serviceAdapter
    }

    private fun observeData() {
        authViewModel.profileState.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                binding.tvGreeting.text = "Halo, ${resource.data.fullName}!"
            }
        }

        serviceViewModel.services.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    if (resource.data.isEmpty()) {
                        binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
                        serviceAdapter.submitList(emptyList())
                    } else {
                        binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                        serviceAdapter.submitList(resource.data)
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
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