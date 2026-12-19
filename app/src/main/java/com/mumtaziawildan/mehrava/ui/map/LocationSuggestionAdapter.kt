package com.mumtaziawildan.mehrava.ui.map

import android.location.Address
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.databinding.ItemLocationSuggestionBinding

class LocationSuggestionAdapter(
    private val onSuggestionClicked: (Address) -> Unit
) : RecyclerView.Adapter<LocationSuggestionAdapter.ViewHolder>() {

    private val suggestions = mutableListOf<Address>()

    fun submitList(list: List<Address>) {
        suggestions.clear()
        suggestions.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLocationSuggestionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(suggestions[position])
    }

    override fun getItemCount() = suggestions.size

    inner class ViewHolder(private val binding: ItemLocationSuggestionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(address: Address) {
            val addressLine = address.getAddressLine(0) ?: "${address.latitude}, ${address.longitude}"
            binding.tvSuggestionAddress.text = addressLine
            binding.root.setOnClickListener {
                onSuggestionClicked(address)
            }
        }
    }
}
