package com.mumtaziawildan.mehrava.ui.vendor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorOrdersBinding
import com.mumtaziawildan.mehrava.ui.booking.OrderAdapter
import com.mumtaziawildan.mehrava.ui.service.CategoryAdapter
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.OrderFilterUtils
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorOrdersFragment : Fragment() {

    private var _binding: FragmentVendorOrdersBinding? = null
    private val binding get() = _binding!!

    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(requireContext()) }

    private lateinit var orderAdapter: OrderAdapter
    private lateinit var statusAdapter: CategoryAdapter

    private var fullOrderList: List<Booking> = emptyList()
    private var currentQuery: String = ""
    private var selectedStatus: OrderFilterUtils.StatusFilter = OrderFilterUtils.StatusFilter.ALL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVendorOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return

        setupAdapterAndFilters()
        observeData()

        bookingViewModel.loadVendorBookings(currentUser.uid)
    }

    private fun setupAdapterAndFilters() {
        val statusLabels = OrderFilterUtils.StatusFilter.entries.map { it.label }
        statusAdapter = CategoryAdapter(statusLabels, selectedStatus.label) { label ->
            selectedStatus = OrderFilterUtils.StatusFilter.entries
                .firstOrNull { it.label == label } ?: OrderFilterUtils.StatusFilter.ALL
            applyFilters()
        }
        binding.rvStatusFilters.adapter = statusAdapter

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

        binding.layoutEmpty.btnResetFilter.setOnClickListener {
            currentQuery = ""
            binding.searchView.setQuery("", false)
            binding.searchView.clearFocus()
            selectedStatus = OrderFilterUtils.StatusFilter.ALL
            statusAdapter.selectCategory(selectedStatus.label)
            applyFilters()
        }

        orderAdapter = OrderAdapter(
            isVendorView = true,
            onPrimaryAction = { booking ->
                val (titleRes, msgRes, nextStatus) = if (booking.status == BookingStatus.PENDING.name) {
                    Triple(R.string.accept, R.string.confirm_accept_order, BookingStatus.ACCEPTED.name)
                } else {
                    Triple(R.string.complete, R.string.confirm_complete_order, BookingStatus.COMPLETED.name)
                }

                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(titleRes)
                    .setMessage(msgRes)
                    .setPositiveButton(R.string.yes) { _, _ ->
                        bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus)
                    }
                    .setNegativeButton(R.string.no, null)
                    .show()
            },
            onSecondaryAction = { booking ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.reject)
                    .setMessage(R.string.confirm_reject_order)
                    .setPositiveButton(R.string.yes) { _, _ ->
                        bookingViewModel.updateBookingStatus(booking.bookingId, BookingStatus.REJECTED.name)
                    }
                    .setNegativeButton(R.string.no, null)
                    .show()
            }
        )
        binding.rvVendorOrders.adapter = orderAdapter
    }

    private fun applyFilters() {
        val filtered = OrderFilterUtils.filterAndSort(
            bookings = fullOrderList,
            query = currentQuery,
            statusFilter = selectedStatus
        )
        if (filtered.isEmpty()) {
            val hasFilter = currentQuery.isNotBlank() || selectedStatus != OrderFilterUtils.StatusFilter.ALL
            binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
            binding.layoutEmpty.tvEmptyMessage.text = if (hasFilter) {
                getString(R.string.no_search_results)
            } else {
                getString(R.string.no_orders_yet)
            }
            binding.layoutEmpty.btnResetFilter.visibility = if (hasFilter) View.VISIBLE else View.GONE
        } else {
            binding.layoutEmpty.layoutEmpty.visibility = View.GONE
        }
        orderAdapter.submitList(filtered)
    }

    private fun observeData() {
        bookingViewModel.vendorBookings.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.layoutEmpty.layoutEmpty.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    fullOrderList = resource.data
                    applyFilters()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    if (fullOrderList.isEmpty()) {
                        binding.layoutEmpty.layoutEmpty.visibility = View.VISIBLE
                        binding.layoutEmpty.tvEmptyMessage.text = resource.message
                        binding.layoutEmpty.btnResetFilter.visibility = View.GONE
                    }
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        bookingViewModel.isUpdateLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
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
