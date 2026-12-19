package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.PaymentStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.databinding.FragmentVendorDashboardBinding
import com.mumtaziawildan.mehrava.ui.booking.OrderAdapter
import com.mumtaziawildan.mehrava.ui.booking.TransactionDetailActivity
import com.mumtaziawildan.mehrava.ui.notification.NotificationActivity
import com.mumtaziawildan.mehrava.ui.service.AddEditServiceActivity
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.QuotationViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorDashboardFragment : Fragment() {

    private var _binding: FragmentVendorDashboardBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val bookingViewModel: BookingViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val quotationViewModel: QuotationViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var orderAdapter: OrderAdapter
    private var myStores: List<Store> = emptyList()
    private var hasPausedOnce: Boolean = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVendorDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = authViewModel.getCurrentUser() ?: return
        binding.tvGreeting.text = getString(
            R.string.hello_user,
            user.displayName?.ifBlank { getString(R.string.vendor_fallback) } ?: getString(R.string.vendor_fallback)
        )

        orderAdapter = OrderAdapter(
            isVendorMode = true,
            onDetailClick = { openTransaction(it) },
            onAcceptClick = { confirmAction(it, BookingStatus.ACCEPTED.name, R.string.confirm_accept_order) },
            onRejectClick = { confirmAction(it, BookingStatus.REJECTED.name, R.string.confirm_reject_order) },
            onCompleteClick = { confirmAction(it, BookingStatus.COMPLETED.name, R.string.confirm_complete_order) }
        )
        binding.rvRecentOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentOrders.adapter = orderAdapter

        binding.btnNotifications.setOnClickListener {
            startActivity(
                Intent(requireContext(), NotificationActivity::class.java)
                    .putExtra(NotificationActivity.EXTRA_IS_VENDOR, true)
            )
        }
        binding.cardActiveStore.setOnClickListener { showStoreSelector() }
        binding.cardQuotationLeads.setOnClickListener {
            startActivity(
                Intent(requireContext(), com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity::class.java)
                    .putExtra(com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity.EXTRA_IS_VENDOR, true)
            )
        }
        binding.btnAddService.setOnClickListener {
            startActivity(Intent(requireContext(), AddEditServiceActivity::class.java))
        }
        binding.btnPortfolio.setOnClickListener {
            startActivity(Intent(requireContext(), PortfolioManageActivity::class.java))
        }
        binding.btnAvailability.setOnClickListener {
            startActivity(Intent(requireContext(), AvailabilityActivity::class.java))
        }
        binding.btnGoOrders.setOnClickListener { (activity as? VendorMainActivity)?.navigateToOrders() }
        binding.btnSeeAllOrders.setOnClickListener { (activity as? VendorMainActivity)?.navigateToOrders() }

        observeData()
        bookingViewModel.loadVendorBookings(user.uid)
        marketplaceViewModel.loadOwnerStores(user.uid)
        quotationViewModel.loadVendorQuotations(user.uid)
    }

    override fun onPause() {
        super.onPause()
        hasPausedOnce = true
    }

    override fun onResume() {
        super.onResume()
        if (hasPausedOnce) {
            authViewModel.getCurrentUser()?.uid?.let { uid ->
                marketplaceViewModel.loadOwnerStores(uid)
            }
        }
    }

    private fun observeData() {
        marketplaceViewModel.ownerStores.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                myStores = res.data
                val savedId = ThemePreferenceManager.getActiveStoreId(requireContext())
                val active = myStores.find { it.storeId == savedId } ?: myStores.firstOrNull()
                if (active != null) {
                    ThemePreferenceManager.setActiveStoreId(requireContext(), active.storeId)
                    binding.tvActiveStoreName.text = active.name
                    Glide.with(this)
                        .load(active.logoUrl.ifBlank { null })
                        .placeholder(R.drawable.img_launcher_monogram)
                        .error(R.drawable.img_launcher_monogram)
                        .centerCrop()
                        .into(binding.ivActiveStoreLogo)
                    if (active.hasPromo()) {
                        binding.tvActiveStorePromo.visibility = View.VISIBLE
                        binding.tvActiveStorePromo.text = getString(
                            R.string.store_promo_status_active,
                            active.promoHeadline.ifBlank { active.effectivePromoBadge() }
                        )
                    } else {
                        binding.tvActiveStorePromo.visibility = View.GONE
                    }
                } else {
                    ThemePreferenceManager.setActiveStoreId(requireContext(), "")
                    binding.tvActiveStoreName.setText(R.string.create_store)
                    binding.ivActiveStoreLogo.setImageResource(R.drawable.img_launcher_monogram)
                    binding.tvActiveStorePromo.visibility = View.GONE
                }
            }
        }

        bookingViewModel.vendorBookings.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = res.data
                    binding.tvTotalBooking.text = list.size.toString()
                    binding.tvPendingCount.text = list.count { it.status == BookingStatus.PENDING.name }.toString()
                    binding.tvActiveCount.text = list.count {
                        it.status == BookingStatus.ACCEPTED.name ||
                            it.status == BookingStatus.CONFIRMED.name ||
                            it.status == BookingStatus.IN_PROGRESS.name
                    }.toString()
                    binding.tvCompletedCount.text = list.count { it.status == BookingStatus.COMPLETED.name }.toString()

                    val verifiedTotal = list.sumOf { b ->
                        when (b.paymentStatus) {
                            PaymentStatus.FULLY_PAID.name -> b.servicePrice
                            PaymentStatus.DP_PAID.name,
                            PaymentStatus.REMAINING_DUE.name,
                            PaymentStatus.FINAL_PENDING_VERIFICATION.name -> b.dpAmount
                            else -> 0.0
                        }
                    }
                    binding.tvVerifiedRevenue.text = CurrencyUtils.formatRupiah(verifiedTotal)
                    val dpPending = list.count { it.paymentStatus == PaymentStatus.DP_PENDING_VERIFICATION.name }
                    val finalPending = list.count { it.paymentStatus == PaymentStatus.FINAL_PENDING_VERIFICATION.name }
                    binding.tvDpPendingSummary.text = getString(
                        R.string.payment_summary_count,
                        getString(R.string.dp_pending_count),
                        dpPending
                    )
                    binding.tvFinalPendingSummary.text = getString(
                        R.string.payment_summary_count,
                        getString(R.string.final_pending_count),
                        finalPending
                    )

                    val recent = list.take(5)
                    orderAdapter.submitList(recent)
                    binding.rvRecentOrders.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.setText(R.string.no_orders_yet)
                    binding.emptyState.tvEmptySubtitle.setText(R.string.no_orders_subtitle)
                    binding.emptyState.btnEmptyAction.visibility = View.GONE
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_SHORT).show()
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

        quotationViewModel.vendorQuotations.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                val pendingQuotations = res.data.count { it.status == com.mumtaziawildan.mehrava.data.model.VendorQuotation.STATUS_REQUESTED }
                binding.tvQuotationLeadsCount.text = getString(R.string.quotation_leads_pending_fmt, pendingQuotations)
            }
        }
    }

    private fun showStoreSelector() {
        if (myStores.isEmpty()) {
            val intent = Intent(requireContext(), StoreFormActivity::class.java).apply {
                putExtra(StoreFormActivity.EXTRA_STORE_COUNT, 0)
            }
            startActivity(intent)
            return
        }
        if (myStores.size == 1) {
            val singleStore = myStores.first()
            val options = arrayOf(
                getString(R.string.single_store_action_edit),
                getString(R.string.single_store_action_view),
                getString(R.string.store_manage_catalog)
            )
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(singleStore.name)
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> {
                            startActivity(
                                Intent(requireContext(), StoreFormActivity::class.java)
                                    .putExtra(StoreFormActivity.EXTRA_STORE_ID, singleStore.storeId)
                                    .putExtra(StoreFormActivity.EXTRA_STORE_COUNT, 1)
                            )
                        }
                        1 -> {
                            startActivity(
                                Intent(requireContext(), VendorDetailActivity::class.java)
                                    .putExtra(VendorDetailActivity.EXTRA_STORE_ID, singleStore.storeId)
                            )
                        }
                        2 -> (activity as? VendorMainActivity)?.navigateToCatalog()
                    }
                }
                .show()
            return
        }
        val names = myStores.map { it.name }.toTypedArray()
        val activeId = ThemePreferenceManager.getActiveStoreId(requireContext())
        val selectedIdx = myStores.indexOfFirst { it.storeId == activeId }.coerceAtLeast(0)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.select_store)
            .setSingleChoiceItems(names, selectedIdx) { dialog, which ->
                val chosen = myStores[which]
                ThemePreferenceManager.setActiveStoreId(requireContext(), chosen.storeId)
                binding.tvActiveStoreName.text = chosen.name
                dialog.dismiss()
            }
            .setNeutralButton(R.string.nav_catalog) { _, _ ->
                (activity as? VendorMainActivity)?.navigateToCatalog()
            }
            .show()
    }

    private fun confirmAction(booking: Booking, nextStatus: String, messageRes: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.order_summary)
            .setMessage(messageRes)
            .setPositiveButton(R.string.yes) { _, _ ->
                bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun openTransaction(booking: Booking) {
        val intent = Intent(requireContext(), TransactionDetailActivity::class.java)
        intent.putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, booking.bookingId)
        intent.putExtra(TransactionDetailActivity.EXTRA_IS_VENDOR, true)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}