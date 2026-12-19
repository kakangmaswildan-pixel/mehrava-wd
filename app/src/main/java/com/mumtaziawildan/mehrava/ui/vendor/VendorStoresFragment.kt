package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Store
import com.mumtaziawildan.mehrava.databinding.FragmentVendorStoresBinding
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorStoresFragment : Fragment() {

    private var _binding: FragmentVendorStoresBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private val marketplaceViewModel: MarketplaceViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    private lateinit var storeAdapter: StoreAdapter
    private var currentCount = 0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVendorStoresBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = authViewModel.getCurrentUser()?.uid ?: return
        binding.tvQuota.text = getString(R.string.store_quota, 0)

        storeAdapter = StoreAdapter(showPublishBadge = true) { store -> showStoreOptions(store) }
        binding.rvStores.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStores.adapter = storeAdapter

        binding.fabCreateStore.setOnClickListener { openCreateStore() }
        binding.emptyState.btnEmptyAction.setText(R.string.create_store)
        binding.emptyState.btnEmptyAction.setOnClickListener { openCreateStore() }
        binding.errorState.btnRetry.setOnClickListener { marketplaceViewModel.loadOwnerStores(uid) }

        marketplaceViewModel.ownerStores.observe(viewLifecycleOwner) { res ->
            when (res) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.errorState.root.visibility = View.GONE
                    val list = res.data
                    currentCount = list.size
                    binding.tvQuota.text = getString(R.string.store_quota, currentCount)
                    binding.fabCreateStore.visibility =
                        if (currentCount >= Constants.MAX_STORES_PER_ACCOUNT) View.GONE else View.VISIBLE
                    if (list.isEmpty()) {
                        ThemePreferenceManager.setActiveStoreId(requireContext(), "")
                    } else if (list.size == 1) {
                        ThemePreferenceManager.setActiveStoreId(requireContext(), list.first().storeId)
                    }
                    storeAdapter.submitList(list)
                    binding.rvStores.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.setText(R.string.empty_stores_title)
                    binding.emptyState.tvEmptySubtitle.setText(R.string.empty_stores_subtitle)
                    binding.emptyState.btnEmptyAction.visibility = View.VISIBLE
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.rvStores.visibility = View.GONE
                    binding.emptyState.root.visibility = View.GONE
                    binding.errorState.root.visibility = View.VISIBLE
                    binding.errorState.tvErrorMessage.text = res.message
                }
            }
        }

        marketplaceViewModel.actionEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Snackbar.make(binding.root, R.string.store_deleted, Snackbar.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }

        marketplaceViewModel.loadOwnerStores(uid)
    }

    private fun openCreateStore() {
        if (currentCount >= Constants.MAX_STORES_PER_ACCOUNT) {
            Snackbar.make(binding.root, R.string.store_limit_reached, Snackbar.LENGTH_LONG).show()
            return
        }
        val intent = Intent(requireContext(), StoreFormActivity::class.java)
        intent.putExtra(StoreFormActivity.EXTRA_STORE_COUNT, currentCount)
        startActivity(intent)
    }

    private fun showStoreOptions(store: Store) {
        if (currentCount <= 1) {
            val options = arrayOf(
                getString(R.string.store_manage_catalog),
                getString(R.string.edit_store),
                getString(R.string.store_detail),
                getString(R.string.delete_store)
            )
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(store.name)
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> {
                            ThemePreferenceManager.setActiveStoreId(requireContext(), store.storeId)
                            (activity as? VendorMainActivity)?.navigateToCatalog()
                        }
                        1 -> {
                            val intent = Intent(requireContext(), StoreFormActivity::class.java)
                            intent.putExtra(StoreFormActivity.EXTRA_STORE_ID, store.storeId)
                            intent.putExtra(StoreFormActivity.EXTRA_STORE_COUNT, currentCount)
                            startActivity(intent)
                        }
                        2 -> {
                            val intent = Intent(requireContext(), VendorDetailActivity::class.java)
                            intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, store.storeId)
                            startActivity(intent)
                        }
                        3 -> confirmDeleteStore(store)
                    }
                }
                .show()
            return
        }

        val options = arrayOf(
            getString(R.string.active_store_label),
            getString(R.string.store_manage_catalog),
            getString(R.string.edit_store),
            getString(R.string.store_detail),
            getString(R.string.delete_store)
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(store.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        ThemePreferenceManager.setActiveStoreId(requireContext(), store.storeId)
                        Snackbar.make(
                            binding.root,
                            getString(R.string.active_store_selected, store.name),
                            Snackbar.LENGTH_SHORT
                        ).show()
                    }
                    1 -> {
                        ThemePreferenceManager.setActiveStoreId(requireContext(), store.storeId)
                        (activity as? VendorMainActivity)?.navigateToCatalog()
                    }
                    2 -> {
                        val intent = Intent(requireContext(), StoreFormActivity::class.java)
                        intent.putExtra(StoreFormActivity.EXTRA_STORE_ID, store.storeId)
                        intent.putExtra(StoreFormActivity.EXTRA_STORE_COUNT, currentCount)
                        startActivity(intent)
                    }
                    3 -> {
                        val intent = Intent(requireContext(), VendorDetailActivity::class.java)
                        intent.putExtra(VendorDetailActivity.EXTRA_STORE_ID, store.storeId)
                        startActivity(intent)
                    }
                    4 -> confirmDeleteStore(store)
                }
            }
            .show()
    }

    private fun confirmDeleteStore(store: Store) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_store)
            .setMessage(getString(R.string.confirm_delete_store, store.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                if (ThemePreferenceManager.getActiveStoreId(requireContext()) == store.storeId) {
                    ThemePreferenceManager.setActiveStoreId(requireContext(), "")
                }
                marketplaceViewModel.deleteStore(store.storeId)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
