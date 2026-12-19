package com.mumtaziawildan.mehrava.ui.booking

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.databinding.ItemOrderCardBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.PaymentCalculator

class OrderAdapter(
    private val isVendorMode: Boolean,
    private val onDetailClick: ((Booking) -> Unit)? = null,
    private val onCancelClick: ((Booking) -> Unit)? = null,
    private val onAcceptClick: ((Booking) -> Unit)? = null,
    private val onRejectClick: ((Booking) -> Unit)? = null,
    private val onCompleteClick: ((Booking) -> Unit)? = null,
    private val onChatClick: ((Booking) -> Unit)? = null
) : ListAdapter<Booking, OrderAdapter.OrderVH>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderVH {
        val binding = ItemOrderCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderVH(binding)
    }

    override fun onBindViewHolder(holder: OrderVH, position: Int) {
        val booking = getItem(position)
        val b = holder.binding
        val ctx = b.root.context

        val rawCode = booking.bookingCode.ifBlank { booking.bookingId.takeLast(6).uppercase() }
        val cleanCode = rawCode.removePrefix("#")
        b.tvOrderId.text = ctx.getString(R.string.order_id, cleanCode)
        b.tvPrice.text = CurrencyUtils.formatRupiah(booking.servicePrice)
        b.tvServiceName.text = booking.serviceName
        b.tvMeta.text = if (isVendorMode) {
            ctx.getString(R.string.label_client, booking.clientName.ifBlank { ctx.getString(R.string.client_fallback) })
        } else {
            ctx.getString(R.string.label_vendor, booking.storeName.ifBlank { ctx.getString(R.string.vendor_fallback) })
        }
        b.tvEventInfo.text = listOfNotNull(
            booking.eventDate.takeIf { it.isNotBlank() },
            booking.eventLocation.takeIf { it.isNotBlank() }
        ).joinToString(" • ")

        PaymentCalculator.applyBookingStatusBadge(b.tvBookingStatus, booking.status)
        PaymentCalculator.applyPaymentStatusBadge(b.tvPaymentStatus, booking.paymentStatus)

        b.btnCancel.visibility = View.GONE
        b.btnAccept.visibility = View.GONE
        b.btnReject.visibility = View.GONE
        b.btnComplete.visibility = View.GONE

        val status = runCatching { BookingStatus.valueOf(booking.status) }.getOrDefault(BookingStatus.PENDING)
        if (isVendorMode) {
            when (status) {
                BookingStatus.PENDING -> {
                    if (onRejectClick != null) b.btnReject.visibility = View.VISIBLE
                    if (onAcceptClick != null) b.btnAccept.visibility = View.VISIBLE
                }
                BookingStatus.ACCEPTED, BookingStatus.CONFIRMED, BookingStatus.IN_PROGRESS -> {
                    if (onCompleteClick != null) b.btnComplete.visibility = View.VISIBLE
                }
                else -> Unit
            }
        } else {
            if (status == BookingStatus.PENDING && onCancelClick != null) {
                b.btnCancel.visibility = View.VISIBLE
            }
        }

        b.btnChat.setOnClickListener {
            if (onChatClick != null) {
                onChatClick.invoke(booking)
            } else {
                val partnerName = if (isVendorMode) booking.clientName else booking.storeName
                val intent = Intent(ctx, ChatRoomActivity::class.java).apply {
                    putExtra(ChatRoomActivity.EXTRA_CLIENT_ID, booking.clientId)
                    putExtra(ChatRoomActivity.EXTRA_VENDOR_ID, booking.vendorId)
                    putExtra(ChatRoomActivity.EXTRA_BOOKING_ID, booking.bookingId)
                    putExtra(ChatRoomActivity.EXTRA_PARTNER_NAME, partnerName)
                }
                ctx.startActivity(intent)
            }
        }

        b.btnDetail.setOnClickListener { onDetailClick?.invoke(booking) }
        b.root.setOnClickListener { onDetailClick?.invoke(booking) }
        b.btnCancel.setOnClickListener { onCancelClick?.invoke(booking) }
        b.btnAccept.setOnClickListener { onAcceptClick?.invoke(booking) }
        b.btnReject.setOnClickListener { onRejectClick?.invoke(booking) }
        b.btnComplete.setOnClickListener { onCompleteClick?.invoke(booking) }
    }

    class OrderVH(val binding: ItemOrderCardBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Booking>() {
            override fun areItemsTheSame(oldItem: Booking, newItem: Booking) = oldItem.bookingId == newItem.bookingId
            override fun areContentsTheSame(oldItem: Booking, newItem: Booking) = oldItem == newItem
        }
    }
}
