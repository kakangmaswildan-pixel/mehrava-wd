package com.mumtaziawildan.mehrava.ui.vendor

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.PortfolioItem
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityPortfolioManageBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.Constants
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class PortfolioManageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPortfolioManageBinding
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private lateinit var portfolioAdapter: PortfolioAdapter
    private var vendorId: String = ""
    private var vendorName: String = ""
    private var resolvedStoreId: String = ""
    private var resolvedStoreName: String = ""

    private val pickPhotoLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) showCaptionDialog(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return
        vendorId = user.uid
        vendorName = user.displayName.orEmpty()

        binding = ActivityPortfolioManageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        portfolioAdapter = PortfolioAdapter(
            isDeleteMode = true,
            onActionClick = { item -> confirmDelete(item) }
        )
        binding.rvPortfolio.layoutManager = GridLayoutManager(this, 2)
        binding.rvPortfolio.adapter = portfolioAdapter

        binding.fabAddPortfolio.setOnClickListener {
            pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        resolvedStoreId = ThemePreferenceManager.getActiveStoreId(this)

        observeData()
        marketplaceViewModel.loadOwnerStores(vendorId)
        marketplaceViewModel.loadVendorPortfolios(vendorId)
    }

    private fun showCaptionDialog(uri: Uri) {
        val dp = resources.displayMetrics.density
        val padH = (20 * dp).toInt()
        val padV = (12 * dp).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, 0)
        }

        val tilCategory = TextInputLayout(
            this,
            null,
            com.google.android.material.R.attr.textInputOutlinedExposedDropdownMenuStyle
        ).apply {
            hint = getString(R.string.portfolio_category)
        }
        val actCategory = AutoCompleteTextView(this).apply {
            inputType = android.text.InputType.TYPE_NULL
            setAdapter(ArrayAdapter(this@PortfolioManageActivity, android.R.layout.simple_list_item_1, Constants.CATEGORIES))
            setText(Constants.CATEGORIES.first(), false)
        }
        tilCategory.addView(actCategory)
        container.addView(tilCategory)

        val tilCaption = TextInputLayout(this).apply {
            hint = getString(R.string.portfolio_caption)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = padV
            }
        }
        val etCaption = TextInputEditText(this)
        tilCaption.addView(etCaption)
        container.addView(tilCaption)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.add_portfolio)
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                val storeId = resolvedStoreId.ifBlank { ThemePreferenceManager.getActiveStoreId(this) }
                val selectedCategory = actCategory.text?.toString()?.trim()
                    .takeIf { !it.isNullOrBlank() } ?: Constants.CATEGORIES.first()
                val item = PortfolioItem(
                    storeId = storeId,
                    vendorId = vendorId,
                    storeName = resolvedStoreName.ifBlank { vendorName },
                    category = selectedCategory,
                    caption = etCaption.text?.toString()?.trim().orEmpty()
                )
                marketplaceViewModel.addPortfolioItem(item, uri)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun confirmDelete(item: PortfolioItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete)
            .setMessage(R.string.confirm_delete_portfolio)
            .setPositiveButton(R.string.delete) { _, _ ->
                marketplaceViewModel.deletePortfolioItem(item.portfolioId)
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun observeData() {
        marketplaceViewModel.ownerStores.observe(this) { res ->
            if (res is Resource.Success) {
                val active = res.data.find { it.storeId == resolvedStoreId } ?: res.data.firstOrNull()
                if (active != null) {
                    resolvedStoreId = active.storeId
                    resolvedStoreName = active.name
                    ThemePreferenceManager.setActiveStoreId(this, active.storeId)
                }
            }
        }

        marketplaceViewModel.portfolios.observe(this) { res ->
            when (res) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = res.data
                    portfolioAdapter.submitList(list)
                    binding.rvPortfolio.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    binding.emptyState.root.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    binding.emptyState.tvEmptyTitle.setText(R.string.empty_portfolio_title)
                    binding.emptyState.tvEmptySubtitle.setText(R.string.empty_portfolio_subtitle)
                    binding.emptyState.btnEmptyAction.visibility = View.GONE
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        marketplaceViewModel.actionEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Toast.makeText(this, R.string.portfolio_saved, Toast.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }
}
