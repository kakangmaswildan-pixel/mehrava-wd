package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.VendorQuotation
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.DataErrorMapper
import com.mumtaziawildan.mehrava.utils.QuotationValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class QuotationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun requestQuotation(quotation: VendorQuotation): Flow<Resource<VendorQuotation>> = flow {
        emit(Resource.Loading)
        try {
            val validation = QuotationValidator.validateRequest(
                clientId = quotation.clientId,
                vendorId = quotation.vendorId,
                storeId = quotation.storeId,
                eventDate = quotation.eventDate,
                eventLocation = quotation.eventLocation,
                guestEstimate = quotation.guestEstimate,
                budgetEstimate = quotation.budgetEstimate,
                requirements = quotation.clientRequirements
            )
            if (!validation.isValid) {
                throw IllegalStateException(validation.errorMessage ?: "Data permintaan penawaran belum valid.")
            }

            val docRef = firestore.collection(Constants.COLLECTION_QUOTATIONS).document()
            val now = System.currentTimeMillis()
            val finalQuotation = quotation.copy(
                quotationId = docRef.id,
                eventDate = quotation.eventDate.trim(),
                eventLocation = quotation.eventLocation.trim(),
                clientRequirements = quotation.clientRequirements.trim(),
                status = VendorQuotation.STATUS_REQUESTED,
                convertedBookingId = "",
                createdAt = now,
                updatedAt = now
            )
            docRef.set(finalQuotation).await()

            try {
                val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                val subject = finalQuotation.serviceName.ifBlank { finalQuotation.storeName }
                notifRef.set(
                    AppNotification(
                        notificationId = notifRef.id,
                        userId = finalQuotation.vendorId,
                        category = AppNotification.CAT_QUOTATION,
                        title = "Permintaan Penawaran Baru",
                        body = "${finalQuotation.clientName.ifBlank { "Klien" }} meminta penawaran kustom untuk $subject (${finalQuotation.eventDate}).",
                        targetType = AppNotification.TARGET_QUOTATION,
                        targetId = docRef.id,
                        isRead = false,
                        createdAt = now
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal notification failure
            }

            emit(Resource.Success(finalQuotation))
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

    fun getClientQuotations(clientId: String): Flow<Resource<List<VendorQuotation>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_QUOTATIONS)
            .whereEqualTo("clientId", clientId)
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
                    val items = snapshot.toObjects(VendorQuotation::class.java)
                        .sortedByDescending { it.updatedAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getVendorQuotations(vendorId: String): Flow<Resource<List<VendorQuotation>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_QUOTATIONS)
            .whereEqualTo("vendorId", vendorId)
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
                    val items = snapshot.toObjects(VendorQuotation::class.java)
                        .sortedByDescending { it.updatedAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun sendVendorQuote(
        quotation: VendorQuotation,
        quotedPrice: Double,
        quotedDpPercent: Int,
        vendorNotes: String,
        accepted: Boolean = true
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            if (accepted) {
                val validation = QuotationValidator.validateVendorQuote(quotedPrice, quotedDpPercent, vendorNotes)
                if (!validation.isValid) {
                    throw IllegalStateException(validation.errorMessage ?: "Detail penawaran tidak valid.")
                }
            }

            val nextStatus = if (accepted) VendorQuotation.STATUS_QUOTED else VendorQuotation.STATUS_DECLINED
            val now = System.currentTimeMillis()
            val docRef = firestore.collection(Constants.COLLECTION_QUOTATIONS).document(quotation.quotationId)

            firestore.runTransaction { tx ->
                val current = tx.get(docRef).toObject(VendorQuotation::class.java)
                    ?: throw IllegalStateException("Permintaan penawaran tidak ditemukan.")
                if (!VendorQuotation.canTransition(current.status, nextStatus)) {
                    throw IllegalStateException("Status penawaran saat ini tidak dapat diubah.")
                }
                tx.update(
                    docRef,
                    mapOf(
                        "quotedPrice" to if (accepted) quotedPrice else 0.0,
                        "quotedDpPercent" to if (accepted) quotedDpPercent else current.quotedDpPercent,
                        "vendorNotes" to vendorNotes.trim(),
                        "status" to nextStatus,
                        "updatedAt" to now
                    )
                )
            }.await()

            try {
                val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                notifRef.set(
                    AppNotification(
                        notificationId = notifRef.id,
                        userId = quotation.clientId,
                        category = AppNotification.CAT_QUOTATION,
                        title = if (accepted) "Penawaran Harga Diterima" else "Permintaan Penawaran Ditolak",
                        body = if (accepted) {
                            "${quotation.storeName.ifBlank { "Vendor" }} mengirimkan penawaran resmi untuk tanggal ${quotation.eventDate}."
                        } else {
                            "${quotation.storeName.ifBlank { "Vendor" }} belum dapat memenuhi permintaan Anda: ${vendorNotes.trim().ifBlank { "Jadwal/kebutuhan belum sesuai." }}"
                        },
                        targetType = AppNotification.TARGET_QUOTATION,
                        targetId = quotation.quotationId,
                        isRead = false,
                        createdAt = now
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal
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

    fun respondAsClient(
        quotation: VendorQuotation,
        accept: Boolean
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val nextStatus = if (accept) VendorQuotation.STATUS_ACCEPTED else VendorQuotation.STATUS_DECLINED
            val now = System.currentTimeMillis()
            val docRef = firestore.collection(Constants.COLLECTION_QUOTATIONS).document(quotation.quotationId)

            firestore.runTransaction { tx ->
                val current = tx.get(docRef).toObject(VendorQuotation::class.java)
                    ?: throw IllegalStateException("Data penawaran tidak ditemukan.")
                if (!VendorQuotation.canTransition(current.status, nextStatus)) {
                    throw IllegalStateException("Penawaran ini tidak dapat diperbarui lagi.")
                }
                tx.update(
                    docRef,
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to now
                    )
                )
            }.await()

            try {
                val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                notifRef.set(
                    AppNotification(
                        notificationId = notifRef.id,
                        userId = quotation.vendorId,
                        category = AppNotification.CAT_QUOTATION,
                        title = if (accept) "Penawaran Disetujui Client" else "Penawaran Ditolak Client",
                        body = if (accept) {
                            "${quotation.clientName.ifBlank { "Client" }} menyetujui penawaran Anda dan siap melanjutkan pemesanan."
                        } else {
                            "${quotation.clientName.ifBlank { "Client" }} menolak penawaran harga yang dikirimkan."
                        },
                        targetType = AppNotification.TARGET_QUOTATION,
                        targetId = quotation.quotationId,
                        isRead = false,
                        createdAt = now
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal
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
}
