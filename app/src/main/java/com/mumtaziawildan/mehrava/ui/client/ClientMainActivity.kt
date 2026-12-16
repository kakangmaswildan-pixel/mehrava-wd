package com.mumtaziawildan.mehrava.ui.client

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivityClientMainBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper

class ClientMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClientMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        binding = ActivityClientMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNav()
        if (savedInstanceState == null) {
            replaceFragment(ClientHomeFragment())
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
                R.id.nav_home -> {
                    if (currentFragment !is ClientHomeFragment) replaceFragment(ClientHomeFragment())
                    true
                }
                R.id.nav_explore -> {
                    if (currentFragment !is ExploreFragment) replaceFragment(ExploreFragment())
                    true
                }
                R.id.nav_budget -> {
                    if (currentFragment !is ClientOrdersFragment) replaceFragment(ClientOrdersFragment())
                    true
                }
                R.id.nav_favorites -> {
                    if (currentFragment !is ExploreFragment) replaceFragment(ExploreFragment())
                    true
                }
                R.id.nav_profile -> {
                    if (currentFragment !is ClientProfileFragment) replaceFragment(ClientProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}