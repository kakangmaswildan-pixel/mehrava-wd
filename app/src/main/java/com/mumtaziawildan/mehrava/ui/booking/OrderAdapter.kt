package com.mumtaziawildan.mehrava.ui.booking

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.databinding.ItemOrderCardBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils

class OrderAdapter(
    private val isVendorView: Boolean,
    private val onPrimaryAction: (Booking) -> Unit,
    private val onSecondaryAction: (Booking) -> Unit
) : ListAdapter<Booking, OrderAdapter.OrderViewHolder>(OrderDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OrderViewHolder(private val binding: ItemOrderCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            binding.apply {
                tvOrderId.text = binding.root.context.getString(R.string.order_id, booking.bookingId.takeLast(6))
                tvServiceName.text = booking.serviceName
                tvOtherPartyName.text = if (isVendorView) {
                    "Client: ${booking.clientName}"
                } else {
                    "Harga: ${CurrencyUtils.formatRupiah(booking.servicePrice)}"
                }
                tvEventDate.text = booking.eventDate
                tvEventLocation.text = booking.eventLocation
                tvPrice.text = CurrencyUtils.formatRupiah(booking.servicePrice)

                if (booking.note.isNotEmpty()) {
                    tvNote.visibility = View.VISIBLE
                    tvNote.text = "Catatan: ${booking.note}"
                } else {
                    tvNote.visibility = View.GONE
                }

                // Status Badge Color
                val context = root.context
                val statusEnum = try {
                    BookingStatus.valueOf(booking.status)
                } catch (e: Exception) {
                    BookingStatus.PENDING
                }

                val (badgeBg, badgeText) = when (statusEnum) {
                    BookingStatus.PENDING -> Pair(R.color.status_pending, R.string.status_pending)
                    BookingStatus.ACCEPTED -> Pair(R.color.status_accepted, R.string.status_accepted)
                    BookingStatus.REJECTED -> Pair(R.color.status_rejected, R.string.status_rejected)
                    BookingStatus.CANCELLED -> Pair(R.color.status_cancelled, R.string.status_cancelled)
                    BookingStatus.COMPLETED -> Pair(R.color.status_completed, R.string.status_completed)
                }

                tvStatusBadge.text = context.getString(badgeText)
                tvStatusBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, badgeBg)
                )

                // Actions Setup
                layoutActions.visibility = View.GONE
                btnActionPrimary.visibility = View.GONE
                btnActionSecondary.visibility = View.GONE

                if (isVendorView) {
                    when (statusEnum) {
                        BookingStatus.PENDING -> {
                            layoutActions.visibility = View.VISIBLE
                            btnActionPrimary.visibility = View.VISIBLE
                            btnActionPrimary.text = context.getString(R.string.accept)
                            btnActionPrimary.setOnClickListener { onPrimaryAction(booking) }

                            btnActionSecondary.visibility = View.VISIBLE
                            btnActionSecondary.text = context.getString(R.string.reject)
                            btnActionSecondary.setOnClickListener { onSecondaryAction(booking) }
                        }
                        BookingStatus.ACCEPTED -> {
                            layoutActions.visibility = View.VISIBLE
                            btnActionPrimary.visibility = View.VISIBLE
                            btnActionPrimary.text = context.getString(R.string.complete)
                            btnActionPrimary.setOnClickListener { onPrimaryAction(booking) }
                        }
                        else -> {
                            layoutActions.visibility = View.GONE
                        }
                    }
                } else { // Client View
                    if (statusEnum == BookingStatus.PENDING) {
                        layoutActions.visibility = View.VISIBLE
                        btnActionSecondary.visibility = View.VISIBLE
                        btnActionSecondary.text = context.getString(R.string.cancel_order)
                        btnActionSecondary.setOnClickListener { onSecondaryAction(booking) }
                    } else {
                        layoutActions.visibility = View.GONE
                    }
                }
            }
        }
    }

    class OrderDiffCallback : DiffUtil.ItemCallback<Booking>() {
        override fun areItemsTheSame(oldItem: Booking, newItem: Booking): Boolean {
            return oldItem.bookingId == newItem.bookingId
        }

        override fun areContentsTheSame(oldItem: Booking, newItem: Booking): Boolean {
            return oldItem == newItem
        }
    }
}