package com.mumtaziawildan.mehrava.ui.vendor

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.CalendarDayItem
import com.mumtaziawildan.mehrava.data.model.CalendarViewMode
import com.mumtaziawildan.mehrava.databinding.ItemCalendarDayBinding
import java.time.LocalDate

class CalendarAdapter(
    private val mode: CalendarViewMode,
    private val onDateSelected: (CalendarDayItem) -> Unit
) : ListAdapter<CalendarDayItem, CalendarAdapter.DayViewHolder>(DiffCallback()) {

    private var selectedDate: LocalDate? = null

    fun setSelectedDate(date: LocalDate?) {
        val oldDate = selectedDate
        selectedDate = date
        currentList.forEachIndexed { index, item ->
            if (item.date == oldDate || item.date == selectedDate) {
                notifyItemChanged(index)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val binding = ItemCalendarDayBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DayViewHolder(
        private val binding: ItemCalendarDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CalendarDayItem) {
            val context = binding.root.context

            if (item.date == null) {
                binding.cardDay.visibility = View.INVISIBLE
                binding.root.setOnClickListener(null)
                return
            }

            binding.cardDay.visibility = View.VISIBLE
            binding.tvDayNumber.text = item.date.dayOfMonth.toString()

            val maxQuota = item.log?.maxQuota ?: item.defaultMaxQuota
            val bookedCount = item.log?.bookedCount ?: 0
            val holdCount = item.log?.holdCount ?: 0
            val isBlocked = item.log?.isBlockedManual ?: false
            val availableQuota = maxQuota - (bookedCount + holdCount)

            val colorGreen = Color.parseColor("#16A34A")
            val colorAmber = Color.parseColor("#D97706")
            val colorRed = Color.parseColor("#DC2626")
            val colorMuted = Color.parseColor("#94A3B8")

            val statusColor: Int
            val isBookableForClient: Boolean

            when {
                item.isPastDate -> {
                    statusColor = colorMuted
                    isBookableForClient = false
                }
                isBlocked || availableQuota <= 0 -> {
                    statusColor = colorRed
                    isBookableForClient = false
                }
                bookedCount > 0 || holdCount > 0 -> {
                    statusColor = colorAmber
                    isBookableForClient = true
                }
                else -> {
                    statusColor = colorGreen
                    isBookableForClient = true
                }
            }

            if (mode == CalendarViewMode.CLIENT) {
                binding.tvDayIndicator.text = "●"
                binding.tvDayIndicator.setTextColor(statusColor)
                binding.tvDayNumber.setTextColor(
                    if (isBookableForClient) ContextCompat.getColor(context, R.color.mehrava_text_primary)
                    else colorMuted
                )
            } else {
                binding.tvDayIndicator.setTextColor(statusColor)
                binding.tvDayIndicator.text = when {
                    isBlocked -> "LIBUR"
                    else -> "$bookedCount/$maxQuota"
                }
            }

            val isSelected = item.date == selectedDate
            if (isSelected) {
                binding.cardDay.strokeWidth = 3
                binding.cardDay.strokeColor = ContextCompat.getColor(context, R.color.mehrava_primary)
                binding.cardDay.setCardBackgroundColor(ContextCompat.getColor(context, R.color.mehrava_primary_container))
            } else {
                binding.cardDay.strokeWidth = 1
                binding.cardDay.strokeColor = ContextCompat.getColor(context, R.color.mehrava_border)
                binding.cardDay.setCardBackgroundColor(ContextCompat.getColor(context, R.color.mehrava_surface))
            }

            val isClickable = if (mode == CalendarViewMode.CLIENT) isBookableForClient else true
            binding.root.isEnabled = isClickable
            binding.root.alpha = if (item.isPastDate && mode == CalendarViewMode.CLIENT) 0.4f else 1.0f

            binding.root.setOnClickListener {
                if (isClickable) {
                    setSelectedDate(item.date)
                    onDateSelected(item)
                }
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<CalendarDayItem>() {
        override fun areItemsTheSame(oldItem: CalendarDayItem, newItem: CalendarDayItem): Boolean {
            return oldItem.date == newItem.date
        }

        override fun areContentsTheSame(oldItem: CalendarDayItem, newItem: CalendarDayItem): Boolean {
            return oldItem == newItem
        }
    }
}
