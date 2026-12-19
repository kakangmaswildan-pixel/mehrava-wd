package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.data.repository.QuotationRepository
import com.mumtaziawildan.mehrava.utils.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class QuotationViewModel(
    private val repository: QuotationRepository
) : ViewModel() {

    private val _clientQuotations = MutableLiveData<Resource<List<VendorQuotation>>>()
    val clientQuotations: LiveData<Resource<List<VendorQuotation>>> = _clientQuotations

    private val _vendorQuotations = MutableLiveData<Resource<List<VendorQuotation>>>()
    val vendorQuotations: LiveData<Resource<List<VendorQuotation>>> = _vendorQuotations

    private val _isActionLoading = MutableLiveData(false)
    val isActionLoading: LiveData<Boolean> = _isActionLoading

    private val _requestEvent = MutableLiveData<Event<Resource<VendorQuotation>>>()
    val requestEvent: LiveData<Event<Resource<VendorQuotation>>> = _requestEvent

    private val _actionEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val actionEvent: LiveData<Event<Resource<Boolean>>> = _actionEvent

    private var clientJob: Job? = null
    private var vendorJob: Job? = null

    fun loadClientQuotations(clientId: String) {
        clientJob?.cancel()
        clientJob = viewModelScope.launch {
            repository.getClientQuotations(clientId).collect { _clientQuotations.value = it }
        }
    }

    fun loadVendorQuotations(vendorId: String) {
        vendorJob?.cancel()
        vendorJob = viewModelScope.launch {
            repository.getVendorQuotations(vendorId).collect { _vendorQuotations.value = it }
        }
    }

    fun requestQuotation(quotation: VendorQuotation) {
        viewModelScope.launch {
            repository.requestQuotation(quotation).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) {
                    _requestEvent.value = Event(res)
                }
            }
        }
    }

    fun sendVendorQuote(
        quotation: VendorQuotation,
        quotedPrice: Double,
        quotedDpPercent: Int,
        vendorNotes: String,
        accepted: Boolean = true
    ) {
        viewModelScope.launch {
            repository.sendVendorQuote(quotation, quotedPrice, quotedDpPercent, vendorNotes, accepted).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) {
                    _actionEvent.value = Event(res)
                }
            }
        }
    }

    fun respondAsClient(quotation: VendorQuotation, accept: Boolean) {
        viewModelScope.launch {
            repository.respondAsClient(quotation, accept).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) {
                    _actionEvent.value = Event(res)
                }
            }
        }
    }
}
