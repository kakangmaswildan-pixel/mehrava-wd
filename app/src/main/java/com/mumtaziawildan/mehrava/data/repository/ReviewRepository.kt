package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ReviewRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getVendorReviews(vendorId: String): Flow<Resource<List<Review>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection("reviews")
            .whereEqualTo("vendorId", vendorId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Gagal memuat ulasan"))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val reviews = snapshot.toObjects(Review::class.java)
                    trySend(Resource.Success(reviews))
                }
            }
        awaitClose { listener.remove() }
    }

    fun submitReview(review: Review): Flow<Resource<Boolean>> = callbackFlow {
        trySend(Resource.Loading)
        try {
            val docRef = firestore.collection("reviews").document()
            val finalReview = review.copy(
                reviewId = docRef.id,
                createdAt = System.currentTimeMillis()
            )
            docRef.set(finalReview).await()
            trySend(Resource.Success(true))
        } catch (e: Exception) {
            trySend(Resource.Error(e.localizedMessage ?: "Gagal mengirim ulasan"))
        }
        awaitClose { }
    }
}
