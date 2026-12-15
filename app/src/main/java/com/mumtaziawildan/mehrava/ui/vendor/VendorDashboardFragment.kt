package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorDashboardBinding
import com.mumtaziawildan.mehrava.ui.booking.OrderAdapter
import com.mumtaziawildan.mehrava.ui.service.AddEditServiceActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorDashboardFragment : Fragment() {

    private var _binding: FragmentVendorDashboardBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(requireContext()) }
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(requireContext()) }
    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(requireContext()) }

    private lateinit var orderAdapter: OrderAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVendorDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAdapter()
        setupListeners()
        observeData()

        val currentUser = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        authViewModel.loadUserProfile(currentUser.uid)
        serviceViewModel.loadVendorServices(currentUser.uid)
        bookingViewModel.loadVendorBookings(currentUser.uid)
    }

    private fun setupListeners() {
        binding.btnQuickAddService.setOnClickListener {
            val intent = Intent(requireContext(), AddEditServiceActivity::class.java)
            startActivity(intent)
        }
    }

    private fun setupAdapter() {
        orderAdapter = OrderAdapter(
            isVendorView = true,
            onPrimaryAction = { booking ->
                val nextStatus = if (booking.status == BookingStatus.PENDING.name) {
                    BookingStatus.ACCEPTED.name
                } else {
                    BookingStatus.COMPLETED.name
                }
                bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus)
            },
            onSecondaryAction = { booking ->
                bookingViewModel.updateBookingStatus(booking.bookingId, BookingStatus.REJECTED.name)
            }
        )
        binding.rvRecentOrders.adapter = orderAdapter
    }

    private fun observeData() {
        authViewModel.profileState.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                binding.tvGreeting.text = resource.data.fullName
            }
        }

        serviceViewModel.vendorServices.observe(viewLifecycleOwner) { resource ->
            if (resource is Resource.Success) {
                binding.tvTotalServicesCount.text = resource.data.size.toString()
            }
        }

        bookingViewModel.vendorBookings.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val allBookings = resource.data
                    val pendingCount = allBookings.count { it.status == BookingStatus.PENDING.name }
                    val acceptedCount = allBookings.count { it.status == BookingStatus.ACCEPTED.name }

                    binding.tvPendingOrdersCount.text = pendingCount.toString()
                    binding.tvAcceptedOrdersCount.text = acceptedCount.toString()

                    if (allBookings.isEmpty()) {
                        binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
                        binding.layoutEmpty.tvEmptyMessage.text = getString(com.mumtaziawildan.mehrava.R.string.no_orders_yet)
                        orderAdapter.submitList(emptyList())
                    } else {
                        binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                        orderAdapter.submitList(allBookings.take(5))
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        bookingViewModel.updateEvent.observe(viewLifecycleOwner) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            if (resource is Resource.Success) {
                Toast.makeText(requireContext(), "Status pesanan berhasil diperbarui", Toast.LENGTH_SHORT).show()
            } else if (resource is Resource.Error) {
                Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}