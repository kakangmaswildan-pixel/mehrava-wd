package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.data.repository.AuthRepository
import com.mumtaziawildan.mehrava.utils.Event
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _isAuthLoading = MutableLiveData(false)
    val isAuthLoading: LiveData<Boolean> = _isAuthLoading

    private val _authEvent = MutableLiveData<Event<Resource<User>>>()
    val authEvent: LiveData<Event<Resource<User>>> = _authEvent

    private val _isResetLoading = MutableLiveData(false)
    val isResetLoading: LiveData<Boolean> = _isResetLoading

    private val _resetPasswordEvent = MutableLiveData<Event<Resource<Unit>>>()
    val resetPasswordEvent: LiveData<Event<Resource<Unit>>> = _resetPasswordEvent

    private val _profileState = MutableLiveData<Resource<User>>()
    val profileState: LiveData<Resource<User>> = _profileState

    private val _isUpdateLoading = MutableLiveData(false)
    val isUpdateLoading: LiveData<Boolean> = _isUpdateLoading

    private val _updateEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val updateEvent: LiveData<Event<Resource<Boolean>>> = _updateEvent

    fun getCurrentUser() = repository.getCurrentUser()

    fun isInvalidSessionError(throwable: Throwable?): Boolean =
        repository.isInvalidSessionError(throwable)

    fun login(email: String, password: String) {
        viewModelScope.launch {
            repository.loginUser(email, password).collect { resource ->
                _isAuthLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _authEvent.value = Event(resource)
                }
            }
        }
    }

    fun signInWithGoogle(idToken: String, defaultRole: String = User.ROLE_CLIENT) {
        viewModelScope.launch {
            repository.signInWithGoogle(idToken, defaultRole).collect { resource ->
                _isAuthLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _authEvent.value = Event(resource)
                }
            }
        }
    }

    fun register(user: User, password: String) {
        viewModelScope.launch {
            repository.registerUser(user, password).collect { resource ->
                _isAuthLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _authEvent.value = Event(resource)
                }
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        viewModelScope.launch {
            repository.sendPasswordResetEmail(email).collect { resource ->
                _isResetLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _resetPasswordEvent.value = Event(resource)
                }
            }
        }
    }

    fun restoreSession() {
        viewModelScope.launch {
            repository.restoreSessionProfile().collect { resource ->
                _profileState.value = resource
            }
        }
    }

    fun loadUserProfile(uid: String) {
        viewModelScope.launch {
            repository.getUserProfile(uid).collect { resource ->
                _profileState.value = resource
            }
        }
    }

    fun updateProfile(uid: String, fullName: String, phone: String, photoUrl: String = "") {
        viewModelScope.launch {
            repository.updateProfile(uid, fullName, phone, photoUrl).collect { resource ->
                _isUpdateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _updateEvent.value = Event(resource)
                }
            }
        }
    }

    private val _vendorOnboardingEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val vendorOnboardingEvent: LiveData<Event<Resource<Boolean>>> = _vendorOnboardingEvent

    fun enableVendorAccess(uid: String) {
        viewModelScope.launch {
            repository.enableVendorAccess(uid).collect { resource ->
                _isUpdateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _updateEvent.value = Event(resource)
                }
            }
        }
    }

    fun completeVendorOnboarding(
        uid: String,
        businessName: String,
        ownerTitle: String,
        contactPhone: String,
        city: String,
        bio: String,
        yearsExperience: Int,
        instagram: String
    ) {
        viewModelScope.launch {
            repository.completeVendorOnboarding(
                uid = uid,
                businessName = businessName,
                ownerTitle = ownerTitle,
                contactPhone = contactPhone,
                city = city,
                bio = bio,
                yearsExperience = yearsExperience,
                instagram = instagram
            ).collect { resource ->
                _isUpdateLoading.value = resource is Resource.Loading
                if (resource !is Resource.Loading) {
                    _vendorOnboardingEvent.value = Event(resource)
                }
            }
        }
    }

    fun logout() {
        repository.logout()
    }
}
