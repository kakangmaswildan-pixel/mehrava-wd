package com.mumtaziawildan.mehrava.ui.client

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.FavoriteItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.DialogImagePreviewBinding
import com.mumtaziawildan.mehrava.databinding.FragmentSavedBinding
import com.mumtaziawildan.mehrava.databinding.ItemSavedCardBinding
import com.mumtaziawildan.mehrava.ui.service.ServiceDetailActivity
import com.mumtaziawildan.mehrava.ui.vendor.VendorDetailActivity
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class SavedFragment : Fragment() {

    private var _binding: FragmentSavedBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private var allItems: List<FavoriteItem> = emptyList()
    private var selectedType: String = ""
    private lateinit var adapter: SavedAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSavedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SavedAdapter(
            onItemClick = { item -> openSavedItem(item) },
            onRemoveClick = { item -> marketplaceViewModel.removeFavorite(item.favoriteId) }
        )
        binding.rvSaved.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSaved.adapter = adapter

        binding.chipGroupType.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedType = when (checkedIds.firstOrNull()) {
                R.id.chipServices -> FavoriteItem.TYPE_SERVICE
                R.id.chipStores -> FavoriteItem.TYPE_STORE
                R.id.chipInspiration -> FavoriteItem.TYPE_PORTFOLIO
                else -> ""
            }
            applyFilter()
        }

        binding.errorState.btnRetry.setOnClickListener {
            authViewModel.getCurrentUser()?.uid?.let { marketplaceViewModel.loadFavorites(it) }
        }

        marketplaceViewModel.favorites.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    allItems = res.data
                    applyFilter()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.rvSaved.visibility = View.GONE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.VISIBLE
                    binding.errorState.tvErrorMessage.text = res.message
                }
            }
        }

        authViewModel.getCurrentUser()?.uid?.let { marketplaceViewModel.loadFavorites(it) }
    }

    private fun applyFilter() {
        val filtered = if (selectedType.isBlank()) allItems else allItems.filter { it.targetType == selectedType }
        adapter.submitList(filtered)
        binding.rvSaved.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        binding.emptyState.root.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyState.tvEmptyTitle.setText(R.string.empty_saved_title)
        binding.emptyState.tvEmptySubtitle.setText(R.string.empty_saved_subtitle)
        binding.emptyState.btnEmptyAction.visibility = View.GONE
    }

    private fun openSavedItem(item: FavoriteItem) {
        when (item.targetType) {
            FavoriteItem.TYPE_SERVICE -> {
                val intent = Intent(requireContext(), ServiceDetailActivity::class.java)
                intent.putExtra(ServiceDetailActivity.EXTRA_SERVICE_ID, item.targetId)
                startActivity(intent)
            }
            FavoriteItem.TYPE_STORE -> {
                val intent = Intent(requireContext(), VendorDetailActivity::class.java)
                intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, item.targetId)
                startActivity(intent)
            }
            FavoriteItem.TYPE_PORTFOLIO -> {
                if (item.storeId.isNotBlank()) {
                    val intent = Intent(requireContext(), VendorDetailActivity::class.java).apply {
                        putExtra(VendorDetailActivity.EXTRA_STORE_ID, item.storeId)
                        putExtra(VendorDetailActivity.EXTRA_INITIAL_TAB, VendorDetailActivity.TAB_GALLERY)
                    }
                    startActivity(intent)
                } else if (item.imageUrl.isNotBlank()) {
                    showFullscreenPreview(item.imageUrl, item.title)
                }
            }
            else -> Unit
        }
    }

    private fun showFullscreenPreview(url: String, caption: String) {
        val dialog = Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val previewBinding = DialogImagePreviewBinding.inflate(layoutInflater)
        dialog.setContentView(previewBinding.root)
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        Glide.with(this)
            .load(url)
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .fitCenter()
            .into(previewBinding.ivFullscreenPreview)
        if (caption.isNotBlank()) {
            previewBinding.tvFullscreenCaption.text = caption
            previewBinding.tvFullscreenCaption.visibility = View.VISIBLE
        }
        previewBinding.btnClosePreview.setOnClickListener { dialog.dismiss() }
        previewBinding.ivFullscreenPreview.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class SavedAdapter(
        private val onItemClick: (FavoriteItem) -> Unit,
        private val onRemoveClick: (FavoriteItem) -> Unit
    ) : ListAdapter<FavoriteItem, SavedAdapter.VH>(DIFF) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemSavedCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = getItem(position)
            val b = holder.binding
            val ctx = b.root.context
            b.tvTypeBadge.setText(
                when (item.targetType) {
                    FavoriteItem.TYPE_STORE -> R.string.filter_tab_stores
                    FavoriteItem.TYPE_PORTFOLIO -> R.string.filter_tab_inspiration
                    else -> R.string.filter_tab_services
                }
            )
            b.tvTitle.text = item.title
            b.tvSubtitle.text = if (item.price > 0) {
                "${item.subtitle} • ${CurrencyUtils.formatRupiah(item.price)}"
            } else {
                item.subtitle
            }
            Glide.with(b.ivSaved)
                .load(item.imageUrl.ifBlank { null })
                .placeholder(R.drawable.img_service_placeholder)
                .error(R.drawable.img_service_placeholder)
                .centerCrop()
                .into(b.ivSaved)

            b.root.setOnClickListener { onItemClick(item) }
            b.btnRemove.setOnClickListener { onRemoveClick(item) }
        }

        class VH(val binding: ItemSavedCardBinding) : RecyclerView.ViewHolder(binding.root)

        companion object {
            private val DIFF = object : DiffUtil.ItemCallback<FavoriteItem>() {
                override fun areItemsTheSame(a: FavoriteItem, b: FavoriteItem) = a.favoriteId == b.favoriteId
                override fun areContentsTheSame(a: FavoriteItem, b: FavoriteItem) = a == b
            }
        }
    }
}
