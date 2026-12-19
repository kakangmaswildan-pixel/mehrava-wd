package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.CalendarViewMode
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.VendorCalendarLog
import com.mumtaziawildan.mehrava.databinding.FragmentAvailabilityBinding
import com.mumtaziawildan.mehrava.ui.booking.OrderAdapter
import com.mumtaziawildan.mehrava.ui.booking.TransactionDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.CalendarUtils
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.BookingViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class AvailabilityFragment : Fragment() {

    private var _binding: FragmentAvailabilityBinding? = null
    private val binding get() = _binding!!

    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(requireContext()) }
    private val bookingViewModel: BookingViewModel by viewModels { ViewModelFactory(requireContext()) }

    private var currentYearMonth: YearMonth = YearMonth.now()
    private val monthDisplayFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id"))
    private val displayFormat = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id"))

    private var selectedDate: LocalDate = LocalDate.now()
    private var vendorId: String = ""
    private var storeId: String = ""
    private var rawAvailabilityList: List<AvailabilitySlot> = emptyList()
    private var allVendorBookings: List<Booking> = emptyList()
    private lateinit var calendarAdapter: CalendarAdapter
    private lateinit var orderAdapter: OrderAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAvailabilityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        vendorId = user.uid
        storeId = ThemePreferenceManager.getActiveStoreId(requireContext())

        calendarAdapter = CalendarAdapter(CalendarViewMode.VENDOR) { selectedItem ->
            if (selectedItem.date != null) {
                selectedDate = selectedItem.date
                updateSelectedDateUi()
            }
        }
        binding.rvCalendarDays.apply {
            layoutManager = GridLayoutManager(requireContext(), 7)
            adapter = calendarAdapter
            itemAnimator = null
        }

        orderAdapter = OrderAdapter(
            isVendorMode = true,
            onDetailClick = { booking ->
                val intent = Intent(requireContext(), TransactionDetailActivity::class.java).apply {
                    putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, booking.bookingId)
                    putExtra(TransactionDetailActivity.EXTRA_IS_VENDOR, true)
                }
                startActivity(intent)
            },
            onAcceptClick = { booking ->
                bookingViewModel.updateBookingStatus(booking.bookingId, com.mumtaziawildan.mehrava.data.model.BookingStatus.ACCEPTED.name)
            },
            onRejectClick = { booking ->
                bookingViewModel.updateBookingStatus(booking.bookingId, com.mumtaziawildan.mehrava.data.model.BookingStatus.REJECTED.name)
            },
            onCompleteClick = { booking ->
                bookingViewModel.updateBookingStatus(booking.bookingId, com.mumtaziawildan.mehrava.data.model.BookingStatus.COMPLETED.name)
            }
        )
        binding.rvMonthBookings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMonthBookings.adapter = orderAdapter

        binding.btnPrevMonth.setOnClickListener {
            currentYearMonth = currentYearMonth.minusMonths(1)
            renderCalendar()
        }
        binding.btnNextMonth.setOnClickListener {
            currentYearMonth = currentYearMonth.plusMonths(1)
            renderCalendar()
        }

        binding.btnMarkAvailable.setOnClickListener {
            val dateStr = selectedDate.toString()
            marketplaceViewModel.setAvailabilityStatus(storeId, vendorId, dateStr, AvailabilitySlot.STATUS_AVAILABLE)
        }
        binding.btnMarkUnavailable.setOnClickListener {
            val dateStr = selectedDate.toString()
            marketplaceViewModel.setAvailabilityStatus(storeId, vendorId, dateStr, AvailabilitySlot.STATUS_UNAVAILABLE)
        }

        renderCalendar()
        updateSelectedDateUi()
        observeData()
        marketplaceViewModel.loadOwnerStores(vendorId)
        marketplaceViewModel.loadAvailability(vendorId, storeId)
        bookingViewModel.loadVendorBookings(vendorId)
    }

    private fun renderCalendar() {
        if (_binding == null) return
        binding.tvCurrentMonth.text = currentYearMonth.format(monthDisplayFormatter).replaceFirstChar { it.uppercase() }

        val calendarLogs = rawAvailabilityList.map { slot ->
            VendorCalendarLog(
                eventDate = slot.date,
                storeId = storeId,
                vendorId = vendorId,
                maxQuota = 1,
                bookedCount = if (slot.status == AvailabilitySlot.STATUS_BOOKED) 1 else 0,
                holdCount = if (slot.status == AvailabilitySlot.STATUS_PENDING) 1 else 0,
                isBlockedManual = slot.status == AvailabilitySlot.STATUS_UNAVAILABLE
            )
        }

        val days = CalendarUtils.generateMonthDays(currentYearMonth, calendarLogs, defaultMaxQuota = 1)
        calendarAdapter.submitList(days)
        calendarAdapter.setSelectedDate(selectedDate)

        filterBookingsForMonth(currentYearMonth.year, currentYearMonth.monthValue)
    }

    private fun observeData() {
        marketplaceViewModel.ownerStores.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success && storeId.isBlank()) {
                val active = res.data.firstOrNull()
                if (active != null) {
                    storeId = active.storeId
                    ThemePreferenceManager.setActiveStoreId(requireContext(), active.storeId)
                    marketplaceViewModel.loadAvailability(vendorId, storeId)
                }
            }
        }

        marketplaceViewModel.availability.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    rawAvailabilityList = res.data
                    renderCalendar()
                    updateSelectedDateUi()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_SHORT).show()
                }
            }
        }

        bookingViewModel.vendorBookings.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                allVendorBookings = res.data
                filterBookingsForMonth(currentYearMonth.year, currentYearMonth.monthValue)
            }
        }

        marketplaceViewModel.actionEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Snackbar.make(binding.root, R.string.availability_updated, Snackbar.LENGTH_SHORT).show()
                    marketplaceViewModel.loadAvailability(vendorId, storeId)
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun filterBookingsForMonth(year: Int, month: Int) {
        val filtered = allVendorBookings.filter { booking ->
            val dateStr = booking.eventDate
            val parts = dateStr.split("-")
            if (parts.size >= 2) {
                val bYear = parts[0].toIntOrNull()
                val bMonth = parts[1].toIntOrNull()
                bYear == year && bMonth == month
            } else {
                false
            }
        }
        orderAdapter.submitList(filtered)
        binding.rvMonthBookings.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun updateSelectedDateUi() {
        if (_binding == null) return
        binding.tvSelectedDate.text = selectedDate.format(displayFormat)

        val dateStr = selectedDate.toString()
        val currentSlot = rawAvailabilityList.firstOrNull { it.date == dateStr }
        val status = currentSlot?.status ?: AvailabilitySlot.STATUS_AVAILABLE

        val (textRes, fgRes, bgRes) = when (status) {
            AvailabilitySlot.STATUS_UNAVAILABLE -> Triple(R.string.date_unavailable, R.color.status_rejected, R.color.status_rejected_bg)
            AvailabilitySlot.STATUS_BOOKED -> Triple(R.string.date_booked, R.color.status_completed, R.color.status_completed_bg)
            AvailabilitySlot.STATUS_PENDING -> Triple(R.string.date_pending, R.color.status_pending, R.color.status_pending_bg)
            else -> Triple(R.string.date_available, R.color.status_accepted, R.color.status_accepted_bg)
        }
        binding.tvDateStatus.setText(textRes)
        binding.tvDateStatus.setTextColor(ContextCompat.getColor(requireContext(), fgRes))
        binding.tvDateStatus.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), bgRes))

        val isBooked = status == AvailabilitySlot.STATUS_BOOKED || status == AvailabilitySlot.STATUS_PENDING
        binding.btnMarkAvailable.isEnabled = !isBooked
        binding.btnMarkUnavailable.isEnabled = !isBooked
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
