package com.mumtaziawildan.mehrava.ui.booking

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityChatRoomBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.ChatViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ChatRoomActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatRoomBinding
    private val chatViewModel: ChatViewModel by viewModels { ViewModelFactory(this) }
    private lateinit var chatAdapter: ChatMessageAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val authUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        val currentUserId = authUser.uid

        enableEdgeToEdge()
        binding = ActivityChatRoomBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        val clientId = intent.getStringExtra(EXTRA_CLIENT_ID).orEmpty()
        val vendorId = intent.getStringExtra(EXTRA_VENDOR_ID).orEmpty()
        val bookingId = intent.getStringExtra(EXTRA_BOOKING_ID)
        val partnerName = intent.getStringExtra(EXTRA_PARTNER_NAME) ?: getString(R.string.app_name)

        binding.toolbarChat.setNavigationOnClickListener { finish() }
        binding.toolbarChat.title = partnerName

        if (bookingId != null) {
            binding.cardBookingContext.visibility = View.VISIBLE
            binding.tvBookingContextInfo.text = "Konteks Pesanan: #$bookingId"
            binding.btnViewBookingDetail.setOnClickListener {
                val intent = Intent(this, TransactionDetailActivity::class.java).apply {
                    putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, bookingId)
                }
                startActivity(intent)
            }
        } else {
            binding.cardBookingContext.visibility = View.GONE
        }

        chatAdapter = ChatMessageAdapter(currentUserId)
        binding.rvChatMessages.apply {
            layoutManager = LinearLayoutManager(this@ChatRoomActivity).apply {
                stackFromEnd = true
            }
            adapter = chatAdapter
        }

        chatViewModel.initChatSession(clientId, vendorId, bookingId)

        chatViewModel.messages.observe(this) { list ->
            chatAdapter.submitList(list) {
                if (list.isNotEmpty()) {
                    binding.rvChatMessages.scrollToPosition(list.size - 1)
                }
            }
        }

        binding.btnSendMessage.setOnClickListener {
            val text = binding.etMessageInput.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                chatViewModel.sendChatMessage(currentUserId, text)
                binding.etMessageInput.text?.clear()
            }
        }
    }

    companion object {
        const val EXTRA_CLIENT_ID = "extra_client_id"
        const val EXTRA_VENDOR_ID = "extra_vendor_id"
        const val EXTRA_BOOKING_ID = "extra_booking_id"
        const val EXTRA_PARTNER_NAME = "extra_partner_name"
    }
}
