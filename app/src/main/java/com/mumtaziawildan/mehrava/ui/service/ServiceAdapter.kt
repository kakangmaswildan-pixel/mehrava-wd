package com.mumtaziawildan.mehrava.ui.service

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.ItemServiceCardBinding
import com.mumtaziawildan.mehrava.databinding.ItemServiceListBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils

class ServiceAdapter(
    private val isVendorMode: Boolean = false,
    private val onItemClick: (Service) -> Unit,
    private val onEditClick: ((Service) -> Unit)? = null,
    private val onDeleteClick: ((Service) -> Unit)? = null,
    private val onFavoriteClick: ((Service) -> Unit)? = null,
    private val cardWidthPx: Int? = null
) : ListAdapter<Service, RecyclerView.ViewHolder>(DIFF_CALLBACK) {

    var isListLayout: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    var favoriteIds: Set<String> = emptySet()
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    override fun getItemViewType(position: Int): Int = if (isListLayout && !isVendorMode) TYPE_LIST else TYPE_GRID

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_LIST) {
            ListVH(ItemServiceListBinding.inflate(inflater, parent, false))
        } else {
            val binding = ItemServiceCardBinding.inflate(inflater, parent, false)
            if (cardWidthPx != null) {
                binding.root.layoutParams = binding.root.layoutParams.apply { width = cardWidthPx }
            }
            GridVH(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val service = getItem(position)
        val isSaved = favoriteIds.contains(service.serviceId)
        when (holder) {
            is GridVH -> bindGrid(holder.binding, service, isSaved)
            is ListVH -> bindList(holder.binding, service, isSaved)
        }
    }

    private fun formatPrice(context: Context, service: Service): String {
        val formatted = CurrencyUtils.formatRupiah(service.price)
        val unit = service.priceUnit.trim()
        return if (unit.isNotBlank() && !unit.equals("Paket", ignoreCase = true)) {
            context.getString(R.string.price_with_unit, formatted, unit)
        } else {
            formatted
        }
    }

    private fun bindGrid(b: ItemServiceCardBinding, service: Service, isSaved: Boolean) {
        val ctx = b.root.context
        val storeOrVendor = service.storeName.ifBlank { service.vendorName }
        b.tvServiceName.text = service.name
        b.tvCategoryBadge.text = service.category
        b.tvVendorName.text = if (isVendorMode) {
            val state = ctx.getString(if (service.isActive) R.string.service_published else R.string.service_draft)
            listOfNotNull(
                storeOrVendor.ifBlank { service.location }.takeIf { it.isNotBlank() },
                state
            ).joinToString(" • ")
        } else {
            storeOrVendor.ifBlank { service.location }
        }
        b.tvPrice.text = formatPrice(ctx, service)

        Glide.with(b.ivServiceImage)
            .load(service.imageUrl.ifBlank { null })
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .centerCrop()
            .into(b.ivServiceImage)

        b.root.setOnClickListener { onItemClick(service) }

        if (isVendorMode) {
            b.btnFavorite.visibility = View.GONE
            b.layoutVendorActions.visibility = View.VISIBLE
            b.btnEdit.setOnClickListener { onEditClick?.invoke(service) }
            b.btnDelete.setOnClickListener { onDeleteClick?.invoke(service) }
        } else {
            b.layoutVendorActions.visibility = View.GONE
            if (onFavoriteClick != null) {
                b.btnFavorite.visibility = View.VISIBLE
                b.btnFavorite.setImageResource(if (isSaved) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
                b.btnFavorite.setColorFilter(
                    ContextCompat.getColor(
                        ctx,
                        if (isSaved) R.color.status_rejected else R.color.white
                    )
                )
                b.btnFavorite.setOnClickListener { onFavoriteClick.invoke(service) }
            } else {
                b.btnFavorite.visibility = View.GONE
            }
        }
    }

    private fun bindList(b: ItemServiceListBinding, service: Service, isSaved: Boolean) {
        val ctx = b.root.context
        val storeOrVendor = service.storeName.ifBlank { service.vendorName }
        b.tvServiceName.text = service.name
        b.tvCategoryBadge.text = service.category
        b.tvVendorName.text = listOfNotNull(
            storeOrVendor.takeIf { it.isNotBlank() },
            service.location.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        b.tvPrice.text = formatPrice(ctx, service)

        Glide.with(b.ivServiceImage)
            .load(service.imageUrl.ifBlank { null })
            .placeholder(R.drawable.img_service_placeholder)
            .error(R.drawable.img_service_placeholder)
            .centerCrop()
            .into(b.ivServiceImage)

        b.root.setOnClickListener { onItemClick(service) }

        if (onFavoriteClick != null) {
            b.btnFavorite.visibility = View.VISIBLE
            b.btnFavorite.setImageResource(if (isSaved) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline)
            b.btnFavorite.setColorFilter(
                ContextCompat.getColor(
                    ctx,
                    if (isSaved) R.color.status_rejected else R.color.mehrava_primary
                )
            )
            b.btnFavorite.setOnClickListener { onFavoriteClick.invoke(service) }
        } else {
            b.btnFavorite.visibility = View.GONE
        }
    }

    class GridVH(val binding: ItemServiceCardBinding) : RecyclerView.ViewHolder(binding.root)
    class ListVH(val binding: ItemServiceListBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private const val TYPE_GRID = 0
        private const val TYPE_LIST = 1

        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Service>() {
            override fun areItemsTheSame(oldItem: Service, newItem: Service) = oldItem.serviceId == newItem.serviceId
            override fun areContentsTheSame(oldItem: Service, newItem: Service) = oldItem == newItem
        }
    }
}