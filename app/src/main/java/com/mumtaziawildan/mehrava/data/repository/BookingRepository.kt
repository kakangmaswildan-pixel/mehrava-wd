package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStateMachine
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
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
                bookingCode = booking.bookingCode.ifBlank { Constants.generateBookingCode(now) },
                status = BookingStatus.PENDING.name,
                createdAt = now,
                updatedAt = now
            )

            firestore.runTransaction { tx ->
                val existingSlot = if (finalBooking.eventDate.isNotBlank()) {
                    val slotId = AvailabilitySlot.buildSlotId(
                        finalBooking.storeId,
                        finalBooking.vendorId,
                        finalBooking.eventDate
                    )
                    val slotRef = firestore.collection(Constants.COLLECTION_AVAILABILITY).document(slotId)
                    slotRef to tx.get(slotRef)
                } else null

                val quotePair = if (finalBooking.quotationId.isNotBlank()) {
                    val qRef = firestore.collection(Constants.COLLECTION_QUOTATIONS)
                        .document(finalBooking.quotationId)
                    qRef to tx.get(qRef)
                } else null

                if (existingSlot != null) {
                    val (slotRef, slotSnap) = existingSlot
                    val currentStatus = slotSnap.getString("status")
                    if (currentStatus == AvailabilitySlot.STATUS_UNAVAILABLE ||
                        currentStatus == AvailabilitySlot.STATUS_BOOKED
                    ) {
                        throw IllegalStateException("Maaf, tanggal tersebut sudah dipesan atau tidak tersedia.")
                    }
                    val slot = AvailabilitySlot(
                        availabilityId = slotRef.id,
                        storeId = finalBooking.storeId,
                        vendorId = finalBooking.vendorId,
                        serviceId = finalBooking.serviceId,
                        date = finalBooking.eventDate,
                        status = AvailabilitySlot.STATUS_PENDING,
                        bookingId = docRef.id,
                        updatedAt = now
                    )
                    tx.set(slotRef, slot)
                }

                if (quotePair != null) {
                    val (qRef, qSnap) = quotePair
                    val qStatus = qSnap.getString("status")
                    if (qSnap.exists() &&
                        qSnap.getString("clientId") == finalBooking.clientId &&
                        (qStatus == VendorQuotation.STATUS_QUOTED || qStatus == VendorQuotation.STATUS_ACCEPTED)
                    ) {
                        tx.update(
                            qRef,
                            mapOf(
                                "status" to VendorQuotation.STATUS_CONVERTED,
                                "convertedBookingId" to docRef.id,
                                "updatedAt" to now
                            )
                        )
                    }
                }

                tx.set(docRef, finalBooking)
            }.await()

            // Create notifications outside the critical transaction so a transient failure never breaks booking
            try {
                val notifBatch = firestore.batch()
                val vendorNotifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                notifBatch.set(
                    vendorNotifRef,
                    AppNotification(
                        notificationId = vendorNotifRef.id,
                        userId = finalBooking.vendorId,
                        category = AppNotification.CAT_BOOKING,
                        title = "Pesanan Baru Masuk",
                        body = "${finalBooking.clientName.ifBlank { "Klien" }} memesan ${finalBooking.serviceName} (${finalBooking.bookingCode}) untuk tanggal ${finalBooking.eventDate}.",
                        targetType = "BOOKING",
                        targetId = docRef.id,
                        isRead = false,
                        createdAt = now
                    )
                )

                val clientNotifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                notifBatch.set(
                    clientNotifRef,
                    AppNotification(
                        notificationId = clientNotifRef.id,
                        userId = finalBooking.clientId,
                        category = AppNotification.CAT_BOOKING,
                        title = "Pesanan Terkirim",
                        body = "Pesanan ${finalBooking.serviceName} (${finalBooking.bookingCode}) menunggu konfirmasi vendor.",
                        targetType = "BOOKING",
                        targetId = docRef.id,
                        isRead = false,
                        createdAt = now
                    )
                )
                notifBatch.commit().await()
            } catch (_: Exception) {
                // Non-fatal notification failure
            }

            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val message = if (e is IllegalStateException && !e.message.isNullOrBlank()) {
                e.message!!
            } else {
                DataErrorMapper.mapError(e, DataErrorMapper.DataAction.CREATE_BOOKING)
            }
            emit(Resource.Error(message, e))
        }
    }

    suspend fun hasDateConflict(storeId: String, vendorId: String, eventDate: String): Boolean {
        return try {
            val slotId = AvailabilitySlot.buildSlotId(storeId, vendorId, eventDate)
            val slotDoc = firestore.collection(Constants.COLLECTION_AVAILABILITY)
                .document(slotId)
                .get()
                .await()
            val status = slotDoc.getString("status")
            status == AvailabilitySlot.STATUS_UNAVAILABLE || status == AvailabilitySlot.STATUS_BOOKED
        } catch (_: Exception) {
            false
        }
    }

    fun getBookingDetail(bookingId: String): Flow<Resource<Booking>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_BOOKINGS)
            .document(bookingId)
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
                val booking = snapshot?.toObject(Booking::class.java)
                if (booking != null) {
                    trySend(Resource.Success(booking))
                } else {
                    trySend(Resource.Error("Data pesanan tidak ditemukan."))
                }
            }
        awaitClose { listener.remove() }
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

    fun updateBookingStatus(
        bookingId: String,
        status: String,
        reason: String = ""
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val targetStatus = BookingStateMachine.parseBookingStatus(status)
                ?: throw IllegalStateException("Status pesanan tidak valid.")
            val now = System.currentTimeMillis()
            val bookingRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document(bookingId)

            firestore.runTransaction { tx ->
                val snapshot = tx.get(bookingRef)
                val current = snapshot.toObject(Booking::class.java)
                    ?: throw IllegalStateException("Data pesanan tidak ditemukan.")

                if (!BookingStateMachine.canTransitionBooking(current.status, targetStatus.name)) {
                    throw IllegalStateException("Perubahan status dari ${current.status} ke ${targetStatus.name} tidak diizinkan.")
                }

                val updates = mutableMapOf<String, Any>(
                    "status" to targetStatus.name,
                    "updatedAt" to now
                )
                BookingStateMachine.auditTimestampFieldFor(targetStatus)?.let { field ->
                    updates[field] = now
                }
                val cleanReason = reason.trim()
                if (cleanReason.isNotEmpty()) {
                    updates["statusReason"] = cleanReason
                }
                tx.update(bookingRef, updates)

                // Sync deterministic availability slot with booking lifecycle
                if (current.eventDate.isNotBlank()) {
                    val slotStatus = BookingStateMachine.slotStatusForBooking(targetStatus)
                    if (slotStatus != null) {
                        val slotId = AvailabilitySlot.buildSlotId(
                            current.storeId,
                            current.vendorId,
                            current.eventDate
                        )
                        val slotRef = firestore.collection(Constants.COLLECTION_AVAILABILITY).document(slotId)
                        val slotSnap = tx.get(slotRef)
                        if (slotSnap.exists() && slotSnap.getString("bookingId") == bookingId) {
                            tx.update(
                                slotRef,
                                mapOf(
                                    "status" to slotStatus,
                                    "bookingId" to if (slotStatus == AvailabilitySlot.STATUS_AVAILABLE) "" else bookingId,
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }

                // Increment completed booking counter on store when completing an order for the first time
                if (targetStatus == BookingStatus.COMPLETED &&
                    current.status != BookingStatus.COMPLETED.name &&
                    current.storeId.isNotBlank()
                ) {
                    val storeRef = firestore.collection(Constants.COLLECTION_STORES).document(current.storeId)
                    tx.update(storeRef, "completedBookingCount", FieldValue.increment(1L))
                }
            }.await()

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

    fun updatePaymentStatus(bookingId: String, paymentStatus: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val targetPayment = BookingStateMachine.parsePaymentStatus(paymentStatus)
                ?: throw IllegalStateException("Status pembayaran tidak valid.")
            val now = System.currentTimeMillis()
            val bookingRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document(bookingId)

            firestore.runTransaction { tx ->
                val current = tx.get(bookingRef).toObject(Booking::class.java)
                    ?: throw IllegalStateException("Data pesanan tidak ditemukan.")
                if (!BookingStateMachine.canTransitionPayment(current.paymentStatus, targetPayment.name)) {
                    throw IllegalStateException("Perubahan status pembayaran tidak valid.")
                }
                tx.update(
                    bookingRef,
                    mapOf(
                        "paymentStatus" to targetPayment.name,
                        "updatedAt" to now
                    )
                )
            }.await()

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
}
