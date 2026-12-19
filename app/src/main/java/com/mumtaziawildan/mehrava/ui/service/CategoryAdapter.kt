package com.mumtaziawildan.mehrava.ui.service

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val categories: List<String>,
    private val onCategorySelected: (String) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryVH>() {

    private var selectedPosition = 0

    fun selectCategory(category: String) {
        val target = categories.indexOf(category).takeIf { it >= 0 } ?: 0
        if (target == selectedPosition) return
        val prev = selectedPosition
        selectedPosition = target
        notifyItemChanged(prev)
        notifyItemChanged(selectedPosition)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryVH {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryVH(binding)
    }

    override fun onBindViewHolder(holder: CategoryVH, position: Int) {
        val category = categories[position]
        holder.binding.chipCategory.text = category
        holder.binding.chipCategory.isChecked = position == selectedPosition
        holder.binding.chipCategory.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos == RecyclerView.NO_POSITION) return@setOnClickListener
            val prev = selectedPosition
            selectedPosition = adapterPos
            notifyItemChanged(prev)
            notifyItemChanged(selectedPosition)
            onCategorySelected(categories[adapterPos])
        }
    }

    override fun getItemCount(): Int = categories.size

    class CategoryVH(val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root)
}
