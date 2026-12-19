package com.mumtaziawildan.mehrava.ui.vendor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.PortfolioItem
import com.mumtaziawildan.mehrava.databinding.ItemPortfolioCardBinding

class PortfolioAdapter(
    private val isDeleteMode: Boolean = false,
    private val cardWidthPx: Int? = null,
    private val onItemClick: (PortfolioItem) -> Unit = {},
    private val onActionClick: ((PortfolioItem) -> Unit)? = null
) : ListAdapter<PortfolioItem, PortfolioAdapter.PortfolioVH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PortfolioVH {
        val binding = ItemPortfolioCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        if (cardWidthPx != null) {
            binding.root.layoutParams = binding.root.layoutParams.apply { width = cardWidthPx }
        }
        return PortfolioVH(binding)
    }

    override fun onBindViewHolder(holder: PortfolioVH, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        b.tvCaption.text = item.caption.ifBlank { item.storeName.ifBlank { item.category } }
        Glide.with(b.ivPortfolio)
            .load(item.mediaUrl.ifBlank { null })
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .centerCrop()
            .into(b.ivPortfolio)

        if (onActionClick != null) {
            b.btnAction.visibility = View.VISIBLE
            b.btnAction.setImageResource(if (isDeleteMode) R.drawable.ic_delete else R.drawable.ic_heart_outline)
            b.btnAction.contentDescription = b.root.context.getString(
                if (isDeleteMode) R.string.delete else R.string.save_favorite
            )
            b.btnAction.setOnClickListener { onActionClick.invoke(item) }
        } else {
            b.btnAction.visibility = View.GONE
        }

        b.root.setOnClickListener { onItemClick(item) }
    }

    class PortfolioVH(val binding: ItemPortfolioCardBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<PortfolioItem>() {
            override fun areItemsTheSame(oldItem: PortfolioItem, newItem: PortfolioItem) = oldItem.portfolioId == newItem.portfolioId
            override fun areContentsTheSame(oldItem: PortfolioItem, newItem: PortfolioItem) = oldItem == newItem
        }
    }
}
