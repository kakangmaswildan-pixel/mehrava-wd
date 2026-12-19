package com.mumtaziawildan.mehrava.viewmodel

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.repository.ServiceRepository
import com.mumtaziawildan.mehrava.utils.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ServiceViewModel(private val repository: ServiceRepository) : ViewModel() {

    private val _services = MutableLiveData<Resource<List<Service>>>()
    val services: LiveData<Resource<List<Service>>> = _services

    private val _vendorServices = MutableLiveData<Resource<List<Service>>>()
    val vendorServices: LiveData<Resource<List<Service>>> = _vendorServices

    private val _serviceDetail = MutableLiveData<Resource<Service>>()
    val serviceDetail: LiveData<Resource<Service>> = _serviceDetail

    private val _isSaveLoading = MutableLiveData(false)
    val isSaveLoading: LiveData<Boolean> = _isSaveLoading

    private val _saveEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val saveEvent: LiveData<Event<Resource<Boolean>>> = _saveEvent

    private val _isDeleteLoading = MutableLiveData(false)
    val isDeleteLoading: LiveData<Boolean> = _isDeleteLoading

    private val _deleteEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val deleteEvent: LiveData<Event<Resource<Boolean>>> = _deleteEvent

    private var servicesJob: Job? = null
    private var vendorServicesJob: Job? = null

    fun loadAllServices() {
        servicesJob?.cancel()
        servicesJob = viewModelScope.launch {
            repository.getAllServices().collect {
                _services.value = it
            }
        }
    }

    fun loadServicesByCategory(category: String) {
        servicesJob?.cancel()
        servicesJob = viewModelScope.launch {
            repository.getServicesByCategory(category).collect {
                _services.value = it
            }
        }
    }

    fun loadVendorServices(vendorId: String) {
        vendorServicesJob?.cancel()
        vendorServicesJob = viewModelScope.launch {
            repository.getVendorServices(vendorId).collect {
                _vendorServices.value = it
            }
        }
    }

    fun loadServiceDetail(serviceId: String) {
        viewModelScope.launch {
            repository.getServiceDetail(serviceId).collect {
                _serviceDetail.value = it
            }
        }
    }

    fun saveService(service: Service, imageUri: Uri?) {
        viewModelScope.launch {
            repository.saveService(service, imageUri).collect { resource ->
                _isSaveLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _saveEvent.value = Event(resource)
                }
            }
        }
    }

    fun deleteService(serviceId: String) {
        viewModelScope.launch {
            repository.deleteService(serviceId).collect { resource ->
                _isDeleteLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _deleteEvent.value = Event(resource)
                }
            }
        }
    }

    private val _storeServices = MutableLiveData<Resource<List<Service>>>()
    val storeServices: LiveData<Resource<List<Service>>> = _storeServices
    private var storeServicesJob: Job? = null

    fun loadServicesByStore(storeId: String, includeInactive: Boolean = false) {
        storeServicesJob?.cancel()
        storeServicesJob = viewModelScope.launch {
            repository.getServicesByStore(storeId, includeInactive).collect {
                _storeServices.value = it
            }
        }
    }

    fun toggleServiceActive(serviceId: String, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleServiceActive(serviceId, isActive).collect { resource ->
                _isSaveLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _saveEvent.value = Event(resource)
                }
            }
        }
    }
}
