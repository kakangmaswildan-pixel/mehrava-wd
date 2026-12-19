package com.mumtaziawildan.mehrava.ui.notification

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.AppNotification
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityNotificationsBinding
import com.mumtaziawildan.mehrava.databinding.ItemNotificationBinding
import com.mumtaziawildan.mehrava.ui.booking.TransactionDetailActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class NotificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private var unreadIds: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val isVendor = intent.getBooleanExtra(EXTRA_IS_VENDOR, false)
        val adapter = NotifAdapter { item ->
            if (!item.isRead) marketplaceViewModel.markNotificationRead(item.notificationId)
            when {
                item.targetType == AppNotification.TARGET_QUOTATION || item.category == AppNotification.CAT_QUOTATION -> {
                    startActivity(
                        Intent(this, com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity::class.java)
                            .putExtra(com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity.EXTRA_IS_VENDOR, isVendor)
                            .putExtra(com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity.EXTRA_HIGHLIGHT_ID, item.targetId)
                    )
                }
                item.targetType == AppNotification.TARGET_STORE || item.category == AppNotification.CAT_STORE -> {
                    if (item.targetId.isNotBlank()) {
                        startActivity(
                            Intent(this, com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity::class.java)
                                .putExtra(com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity.EXTRA_STORE_ID, item.targetId)
                        )
                    }
                }
                item.targetType == AppNotification.TARGET_BOOKING || item.category in listOf("BOOKING", "PAYMENT", "TRANSACTION") -> {
                    if (item.targetId.isNotBlank()) {
                        startActivity(
                            Intent(this, TransactionDetailActivity::class.java)
                                .putExtra(TransactionDetailActivity.EXTRA_BOOKING_ID, item.targetId)
                                .putExtra(TransactionDetailActivity.EXTRA_IS_VENDOR, isVendor)
                        )
                    }
                }
            }
        }
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter

        binding.btnMarkAllRead.setOnClickListener {
            marketplaceViewModel.markAllNotificationsRead(user.uid, unreadIds)
        }

        marketplaceViewModel.notifications.observe(this) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = res.data
                    unreadIds = list.filter { !it.isRead }.map { it.notificationId }
                    adapter.submitList(list)
                    binding.rvNotifications.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.setText(R.string.notifications_empty)
                    binding.emptyState.tvEmptySubtitle.text = ""
                    binding.emptyState.btnEmptyAction.visibility = View.GONE
                }
                is Resource.Error -> binding.progressBar.visibility = View.GONE
            }
        }

        marketplaceViewModel.loadNotifications(user.uid)
    }

    private class NotifAdapter(
        private val onClick: (AppNotification) -> Unit
    ) : ListAdapter<AppNotification, NotifAdapter.VH>(DIFF) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = getItem(position)
            holder.b.tvNotifTitle.text = item.title
            holder.b.tvNotifBody.text = item.body
            holder.b.dotUnread.visibility = if (item.isRead) View.INVISIBLE else View.VISIBLE
            holder.b.ivCategory.setImageResource(
                when (item.category) {
                    AppNotification.CAT_PAYMENT -> R.drawable.ic_bank
                    AppNotification.CAT_STORE -> R.drawable.ic_store
                    else -> R.drawable.ic_orders
                }
            )
            holder.b.root.setOnClickListener { onClick(item) }
        }

        class VH(val b: ItemNotificationBinding) : RecyclerView.ViewHolder(b.root)

        companion object {
            private val DIFF = object : DiffUtil.ItemCallback<AppNotification>() {
                override fun areItemsTheSame(a: AppNotification, b: AppNotification) = a.notificationId == b.notificationId
                override fun areContentsTheSame(a: AppNotification, b: AppNotification) = a == b
            }
        }
    }

    companion object {
        const val EXTRA_IS_VENDOR = "extra_is_vendor"
    }
}
