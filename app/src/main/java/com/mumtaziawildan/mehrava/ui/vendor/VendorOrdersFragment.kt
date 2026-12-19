package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorOrdersBinding
import com.mumtaziawildan.mehrava.ui.booking.OrderAdapter
import com.mumtaziawildan.mehrava.ui.booking.StatusFilterSheetHelper
import com.mumtaziawildan.mehrava.ui.booking.TransactionDetailActivity
import com.mumtaziawildan.mehrava.utils.OrderFilterUtils
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorOrdersFragment : Fragment() {

    private var _binding: FragmentVendorOrdersBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val bookingViewModel: BookingViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var orderAdapter: OrderAdapter
    private var allOrders: List<Booking> = emptyList()
    private var currentQuery: String = ""
    private var statusFilter: OrderFilterUtils.StatusFilter = OrderFilterUtils.StatusFilter.ALL
    private var isUpdatingQuickChips: Boolean = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVendorOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val uid = authViewModel.getCurrentUser()?.uid ?: return

        savedInstanceState?.getString(KEY_STATUS_FILTER)?.let { saved ->
            statusFilter = runCatching { OrderFilterUtils.StatusFilter.valueOf(saved) }
                .getOrDefault(OrderFilterUtils.StatusFilter.ALL)
        }

        orderAdapter = OrderAdapter(
            isVendorMode = true,
            onDetailClick = { booking ->
                val intent = Intent(requireContext(), TransactionDetailActivity::class.java)
                intent.putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, booking.bookingId)
                intent.putExtra(TransactionDetailActivity.EXTRA_IS_VENDOR, true)
                startActivity(intent)
            },
            onAcceptClick = { confirmAction(it, BookingStatus.ACCEPTED.name, R.string.confirm_accept_order) },
            onRejectClick = { confirmAction(it, BookingStatus.REJECTED.name, R.string.confirm_reject_order) },
            onCompleteClick = { confirmAction(it, BookingStatus.COMPLETED.name, R.string.confirm_complete_order) }
        )
        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.adapter = orderAdapter

        binding.etSearch.doAfterTextChanged {
            currentQuery = it?.toString().orEmpty()
            applyFilter()
        }
        binding.cgStatusQuickFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatingQuickChips) return@setOnCheckedStateChangeListener
            val target = when (checkedIds.firstOrNull()) {
                R.id.chipQuickPending -> OrderFilterUtils.StatusFilter.PENDING
                R.id.chipQuickAccepted -> OrderFilterUtils.StatusFilter.ACCEPTED
                R.id.chipQuickInProgress -> OrderFilterUtils.StatusFilter.IN_PROGRESS
                R.id.chipQuickCompleted -> OrderFilterUtils.StatusFilter.COMPLETED
                R.id.chipQuickClosed -> OrderFilterUtils.StatusFilter.CLOSED
                else -> OrderFilterUtils.StatusFilter.ALL
            }
            if (statusFilter != target) {
                statusFilter = target
                applyFilter()
            }
        }
        binding.btnFilter.setOnClickListener {
            StatusFilterSheetHelper.show(
                context = requireContext(),
                layoutInflater = layoutInflater,
                currentFilter = statusFilter
            ) { selected ->
                statusFilter = selected
                applyFilter()
            }
        }
        StatusFilterSheetHelper.updateBadge(binding.btnFilter, binding.tvFilterBadge, statusFilter)
        syncQuickChips()
        binding.errorState.btnRetry.setOnClickListener { bookingViewModel.loadVendorBookings(uid) }

        bookingViewModel.vendorBookings.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    allOrders = res.data
                    applyFilter()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.rvOrders.visibility = View.GONE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.VISIBLE
                    binding.errorState.tvErrorMessage.text = res.message
                }
            }
        }

        bookingViewModel.updateEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Snackbar.make(binding.root, R.string.status_updated, Snackbar.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        bookingViewModel.loadVendorBookings(uid)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_STATUS_FILTER, statusFilter.name)
    }

    private fun applyFilter() {
        StatusFilterSheetHelper.updateBadge(binding.btnFilter, binding.tvFilterBadge, statusFilter)
        syncQuickChips()
        val filtered = OrderFilterUtils.filterAndSort(allOrders, currentQuery, statusFilter)
        orderAdapter.submitList(filtered)
        binding.rvOrders.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        binding.emptyState.root.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyState.tvEmptyTitle.setText(R.string.no_orders_yet)
        binding.emptyState.tvEmptySubtitle.setText(R.string.no_orders_subtitle)
        binding.emptyState.btnEmptyAction.visibility = View.GONE
    }

    private fun syncQuickChips() {
        val targetId = when (statusFilter) {
            OrderFilterUtils.StatusFilter.PENDING -> R.id.chipQuickPending
            OrderFilterUtils.StatusFilter.ACCEPTED -> R.id.chipQuickAccepted
            OrderFilterUtils.StatusFilter.IN_PROGRESS -> R.id.chipQuickInProgress
            OrderFilterUtils.StatusFilter.COMPLETED -> R.id.chipQuickCompleted
            OrderFilterUtils.StatusFilter.CLOSED -> R.id.chipQuickClosed
            OrderFilterUtils.StatusFilter.ALL -> R.id.chipQuickAll
        }
        if (binding.cgStatusQuickFilter.checkedChipId != targetId) {
            isUpdatingQuickChips = true
            binding.cgStatusQuickFilter.check(targetId)
            isUpdatingQuickChips = false
        }
    }

    private fun confirmAction(booking: Booking, nextStatus: String, messageRes: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.transaction_detail)
            .setMessage(messageRes)
            .setPositiveButton(R.string.yes) { _, _ ->
                bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_STATUS_FILTER = "key_status_filter"
    }
}
