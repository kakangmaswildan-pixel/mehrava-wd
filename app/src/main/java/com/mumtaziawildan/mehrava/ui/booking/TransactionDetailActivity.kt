package com.mumtaziawildan.mehrava.ui.booking

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.PaymentRecord
import com.mumtaziawildan.mehrava.data.model.PaymentStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.databinding.ActivityTransactionDetailBinding
import com.mumtaziawildan.mehrava.databinding.ItemPaymentRecordBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.PaymentCalculator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionDetailBinding
    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(this) }
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }

    private var bookingId: String = ""
    private var isVendor: Boolean = false
    private var currentBooking: Booking? = null
    private var paymentList: List<PaymentRecord> = emptyList()
    private var pendingUploadType: String = PaymentRecord.TYPE_DP

    private val proofPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            showTransferConfirmationDialog(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        binding = ActivityTransactionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        bookingId = intent.getStringExtra(EXTRA_BOOKING_ID).orEmpty()
        isVendor = intent.getBooleanExtra(EXTRA_IS_VENDOR, false)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.inflateMenu(R.menu.menu_transaction_detail)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_chat) {
                val b = currentBooking ?: return@setOnMenuItemClickListener true
                val partnerName = if (isVendor) b.clientName else b.storeName
                val intent = Intent(this, ChatRoomActivity::class.java).apply {
                    putExtra(ChatRoomActivity.EXTRA_CLIENT_ID, b.clientId)
                    putExtra(ChatRoomActivity.EXTRA_VENDOR_ID, b.vendorId)
                    putExtra(ChatRoomActivity.EXTRA_BOOKING_ID, b.bookingId)
                    putExtra(ChatRoomActivity.EXTRA_PARTNER_NAME, partnerName)
                }
                startActivity(intent)
                true
            } else {
                false
            }
        }
        if (bookingId.isBlank()) {
            finish()
            return
        }

        setupClicks()
        observeData()
        bookingViewModel.loadBookingDetail(bookingId)
        marketplaceViewModel.loadPaymentsForBooking(bookingId)
    }

    private fun setupClicks() {
        binding.btnCopyAccount.setOnClickListener {
            val acc = currentBooking?.bankAccountNumberSnapshot.orEmpty()
            if (acc.isBlank()) return@setOnClickListener
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.bank_account_number), acc))
            Snackbar.make(binding.root, R.string.account_copied, Snackbar.LENGTH_SHORT).show()
        }

        binding.btnUploadDp.setOnClickListener {
            pendingUploadType = PaymentRecord.TYPE_DP
            proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnUploadFinal.setOnClickListener {
            pendingUploadType = PaymentRecord.TYPE_FINAL
            proofPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnCancelBooking.setOnClickListener {
            confirmBookingTransition(BookingStatus.CANCELLED.name, R.string.confirm_cancel_order)
        }
        binding.btnVendorAccept.setOnClickListener {
            confirmBookingTransition(BookingStatus.ACCEPTED.name, R.string.confirm_accept_order)
        }
        binding.btnVendorReject.setOnClickListener {
            confirmBookingTransition(BookingStatus.REJECTED.name, R.string.confirm_reject_order)
        }
        binding.btnVendorInProgress.setOnClickListener {
            confirmBookingTransition(BookingStatus.IN_PROGRESS.name, R.string.mark_in_progress)
        }
        binding.btnVendorComplete.setOnClickListener {
            confirmBookingTransition(BookingStatus.COMPLETED.name, R.string.confirm_complete_order)
        }
        binding.btnWriteReview.setOnClickListener {
            showReviewDialog()
        }
    }

    private fun observeData() {
        bookingViewModel.bookingDetail.observe(this) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    bindBooking(res.data)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        marketplaceViewModel.payments.observe(this) { res ->
            if (res is Resource.Success) {
                paymentList = res.data
                bindPaymentHistory(paymentList)
            }
        }

        marketplaceViewModel.isActionLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        marketplaceViewModel.actionEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Toast.makeText(this, R.string.status_updated, Toast.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        bookingViewModel.updateEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Toast.makeText(this, R.string.status_updated, Toast.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun bindBooking(booking: Booking) {
        currentBooking = booking
        val orderDisplay = booking.bookingCode.ifBlank { booking.bookingId.takeLast(6).uppercase() }
        binding.tvOrderId.text = getString(R.string.order_id, orderDisplay)
        binding.tvServiceName.text = booking.serviceName
        binding.tvPartyInfo.text = if (isVendor) {
            getString(R.string.label_client, booking.clientName.ifBlank { getString(R.string.client_fallback) })
        } else {
            getString(R.string.label_vendor, booking.storeName.ifBlank { getString(R.string.vendor_fallback) })
        }
        binding.tvEventDetails.text = "${booking.eventDate} • ${booking.eventLocation}"

        if (booking.note.isNotBlank()) {
            binding.tvClientNote.visibility = View.VISIBLE
            binding.tvClientNote.text = booking.note
        } else {
            binding.tvClientNote.visibility = View.GONE
        }

        if (booking.statusReason.isNotBlank()) {
            binding.tvStatusReason.visibility = View.VISIBLE
            binding.tvStatusReason.text = getString(R.string.status_reason_label, booking.statusReason)
        } else {
            binding.tvStatusReason.visibility = View.GONE
        }

        PaymentCalculator.applyBookingStatusBadge(binding.tvBookingStatus, booking.status)
        PaymentCalculator.applyPaymentStatusBadge(binding.tvPaymentStatus, booking.paymentStatus)

        val status = runCatching { BookingStatus.valueOf(booking.status) }.getOrDefault(BookingStatus.PENDING)
        val payStatus = runCatching { PaymentStatus.valueOf(booking.paymentStatus) }.getOrDefault(PaymentStatus.UNPAID)
        bindTimeline(status, payStatus)

        binding.tvTotalPrice.text = CurrencyUtils.formatRupiah(booking.servicePrice)
        binding.tvDpRemaining.text = getString(
            R.string.dp_remaining_summary,
            booking.dpPercent,
            CurrencyUtils.formatRupiah(booking.dpAmount),
            CurrencyUtils.formatRupiah(booking.remainingAmount)
        )

        val hasBank = booking.bankAccountNumberSnapshot.isNotBlank()
        binding.tvBankSnapshot.text = if (hasBank) {
            getString(
                R.string.bank_snapshot_format,
                booking.bankNameSnapshot,
                booking.bankAccountNumberSnapshot,
                booking.bankAccountHolderSnapshot
            )
        } else {
            getString(R.string.payment_disclaimer)
        }
        binding.btnCopyAccount.visibility = if (hasBank) View.VISIBLE else View.GONE

        if (isVendor) {
            binding.layoutClientActions.visibility = View.GONE
            binding.layoutVendorActions.visibility = View.VISIBLE
            binding.btnVendorAccept.visibility = if (status == BookingStatus.PENDING) View.VISIBLE else View.GONE
            binding.btnVendorReject.visibility = if (status == BookingStatus.PENDING) View.VISIBLE else View.GONE
            binding.btnVendorInProgress.visibility = if (status == BookingStatus.ACCEPTED || status == BookingStatus.CONFIRMED) View.VISIBLE else View.GONE
            binding.btnVendorComplete.visibility = if (status == BookingStatus.ACCEPTED || status == BookingStatus.CONFIRMED || status == BookingStatus.IN_PROGRESS) View.VISIBLE else View.GONE
        } else {
            binding.layoutVendorActions.visibility = View.GONE
            binding.layoutClientActions.visibility = View.VISIBLE
            val canUploadDp = (status == BookingStatus.ACCEPTED || status == BookingStatus.CONFIRMED) &&
                (payStatus == PaymentStatus.UNPAID || payStatus == PaymentStatus.PAYMENT_REJECTED)
            val canUploadFinal = payStatus == PaymentStatus.DP_PAID || payStatus == PaymentStatus.REMAINING_DUE
            binding.btnUploadDp.visibility = if (canUploadDp) View.VISIBLE else View.GONE
            binding.btnUploadFinal.visibility = if (canUploadFinal) View.VISIBLE else View.GONE
            binding.btnCancelBooking.visibility = if (status == BookingStatus.PENDING) View.VISIBLE else View.GONE
            binding.btnWriteReview.visibility =
                if (status == BookingStatus.COMPLETED && !booking.hasReview) View.VISIBLE else View.GONE
        }
        bindPaymentHistory(paymentList)
    }

    private fun bindTimeline(status: BookingStatus, payStatus: PaymentStatus) {
        val closed = status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED
        binding.cardTimeline.visibility = if (closed) View.GONE else View.VISIBLE
        if (closed) return

        val stepReached = when {
            status == BookingStatus.COMPLETED -> 5
            status == BookingStatus.IN_PROGRESS -> 4
            payStatus == PaymentStatus.DP_PAID ||
                payStatus == PaymentStatus.REMAINING_DUE ||
                payStatus == PaymentStatus.FINAL_PENDING_VERIFICATION ||
                payStatus == PaymentStatus.FULLY_PAID -> 3
            status == BookingStatus.ACCEPTED || status == BookingStatus.CONFIRMED -> 2
            else -> 1
        }

        val activeColor = ContextCompat.getColor(this, R.color.mehrava_primary)
        val inactiveColor = ContextCompat.getColor(this, R.color.mehrava_border)
        val activeText = ContextCompat.getColor(this, R.color.mehrava_text_primary)
        val inactiveText = ContextCompat.getColor(this, R.color.mehrava_text_muted)

        val dots = listOf(binding.dotStep1, binding.dotStep2, binding.dotStep3, binding.dotStep4, binding.dotStep5)
        val labels = listOf(binding.tvStep1, binding.tvStep2, binding.tvStep3, binding.tvStep4, binding.tvStep5)
        val lines = listOf(binding.lineStep1, binding.lineStep2, binding.lineStep3, binding.lineStep4)

        dots.forEachIndexed { idx, view ->
            val reached = idx < stepReached
            view.backgroundTintList = ColorStateList.valueOf(if (reached) activeColor else inactiveColor)
            labels[idx].setTextColor(if (reached) activeText else inactiveText)
        }
        lines.forEachIndexed { idx, view ->
            view.setBackgroundColor(if (idx < stepReached - 1) activeColor else inactiveColor)
        }
    }

    private fun bindPaymentHistory(payments: List<PaymentRecord>) {
        val valid = payments.filter { it.proofUrl.isNotBlank() }
        if (valid.isEmpty()) {
            binding.sectionPaymentHistory.visibility = View.GONE
            binding.containerPaymentHistory.removeAllViews()
            return
        }

        binding.sectionPaymentHistory.visibility = View.VISIBLE
        binding.containerPaymentHistory.removeAllViews()
        val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id"))

        valid.forEach { payment ->
            val itemBinding = ItemPaymentRecordBinding.inflate(layoutInflater, binding.containerPaymentHistory, false)
            itemBinding.tvProofTitle.text = getString(
                R.string.proof_card_title,
                payment.paymentType,
                CurrencyUtils.formatRupiah(payment.amount)
            )
            itemBinding.tvProofDate.text = if (payment.submittedAt > 0L) dateFmt.format(Date(payment.submittedAt)) else ""

            if (payment.referenceNumber.isNotBlank()) {
                itemBinding.tvProofReference.visibility = View.VISIBLE
                itemBinding.tvProofReference.text = "Ref/Bank: ${payment.referenceNumber}"
            } else {
                itemBinding.tvProofReference.visibility = View.GONE
            }

            if (payment.note.isNotBlank()) {
                itemBinding.tvProofNote.visibility = View.VISIBLE
                itemBinding.tvProofNote.text = "Catatan: ${payment.note}"
            } else {
                itemBinding.tvProofNote.visibility = View.GONE
            }

            if (payment.rejectionReason.isNotBlank()) {
                itemBinding.tvProofRejectionReason.visibility = View.VISIBLE
                itemBinding.tvProofRejectionReason.text = getString(R.string.status_reason_label, payment.rejectionReason)
            } else {
                itemBinding.tvProofRejectionReason.visibility = View.GONE
            }

            val (badgeRes, badgeFg, badgeBg) = when (payment.verificationStatus) {
                PaymentRecord.VERIFY_VERIFIED -> Triple(R.string.proof_status_verified, R.color.status_accepted, R.color.status_accepted_bg)
                PaymentRecord.VERIFY_REJECTED -> Triple(R.string.proof_status_rejected, R.color.status_rejected, R.color.status_rejected_bg)
                else -> Triple(R.string.proof_status_pending, R.color.status_pending, R.color.status_pending_bg)
            }
            itemBinding.tvVerifyBadge.setText(badgeRes)
            itemBinding.tvVerifyBadge.setTextColor(ContextCompat.getColor(this, badgeFg))
            itemBinding.tvVerifyBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, badgeBg))

            Glide.with(this)
                .load(payment.proofUrl)
                .placeholder(R.drawable.img_service_placeholder)
                .error(R.drawable.img_service_placeholder)
                .into(itemBinding.ivProof)

            itemBinding.ivProof.setOnClickListener { showReceiptZoomDialog(payment.proofUrl) }

            val showVerify = isVendor && payment.verificationStatus == PaymentRecord.VERIFY_PENDING
            itemBinding.layoutVerifyButtons.visibility = if (showVerify) View.VISIBLE else View.GONE
            if (showVerify) {
                itemBinding.btnVerifyProof.setText(
                    if (payment.paymentType == PaymentRecord.TYPE_DP) R.string.verify_dp_payment else R.string.verify_final_payment
                )
                itemBinding.btnVerifyProof.setOnClickListener { confirmPaymentDecision(payment, true) }
                itemBinding.btnRejectProof.setOnClickListener { confirmPaymentDecision(payment, false) }
            }

            binding.containerPaymentHistory.addView(itemBinding.root)
        }
    }

    private fun showTransferConfirmationDialog(uri: Uri) {
        val booking = currentBooking ?: return
        val amount = if (pendingUploadType == PaymentRecord.TYPE_DP) booking.dpAmount else booking.remainingAmount
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val ivThumb = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (160 * resources.displayMetrics.density).toInt()
            ).apply { bottomMargin = pad / 2 }
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = getString(R.string.view_transfer_proof)
        }
        Glide.with(this).load(uri).into(ivThumb)

        val tilRef = TextInputLayout(this).apply {
            hint = getString(R.string.payment_reference_label)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = pad / 2 }
        }
        val etRef = TextInputEditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT
        }
        tilRef.addView(etRef)

        val tilNote = TextInputLayout(this).apply {
            hint = getString(R.string.payment_note_label)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val etNote = TextInputEditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
        }
        tilNote.addView(etNote)

        container.addView(ivThumb)
        container.addView(tilRef)
        container.addView(tilNote)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.payment_confirm_title)
            .setView(container)
            .setPositiveButton(R.string.payment_upload_submit) { _, _ ->
                val refNo = etRef.text?.toString()?.trim().orEmpty()
                val note = etNote.text?.toString()?.trim().orEmpty()
                marketplaceViewModel.submitPaymentProof(
                    bookingId = booking.bookingId,
                    clientId = booking.clientId,
                    vendorId = booking.vendorId,
                    paymentType = pendingUploadType,
                    amount = amount,
                    note = note,
                    proofUri = uri,
                    storeId = booking.storeId,
                    referenceNumber = refNo
                )
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun showReasonInputDialog(titleRes: Int, onSubmit: (String) -> Unit) {
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val til = TextInputLayout(this).apply {
            hint = getString(R.string.rejection_reason_label)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val et = TextInputEditText(this).apply {
            minLines = 2
        }
        til.addView(et)
        container.addView(til)

        MaterialAlertDialogBuilder(this)
            .setTitle(titleRes)
            .setView(container)
            .setPositiveButton(R.string.yes) { _, _ ->
                val reason = et.text?.toString()?.trim().orEmpty()
                if (reason.isBlank()) {
                    Toast.makeText(this, R.string.rejection_reason_required, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onSubmit(reason)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun showReceiptZoomDialog(imageUrl: String) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        val container = android.widget.FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        val imageView = ImageView(this).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = getString(R.string.view_transfer_proof)
        }
        val closeBtn = ImageButton(this).apply {
            val sizePx = (48 * resources.displayMetrics.density).toInt()
            val marginPx = (16 * resources.displayMetrics.density).toInt()
            layoutParams = android.widget.FrameLayout.LayoutParams(sizePx, sizePx).apply {
                gravity = android.view.Gravity.TOP or android.view.Gravity.END
                setMargins(marginPx, marginPx, marginPx, marginPx)
            }
            setBackgroundResource(R.drawable.bg_avatar_circle)
            backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this@TransactionDetailActivity, R.color.mehrava_scrim_dark))
            setImageResource(R.drawable.ic_close)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            contentDescription = getString(R.string.close)
            setOnClickListener { dialog.dismiss() }
        }
        container.addView(imageView)
        container.addView(closeBtn)

        Glide.with(this).load(imageUrl).placeholder(R.drawable.img_service_placeholder).into(imageView)
        dialog.setContentView(container)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.show()
    }

    private fun confirmBookingTransition(nextStatus: String, messageRes: Int) {
        val booking = currentBooking ?: return
        if (nextStatus == BookingStatus.REJECTED.name) {
            showReasonInputDialog(R.string.confirm_reject_order) { reason ->
                bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus, reason)
            }
        } else {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.transaction_detail)
                .setMessage(messageRes)
                .setPositiveButton(R.string.yes) { _, _ ->
                    bookingViewModel.updateBookingStatus(booking.bookingId, nextStatus)
                }
                .setNegativeButton(R.string.no, null)
                .show()
        }
    }

    private fun confirmPaymentDecision(payment: PaymentRecord, approved: Boolean) {
        val booking = currentBooking ?: return
        if (!approved) {
            showReasonInputDialog(R.string.reject_payment) { reason ->
                marketplaceViewModel.verifyPayment(
                    payment = payment,
                    approved = false,
                    clientId = booking.clientId,
                    verifiedBy = booking.vendorId,
                    rejectionReason = reason
                )
            }
        } else {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.verify_dp_payment)
                .setMessage(R.string.confirm_verify_payment)
                .setPositiveButton(R.string.yes) { _, _ ->
                    marketplaceViewModel.verifyPayment(
                        payment = payment,
                        approved = true,
                        clientId = booking.clientId,
                        verifiedBy = booking.vendorId
                    )
                }
                .setNegativeButton(R.string.no, null)
                .show()
        }
    }

    private fun showReviewDialog() {
        val booking = currentBooking ?: return
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val ratingBar = RatingBar(this).apply {
            numStars = 5
            stepSize = 1f
            rating = 5f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val tilComment = TextInputLayout(this).apply {
            hint = getString(R.string.review_comment_hint)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = pad / 2
            }
        }
        val etComment = TextInputEditText(this).apply {
            minLines = 3
        }
        tilComment.addView(etComment)
        container.addView(ratingBar)
        container.addView(tilComment)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.review_dialog_title)
            .setView(container)
            .setPositiveButton(R.string.review_submit) { _, _ ->
                val review = Review(
                    reviewId = booking.bookingId,
                    bookingId = booking.bookingId,
                    storeId = booking.storeId,
                    serviceId = booking.serviceId,
                    clientId = booking.clientId,
                    clientName = booking.clientName.ifBlank { getString(R.string.client_fallback) },
                    rating = ratingBar.rating.toInt().coerceIn(1, 5),
                    comment = etComment.text?.toString()?.trim().orEmpty()
                )
                marketplaceViewModel.submitReview(review)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    companion object {
        const val EXTRA_BOOKING_ID = "extra_booking_id"
        const val EXTRA_IS_VENDOR = "extra_is_vendor"
    }
}
