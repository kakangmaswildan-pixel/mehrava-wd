package com.mumtaziawildan.mehrava.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageService
import com.mumtaziawildan.mehrava.data.repository.AuthRepository
import com.mumtaziawildan.mehrava.data.repository.BookingRepository
import com.mumtaziawildan.mehrava.data.repository.MarketplaceRepository
import com.mumtaziawildan.mehrava.data.repository.QuotationRepository
import com.mumtaziawildan.mehrava.data.repository.ServiceRepository
import com.mumtaziawildan.mehrava.data.repository.StoreRepository
import com.mumtaziawildan.mehrava.utils.SessionManager

class ViewModelFactory(
    context: Context? = null,
    private val authRepository: AuthRepository = AuthRepository(
        sessionManager = context?.applicationContext?.let { SessionManager(it) }
    ),
    private val serviceRepository: ServiceRepository = ServiceRepository(
        imageStorageService = SupabaseStorageService(context?.applicationContext)
    ),
    private val bookingRepository: BookingRepository = BookingRepository(),
    private val storeRepository: StoreRepository = StoreRepository(
        imageStorageService = SupabaseStorageService(context?.applicationContext)
    ),
    private val marketplaceRepository: MarketplaceRepository = MarketplaceRepository(
        imageStorageService = SupabaseStorageService(context?.applicationContext)
    ),
    private val quotationRepository: QuotationRepository = QuotationRepository()
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(authRepository) as T
            }
            modelClass.isAssignableFrom(ServiceViewModel::class.java) -> {
                ServiceViewModel(serviceRepository) as T
            }
            modelClass.isAssignableFrom(BookingViewModel::class.java) -> {
                BookingViewModel(bookingRepository) as T
            }
            modelClass.isAssignableFrom(MarketplaceViewModel::class.java) -> {
                MarketplaceViewModel(storeRepository, marketplaceRepository) as T
            }
            modelClass.isAssignableFrom(QuotationViewModel::class.java) -> {
                QuotationViewModel(quotationRepository) as T
            }
            modelClass.isAssignableFrom(ChatViewModel::class.java) -> {
                ChatViewModel(com.mumtaziawildan.mehrava.data.repository.ChatRepository()) as T
            }
            modelClass.isAssignableFrom(BudgetViewModel::class.java) -> {
                BudgetViewModel(com.mumtaziawildan.mehrava.data.repository.BudgetRepository()) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
