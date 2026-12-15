package com.mumtaziawildan.mehrava.ui.service

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val categories: List<String>,
    private var selectedCategory: String = categories.firstOrNull().orEmpty(),
    private val onCategorySelected: (String) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    fun selectCategory(category: String) {
        if (selectedCategory == category || !categories.contains(category)) return
        selectedCategory = category
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(categories[position])
    }

    override fun getItemCount() = categories.size

    inner class CategoryViewHolder(private val binding: ItemCategoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(category: String) {
            binding.chipCategory.apply {
                text = category
                isChecked = category == selectedCategory
                setOnClickListener {
                    selectedCategory = category
                    notifyDataSetChanged()
                    onCategorySelected(category)
                }
            }
        }
    }
}
