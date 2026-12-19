package com.mumtaziawildan.mehrava.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mumtaziawildan.mehrava.data.model.ChatMessage
import com.mumtaziawildan.mehrava.data.model.ChatRoom
import com.mumtaziawildan.mehrava.data.repository.ChatRepository
import kotlinx.coroutines.launch

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    private val _messages = MutableLiveData<List<ChatMessage>>(emptyList())
    val messages: LiveData<List<ChatMessage>> = _messages

    private val _activeRoom = MutableLiveData<ChatRoom>()
    val activeRoom: LiveData<ChatRoom> = _activeRoom

    fun initChatSession(clientId: String, vendorId: String, bookingId: String? = null) {
        viewModelScope.launch {
            repository.getOrCreateRoom(clientId, vendorId, bookingId).onSuccess { room ->
                _activeRoom.value = room
                loadHistoryAndSubscribe(room.id)
            }
        }
    }

    private fun loadHistoryAndSubscribe(roomId: String) {
        viewModelScope.launch {
            repository.observeIncomingMessages(roomId).collect { incomingList ->
                _messages.value = incomingList
            }
        }
    }

    fun sendChatMessage(senderId: String, text: String) {
        val roomId = _activeRoom.value?.id ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            repository.sendMessage(roomId, senderId, text.trim())
        }
    }
}
