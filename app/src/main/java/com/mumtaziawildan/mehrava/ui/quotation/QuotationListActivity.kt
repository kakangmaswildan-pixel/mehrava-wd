package com.mumtaziawildan.mehrava.ui.quotation

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.databinding.ActivityQuotationListBinding
import com.mumtaziawildan.mehrava.databinding.DialogVendorQuoteBinding
import com.mumtaziawildan.mehrava.ui.booking.BookingActivity
import com.mumtaziawildan.mehrava.ui.booking.TransactionDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.QuotationViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class QuotationListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuotationListBinding
    private val quotationViewModel: QuotationViewModel by viewModels { ViewModelFactory(this) }
    private var isVendor: Boolean = false
    private var highlightId: String = ""
    private lateinit var quotationAdapter: QuotationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityQuotationListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        isVendor = intent.getBooleanExtra(EXTRA_IS_VENDOR, false)
        highlightId = intent.getStringExtra(EXTRA_HIGHLIGHT_ID).orEmpty()

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.title = getString(R.string.quotation_list_title)

        quotationAdapter = QuotationAdapter(
            isVendorMode = isVendor,
            onPrimaryClick = { quotation -> handlePrimaryAction(quotation) },
            onSecondaryClick = { quotation -> handleSecondaryAction(quotation) }
        )
        binding.rvQuotations.layoutManager = LinearLayoutManager(this)
        binding.rvQuotations.adapter = quotationAdapter

        observeData()

        if (isVendor) {
            quotationViewModel.loadVendorQuotations(user.uid)
        } else {
            quotationViewModel.loadClientQuotations(user.uid)
        }
    }

    private fun observeData() {
        val observer = androidx.lifecycle.Observer<Resource<List<VendorQuotation>>> { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = res.data
                    quotationAdapter.submitList(list)
                    binding.rvQuotations.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.text = getString(
                        if (isVendor) R.string.quotation_empty_vendor else R.string.quotation_empty_client
                    )
                    binding.emptyState.tvEmptySubtitle.text = ""
                    binding.emptyState.btnEmptyAction.visibility = View.GONE
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
        if (isVendor) {
            quotationViewModel.vendorQuotations.observe(this, observer)
        } else {
            quotationViewModel.clientQuotations.observe(this, observer)
        }

        quotationViewModel.actionEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Toast.makeText(this, R.string.status_updated, Toast.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun handlePrimaryAction(quotation: VendorQuotation) {
        if (isVendor) {
            showVendorQuoteDialog(quotation)
        } else {
            when (quotation.status) {
                VendorQuotation.STATUS_QUOTED -> {
                    quotationViewModel.respondAsClient(quotation, accept = true)
                    launchBookingActivity(quotation)
                }
                VendorQuotation.STATUS_ACCEPTED -> {
                    launchBookingActivity(quotation)
                }
                VendorQuotation.STATUS_CONVERTED -> {
                    if (quotation.convertedBookingId.isNotBlank()) {
                        startActivity(
                            Intent(this, TransactionDetailActivity::class.java)
                                .putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, quotation.convertedBookingId)
                                .putExtra(TransactionDetailActivity.EXTRA_IS_VENDOR, false)
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    private fun handleSecondaryAction(quotation: VendorQuotation) {
        if (isVendor) {
            quotationViewModel.sendVendorQuote(quotation, 0.0, 30, "Permintaan belum dapat dipenuhi.", accepted = false)
        } else {
            quotationViewModel.respondAsClient(quotation, accept = false)
        }
    }

    private fun showVendorQuoteDialog(quotation: VendorQuotation) {
        val dialog = MaterialAlertDialogBuilder(this)
        val dialogBinding = DialogVendorQuoteBinding.inflate(layoutInflater)
        dialog.setView(dialogBinding.root)

        dialogBinding.tvClientInfo.text = "Client: ${quotation.clientName} • Acara: ${quotation.eventDate} (${quotation.eventLocation})"
        if (quotation.quotedPrice > 0.0) {
            dialogBinding.etQuotedPrice.setText(quotation.quotedPrice.toLong().toString())
            dialogBinding.etQuotedDp.setText(quotation.quotedDpPercent.toString())
            dialogBinding.etVendorNotes.setText(quotation.vendorNotes)
        }

        val alertDialog = dialog.create()

        dialogBinding.btnSubmitQuote.setOnClickListener {
            val priceStr = dialogBinding.etQuotedPrice.text?.toString()?.trim().orEmpty()
            val dpStr = dialogBinding.etQuotedDp.text?.toString()?.trim().orEmpty()
            val notes = dialogBinding.etVendorNotes.text?.toString()?.trim().orEmpty()

            val price = priceStr.toDoubleOrNull() ?: 0.0
            val dp = dpStr.toIntOrNull() ?: 30

            quotationViewModel.sendVendorQuote(quotation, price, dp, notes, accepted = true)
            alertDialog.dismiss()
        }

        dialogBinding.btnDecline.setOnClickListener {
            quotationViewModel.sendVendorQuote(quotation, 0.0, 30, "Ditolak oleh vendor.", accepted = false)
            alertDialog.dismiss()
        }

        alertDialog.show()
    }

    private fun launchBookingActivity(quotation: VendorQuotation) {
        val intent = Intent(this, BookingActivity::class.java).apply {
            putExtra(BookingActivity.EXTRA_SERVICE_ID, quotation.serviceId)
            putExtra(BookingActivity.EXTRA_SERVICE_NAME, quotation.serviceName.ifBlank { "Permintaan Kustom" })
            putExtra(BookingActivity.EXTRA_SERVICE_PRICE, if (quotation.quotedPrice > 0.0) quotation.quotedPrice else quotation.budgetEstimate)
            putExtra(BookingActivity.EXTRA_VENDOR_ID, quotation.vendorId)
            putExtra(BookingActivity.EXTRA_STORE_ID, quotation.storeId)
            putExtra(BookingActivity.EXTRA_STORE_NAME, quotation.storeName)
            putExtra(BookingActivity.EXTRA_DP_PERCENT, quotation.quotedDpPercent)
            putExtra(BookingActivity.EXTRA_QUOTATION_ID, quotation.quotationId)
            putExtra(BookingActivity.EXTRA_EVENT_DATE, quotation.eventDate)
            putExtra(BookingActivity.EXTRA_EVENT_LOCATION, quotation.eventLocation)
            putExtra(BookingActivity.EXTRA_NOTE, quotation.clientRequirements)
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_IS_VENDOR = "extra_is_vendor"
        const val EXTRA_HIGHLIGHT_ID = "extra_highlight_id"
    }
}
