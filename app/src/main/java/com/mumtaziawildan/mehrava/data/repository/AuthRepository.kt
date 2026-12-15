package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.mumtaziawildan.mehrava.data.model.Resource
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
            val authResult = auth.createUserWithEmailAndPassword(user.email, password).await()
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

            val userWithUid = user.copy(uid = firebaseUser.uid)

            try {
                firestore.collection(Constants.COLLECTION_USERS)
                    .document(firebaseUser.uid)
                    .set(userWithUid)
                    .await()
            } catch (firestoreError: Exception) {
                if (firestoreError is CancellationException) throw firestoreError
                // Rollback Auth user so failed profile creation does not leave a zombie account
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
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: throw IllegalStateException("UID pengguna tidak ditemukan")

            val doc = firestore.collection(Constants.COLLECTION_USERS)
                .document(uid)
                .get()
                .await()

            val user = doc.toObject(User::class.java)
            if (user != null) {
                sessionManager?.saveSession(uid, user.role)
                emit(Resource.Success(user))
            } else {
                auth.signOut()
                sessionManager?.clearSession()
                emit(
                    Resource.Error(
                        "Data profil akun tidak ditemukan. Silakan hubungi dukungan atau daftar ulang."
                    )
                )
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
            auth.sendPasswordResetEmail(email).await()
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
            // Validate current account status when online; ignore network failures to support offline cache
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

            val doc = firestore.collection(Constants.COLLECTION_USERS)
                .document(currentUser.uid)
                .get()
                .await()

            val user = doc.toObject(User::class.java)
            if (user != null) {
                sessionManager?.saveSession(currentUser.uid, user.role)
                emit(Resource.Success(user))
            } else {
                logout()
                emit(Resource.Error("Data profil pengguna tidak ditemukan. Silakan masuk kembali."))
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
                "phone" to phone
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

    fun logout() {
        auth.signOut()
        sessionManager?.clearSession()
    }
}
