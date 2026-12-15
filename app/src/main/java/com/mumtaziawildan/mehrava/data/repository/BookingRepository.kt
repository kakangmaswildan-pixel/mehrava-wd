package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.DataErrorMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class BookingRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun createBooking(booking: Booking): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val docRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document()
            val now = System.currentTimeMillis()
            val finalBooking = booking.copy(
                bookingId = docRef.id,
                createdAt = now,
                updatedAt = now
            )
            docRef.set(finalBooking).await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    DataErrorMapper.mapError(e, DataErrorMapper.DataAction.CREATE_BOOKING),
                    e
                )
            )
        }
    }

    fun getClientBookings(clientId: String): Flow<Resource<List<Booking>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_BOOKINGS)
            .whereEqualTo("clientId", clientId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Resource.Error(
                            DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_BOOKINGS),
                            error
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val bookings = snapshot.toObjects(Booking::class.java)
                    trySend(Resource.Success(bookings))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getVendorBookings(vendorId: String): Flow<Resource<List<Booking>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_BOOKINGS)
            .whereEqualTo("vendorId", vendorId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Resource.Error(
                            DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_BOOKINGS),
                            error
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val bookings = snapshot.toObjects(Booking::class.java)
                    trySend(Resource.Success(bookings))
                }
            }
        awaitClose { listener.remove() }
    }

    fun updateBookingStatus(bookingId: String, status: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val updates = mapOf(
                "status" to status,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection(Constants.COLLECTION_BOOKINGS)
                .document(bookingId)
                .update(updates)
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING),
                    e
                )
            )
        }
    }
}
