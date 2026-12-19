package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.utils.AuthErrorMapper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val sessionManager: SessionManager? = null
) {

    fun getCurrentUser() = auth.currentUser

    fun getCachedRole(uid: String): String? = sessionManager?.getCachedRole(uid)

    private suspend fun createDefaultStoreIfNeeded(
        uid: String,
        fullName: String,
        email: String,
        phone: String,
        role: String,
        hasVendorAccess: Boolean
    ) {
        if (role != User.ROLE_VENDOR && !hasVendorAccess) return
        try {
            val existingStores = firestore.collection(Constants.COLLECTION_STORES)
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
            if (existingStores.isEmpty) {
                val storeId = firestore.collection(Constants.COLLECTION_STORES).document().id
                val now = System.currentTimeMillis()
                val defaultStore = Store(
                    storeId = storeId,
                    ownerId = uid,
                    name = "$fullName Wedding Studio",
                    ownerName = fullName,
                    category = "Wedding Organizer",
                    description = "Studio pernikahan profesional untuk mewujudkan hari bahagia Anda.",
                    address = "Bireuen, Aceh",
                    city = "Bireuen",
                    contactPhone = phone,
                    email = email,
                    status = "PUBLISHED",
                    isPublished = true,
                    createdAt = now,
                    updatedAt = now
                )
                firestore.collection(Constants.COLLECTION_STORES)
                    .document(storeId)
                    .set(defaultStore)
                    .await()
            }
        } catch (_: Exception) {
            // Non-fatal if offline
        }
    }

    fun isInvalidSessionError(throwable: Throwable?): Boolean {
        if (throwable is FirebaseAuthInvalidUserException) return true
        if (throwable is FirebaseAuthInvalidCredentialsException) {
            val code = throwable.errorCode
            return code == "ERROR_USER_TOKEN_EXPIRED" ||
                code == "ERROR_USER_NOT_FOUND" ||
                code == "ERROR_USER_DISABLED"
        }
        return false
    }

    fun registerUser(user: User, password: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading)
        try {
            val cleanEmail = user.email.trim()
            val now = System.currentTimeMillis()
            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val firebaseUser = authResult.user
                ?: throw IllegalStateException("Akun berhasil dibuat tetapi UID tidak tersedia")

            try {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(user.fullName)
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
            } catch (_: Exception) {
                // Non-fatal metadata update; Firestore profile remains the source of truth
            }

            val userWithUid = user.copy(
                uid = firebaseUser.uid,
                email = cleanEmail,
                authProvider = User.PROVIDER_PASSWORD,
                createdAt = now,
                updatedAt = now,
                lastLoginAt = now
            )

            try {
                firestore.collection(Constants.COLLECTION_USERS)
                    .document(firebaseUser.uid)
                    .set(userWithUid)
                    .await()

                createDefaultStoreIfNeeded(
                    uid = firebaseUser.uid,
                    fullName = userWithUid.fullName,
                    email = cleanEmail,
                    phone = userWithUid.phone,
                    role = userWithUid.role,
                    hasVendorAccess = userWithUid.hasVendorAccess
                )
            } catch (firestoreError: Exception) {
                if (firestoreError is CancellationException) throw firestoreError
                try {
                    firebaseUser.delete().await()
                } catch (_: Exception) {
                    auth.signOut()
                }
                throw firestoreError
            }

            sessionManager?.saveSession(userWithUid.uid, userWithUid.role)
            emit(Resource.Success(userWithUid))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.REGISTER),
                    e
                )
            )
        }
    }

    fun loginUser(email: String, password: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading)
        try {
            val cleanEmail = email.trim()
            val authResult = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val uid = authResult.user?.uid
                ?: throw IllegalStateException("UID pengguna tidak ditemukan")

            val docRef = firestore.collection(Constants.COLLECTION_USERS).document(uid)
            val doc = docRef.get().await()

            val user = doc.toObject(User::class.java)
            if (user != null) {
                val now = System.currentTimeMillis()
                try {
                    docRef.update(mapOf("lastLoginAt" to now, "updatedAt" to now)).await()
                } catch (_: Exception) {
                    // Non-fatal audit timestamp update
                }
                val refreshed = user.copy(lastLoginAt = now)
                sessionManager?.saveSession(uid, refreshed.role)
                emit(Resource.Success(refreshed))
            } else {
                val firebaseUser = authResult.user
                val now = System.currentTimeMillis()
                val recoveredUser = User(
                    uid = uid,
                    fullName = firebaseUser?.displayName?.trim().orEmpty()
                        .ifBlank { firebaseUser?.email?.substringBefore("@").orEmpty() },
                    email = firebaseUser?.email?.trim().orEmpty(),
                    role = User.ROLE_CLIENT,
                    phone = firebaseUser?.phoneNumber.orEmpty(),
                    authProvider = User.PROVIDER_PASSWORD,
                    createdAt = now,
                    updatedAt = now,
                    lastLoginAt = now
                )
                try {
                    docRef.set(recoveredUser).await()
                    sessionManager?.saveSession(uid, recoveredUser.role)
                    emit(Resource.Success(recoveredUser))
                } catch (_: Exception) {
                    auth.signOut()
                    sessionManager?.clearSession()
                    emit(
                        Resource.Error(
                            "Data profil akun tidak ditemukan. Silakan hubungi dukungan atau daftar ulang."
                        )
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.LOGIN),
                    e
                )
            )
        }
    }

    fun signInWithGoogle(
        idToken: String,
        defaultRole: String = User.ROLE_CLIENT
    ): Flow<Resource<User>> = flow {
        emit(Resource.Loading)
        try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val firebaseUser = authResult.user
                ?: throw IllegalStateException("UID pengguna Google tidak ditemukan")

            val now = System.currentTimeMillis()
            val docRef = firestore.collection(Constants.COLLECTION_USERS).document(firebaseUser.uid)
            val snapshot = docRef.get().await()
            val existingUser = snapshot.toObject(User::class.java)

            if (existingUser != null) {
                try {
                    docRef.update(mapOf("lastLoginAt" to now, "updatedAt" to now)).await()
                } catch (_: Exception) {
                    // Non-fatal audit timestamp update
                }
                val refreshed = existingUser.copy(lastLoginAt = now)
                sessionManager?.saveSession(firebaseUser.uid, refreshed.role)
                emit(Resource.Success(refreshed))
            } else {
                val safeRole = if (defaultRole == User.ROLE_VENDOR) User.ROLE_VENDOR else User.ROLE_CLIENT
                val newUser = User(
                    uid = firebaseUser.uid,
                    fullName = firebaseUser.displayName?.trim().orEmpty()
                        .ifBlank { firebaseUser.email?.substringBefore("@").orEmpty() },
                    email = firebaseUser.email?.trim().orEmpty(),
                    role = safeRole,
                    phone = firebaseUser.phoneNumber.orEmpty(),
                    authProvider = User.PROVIDER_GOOGLE,
                    hasVendorAccess = safeRole == User.ROLE_VENDOR,
                    createdAt = now,
                    updatedAt = now,
                    lastLoginAt = now
                )
                docRef.set(newUser).await()
                createDefaultStoreIfNeeded(
                    uid = firebaseUser.uid,
                    fullName = newUser.fullName,
                    email = newUser.email,
                    phone = newUser.phone,
                    role = newUser.role,
                    hasVendorAccess = newUser.hasVendorAccess
                )
                sessionManager?.saveSession(newUser.uid, newUser.role)
                emit(Resource.Success(newUser))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.LOGIN),
                    e
                )
            )
        }
    }

    fun sendPasswordResetEmail(email: String): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading)
        try {
            auth.sendPasswordResetEmail(email.trim()).await()
            emit(Resource.Success(Unit))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.RESET_PASSWORD),
                    e
                )
            )
        }
    }

    fun restoreSessionProfile(): Flow<Resource<User>> = flow {
        emit(Resource.Loading)
        val currentUser = auth.currentUser
        if (currentUser == null) {
            emit(Resource.Error("Sesi tidak ditemukan. Silakan masuk kembali."))
            return@flow
        }

        try {
            try {
                currentUser.reload().await()
            } catch (reloadError: Exception) {
                if (reloadError is CancellationException) throw reloadError
                if (isInvalidSessionError(reloadError)) {
                    logout()
                    emit(
                        Resource.Error(
                            AuthErrorMapper.mapError(reloadError, AuthErrorMapper.AuthAction.LOGIN),
                            reloadError
                        )
                    )
                    return@flow
                }
            }

            val docRef = firestore.collection(Constants.COLLECTION_USERS).document(currentUser.uid)
            val doc = docRef.get().await()

            val user = doc.toObject(User::class.java)
            if (user != null) {
                sessionManager?.saveSession(currentUser.uid, user.role)
                createDefaultStoreIfNeeded(
                    uid = currentUser.uid,
                    fullName = user.fullName,
                    email = user.email,
                    phone = user.phone,
                    role = user.role,
                    hasVendorAccess = user.hasVendorAccess
                )
                emit(Resource.Success(user))
            } else {
                val now = System.currentTimeMillis()
                val recoveredUser = User(
                    uid = currentUser.uid,
                    fullName = currentUser.displayName?.trim().orEmpty()
                        .ifBlank { currentUser.email?.substringBefore("@").orEmpty() },
                    email = currentUser.email?.trim().orEmpty(),
                    role = User.ROLE_CLIENT,
                    phone = currentUser.phoneNumber.orEmpty(),
                    authProvider = if (currentUser.providerData.any { it.providerId == "google.com" }) {
                        User.PROVIDER_GOOGLE
                    } else {
                        User.PROVIDER_PASSWORD
                    },
                    createdAt = now,
                    updatedAt = now,
                    lastLoginAt = now
                )
                try {
                    docRef.set(recoveredUser).await()
                    sessionManager?.saveSession(currentUser.uid, recoveredUser.role)
                    emit(Resource.Success(recoveredUser))
                } catch (_: Exception) {
                    logout()
                    emit(Resource.Error("Data profil pengguna tidak ditemukan. Silakan masuk kembali."))
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val cachedRole = sessionManager?.getCachedRole(currentUser.uid)
            if (!isInvalidSessionError(e) && cachedRole != null) {
                emit(
                    Resource.Success(
                        User(
                            uid = currentUser.uid,
                            email = currentUser.email.orEmpty(),
                            fullName = currentUser.displayName.orEmpty(),
                            role = cachedRole
                        )
                    )
                )
            } else {
                emit(
                    Resource.Error(
                        AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.PROFILE),
                        e
                    )
                )
            }
        }
    }

    fun getUserProfile(uid: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading)
        try {
            val doc = firestore.collection(Constants.COLLECTION_USERS)
                .document(uid)
                .get()
                .await()
            val user = doc.toObject(User::class.java)
            if (user != null) {
                sessionManager?.saveSession(uid, user.role)
                emit(Resource.Success(user))
            } else {
                emit(Resource.Error("Data profil pengguna tidak ditemukan."))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.PROFILE),
                    e
                )
            )
        }
    }

    fun updateProfile(uid: String, fullName: String, phone: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val updates = mapOf(
                "fullName" to fullName,
                "phone" to phone,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection(Constants.COLLECTION_USERS)
                .document(uid)
                .update(updates)
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.PROFILE),
                    e
                )
            )
        }
    }

    fun enableVendorAccess(uid: String): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            firestore.collection(Constants.COLLECTION_USERS)
                .document(uid)
                .update(
                    mapOf(
                        "hasVendorAccess" to true,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.PROFILE),
                    e
                )
            )
        }
    }

    fun completeVendorOnboarding(
        uid: String,
        businessName: String,
        ownerTitle: String,
        contactPhone: String,
        city: String,
        bio: String,
        yearsExperience: Int,
        instagram: String
    ): Flow<Resource<Boolean>> = flow {
        emit(Resource.Loading)
        try {
            val now = System.currentTimeMillis()
            val updates = mapOf(
                "hasVendorAccess" to true,
                "vendorOnboarded" to true,
                "vendorBusinessName" to businessName.trim(),
                "vendorOwnerTitle" to ownerTitle.trim(),
                "vendorContactPhone" to contactPhone.trim(),
                "vendorCity" to city.trim(),
                "vendorBio" to bio.trim(),
                "vendorYearsExperience" to yearsExperience.coerceAtLeast(0),
                "vendorInstagram" to instagram.trim(),
                "updatedAt" to now
            )
            firestore.collection(Constants.COLLECTION_USERS)
                .document(uid)
                .update(updates)
                .await()

            val storesQuery = firestore.collection(Constants.COLLECTION_STORES)
                .whereEqualTo("ownerId", uid)
                .get()
                .await()

            if (!storesQuery.isEmpty) {
                for (doc in storesQuery.documents) {
                    val storeUpdates = mapOf(
                        "name" to businessName.trim(),
                        "ownerName" to ownerTitle.trim(),
                        "contactPhone" to contactPhone.trim(),
                        "address" to city.trim(),
                        "city" to city.trim(),
                        "description" to bio.trim(),
                        "yearsExperience" to yearsExperience.coerceAtLeast(0),
                        "instagramHandle" to instagram.trim(),
                        "status" to "PUBLISHED",
                        "isPublished" to true,
                        "updatedAt" to now
                    )
                    firestore.collection(Constants.COLLECTION_STORES)
                        .document(doc.id)
                        .update(storeUpdates)
                        .await()
                }
            } else {
                val storeId = firestore.collection(Constants.COLLECTION_STORES).document().id
                val newStore = Store(
                    storeId = storeId,
                    ownerId = uid,
                    name = businessName.trim(),
                    ownerName = ownerTitle.trim(),
                    category = "Wedding Organizer",
                    description = bio.trim().ifBlank { "Studio pernikahan profesional." },
                    address = city.trim().ifBlank { "Bireuen, Aceh" },
                    city = city.trim().ifBlank { "Bireuen" },
                    contactPhone = contactPhone.trim(),
                    yearsExperience = yearsExperience.coerceAtLeast(0),
                    instagramHandle = instagram.trim(),
                    status = "PUBLISHED",
                    isPublished = true,
                    createdAt = now,
                    updatedAt = now
                )
                firestore.collection(Constants.COLLECTION_STORES)
                    .document(storeId)
                    .set(newStore)
                    .await()
            }

            emit(Resource.Success(true))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            emit(
                Resource.Error(
                    AuthErrorMapper.mapError(e, AuthErrorMapper.AuthAction.PROFILE),
                    e
                )
            )
        }
    }

    fun logout() {
        auth.signOut()
        sessionManager?.clearSession()
    }
}
