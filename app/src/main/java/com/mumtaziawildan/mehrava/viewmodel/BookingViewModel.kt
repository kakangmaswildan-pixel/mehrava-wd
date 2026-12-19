package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.repository.BookingRepository
import com.mumtaziawildan.mehrava.utils.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class BookingViewModel(private val repository: BookingRepository) : ViewModel() {

    private val _isCreateLoading = MutableLiveData(false)
    val isCreateLoading: LiveData<Boolean> = _isCreateLoading

    private val _createEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val createEvent: LiveData<Event<Resource<Boolean>>> = _createEvent

    private val _clientBookings = MutableLiveData<Resource<List<Booking>>>()
    val clientBookings: LiveData<Resource<List<Booking>>> = _clientBookings

    private val _vendorBookings = MutableLiveData<Resource<List<Booking>>>()
    val vendorBookings: LiveData<Resource<List<Booking>>> = _vendorBookings

    private val _isUpdateLoading = MutableLiveData(false)
    val isUpdateLoading: LiveData<Boolean> = _isUpdateLoading

    private val _updateEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val updateEvent: LiveData<Event<Resource<Boolean>>> = _updateEvent

    private var clientBookingsJob: Job? = null
    private var vendorBookingsJob: Job? = null

    fun createBooking(booking: Booking) {
        viewModelScope.launch {
            repository.createBooking(booking).collect { resource ->
                _isCreateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _createEvent.value = Event(resource)
                }
            }
        }
    }

    fun loadClientBookings(clientId: String) {
        clientBookingsJob?.cancel()
        clientBookingsJob = viewModelScope.launch {
            repository.getClientBookings(clientId).collect {
                _clientBookings.value = it
            }
        }
    }

    fun loadVendorBookings(vendorId: String) {
        vendorBookingsJob?.cancel()
        vendorBookingsJob = viewModelScope.launch {
            repository.getVendorBookings(vendorId).collect {
                _vendorBookings.value = it
            }
        }
    }

    fun updateBookingStatus(bookingId: String, status: String, reason: String = "") {
        viewModelScope.launch {
            repository.updateBookingStatus(bookingId, status, reason).collect { resource ->
                _isUpdateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _updateEvent.value = Event(resource)
                }
            }
        }
    }

    private val _bookingDetail = MutableLiveData<Resource<Booking>>()
    val bookingDetail: LiveData<Resource<Booking>> = _bookingDetail
    private var detailJob: Job? = null

    fun loadBookingDetail(bookingId: String) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            repository.getBookingDetail(bookingId).collect {
                _bookingDetail.value = it
            }
        }
    }

    fun updatePaymentStatus(bookingId: String, paymentStatus: String) {
        viewModelScope.launch {
            repository.updatePaymentStatus(bookingId, paymentStatus).collect { resource ->
                _isUpdateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _updateEvent.value = Event(resource)
                }
            }
        }
    }

    suspend fun hasDateConflict(storeId: String, vendorId: String, eventDate: String): Boolean {
        return repository.hasDateConflict(storeId, vendorId, eventDate)
    }
}
