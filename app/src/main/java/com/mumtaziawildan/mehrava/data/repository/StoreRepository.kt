package com.mumtaziawildan.mehrava.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.AvailabilitySlot
import com.mumtaziawildan.mehrava.data.model.Booking
import com.mumtaziawildan.mehrava.data.model.BookingStatus
import com.mumtaziawildan.mehrava.data.model.ListingStatus
import com.mumtaziawildan.mehrava.data.model.PortfolioItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Review
import com.mumtaziawildan.mehrava.data.model.Store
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

class StoreRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val imageStorageService: ImageStorageService = SupabaseStorageService(null)
) {

    fun getPublishedStores(): Flow<Resource<List<Store>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_STORES)
            .whereEqualTo("isPublished", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Resource.Error(
                            DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES),
                            error
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val stores = snapshot.toObjects(Store::class.java)
                        .filterNot { it.isArchived() }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(stores))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getOwnerStores(ownerId: String): Flow<Resource<List<Store>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_STORES)
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(
                        Resource.Error(
                            DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES),
                            error
                        )
                    )
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val stores = snapshot.toObjects(Store::class.java)
                        .filterNot { it.isArchived() }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(stores))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getStoreDetail(storeId: String): Flow<Resource<Store>> = flow {
        emit(Resource.Loading)
        try {
            val doc = firestore.collection(Constants.COLLECTION_STORES)
                .document(storeId)
                .get()
                .await()
            val store = doc.toObject(Store::class.java)
            if (store != null && !store.isArchived()) {
                emit(Resource.Success(store))
            } else {
                emit(Resource.Error("Profil toko vendor tidak ditemukan."))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    DataErrorMapper.mapError(e, DataErrorMapper.DataAction.LOAD_SERVICES),
                    e
                )
            )
        }
    }

    fun saveStore(
        store: Store,
        logoUri: Uri?,
        coverUri: Uri?,
        promoBannerUri: Uri? = null,
        currentStoreCount: Int
    ): Flow<Resource<Store>> = flow {
        emit(Resource.Loading)
        try {
            val isNew = store.storeId.isBlank()
            if (isNew) {
                val activeOwnedCount = if (currentStoreCount >= Constants.MAX_STORES_PER_ACCOUNT) {
                    currentStoreCount
                } else {
                    firestore.collection(Constants.COLLECTION_STORES)
                        .whereEqualTo("ownerId", store.ownerId)
                        .get()
                        .await()
                        .toObjects(Store::class.java)
                        .count { !it.isArchived() }
                }
                if (activeOwnedCount >= Constants.MAX_STORES_PER_ACCOUNT) {
                    emit(Resource.Error("Setiap akun hanya dapat memiliki ${Constants.MAX_STORES_PER_ACCOUNT} toko vendor."))
                    return@flow
                }
            }

            val logoUrl = if (logoUri != null) {
                imageStorageService.uploadServiceImage(logoUri, store.ownerId)
            } else store.logoUrl

            val coverUrl = if (coverUri != null) {
                imageStorageService.uploadServiceImage(coverUri, store.ownerId)
            } else store.coverUrl

            val promoBannerUrl = if (promoBannerUri != null) {
                imageStorageService.uploadServiceImage(promoBannerUri, store.ownerId)
            } else store.promoBannerUrl

            val docRef = if (isNew) {
                firestore.collection(Constants.COLLECTION_STORES).document()
            } else {
                firestore.collection(Constants.COLLECTION_STORES).document(store.storeId)
            }
            val now = System.currentTimeMillis()
            val lifecycleStatus = if (store.isPublished) ListingStatus.PUBLISHED else ListingStatus.HIDDEN
            val finalStore = store.copy(
                storeId = docRef.id,
                categoryId = store.categoryId.ifBlank { Constants.categoryIdFor(store.category) },
                logoUrl = logoUrl,
                coverUrl = coverUrl,
                promoBannerUrl = promoBannerUrl,
                status = lifecycleStatus.name,
                deletedAt = null,
                createdAt = if (isNew || store.createdAt <= 0L) now else store.createdAt,
                updatedAt = now
            )
            docRef.set(finalStore).await()

            syncStoreRelations(finalStore, now)

            emit(Resource.Success(finalStore))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    DataErrorMapper.mapError(e, DataErrorMapper.DataAction.SAVE_SERVICE),
                    e
                )
            )
        }
    }

    private suspend fun syncStoreRelations(store: Store, now: Long) {
        if (store.ownerId.isBlank()) return
        try {
            val userUpdates = mutableMapOf<String, Any>(
                "vendorBusinessName" to store.name,
                "vendorContactPhone" to store.effectiveWhatsapp(),
                "vendorCity" to store.city.ifBlank { store.address },
                "vendorBio" to store.description,
                "updatedAt" to now
            )
            if (store.ownerName.isNotBlank()) {
                userUpdates["vendorOwnerTitle"] = store.ownerName
            }
            if (store.yearsExperience > 0) {
                userUpdates["vendorYearsExperience"] = store.yearsExperience
            }
            if (store.instagramHandle.isNotBlank()) {
                userUpdates["vendorInstagram"] = store.instagramHandle
            }
            firestore.collection(Constants.COLLECTION_USERS)
                .document(store.ownerId)
                .update(userUpdates)
                .await()
        } catch (_: Exception) {
            // Non-fatal profile sync
        }

        try {
            val servicesSnap = firestore.collection(Constants.COLLECTION_SERVICES)
                .whereEqualTo("vendorId", store.ownerId)
                .get()
                .await()
            val batch = firestore.batch()
            var ops = 0
            servicesSnap.documents.forEach { doc ->
                val svcStoreId = doc.getString("storeId").orEmpty()
                if (svcStoreId.isBlank() || svcStoreId == store.storeId) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "storeId" to store.storeId,
                            "storeName" to store.name,
                            "vendorName" to store.name,
                            "updatedAt" to now
                        )
                    )
                    ops++
                }
            }
            val portfoliosSnap = firestore.collection(Constants.COLLECTION_PORTFOLIOS)
                .whereEqualTo("vendorId", store.ownerId)
                .get()
                .await()
            portfoliosSnap.documents.forEach { doc ->
                val portStoreId = doc.getString("storeId").orEmpty()
                if (portStoreId.isBlank() || portStoreId == store.storeId) {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "storeId" to store.storeId,
                            "storeName" to store.name,
                            "updatedAt" to now
                        )
                    )
                    ops++
                }
            }
            if (ops > 0) {
                batch.commit().await()
            }
        } catch (_: Exception) {
            // Non-fatal relational denormalization sync
        }
    }

    /**
     * Soft-deletes a store so historical services and bookings preserve referential integrity.
     */
    fun deleteStore(storeId: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val now = System.currentTimeMillis()
            firestore.collection(Constants.COLLECTION_STORES)
                .document(storeId)
                .update(
                    mapOf(
                        "isPublished" to false,
                        "status" to ListingStatus.ARCHIVED.name,
                        "deletedAt" to now,
                        "updatedAt" to now
                    )
                )
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.DELETE_SERVICE), e))
        }
    }

    fun getAllPortfolios(): Flow<Resource<List<PortfolioItem>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_PORTFOLIOS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(PortfolioItem::class.java)
                        .filter { it.status != PortfolioItem.STATUS_ARCHIVED }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getPortfoliosByVendor(vendorId: String, storeId: String = ""): Flow<Resource<List<PortfolioItem>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_PORTFOLIOS)
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(PortfolioItem::class.java)
                        .filter { it.status != PortfolioItem.STATUS_ARCHIVED }
                        .filter { storeId.isBlank() || it.storeId == storeId }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getPortfoliosByStore(storeId: String): Flow<Resource<List<PortfolioItem>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_PORTFOLIOS)
            .whereEqualTo("storeId", storeId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(PortfolioItem::class.java)
                        .filter { it.status != PortfolioItem.STATUS_ARCHIVED }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun addPortfolioItem(item: PortfolioItem, imageUri: Uri): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val url = imageStorageService.uploadServiceImage(imageUri, item.vendorId)
            val docRef = firestore.collection(Constants.COLLECTION_PORTFOLIOS).document()
            val now = System.currentTimeMillis()
            val finalItem = item.copy(
                portfolioId = docRef.id,
                categoryId = item.categoryId.ifBlank { Constants.categoryIdFor(item.category) },
                mediaUrl = url,
                status = PortfolioItem.STATUS_ACTIVE,
                createdAt = now,
                updatedAt = now
            )
            docRef.set(finalItem).await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.SAVE_SERVICE), e))
        }
    }

    fun deletePortfolioItem(portfolioId: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            firestore.collection(Constants.COLLECTION_PORTFOLIOS)
                .document(portfolioId)
                .update(
                    mapOf(
                        "status" to PortfolioItem.STATUS_ARCHIVED,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.DELETE_SERVICE), e))
        }
    }

    fun getAvailability(vendorId: String, storeId: String = ""): Flow<Resource<List<AvailabilitySlot>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_AVAILABILITY)
            .whereEqualTo("vendorId", vendorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_BOOKINGS), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val slots = snapshot.toObjects(AvailabilitySlot::class.java)
                        .filter { storeId.isBlank() || it.storeId == storeId || it.storeId.isBlank() }
                        .sortedBy { it.date }
                    trySend(Resource.Success(slots))
                }
            }
        awaitClose { listener.remove() }
    }

    fun setAvailabilityStatus(
        storeId: String,
        vendorId: String,
        date: String,
        status: String
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val slotId = AvailabilitySlot.buildSlotId(storeId, vendorId, date)
            val slot = AvailabilitySlot(
                availabilityId = slotId,
                storeId = storeId,
                vendorId = vendorId,
                date = date,
                status = status,
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection(Constants.COLLECTION_AVAILABILITY)
                .document(slotId)
                .set(slot)
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(Resource.Error(DataErrorMapper.mapError(e, DataErrorMapper.DataAction.UPDATE_BOOKING), e))
        }
    }

    fun getReviewsForStore(storeId: String): Flow<Resource<List<Review>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_REVIEWS)
            .whereEqualTo("storeId", storeId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(DataErrorMapper.mapError(error, DataErrorMapper.DataAction.LOAD_SERVICES), error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val reviews = snapshot.toObjects(Review::class.java)
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(reviews))
                }
            }
        awaitClose { listener.remove() }
    }

    /**
     * Submits a verified 1:1 review for a COMPLETED booking and atomically updates store rating aggregates.
     */
    fun submitReview(review: Review): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val cleanRating = review.rating.coerceIn(1, 5)
            val now = System.currentTimeMillis()
            val bookingRef = firestore.collection(Constants.COLLECTION_BOOKINGS).document(review.bookingId)
            val reviewRef = firestore.collection(Constants.COLLECTION_REVIEWS).document(review.bookingId)
            val storeRef = firestore.collection(Constants.COLLECTION_STORES).document(review.storeId)

            var vendorIdToNotify = ""
            firestore.runTransaction { tx ->
                val bookingSnap = tx.get(bookingRef)
                val booking = bookingSnap.toObject(Booking::class.java)
                    ?: throw IllegalStateException("Pesanan tidak ditemukan.")
                if (booking.clientId != review.clientId) {
                    throw IllegalStateException("Hanya pemesan yang dapat menulis ulasan.")
                }
                if (booking.status != BookingStatus.COMPLETED.name) {
                    throw IllegalStateException("Ulasan hanya dapat dikirim setelah pesanan selesai.")
                }
                if (tx.get(reviewRef).exists() || booking.hasReview) {
                    throw IllegalStateException("Ulasan untuk pesanan ini sudah pernah dikirim.")
                }
                vendorIdToNotify = booking.vendorId

                val storeSnap = if (review.storeId.isNotBlank()) tx.get(storeRef) else null
                val finalReview = review.copy(
                    reviewId = review.bookingId,
                    rating = cleanRating,
                    comment = review.comment.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                tx.set(reviewRef, finalReview)
                tx.update(bookingRef, mapOf("hasReview" to true, "updatedAt" to now))

                if (storeSnap != null && storeSnap.exists()) {
                    val prevAvg = storeSnap.getDouble("ratingAvg") ?: 0.0
                    val prevCount = (storeSnap.getLong("reviewCount") ?: 0L).toInt()
                    val newCount = prevCount + 1
                    val newAvg = ((prevAvg * prevCount) + cleanRating) / newCount.toDouble()
                    tx.update(
                        storeRef,
                        mapOf(
                            "ratingAvg" to newAvg,
                            "reviewCount" to newCount,
                            "updatedAt" to now
                        )
                    )
                }
            }.await()

            if (vendorIdToNotify.isNotBlank()) {
                try {
                    val notifRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
                    notifRef.set(
                        AppNotification(
                            notificationId = notifRef.id,
                            userId = vendorIdToNotify,
                            category = AppNotification.CAT_REVIEW,
                            title = "Ulasan Baru ($cleanRating/5)",
                            body = review.comment.trim().ifBlank { "Klien memberikan penilaian untuk toko Anda." },
                            targetType = "REVIEW",
                            targetId = review.bookingId,
                            isRead = false,
                            createdAt = now
                        )
                    ).await()
                } catch (_: Exception) {
                    // Non-fatal notification write
                }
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
