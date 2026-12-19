package com.mumtaziawildan.mehrava.ui.quotation

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.databinding.ItemQuotationCardBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils

class QuotationAdapter(
    private val isVendorMode: Boolean,
    private val onPrimaryClick: (VendorQuotation) -> Unit,
    private val onSecondaryClick: (VendorQuotation) -> Unit
) : ListAdapter<VendorQuotation, QuotationAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemQuotationCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context

        holder.b.tvPartyName.text = if (isVendorMode) item.clientName.ifBlank { "Client" } else item.storeName.ifBlank { item.serviceName }
        holder.b.tvServiceName.text = item.serviceName.ifBlank { "Permintaan Kustom" }
        holder.b.tvEventMeta.text = "${item.eventDate} • ${item.eventLocation} • ${item.guestEstimate} Tamu (Est. ${CurrencyUtils.formatRupiah(item.budgetEstimate)})"
        holder.b.tvRequirements.text = item.clientRequirements

        val (badgeRes, fgColor, bgColor) = when (item.status) {
            VendorQuotation.STATUS_REQUESTED -> Triple(R.string.quotation_status_requested, R.color.status_pending, R.color.status_pending_bg)
            VendorQuotation.STATUS_QUOTED -> Triple(R.string.quotation_status_quoted, R.color.status_accepted, R.color.status_accepted_bg)
            VendorQuotation.STATUS_ACCEPTED -> Triple(R.string.quotation_status_accepted, R.color.status_accepted, R.color.status_accepted_bg)
            VendorQuotation.STATUS_DECLINED -> Triple(R.string.quotation_status_declined, R.color.status_rejected, R.color.status_rejected_bg)
            VendorQuotation.STATUS_CONVERTED -> Triple(R.string.quotation_status_converted, R.color.status_accepted, R.color.status_accepted_bg)
            else -> Triple(R.string.quotation_status_requested, R.color.status_pending, R.color.status_pending_bg)
        }
        holder.b.tvStatusBadge.setText(badgeRes)
        holder.b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, fgColor))
        holder.b.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColor))

        if (item.quotedPrice > 0.0) {
            holder.b.layoutQuotedSection.visibility = View.VISIBLE
            holder.b.tvQuotedPrice.text = CurrencyUtils.formatRupiah(item.quotedPrice)
            holder.b.tvQuotedDetails.text = "Uang Muka (DP): ${item.quotedDpPercent}% (${CurrencyUtils.formatRupiah(item.quotedPrice * item.quotedDpPercent / 100.0)})"
            if (item.vendorNotes.isNotBlank()) {
                holder.b.tvVendorNotes.visibility = View.VISIBLE
                holder.b.tvVendorNotes.text = "Catatan Vendor: ${item.vendorNotes}"
            } else {
                holder.b.tvVendorNotes.visibility = View.GONE
            }
        } else {
            holder.b.layoutQuotedSection.visibility = View.GONE
        }

        if (isVendorMode) {
            if (item.status == VendorQuotation.STATUS_REQUESTED) {
                holder.b.layoutActionButtons.visibility = View.VISIBLE
                holder.b.btnSecondaryAction.setText(R.string.quotation_decline)
                holder.b.btnPrimaryAction.setText(R.string.quotation_send_quote)
                holder.b.btnSecondaryAction.setOnClickListener { onSecondaryClick(item) }
                holder.b.btnPrimaryAction.setOnClickListener { onPrimaryClick(item) }
            } else {
                holder.b.layoutActionButtons.visibility = View.GONE
            }
        } else {
            when (item.status) {
                VendorQuotation.STATUS_QUOTED -> {
                    holder.b.layoutActionButtons.visibility = View.VISIBLE
                    holder.b.btnSecondaryAction.visibility = View.VISIBLE
                    holder.b.btnSecondaryAction.setText(R.string.quotation_decline_quote)
                    holder.b.btnPrimaryAction.setText(R.string.quotation_accept_and_book)
                    holder.b.btnSecondaryAction.setOnClickListener { onSecondaryClick(item) }
                    holder.b.btnPrimaryAction.setOnClickListener { onPrimaryClick(item) }
                }
                VendorQuotation.STATUS_ACCEPTED -> {
                    holder.b.layoutActionButtons.visibility = View.VISIBLE
                    holder.b.btnSecondaryAction.visibility = View.GONE
                    holder.b.btnPrimaryAction.setText(R.string.quotation_proceed_booking)
                    holder.b.btnPrimaryAction.setOnClickListener { onPrimaryClick(item) }
                }
                VendorQuotation.STATUS_CONVERTED -> {
                    if (item.convertedBookingId.isNotBlank()) {
                        holder.b.layoutActionButtons.visibility = View.VISIBLE
                        holder.b.btnSecondaryAction.visibility = View.GONE
                        holder.b.btnPrimaryAction.setText(R.string.view_detail)
                        holder.b.btnPrimaryAction.setOnClickListener { onPrimaryClick(item) }
                    } else {
                        holder.b.layoutActionButtons.visibility = View.GONE
                    }
                }
                else -> holder.b.layoutActionButtons.visibility = View.GONE
            }
        }
    }

    class VH(val b: ItemQuotationCardBinding) : RecyclerView.ViewHolder(b.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<VendorQuotation>() {
            override fun areItemsTheSame(a: VendorQuotation, b: VendorQuotation) = a.quotationId == b.quotationId
            override fun areContentsTheSame(a: VendorQuotation, b: VendorQuotation) = a == b
        }
    }
}
