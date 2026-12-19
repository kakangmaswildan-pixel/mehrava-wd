package com.mumtaziawildan.mehrava.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.data.model.ServiceStatus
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

class ServiceRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val imageStorageService: ImageStorageService = SupabaseStorageService(null)
) {

    fun getAllServices(): Flow<Resource<List<Service>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_SERVICES)
            .whereEqualTo("isActive", true)
            .orderBy("createdAt", Query.Direction.DESCENDING)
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
                    val services = snapshot.toObjects(Service::class.java)
                        .filterNot { it.isArchived() }
                    trySend(Resource.Success(services))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getServicesByCategory(category: String): Flow<Resource<List<Service>>> {
        if (category.isEmpty() || category == "Semua") {
            return getAllServices()
        }
        return callbackFlow {
            trySend(Resource.Loading)
            val listener = firestore.collection(Constants.COLLECTION_SERVICES)
                .whereEqualTo("isActive", true)
                .whereEqualTo("category", category)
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
                        val services = snapshot.toObjects(Service::class.java)
                            .filterNot { it.isArchived() }
                            .sortedByDescending { it.createdAt }
                        trySend(Resource.Success(services))
                    }
                }
            awaitClose { listener.remove() }
        }
    }

    fun getVendorServices(vendorId: String): Flow<Resource<List<Service>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_SERVICES)
            .whereEqualTo("vendorId", vendorId)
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
                    val services = snapshot.toObjects(Service::class.java)
                        .filterNot { it.isArchived() }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(services))
                }
            }
        awaitClose { listener.remove() }
    }

    fun getServiceDetail(serviceId: String): Flow<Resource<Service>> = flow {
        emit(Resource.Loading)
        try {
            val doc = firestore.collection(Constants.COLLECTION_SERVICES)
                .document(serviceId)
                .get()
                .await()
            val service = doc.toObject(Service::class.java)
            if (service != null && !service.isArchived()) {
                emit(Resource.Success(service))
            } else {
                emit(Resource.Error("Layanan tidak ditemukan atau telah dihapus."))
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

    fun saveService(service: Service, imageUri: Uri?): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val uploadedImageUrl = if (imageUri != null) {
                imageStorageService.uploadServiceImage(imageUri, service.vendorId)
            } else {
                service.imageUrl
            }

            val isNewService = service.serviceId.isEmpty()
            val docRef = if (isNewService) {
                firestore.collection(Constants.COLLECTION_SERVICES).document()
            } else {
                firestore.collection(Constants.COLLECTION_SERVICES).document(service.serviceId)
            }

            val now = System.currentTimeMillis()
            val lifecycleStatus = if (service.isActive) ServiceStatus.ACTIVE else ServiceStatus.DRAFT
            val finalService = service.copy(
                serviceId = docRef.id,
                categoryId = service.categoryId.ifBlank { Constants.categoryIdFor(service.category) },
                imageUrl = uploadedImageUrl,
                status = lifecycleStatus.name,
                deletedAt = null,
                createdAt = if (isNewService || service.createdAt <= 0L) now else service.createdAt,
                updatedAt = now
            )

            docRef.set(finalService).await()
            emit(Resource.Success(true))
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

    fun getServicesByStore(storeId: String, includeInactive: Boolean = false): Flow<Resource<List<Service>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection(Constants.COLLECTION_SERVICES)
            .whereEqualTo("storeId", storeId)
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
                    val services = snapshot.toObjects(Service::class.java)
                        .filterNot { it.isArchived() }
                        .filter { includeInactive || it.isActive }
                        .sortedByDescending { it.createdAt }
                    trySend(Resource.Success(services))
                }
            }
        awaitClose { listener.remove() }
    }

    fun toggleServiceActive(serviceId: String, isActive: Boolean): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val status = if (isActive) ServiceStatus.ACTIVE.name else ServiceStatus.DRAFT.name
            firestore.collection(Constants.COLLECTION_SERVICES)
                .document(serviceId)
                .update(
                    mapOf(
                        "isActive" to isActive,
                        "status" to status,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            emit(Resource.Success(true))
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

    /**
     * Soft-deletes a service so historical bookings retain a valid serviceId reference.
     */
    fun deleteService(serviceId: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val now = System.currentTimeMillis()
            firestore.collection(Constants.COLLECTION_SERVICES)
                .document(serviceId)
                .update(
                    mapOf(
                        "isActive" to false,
                        "status" to ServiceStatus.ARCHIVED.name,
                        "deletedAt" to now,
                        "updatedAt" to now
                    )
                )
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    DataErrorMapper.mapError(e, DataErrorMapper.DataAction.DELETE_SERVICE),
                    e
                )
            )
        }
    }
}
