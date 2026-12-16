package com.mumtaziawildan.mehrava.ui.vendor

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityVendorMainBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper

class VendorMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVendorMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        binding = ActivityVendorMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNav()
        if (savedInstanceState == null) {
            replaceFragment(VendorDashboardFragment())
        }
    }

    override fun onStart() {
        super.onStart()
        AuthUiHelper.requireAuthenticatedUser(this)
    }

    private fun setupBottomNav() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    if (currentFragment !is VendorDashboardFragment) replaceFragment(VendorDashboardFragment())
                    true
                }
                R.id.nav_business -> {
                    if (currentFragment !is VendorServicesFragment) replaceFragment(VendorServicesFragment())
                    true
                }
                R.id.nav_booking -> {
                    if (currentFragment !is VendorOrdersFragment) replaceFragment(VendorOrdersFragment())
                    true
                }
                R.id.nav_crm -> {
                    if (currentFragment !is VendorOrdersFragment) replaceFragment(VendorOrdersFragment())
                    true
                }
                R.id.nav_analytics -> {
                    if (currentFragment !is VendorProfileFragment) replaceFragment(VendorProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    fun navigateToServices() {
        binding.bottomNavigation.selectedItemId = R.id.nav_business
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}