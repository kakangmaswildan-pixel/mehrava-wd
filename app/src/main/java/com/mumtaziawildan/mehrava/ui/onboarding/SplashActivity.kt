package com.mumtaziawildan.mehrava.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivitySplashBinding
import com.mumtaziawildan.mehrava.ui.auth.LoginActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.layoutBrand.alpha = 0f
        binding.layoutBrand.animate().alpha(1f).setDuration(420L).start()

        binding.btnRetry.setOnClickListener {
            showLoading()
            authViewModel.restoreSession()
        }

        binding.btnSwitchAccount.setOnClickListener {
            authViewModel.logout()
            goToLogin()
        }

        observeSession()
        routeNext()
    }

    private fun routeNext() {
        lifecycleScope.launch {
            delay(550L)
            if (!ThemePreferenceManager.isOnboardingCompleted(this@SplashActivity)) {
                startActivity(Intent(this@SplashActivity, OnboardingActivity::class.java))
                finish()
                return@launch
            }
            val currentUser = authViewModel.getCurrentUser()
            if (currentUser == null) {
                goToLogin()
            } else {
                showLoading()
                authViewModel.restoreSession()
            }
        }
    }

    private fun observeSession() {
        authViewModel.profileState.observe(this) { resource ->
            if (navigated) return@observe
            when (resource) {
                is Resource.Loading -> showLoading()
                is Resource.Success -> {
                    navigated = true
                    AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                }
                is Resource.Error -> {
                    val msg = resource.message.lowercase()
                    if (authViewModel.isInvalidSessionError(resource.cause) ||
                        authViewModel.getCurrentUser() == null ||
                        msg.contains("tidak ditemukan") ||
                        msg.contains("sesi") ||
                        msg.contains("masuk kembali")
                    ) {
                        authViewModel.logout()
                        goToLogin()
                    } else {
                        binding.progressSplash.visibility = View.GONE
                        binding.tvStatus.visibility = View.GONE
                        binding.layoutSessionError.visibility = View.VISIBLE
                        binding.tvErrorMessage.text = resource.message
                    }
                }
            }
        }
    }

    private fun showLoading() {
        binding.progressSplash.visibility = View.VISIBLE
        binding.tvStatus.visibility = View.VISIBLE
        binding.layoutSessionError.visibility = View.GONE
    }

    private fun goToLogin() {
        if (navigated) return
        navigated = true
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
