package com.mumtaziawildan.mehrava.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageService
import com.mumtaziawildan.mehrava.data.repository.AuthRepository
import com.mumtaziawildan.mehrava.data.repository.BookingRepository
import com.mumtaziawildan.mehrava.data.repository.ServiceRepository
import com.mumtaziawildan.mehrava.utils.SessionManager

class ViewModelFactory(
    context: Context? = null,
    private val authRepository: AuthRepository = AuthRepository(
        sessionManager = context?.applicationContext?.let { SessionManager(it) }
    ),
    private val serviceRepository: ServiceRepository = ServiceRepository(
        imageStorageService = SupabaseStorageService(context?.applicationContext)
    ),
    private val bookingRepository: BookingRepository = BookingRepository()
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
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
