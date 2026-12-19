package com.mumtaziawildan.mehrava.viewmodel

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.PaymentRecord
import com.mumtaziawildan.mehrava.data.model.PortfolioItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.data.repository.MarketplaceRepository
import com.mumtaziawildan.mehrava.data.repository.StoreRepository
import com.mumtaziawildan.mehrava.utils.Event
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MarketplaceViewModel(
    private val storeRepository: StoreRepository,
    private val marketplaceRepository: MarketplaceRepository
) : ViewModel() {

    private val _publishedStores = MutableLiveData<Resource<List<Store>>>()
    val publishedStores: LiveData<Resource<List<Store>>> = _publishedStores

    private val _ownerStores = MutableLiveData<Resource<List<Store>>>()
    val ownerStores: LiveData<Resource<List<Store>>> = _ownerStores

    private val _storeDetail = MutableLiveData<Resource<Store>>()
    val storeDetail: LiveData<Resource<Store>> = _storeDetail

    private val _portfolios = MutableLiveData<Resource<List<PortfolioItem>>>()
    val portfolios: LiveData<Resource<List<PortfolioItem>>> = _portfolios

    private val _availability = MutableLiveData<Resource<List<AvailabilitySlot>>>()
    val availability: LiveData<Resource<List<AvailabilitySlot>>> = _availability

    private val _favorites = MutableLiveData<Resource<List<FavoriteItem>>>()
    val favorites: LiveData<Resource<List<FavoriteItem>>> = _favorites

    private val _payments = MutableLiveData<Resource<List<PaymentRecord>>>()
    val payments: LiveData<Resource<List<PaymentRecord>>> = _payments

    private val _notifications = MutableLiveData<Resource<List<AppNotification>>>()
    val notifications: LiveData<Resource<List<AppNotification>>> = _notifications

    private val _reviews = MutableLiveData<Resource<List<Review>>>()
    val reviews: LiveData<Resource<List<Review>>> = _reviews

    private val _isActionLoading = MutableLiveData(false)
    val isActionLoading: LiveData<Boolean> = _isActionLoading

    private val _actionEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val actionEvent: LiveData<Event<Resource<Boolean>>> = _actionEvent

    private val _storeSaveEvent = MutableLiveData<Event<Resource<Store>>>()
    val storeSaveEvent: LiveData<Event<Resource<Store>>> = _storeSaveEvent

    private val _favoriteToggleEvent = MutableLiveData<Event<Resource<Boolean>>>()
    val favoriteToggleEvent: LiveData<Event<Resource<Boolean>>> = _favoriteToggleEvent

    private var storesJob: Job? = null
    private var ownerStoresJob: Job? = null
    private var portfolioJob: Job? = null
    private var availabilityJob: Job? = null
    private var favoritesJob: Job? = null
    private var paymentsJob: Job? = null
    private var notificationsJob: Job? = null
    private var reviewsJob: Job? = null

    fun loadPublishedStores() {
        storesJob?.cancel()
        storesJob = viewModelScope.launch {
            storeRepository.getPublishedStores().collect { _publishedStores.value = it }
        }
    }

    fun loadOwnerStores(ownerId: String) {
        ownerStoresJob?.cancel()
        ownerStoresJob = viewModelScope.launch {
            storeRepository.getOwnerStores(ownerId).collect { _ownerStores.value = it }
        }
    }

    fun loadStoreDetail(storeId: String) {
        viewModelScope.launch {
            storeRepository.getStoreDetail(storeId).collect { _storeDetail.value = it }
        }
    }

    fun saveStore(
        store: Store,
        logoUri: Uri?,
        coverUri: Uri?,
        promoBannerUri: Uri? = null,
        currentStoreCount: Int = 0
    ) {
        viewModelScope.launch {
            storeRepository.saveStore(store, logoUri, coverUri, promoBannerUri, currentStoreCount).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) {
                    _storeSaveEvent.value = Event(res)
                }
            }
        }
    }

    fun deleteStore(storeId: String) {
        viewModelScope.launch {
            storeRepository.deleteStore(storeId).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadAllPortfolios() {
        portfolioJob?.cancel()
        portfolioJob = viewModelScope.launch {
            storeRepository.getAllPortfolios().collect { _portfolios.value = it }
        }
    }

    fun loadVendorPortfolios(vendorId: String, storeId: String = "") {
        portfolioJob?.cancel()
        portfolioJob = viewModelScope.launch {
            storeRepository.getPortfoliosByVendor(vendorId, storeId).collect { _portfolios.value = it }
        }
    }

    fun loadStorePortfolios(storeId: String) {
        portfolioJob?.cancel()
        portfolioJob = viewModelScope.launch {
            storeRepository.getPortfoliosByStore(storeId).collect { _portfolios.value = it }
        }
    }

    fun addPortfolioItem(item: PortfolioItem, imageUri: Uri) {
        viewModelScope.launch {
            storeRepository.addPortfolioItem(item, imageUri).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun deletePortfolioItem(portfolioId: String) {
        viewModelScope.launch {
            storeRepository.deletePortfolioItem(portfolioId).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadAvailability(vendorId: String, storeId: String = "") {
        availabilityJob?.cancel()
        availabilityJob = viewModelScope.launch {
            storeRepository.getAvailability(vendorId, storeId).collect { _availability.value = it }
        }
    }

    fun setAvailabilityStatus(storeId: String, vendorId: String, date: String, status: String) {
        viewModelScope.launch {
            storeRepository.setAvailabilityStatus(storeId, vendorId, date, status).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadFavorites(userId: String) {
        favoritesJob?.cancel()
        favoritesJob = viewModelScope.launch {
            marketplaceRepository.getFavorites(userId).collect { _favorites.value = it }
        }
    }

    fun toggleFavorite(item: FavoriteItem) {
        viewModelScope.launch {
            marketplaceRepository.toggleFavorite(item).collect { res ->
                if (res !is Resource.Loading) _favoriteToggleEvent.value = Event(res)
            }
        }
    }

    fun removeFavorite(favoriteId: String) {
        viewModelScope.launch {
            marketplaceRepository.removeFavorite(favoriteId).collect { res ->
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadPaymentsForBooking(bookingId: String) {
        paymentsJob?.cancel()
        paymentsJob = viewModelScope.launch {
            marketplaceRepository.getPaymentsForBooking(bookingId).collect { _payments.value = it }
        }
    }

    fun submitPaymentProof(
        bookingId: String,
        clientId: String,
        vendorId: String,
        paymentType: String,
        amount: Double,
        note: String,
        proofUri: Uri,
        storeId: String = "",
        referenceNumber: String = ""
    ) {
        viewModelScope.launch {
            marketplaceRepository.submitPaymentProof(
                bookingId, clientId, vendorId, paymentType, amount, note, proofUri, storeId, referenceNumber
            ).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun verifyPayment(
        payment: PaymentRecord,
        approved: Boolean,
        clientId: String,
        verifiedBy: String = "",
        rejectionReason: String = ""
    ) {
        viewModelScope.launch {
            marketplaceRepository.verifyPayment(payment, approved, clientId, verifiedBy, rejectionReason).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadStoreReviews(storeId: String) {
        reviewsJob?.cancel()
        reviewsJob = viewModelScope.launch {
            storeRepository.getReviewsForStore(storeId).collect { _reviews.value = it }
        }
    }

    fun submitReview(review: Review) {
        viewModelScope.launch {
            storeRepository.submitReview(review).collect { res ->
                _isActionLoading.value = res is Resource.Loading
                if (res !is Resource.Loading) _actionEvent.value = Event(res)
            }
        }
    }

    fun loadNotifications(userId: String) {
        notificationsJob?.cancel()
        notificationsJob = viewModelScope.launch {
            marketplaceRepository.getNotifications(userId).collect { _notifications.value = it }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            marketplaceRepository.markNotificationRead(notificationId).collect { }
        }
    }

    fun markAllNotificationsRead(userId: String, ids: List<String>) {
        viewModelScope.launch {
            marketplaceRepository.markAllNotificationsRead(userId, ids).collect { }
        }
    }
}
