package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.BudgetItem
import com.mumtaziawildan.mehrava.data.model.Resource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class BudgetRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getBudgetItems(userId: String): Flow<Resource<List<BudgetItem>>> = callbackFlow {
        trySend(Resource.Loading)
        val listener = firestore.collection("users")
            .document(userId)
            .collection("budgets")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Resource.Error(error.localizedMessage ?: "Gagal memuat data anggaran"))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.toObjects(BudgetItem::class.java)
                    trySend(Resource.Success(items))
                }
            }
        awaitClose { listener.remove() }
    }

    fun saveBudgetItem(userId: String, item: BudgetItem): Flow<Resource<Boolean>> = callbackFlow {
        trySend(Resource.Loading)
        try {
            val docRef = if (item.id.isEmpty()) {
                firestore.collection("users").document(userId).collection("budgets").document()
            } else {
                firestore.collection("users").document(userId).collection("budgets").document(item.id)
            }

            val finalItem = item.copy(
                id = docRef.id,
                userId = userId,
                updatedAt = System.currentTimeMillis()
            )

            docRef.set(finalItem).await()
            trySend(Resource.Success(true))
        } catch (e: Exception) {
            trySend(Resource.Error(e.localizedMessage ?: "Gagal menyimpan anggaran"))
        }
        awaitClose { }
    }

    fun deleteBudgetItem(userId: String, itemId: String): Flow<Resource<Boolean>> = callbackFlow {
        trySend(Resource.Loading)
        try {
            firestore.collection("users")
                .document(userId)
                .collection("budgets")
                .document(itemId)
                .delete()
                .await()
            trySend(Resource.Success(true))
        } catch (e: Exception) {
            trySend(Resource.Error(e.localizedMessage ?: "Gagal menghapus anggaran"))
        }
        awaitClose { }
    }
}
