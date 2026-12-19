package com.mumtaziawildan.mehrava.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mumtaziawildan.mehrava.data.model.ChatMessage
import com.mumtaziawildan.mehrava.data.model.ChatRoom
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ChatRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    suspend fun getOrCreateRoom(clientId: String, vendorId: String, bookingId: String? = null): Result<ChatRoom> {
        return try {
            val roomId = "${clientId}_${vendorId}"
            val roomRef = firestore.collection("chat_rooms").document(roomId)
            val doc = roomRef.get().await()

            if (doc.exists()) {
                val room = doc.toObject(ChatRoom::class.java)?.copy(id = roomId)
                    ?: ChatRoom(id = roomId, clientId = clientId, vendorId = vendorId, bookingId = bookingId)
                Result.success(room)
            } else {
                val newRoom = ChatRoom(
                    id = roomId,
                    clientId = clientId,
                    vendorId = vendorId,
                    bookingId = bookingId,
                    lastMessage = "Ruang obrolan dibuat"
                )
                roomRef.set(newRoom).await()
                Result.success(newRoom)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMessageHistory(roomId: String): Result<List<ChatMessage>> {
        return try {
            val snapshot = firestore.collection("chat_rooms")
                .document(roomId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .await()

            val list = snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java)?.copy(id = it.id) }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(roomId: String, senderId: String, text: String): Result<Unit> {
        return try {
            val now = System.currentTimeMillis().toString()
            val msg = ChatMessage(
                roomId = roomId,
                senderId = senderId,
                messageText = text.trim(),
                createdAt = now
            )
            val msgRef = firestore.collection("chat_rooms")
                .document(roomId)
                .collection("messages")
                .document()

            msgRef.set(msg).await()

            firestore.collection("chat_rooms")
                .document(roomId)
                .update(mapOf("lastMessage" to text.trim(), "lastMessageAt" to now))
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeIncomingMessages(roomId: String): Flow<List<ChatMessage>> = callbackFlow {
        val listener = firestore.collection("chat_rooms")
            .document(roomId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(ChatMessage::class.java)?.copy(id = doc.id)
                    }
                    trySend(messages)
                }
            }
        awaitClose { listener.remove() }
    }
}
