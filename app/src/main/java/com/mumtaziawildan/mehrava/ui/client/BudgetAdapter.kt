package com.mumtaziawildan.mehrava.ui.client

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mumtaziawildan.mehrava.data.model.BudgetItem
import com.mumtaziawildan.mehrava.databinding.ItemBudgetCardBinding
import com.mumtaziawildan.mehrava.utils.CurrencyUtils

class BudgetAdapter(
    private val onDeleteClick: (BudgetItem) -> Unit
) : ListAdapter<BudgetItem, BudgetAdapter.BudgetVH>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetVH {
        val binding = ItemBudgetCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BudgetVH(binding)
    }

    override fun onBindViewHolder(holder: BudgetVH, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        b.tvBudgetItemTitle.text = item.title
        b.tvBudgetItemCategory.text = item.category
        b.tvBudgetItemAmount.text = CurrencyUtils.formatRupiah(item.actualAmount)
        b.root.setOnLongClickListener {
            onDeleteClick(item)
            true
        }
    }

    class BudgetVH(val binding: ItemBudgetCardBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<BudgetItem>() {
            override fun areItemsTheSame(oldItem: BudgetItem, newItem: BudgetItem) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: BudgetItem, newItem: BudgetItem) = oldItem == newItem
        }
    }
}
