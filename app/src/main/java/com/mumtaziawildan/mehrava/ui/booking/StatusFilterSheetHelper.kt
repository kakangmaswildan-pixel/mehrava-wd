package com.mumtaziawildan.mehrava.ui.booking

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.DialogStatusFilterBinding
import com.mumtaziawildan.mehrava.utils.OrderFilterUtils

object StatusFilterSheetHelper {

    fun show(
        context: Context,
        layoutInflater: LayoutInflater,
        currentFilter: OrderFilterUtils.StatusFilter,
        onFilterSelected: (OrderFilterUtils.StatusFilter) -> Unit
    ) {
        val dialog = BottomSheetDialog(context)
        val sheetBinding = DialogStatusFilterBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.setBackgroundColor(Color.TRANSPARENT)
            bottomSheet?.let { sheet ->
                BottomSheetBehavior.from(sheet).apply {
                    skipCollapsed = true
                    state = BottomSheetBehavior.STATE_EXPANDED
                }
            }
        }

        sheetBinding.cgStatus.check(
            when (currentFilter) {
                OrderFilterUtils.StatusFilter.PENDING -> R.id.chipPending
                OrderFilterUtils.StatusFilter.ACCEPTED -> R.id.chipAccepted
                OrderFilterUtils.StatusFilter.IN_PROGRESS -> R.id.chipInProgress
                OrderFilterUtils.StatusFilter.COMPLETED -> R.id.chipCompleted
                OrderFilterUtils.StatusFilter.CLOSED -> R.id.chipClosed
                OrderFilterUtils.StatusFilter.ALL -> R.id.chipAll
            }
        )

        sheetBinding.btnClose.setOnClickListener { dialog.dismiss() }

        sheetBinding.btnResetFilter.setOnClickListener {
            onFilterSelected(OrderFilterUtils.StatusFilter.ALL)
            dialog.dismiss()
        }

        sheetBinding.btnApplyFilter.setOnClickListener {
            val selected = when (sheetBinding.cgStatus.checkedChipId) {
                R.id.chipPending -> OrderFilterUtils.StatusFilter.PENDING
                R.id.chipAccepted -> OrderFilterUtils.StatusFilter.ACCEPTED
                R.id.chipInProgress -> OrderFilterUtils.StatusFilter.IN_PROGRESS
                R.id.chipCompleted -> OrderFilterUtils.StatusFilter.COMPLETED
                R.id.chipClosed -> OrderFilterUtils.StatusFilter.CLOSED
                else -> OrderFilterUtils.StatusFilter.ALL
            }
            onFilterSelected(selected)
            dialog.dismiss()
        }

        dialog.show()
    }

    fun updateBadge(
        button: ImageButton,
        badge: TextView,
        filter: OrderFilterUtils.StatusFilter
    ) {
        val isActive = filter != OrderFilterUtils.StatusFilter.ALL
        badge.visibility = if (isActive) View.VISIBLE else View.GONE
        badge.text = "1"
        val tintColor = ContextCompat.getColor(
            button.context,
            if (isActive) R.color.mehrava_primary else R.color.mehrava_text_primary
        )
        ImageViewCompat.setImageTintList(button, ColorStateList.valueOf(tintColor))
        button.contentDescription = if (isActive) {
            button.context.getString(R.string.filter_active_desc, 1)
        } else {
            button.context.getString(R.string.filter_status_title)
        }
    }
}
