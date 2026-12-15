package com.mumtaziawildan.mehrava.ui.service

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.ItemServiceCardBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils

class ServiceAdapter(
    private val onItemClick: (Service) -> Unit
) : ListAdapter<Service, ServiceAdapter.ServiceViewHolder>(ServiceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ServiceViewHolder {
        val binding = ItemServiceCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ServiceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ServiceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ServiceViewHolder(private val binding: ItemServiceCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(service: Service) {
            binding.apply {
                tvServiceName.text = service.name
                tvCategoryBadge.text = service.category
                tvVendorName.text = service.vendorName
                tvLocation.text = service.location
                tvPrice.text = CurrencyUtils.formatRupiah(service.price)

                Glide.with(itemView.context)
                    .load(service.imageUrl.ifEmpty { R.drawable.ic_image_placeholder })
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .into(ivServiceImage)

                root.setOnClickListener { onItemClick(service) }
            }
        }
    }

    class ServiceDiffCallback : DiffUtil.ItemCallback<Service>() {
        override fun areItemsTheSame(oldItem: Service, newItem: Service): Boolean {
            return oldItem.serviceId == newItem.serviceId
        }

        override fun areContentsTheSame(oldItem: Service, newItem: Service): Boolean {
            return oldItem == newItem
        }
    }
}