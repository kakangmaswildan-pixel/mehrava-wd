package com.mumtaziawildan.mehrava.utils

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.PaymentStatus
import kotlin.math.roundToLong

object PaymentCalculator {
    fun calculateDp(totalPrice: Double, dpPercent: Int): Double {
        val safePercent = dpPercent.coerceIn(1, 100)
        return ((totalPrice * safePercent / 100.0)).roundToLong().toDouble()
    }

    fun calculateRemaining(totalPrice: Double, dpAmount: Double): Double {
        return (totalPrice - dpAmount).coerceAtLeast(0.0)
    }

    fun applyBookingStatusBadge(view: TextView, statusRaw: String) {
        val ctx = view.context
        val status = runCatching { BookingStatus.valueOf(statusRaw) }.getOrDefault(BookingStatus.PENDING)
        val (textRes, fgRes, bgRes) = when (status) {
            BookingStatus.PENDING -> Triple(R.string.status_pending, R.color.status_pending, R.color.status_pending_bg)
            BookingStatus.ACCEPTED -> Triple(R.string.status_accepted, R.color.status_accepted, R.color.status_accepted_bg)
            BookingStatus.CONFIRMED -> Triple(R.string.status_confirmed, R.color.status_confirmed, R.color.status_confirmed_bg)
            BookingStatus.IN_PROGRESS -> Triple(R.string.status_in_progress, R.color.status_in_progress, R.color.status_in_progress_bg)
            BookingStatus.COMPLETED -> Triple(R.string.status_completed, R.color.status_completed, R.color.status_completed_bg)
            BookingStatus.REJECTED -> Triple(R.string.status_rejected, R.color.status_rejected, R.color.status_rejected_bg)
            BookingStatus.CANCELLED -> Triple(R.string.status_cancelled, R.color.status_cancelled, R.color.status_cancelled_bg)
        }
        view.text = ctx.getString(textRes)
        view.setTextColor(ContextCompat.getColor(ctx, fgRes))
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
    }

    fun applyPaymentStatusBadge(view: TextView, paymentStatusRaw: String) {
        val ctx = view.context
        val status = runCatching { PaymentStatus.valueOf(paymentStatusRaw) }.getOrDefault(PaymentStatus.UNPAID)
        val (textRes, fgRes, bgRes) = when (status) {
            PaymentStatus.UNPAID -> Triple(R.string.pay_unpaid, R.color.status_cancelled, R.color.status_cancelled_bg)
            PaymentStatus.DP_PENDING_VERIFICATION -> Triple(R.string.pay_dp_pending, R.color.status_pending, R.color.status_pending_bg)
            PaymentStatus.DP_PAID -> Triple(R.string.pay_dp_paid, R.color.status_accepted, R.color.status_accepted_bg)
            PaymentStatus.REMAINING_DUE -> Triple(R.string.pay_remaining_due, R.color.status_pending, R.color.status_pending_bg)
            PaymentStatus.FINAL_PENDING_VERIFICATION -> Triple(R.string.pay_final_pending, R.color.status_in_progress, R.color.status_in_progress_bg)
            PaymentStatus.FULLY_PAID -> Triple(R.string.pay_fully_paid, R.color.status_completed, R.color.status_completed_bg)
            PaymentStatus.PAYMENT_REJECTED -> Triple(R.string.pay_rejected, R.color.status_rejected, R.color.status_rejected_bg)
        }
        view.text = ctx.getString(textRes)
        view.setTextColor(ContextCompat.getColor(ctx, fgRes))
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
    }
}
