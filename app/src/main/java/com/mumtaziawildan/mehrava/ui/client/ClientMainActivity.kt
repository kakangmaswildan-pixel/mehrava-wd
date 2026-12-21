package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityClientMainBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager

class ClientMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClientMainBinding
    private var activeTabId: Int = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        enableEdgeToEdge()
        binding = ActivityClientMainBinding.inflate(layoutInflater)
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

        activeTabId = savedInstanceState?.getInt(KEY_ACTIVE_TAB) ?: R.id.nav_home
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
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_ACTIVE_TAB, activeTabId)
    }

    private fun createFragmentForTab(tabId: Int): Fragment = when (tabId) {
        R.id.nav_home -> ClientHomeFragment()
        R.id.nav_explore -> ExploreFragment()
        R.id.nav_budget -> BudgetCalculatorFragment()
        R.id.nav_orders -> ClientOrdersFragment()
        R.id.nav_profile -> ClientProfileFragment()
        else -> ClientHomeFragment()
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun navigateToExplore(
        category: String = "",
        query: String = "",
        initialMode: String = ExploreFragment.MODE_SERVICES
    ) {
        activeTabId = R.id.nav_explore
        binding.bottomNavigation.selectedItemId = R.id.nav_explore
        val frag = ExploreFragment.newInstance(category, query, initialMode)
        showFragment(frag)
    }

    fun navigateToOrders() {
        activeTabId = R.id.nav_orders
        binding.bottomNavigation.selectedItemId = R.id.nav_orders
    }

    fun navigateToBudget() {
        activeTabId = R.id.nav_budget
        binding.bottomNavigation.selectedItemId = R.id.nav_budget
        showFragment(BudgetCalculatorFragment())
    }

    fun navigateToSaved() {
        startActivity(Intent(this, SavedActivity::class.java))
    }

    companion object {
        private const val KEY_ACTIVE_TAB = "active_tab"
    }
}