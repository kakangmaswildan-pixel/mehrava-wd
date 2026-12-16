package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.data.repository.ReviewRepository
import kotlinx.coroutines.launch

class ReviewViewModel(private val repository: ReviewRepository = ReviewRepository()) : ViewModel() {

    private val _reviews = MutableLiveData<Resource<List<Review>>>()
    val reviews: LiveData<Resource<List<Review>>> = _reviews

    private val _submitStatus = MutableLiveData<Resource<Boolean>>()
    val submitStatus: LiveData<Resource<Boolean>> = _submitStatus

    fun loadVendorReviews(vendorId: String) {
        viewModelScope.launch {
            repository.getVendorReviews(vendorId).collect {
                _reviews.value = it
            }
        }
    }

    fun submitReview(review: Review) {
        viewModelScope.launch {
            repository.submitReview(review).collect {
                _submitStatus.value = it
            }
        }
    }
}
