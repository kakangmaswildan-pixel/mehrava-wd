package com.mumtaziawildan.mehrava.ui.vendor

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentAvailabilityBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AvailabilityFragment : Fragment() {

    private var _binding: FragmentAvailabilityBinding? = null
    private val binding get() = _binding!!

    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(requireContext()) }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id"))
    private var selectedDate: String = ""
    private var vendorId: String = ""
    private var storeId: String = ""
    private var slotMap: Map<String, AvailabilitySlot> = emptyMap()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAvailabilityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        vendorId = user.uid
        storeId = ThemePreferenceManager.getActiveStoreId(requireContext())

        val cal = Calendar.getInstance()
        binding.calendarView.minDate = cal.timeInMillis
        selectedDate = dateFormat.format(cal.time)
        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            cal.set(year, month, dayOfMonth)
            selectedDate = dateFormat.format(cal.time)
            updateSelectedDateUi()
        }

        binding.btnMarkAvailable.setOnClickListener {
            marketplaceViewModel.setAvailabilityStatus(storeId, vendorId, selectedDate, AvailabilitySlot.STATUS_AVAILABLE)
        }
        binding.btnMarkUnavailable.setOnClickListener {
            marketplaceViewModel.setAvailabilityStatus(storeId, vendorId, selectedDate, AvailabilitySlot.STATUS_UNAVAILABLE)
        }

        updateSelectedDateUi()
        observeData()
        marketplaceViewModel.loadOwnerStores(vendorId)
        marketplaceViewModel.loadAvailability(vendorId, storeId)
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
                    slotMap = res.data.associateBy { it.date }
                    updateSelectedDateUi()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_SHORT).show()
                }
            }
        }

        marketplaceViewModel.actionEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Snackbar.make(binding.root, R.string.availability_updated, Snackbar.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun updateSelectedDateUi() {
        if (_binding == null) return
        val dateObj = dateFormat.parse(selectedDate)
        binding.tvSelectedDate.text = if (dateObj != null) displayFormat.format(dateObj) else selectedDate

        val status = slotMap[selectedDate]?.status ?: AvailabilitySlot.STATUS_AVAILABLE
        val (textRes, fgRes, bgRes) = when (status) {
            AvailabilitySlot.STATUS_UNAVAILABLE -> Triple(R.string.date_unavailable, R.color.status_rejected, R.color.status_rejected_bg)
            AvailabilitySlot.STATUS_BOOKED -> Triple(R.string.date_booked, R.color.status_completed, R.color.status_completed_bg)
            AvailabilitySlot.STATUS_PENDING -> Triple(R.string.date_pending, R.color.status_pending, R.color.status_pending_bg)
            else -> Triple(R.string.date_available, R.color.status_accepted, R.color.status_accepted_bg)
        }
        binding.tvDateStatus.setText(textRes)
        binding.tvDateStatus.setTextColor(ContextCompat.getColor(requireContext(), fgRes))
        binding.tvDateStatus.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), bgRes))

        // Update button states based on current status
        val isBooked = status == AvailabilitySlot.STATUS_BOOKED || status == AvailabilitySlot.STATUS_PENDING
        binding.btnMarkAvailable.isEnabled = !isBooked
        binding.btnMarkUnavailable.isEnabled = !isBooked
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
