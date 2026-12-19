package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import android.widget.Toast
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.databinding.ActivityVendorMainBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.MarketplaceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVendorMainBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private val marketplaceViewModel: MarketplaceViewModel by viewModels { ViewModelFactory(this) }
    private var activeTabId: Int = R.id.nav_dashboard
    private var onboardingChecked = false
    private var cachedVendorOnboarded: Boolean? = null
    private var cachedStoreCount: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        enableEdgeToEdge()
        binding = ActivityVendorMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.fragmentContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavigation) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = bars.bottom)
            insets
        }

        val requestedTab = intent.getIntExtra(EXTRA_OPEN_TAB, R.id.nav_dashboard)
        activeTabId = savedInstanceState?.getInt(KEY_ACTIVE_TAB) ?: requestedTab
        if (savedInstanceState == null) {
            showFragment(createFragmentForTab(activeTabId))
        }
        binding.bottomNavigation.selectedItemId = activeTabId

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == activeTabId && supportFragmentManager.findFragmentById(R.id.fragmentContainer) != null) {
                return@setOnItemSelectedListener true
            }
            activeTabId = item.itemId
            showFragment(createFragmentForTab(item.itemId))
            true
        }

        observeVendorGate()
        authViewModel.loadUserProfile(user.uid)
        marketplaceViewModel.loadOwnerStores(user.uid)
    }

    private fun observeVendorGate() {
        authViewModel.profileState.observe(this) { res ->
            if (res is Resource.Success) {
                val user = res.data
                if (!user.canAccessVendorStudio()) {
                    Toast.makeText(this, "Akses ditolak. Akun Anda merupakan akun Client.", Toast.LENGTH_LONG).show()
                    AuthUiHelper.navigateToHomeByRole(this, User.ROLE_CLIENT)
                    finish()
                    return@observe
                }
                cachedVendorOnboarded = user.vendorOnboarded
                evaluateVendorOnboarding()
            }
        }
        marketplaceViewModel.ownerStores.observe(this) { res ->
            if (res is Resource.Success) {
                cachedStoreCount = res.data.size
                evaluateVendorOnboarding()
            }
        }
    }

    private fun evaluateVendorOnboarding() {
        if (onboardingChecked) return
        val onboarded = cachedVendorOnboarded ?: return
        val storeCount = cachedStoreCount ?: return
        onboardingChecked = true
        if (!onboarded && storeCount == 0) {
            val intent = Intent(this, VendorOnboardingActivity::class.java).apply {
                putExtra(VendorOnboardingActivity.EXTRA_FINISH_ONLY, true)
            }
            startActivity(intent)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_ACTIVE_TAB, activeTabId)
    }

    private fun createFragmentForTab(tabId: Int): Fragment = when (tabId) {
        R.id.nav_dashboard -> VendorDashboardFragment()
        R.id.nav_orders -> VendorOrdersFragment()
        R.id.nav_availability -> AvailabilityFragment()
        R.id.nav_catalog -> VendorServicesFragment()
        R.id.nav_profile -> VendorProfileFragment()
        else -> VendorDashboardFragment()
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToStores() {
        activeTabId = R.id.nav_catalog
        binding.bottomNavigation.selectedItemId = R.id.nav_catalog
    }

    fun navigateToCatalog() {
        activeTabId = R.id.nav_catalog
        binding.bottomNavigation.selectedItemId = R.id.nav_catalog
    }

    fun navigateToOrders() {
        activeTabId = R.id.nav_orders
        binding.bottomNavigation.selectedItemId = R.id.nav_orders
    }

    companion object {
        private const val KEY_ACTIVE_TAB = "active_tab"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}