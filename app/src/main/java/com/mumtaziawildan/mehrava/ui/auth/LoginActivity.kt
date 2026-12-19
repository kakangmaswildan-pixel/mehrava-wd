package com.mumtaziawildan.mehrava.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityLoginBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.GoogleAuthHelper
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnGoogleSignIn.setOnClickListener { attemptGoogleSignIn() }
        binding.btnForgotPassword.setOnClickListener { showForgotPasswordDialog() }
        binding.btnGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        observeAuth()
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        val emailResult = AuthValidator.validateEmail(email)
        val passResult = AuthValidator.validateLoginPassword(password)
        binding.tilEmail.error = emailResult.errorMessage
        binding.tilPassword.error = passResult.errorMessage
        if (!emailResult.isValid || !passResult.isValid) return

        if (!NetworkUtils.isNetworkAvailable(this)) {
            showMessage(getString(R.string.no_internet_error))
            return
        }
        authViewModel.login(email, password)
    }

    private fun attemptGoogleSignIn() {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            showMessage(getString(R.string.no_internet_error))
            return
        }
        setGoogleLoading(true)
        lifecycleScope.launch {
            when (val result = GoogleAuthHelper.requestGoogleIdToken(this@LoginActivity)) {
                is GoogleAuthHelper.CredentialResult.Success -> {
                    authViewModel.signInWithGoogle(result.idToken)
                }
                is GoogleAuthHelper.CredentialResult.Cancelled -> {
                    setGoogleLoading(false)
                }
                is GoogleAuthHelper.CredentialResult.Error -> {
                    setGoogleLoading(false)
                    showMessage(result.message)
                }
            }
        }
    }

    private fun setGoogleLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
        binding.btnGoogleSignIn.isEnabled = !loading
        binding.btnGoToRegister.isEnabled = !loading
        binding.btnForgotPassword.isEnabled = !loading
    }

    private fun showForgotPasswordDialog() {
        val inputLayout = TextInputLayout(this).apply {
            hint = getString(R.string.email)
            setPadding(48, 24, 48, 0)
        }
        val editText = TextInputEditText(this).apply {
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(binding.etEmail.text?.toString()?.trim().orEmpty())
        }
        inputLayout.addView(editText)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_password_title)
            .setMessage(R.string.reset_password_message)
            .setView(inputLayout)
            .setPositiveButton(R.string.send) { _, _ ->
                val email = editText.text?.toString()?.trim().orEmpty()
                val check = AuthValidator.validateEmail(email)
                if (!check.isValid) {
                    showMessage(check.errorMessage ?: getString(R.string.error_occurred))
                } else {
                    authViewModel.sendPasswordResetEmail(email)
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun observeAuth() {
        authViewModel.isAuthLoading.observe(this) { loading ->
            setGoogleLoading(loading)
        }

        authViewModel.authEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                is Resource.Error -> {
                    val errCode = (resource.cause as? com.google.firebase.auth.FirebaseAuthException)?.errorCode
                    val msg = resource.message
                    val isUserNotFound = errCode == "ERROR_USER_NOT_FOUND"

                    if (isUserNotFound) {
                        binding.tilEmail.error = getString(R.string.error_user_not_found_hint)
                        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
                        Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG)
                            .setAction(R.string.register) {
                                startActivity(
                                    Intent(this, RegisterActivity::class.java)
                                        .putExtra(RegisterActivity.EXTRA_PREFILL_EMAIL, email)
                                )
                            }
                            .show()
                    } else {
                        binding.tilPassword.error = getString(R.string.error_wrong_password_or_google)
                        Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG)
                            .setAction(R.string.forgot_password_prompt) {
                                showForgotPasswordDialog()
                            }
                            .show()
                    }
                }
                is Resource.Loading -> Unit
            }
        }

        authViewModel.resetPasswordEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> Toast.makeText(this, R.string.reset_password_sent, Toast.LENGTH_LONG).show()
                is Resource.Error -> showMessage(resource.message)
                is Resource.Loading -> Unit
            }
        }
    }

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }
}
