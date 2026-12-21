package com.mumtaziawildan.mehrava.ui.client

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mumtaziawildan.mehrava.data.model.BudgetItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentBudgetCalculatorBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.viewmodel.BudgetViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class BudgetCalculatorFragment : Fragment() {

    private var _binding: FragmentBudgetCalculatorBinding? = null
    private val binding get() = _binding!!

    private val budgetViewModel: BudgetViewModel by viewModels { ViewModelFactory(requireContext()) }
    private var userId: String = ""
    private lateinit var budgetAdapter: BudgetAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBudgetCalculatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        userId = user.uid

        budgetAdapter = BudgetAdapter { item ->
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Hapus Pengeluaran")
                .setMessage("Hapus alokasi '${item.title}'?")
                .setPositiveButton("Hapus") { _, _ ->
                    budgetViewModel.deleteBudgetItem(userId, item.id)
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        binding.rvBudgetItems.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBudgetItems.adapter = budgetAdapter

        binding.btnAddBudget.setOnClickListener {
            showAddBudgetDialog()
        }

        observeData()
        budgetViewModel.loadBudgetItems(userId)
    }

    private fun observeData() {
        budgetViewModel.budgetItems.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val items = res.data
                    budgetAdapter.submitList(items)

                    val totalSpent = items.sumOf { it.actualAmount }
                    val targetBudget = items.sumOf { it.plannedAmount }.coerceAtLeast(75_000_000.0)

                    binding.tvTotalSpent.text = CurrencyUtils.formatRupiah(totalSpent)
                    val remaining = (targetBudget - totalSpent).coerceAtLeast(0.0)
                    binding.tvRemaining.text = "Sisa: ${CurrencyUtils.formatRupiah(remaining)}"

                    val percent = if (targetBudget > 0) ((totalSpent / targetBudget) * 100).toInt().coerceIn(0, 100) else 0
                    binding.budgetProgress.progress = percent
                    binding.tvPercentage.text = "$percent% Terpakai dari Target ${CurrencyUtils.formatRupiah(targetBudget)}"
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun showAddBudgetDialog() {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }
        val inputTitle = EditText(context).apply { hint = "Nama Pengeluaran (Cth: Catering)" }
        val inputAmount = EditText(context).apply {
            hint = "Nominal (Cth: 15000000)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        layout.addView(inputTitle)
        layout.addView(inputAmount)

        MaterialAlertDialogBuilder(context)
            .setTitle("Tambah Alokasi Anggaran")
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val title = inputTitle.text.toString().trim()
                val amount = inputAmount.text.toString().toDoubleOrNull() ?: 0.0
                if (title.isNotEmpty() && amount > 0.0) {
                    val item = BudgetItem(
                        id = System.currentTimeMillis().toString(),
                        userId = userId,
                        title = title,
                        category = "Pernikahan",
                        plannedAmount = amount,
                        actualAmount = amount
                    )
                    budgetViewModel.saveBudgetItem(userId, item)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
