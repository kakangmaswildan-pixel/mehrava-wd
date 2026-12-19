package com.mumtaziawildan.mehrava.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStateMachine
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.PaymentRecord
import com.mumtaziawildan.mehrava.data.model.PaymentStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.remote.ImageStorageService
import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageService
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.DataErrorMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val imageStorageService: ImageStorageService = SupabaseStorageService(null)
) {

    fun getFavorites(userId: String): Flow<Resource<List<FavoriteItem>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_FAVORITES)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(FavoriteItem::class.java)
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun toggleFavorite(item: FavoriteItem): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val docId = FavoriteItem.buildFavoriteId(item.userId, item.targetType, item.targetId)
            val docRef = firestore.collection(Constants.COLLECTION_FAVORITES).document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.delete().await()
                emit(Resource.Success(false))
            } else {
                docRef.set(item.copy(favoriteId = docId, createdAt = System.currentTimeMillis())).await()
                emit(Resource.Success(true))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.SAVE_SERVICE), e))
        }
    }

    fun removeFavorite(favoriteId: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            firestore.collection(Constants.COLLECTION_FAVORITES).document(favoriteId).delete().await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.DELETE_SERVICE), e))
        }
    }

    fun getPaymentsForBooking(bookingId: String): Flow<Resource<List<PaymentRecord>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_PAYMENTS)
            .whereEqualTo("bookingId", bookingId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_BOOKINGS), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val records = snapshot.toObjects(PaymentRecord::class.java)
                        .sortedByDescending { it.submittedAt }
                    trySend(Resource.Success(records))
                }
            }
        awaitClose { listener.remove() }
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
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val proofUrl = imageStorageService.uploadServiceImage(proofUri, clientId)
            val now = System.currentTimeMillis()
            val payRef = firestore.collection(Constants.COLLECTION_PAYMENTS).document()
            val bookingRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document(bookingId)
            val nextPayStatus = if (paymentType == PaymentRecord.TYPE_DP) {
                PaymentStatus.DP_PENDING_VERIFICATION.name
            } else {
                PaymentStatus.FINAL_PENDING_VERIFICATION.name
            }

            firestore.runTransaction { tx ->
                val bookingSnap = tx.get(bookingRef)
                val booking = bookingSnap.toObject(Booking::class.java)
                    ?: throw IllegalStateException("Data pesanan tidak ditemukan.")
                if (!BookingStateMachine.canTransitionPayment(booking.paymentStatus, nextPayStatus)) {
                    throw IllegalStateException("Status pembayaran saat ini tidak menerima unggahan bukti $paymentType.")
                }
                val record = PaymentRecord(
                    paymentId = payRef.id,
                    bookingId = bookingId,
                    storeId = storeId.ifBlank { booking.storeId },
                    clientId = clientId,
                    vendorId = vendorId,
                    paymentType = paymentType,
                    amount = amount,
                    referenceNumber = referenceNumber.trim(),
                    proofUrl = proofUrl,
                    verificationStatus = PaymentRecord.VERIFY_PENDING,
                    note = note.trim(),
                    submittedAt = now,
                    verifiedAt = 0L
                )
                tx.set(payRef, record)
                tx.update(
                    bookingRef,
                    mapOf("paymentStatus" to nextPayStatus, "updatedAt" to now)
                )
            }.await()

            try {
                val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                val label = if (paymentType == PaymentRecord.TYPE_DP) "DP" else "Pelunasan"
                notifRef.set(
                    AppNotification(
                        notificationId = notifRef.id,
                        userId = vendorId,
                        category = AppNotification.CAT_PAYMENT,
                        title = "Bukti Pembayaran $label Masuk",
                        body = "Klien mengunggah bukti transfer $label. Mohon verifikasi mutasi rekening Anda.",
                        targetType = "BOOKING",
                        targetId = bookingId,
                        isRead = false,
                        createdAt = now
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal notification failure
            }

            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val message = if (e is IllegalStateException && !e.message.isNullOrBlank()) {
                e.message!!
            } else {
                DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING)
            }
            emit(Resource.Error(message, e))
        }
    }

    fun verifyPayment(
        payment: PaymentRecord,
        approved: Boolean,
        clientId: String,
        verifiedBy: String = "",
        rejectionReason: String = ""
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val now = System.currentTimeMillis()
            val nextVerify = if (approved) PaymentRecord.VERIFY_VERIFIED else PaymentRecord.VERIFY_REJECTED
            val nextPaymentStatus = when {
                !approved -> PaymentStatus.PAYMENT_REJECTED.name
                payment.paymentType == PaymentRecord.TYPE_DP -> PaymentStatus.DP_PAID.name
                else -> PaymentStatus.FULLY_PAID.name
            }

            val payRef = firestore.collection(Constants.COLLECTION_PAYMENTS).document(payment.paymentId)
            val bookingRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document(payment.bookingId)

            firestore.runTransaction { tx ->
                val booking = tx.get(bookingRef).toObject(Booking::class.java)
                    ?: throw IllegalStateException("Data pesanan tidak ditemukan.")

                val paymentUpdates = mutableMapOf<String, Any>(
                    "verificationStatus" to nextVerify,
                    "verifiedAt" to now,
                    "verifiedBy" to verifiedBy.ifBlank { payment.vendorId }
                )
                if (!approved && rejectionReason.isNotBlank()) {
                    paymentUpdates["rejectionReason"] = rejectionReason.trim()
                }
                tx.update(payRef, paymentUpdates)

                val bookingUpdates = mutableMapOf<String, Any>(
                    "paymentStatus" to nextPaymentStatus,
                    "updatedAt" to now
                )
                if (approved && payment.paymentType == PaymentRecord.TYPE_DP &&
                    BookingStateMachine.canTransitionBooking(booking.status, BookingStatus.CONFIRMED.name)
                ) {
                    bookingUpdates["status"] = BookingStatus.CONFIRMED.name
                    bookingUpdates["confirmedAt"] = now

                    if (booking.eventDate.isNotBlank()) {
                        val slotId = AvailabilitySlot.buildSlotId(
                            booking.storeId,
                            booking.vendorId,
                            booking.eventDate
                        )
                        val slotRef = firestore.collection(Constants.COLLECTION_AVAILABILITY).document(slotId)
                        val slotSnap = tx.get(slotRef)
                        if (slotSnap.exists() && slotSnap.getString("bookingId") == booking.bookingId) {
                            tx.update(
                                slotRef,
                                mapOf(
                                    "status" to AvailabilitySlot.STATUS_BOOKED,
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }
                tx.update(bookingRef, bookingUpdates)
            }.await()

            try {
                val label = if (payment.paymentType == PaymentRecord.TYPE_DP) "DP" else "Pelunasan"
                val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                notifRef.set(
                    AppNotification(
                        notificationId = notifRef.id,
                        userId = clientId,
                        category = AppNotification.CAT_PAYMENT,
                        title = if (approved) "Pembayaran $label Terverifikasi" else "Bukti Pembayaran $label Ditolak",
                        body = if (approved) {
                            "Vendor telah mengonfirmasi pembayaran $label Anda."
                        } else {
                            rejectionReason.trim().ifBlank {
                                "Mohon periksa kembali nominal dan unggah ulang bukti transfer $label yang valid."
                            }
                        },
                        targetType = "BOOKING",
                        targetId = payment.bookingId,
                        isRead = false,
                        createdAt = now
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal notification failure
            }

            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val message = if (e is IllegalStateException && !e.message.isNullOrBlank()) {
                e.message!!
            } else {
                DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING)
            }
            emit(Resource.Error(message, e))
        }
    }

    fun getNotifications(userId: String): Flow<Resource<List<AppNotification>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_BOOKINGS), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(AppNotification::class.java)
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun markNotificationRead(notificationId: String): Flow<Resource<Boolean>> = flow {
        try {
            firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
                .document(notificationId)
                .update("isRead", true)
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING), e))
        }
    }

    fun markAllNotificationsRead(userId: String, ids: List<String>): Flow<Resource<Boolean>> = flow {
        try {
            if (ids.isEmpty()) {
                emit(Resource.Success(true))
                return@flow
            }
            val batch = firestore.batch()
            ids.forEach { id ->
                batch.update(
                    firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document(id),
                    "isRead", true
                )
            }
            batch.commit().await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING), e))
        }
    }

    suspend fun createNotification(
        userId: String,
        category: String,
        title: String,
        body: String,
        targetId: String,
        targetType: String = ""
    ) {
        try {
            val docRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
            docRef.set(
                AppNotification(
                    notificationId = docRef.id,
                    userId = userId,
                    category = category,
                    title = title,
                    body = body,
                    targetType = targetType,
                    targetId = targetId,
                    isRead = false,
                    createdAt = System.currentTimeMillis()
                )
            ).await()
        } catch (_: Exception) {
            // Non-fatal notification write
        }
    }
}
