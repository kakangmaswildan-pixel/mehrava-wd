package com.mumtaziawildan.mehrava.ui.vendor

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.ItemStoreCardBinding

class StoreAdapter(
    private val showPublishBadge: Boolean = false,
    private val cardWidthPx: Int? = null,
    private val onClick: (Store) -> Unit
) : ListAdapter<Store, StoreAdapter.StoreVH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoreVH {
        val binding = ItemStoreCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        if (cardWidthPx != null) {
            binding.root.layoutParams = binding.root.layoutParams.apply { width = cardWidthPx }
        }
        return StoreVH(binding)
    }

    override fun onBindViewHolder(holder: StoreVH, position: Int) {
        val store = getItem(position)
        val b = holder.binding
        b.tvStoreName.text = store.name
        val ratingLabel = if (store.reviewCount > 0) {
            b.root.context.getString(R.string.review_rating_badge, store.ratingAvg, store.reviewCount)
        } else null
        b.tvStoreMeta.text = listOfNotNull(
            store.category.takeIf { it.isNotBlank() },
            store.city.ifBlank { store.address }.takeIf { it.isNotBlank() },
            ratingLabel
        ).joinToString(" • ")

        if (store.hasPromo()) {
            b.tvPromoBadge.visibility = View.VISIBLE
            b.tvPromoBadge.text = store.effectivePromoBadge()
        } else {
            b.tvPromoBadge.visibility = View.GONE
        }

        val hintText = store.promoHeadline.ifBlank { store.tagline }
        if (hintText.isNotBlank()) {
            b.tvPromoHint.visibility = View.VISIBLE
            b.tvPromoHint.text = hintText
        } else {
            b.tvPromoHint.visibility = View.GONE
        }

        Glide.with(b.ivCover)
            .load(store.coverUrl.ifBlank { null })
            .placeholder(R.drawable.img_hero_wedding)
            .error(R.drawable.img_hero_wedding)
            .centerCrop()
            .into(b.ivCover)

        Glide.with(b.ivLogo)
            .load(store.logoUrl.ifBlank { null })
            .placeholder(R.drawable.img_launcher_monogram)
            .error(R.drawable.img_launcher_monogram)
            .centerCrop()
            .into(b.ivLogo)

        if (showPublishBadge) {
            b.tvStatusBadge.visibility = View.VISIBLE
            val ctx = b.root.context
            if (store.isPublished) {
                b.tvStatusBadge.setText(R.string.service_published)
                b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_accepted))
                b.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_accepted_bg))
            } else {
                b.tvStatusBadge.setText(R.string.service_draft)
                b.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.status_cancelled))
                b.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_cancelled_bg))
            }
        } else {
            b.tvStatusBadge.visibility = View.GONE
        }

        b.root.setOnClickListener { onClick(store) }
    }

    class StoreVH(val binding: ItemStoreCardBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Store>() {
            override fun areItemsTheSame(oldItem: Store, newItem: Store) = oldItem.storeId == newItem.storeId
            override fun areContentsTheSame(oldItem: Store, newItem: Store) = oldItem == newItem
        }
    }
}
