package com.mumtaziawildan.mehrava.ui.auth

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.databinding.ActivityRegisterBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.GoogleAuthHelper
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnGoToLogin.setOnClickListener { finish() }

        val prefillEmail = intent.getStringExtra(EXTRA_PREFILL_EMAIL).orEmpty()
        if (prefillEmail.isNotBlank()) {
            binding.etEmail.setText(prefillEmail)
        }

        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etPhone.doAfterTextChanged { binding.tilPhone.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.etConfirmPassword.doAfterTextChanged { binding.tilConfirmPassword.error = null }

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.btnGoogleSignIn.setOnClickListener { attemptGoogleSignIn() }
        observeAuth()
    }

    private fun attemptRegister() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirmPassword.text?.toString().orEmpty()

        val nameRes = AuthValidator.validateFullName(fullName)
        val emailRes = AuthValidator.validateEmail(email)
        val phoneRes = AuthValidator.validatePhone(phone)
        val passRes = AuthValidator.validateRegisterPassword(password)
        val confirmRes = AuthValidator.validateConfirmPassword(password, confirm)

        binding.tilFullName.error = nameRes.errorMessage
        binding.tilEmail.error = emailRes.errorMessage
        binding.tilPhone.error = phoneRes.errorMessage
        binding.tilPassword.error = passRes.errorMessage
        binding.tilConfirmPassword.error = confirmRes.errorMessage

        if (!nameRes.isValid || !emailRes.isValid || !phoneRes.isValid || !passRes.isValid || !confirmRes.isValid) {
            return
        }
        if (!binding.cbAgreeTerms.isChecked) {
            Snackbar.make(binding.root, R.string.terms_required, Snackbar.LENGTH_LONG).show()
            return
        }
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Snackbar.make(binding.root, R.string.no_internet_error, Snackbar.LENGTH_LONG).show()
            return
        }

        val role = if (binding.toggleRole.checkedButtonId == R.id.btnRoleVendor) {
            User.ROLE_VENDOR
        } else {
            User.ROLE_CLIENT
        }

        val user = User(
            fullName = fullName,
            email = email,
            role = role,
            phone = AuthValidator.normalizePhone(phone),
            hasVendorAccess = role == User.ROLE_VENDOR
        )
        authViewModel.register(user, password)
    }

    private fun attemptGoogleSignIn() {
        if (!binding.cbAgreeTerms.isChecked) {
            Snackbar.make(binding.root, R.string.terms_required, Snackbar.LENGTH_LONG).show()
            return
        }
        if (!NetworkUtils.isNetworkAvailable(this)) {
            Snackbar.make(binding.root, R.string.no_internet_error, Snackbar.LENGTH_LONG).show()
            return
        }
        val role = if (binding.toggleRole.checkedButtonId == R.id.btnRoleVendor) {
            User.ROLE_VENDOR
        } else {
            User.ROLE_CLIENT
        }
        setLoading(true)
        lifecycleScope.launch {
            when (val result = GoogleAuthHelper.requestGoogleIdToken(this@RegisterActivity)) {
                is GoogleAuthHelper.CredentialResult.Success -> {
                    authViewModel.signInWithGoogle(result.idToken, role)
                }
                is GoogleAuthHelper.CredentialResult.Cancelled -> {
                    setLoading(false)
                }
                is GoogleAuthHelper.CredentialResult.Error -> {
                    setLoading(false)
                    Snackbar.make(binding.root, result.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !loading
        binding.btnGoogleSignIn.isEnabled = !loading
        binding.btnGoToLogin.isEnabled = !loading
    }

    private fun observeAuth() {
        authViewModel.isAuthLoading.observe(this) { loading ->
            setLoading(loading)
        }

        authViewModel.authEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                is Resource.Error -> {
                    val msg = resource.message
                    val isEmailInUse = msg.contains("sudah terdaftar", ignoreCase = true) ||
                        msg.contains("already in use", ignoreCase = true) ||
                        msg.contains("already exists", ignoreCase = true) ||
                        (resource.cause as? com.google.firebase.auth.FirebaseAuthException)?.errorCode in listOf(
                            "ERROR_EMAIL_ALREADY_IN_USE",
                            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL",
                            "EMAIL_EXISTS"
                        )

                    if (isEmailInUse) {
                        binding.tilEmail.error = getString(R.string.error_email_already_registered)
                        binding.etEmail.requestFocus()
                        Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG)
                            .setAction(R.string.login) {
                                finish()
                            }
                            .show()
                    } else {
                        Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    companion object {
        const val EXTRA_PREFILL_EMAIL = "extra_prefill_email"
    }
}
