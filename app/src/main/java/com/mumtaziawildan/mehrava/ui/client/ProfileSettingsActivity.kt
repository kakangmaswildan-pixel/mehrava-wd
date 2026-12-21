package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityProfileSettingsBinding
import com.mumtaziawildan.mehrava.ui.notification.NotificationActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ProfileSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSettingsBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        enableEdgeToEdge()
        binding = ActivityProfileSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnEditProfile.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        binding.btnSecurity.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Keamanan Akun")
                .setMessage("Akun Anda terverifikasi aman menggunakan kredensial Firebase Auth.")
                .setPositiveButton("OK", null)
                .show()
        }
        binding.btnTheme.setOnClickListener { showThemeDialog() }
        binding.btnNotificationsSetting.setOnClickListener {
            startActivity(
                Intent(this, NotificationActivity::class.java)
                    .putExtra(NotificationActivity.EXTRA_IS_VENDOR, false)
            )
        }
        binding.btnTerms.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.terms_title)
                .setMessage(R.string.info_marketplace_terms)
                .setPositiveButton(R.string.close, null)
                .show()
        }
        binding.btnAbout.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Tentang Aplikasi")
                .setMessage("Mehrava Wedding Marketplace v1.0.0\nPlatform penghubung terbaik antara pasangan pengantin dan vendor pernikahan profesional.")
                .setPositiveButton("Tutup", null)
                .show()
        }
        binding.btnLogout.setOnClickListener {
            AuthUiHelper.showLogoutConfirmation(this) { authViewModel.logout() }
        }

        observeProfile()
        authViewModel.loadUserProfile(user.uid)
    }

    private fun observeProfile() {
        authViewModel.profileState.observe(this) { res ->
            if (res is Resource.Success) {
                val u = res.data
                binding.tvUserName.text = u.fullName.ifBlank { getString(R.string.default_profile_name) }
                binding.tvUserEmail.text = u.email
                binding.tvInitials.text = u.fullName.trim().firstOrNull()?.uppercase() ?: "M"
            }
        }
    }

    private fun showThemeDialog() {
        val items = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        val current = ThemePreferenceManager.getThemeMode(this)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.theme_setting)
            .setSingleChoiceItems(items, current) { dialog, which ->
                ThemePreferenceManager.setThemeMode(this, which)
                dialog.dismiss()
                recreate()
            }
            .show()
    }
}
