package com.mumtaziawildan.mehrava.ui.auth

import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityLoginBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()

        // Check active session without flashing the login form
        val currentUser = viewModel.getCurrentUser()
        if (currentUser != null) {
            showSessionLoadingState()
            if (savedInstanceState == null) {
                viewModel.restoreSession()
            }
        }
    }

    private fun setupListeners() {
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            hideErrorBanner()
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            hideErrorBanner()
        }

        binding.btnLogin.setOnClickListener {
            hideErrorBanner()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()

            val emailResult = AuthValidator.validateEmail(email)
            if (!emailResult.isValid) {
                binding.tilEmail.error = emailResult.errorMessage
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            val passwordResult = AuthValidator.validateLoginPassword(password)
            if (!passwordResult.isValid) {
                binding.tilPassword.error = passwordResult.errorMessage
                binding.etPassword.requestFocus()
                return@setOnClickListener
            }

            if (!NetworkUtils.isNetworkAvailable(this)) {
                showErrorBanner(getString(R.string.no_internet_error))
                return@setOnClickListener
            }

            viewModel.login(email, password)
        }

        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }

        binding.tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.btnRetrySession.setOnClickListener {
            showSessionLoadingState()
            viewModel.restoreSession()
        }

        binding.btnSwitchAccount.setOnClickListener {
            viewModel.logout()
            binding.sessionOverlay.visibility = View.GONE
        }
    }

    private fun observeViewModel() {
        viewModel.isAuthLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !isLoading
            binding.tvGoToRegister.isEnabled = !isLoading
            binding.tvForgotPassword.isEnabled = !isLoading
        }

        viewModel.authEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                }
                is Resource.Error -> {
                    showErrorBanner(resource.message)
                }
                is Resource.Loading -> Unit
            }
        }

        viewModel.isResetLoading.observe(this) { isLoading ->
            if (binding.sessionOverlay.visibility != View.VISIBLE) {
                binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                binding.btnLogin.isEnabled = !isLoading
            }
        }

        viewModel.resetPasswordEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    hideErrorBanner()
                    Toast.makeText(this, R.string.reset_password_sent, Toast.LENGTH_LONG).show()
                }
                is Resource.Error -> {
                    showErrorBanner(resource.message)
                }
                is Resource.Loading -> Unit
            }
        }

        viewModel.profileState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    showSessionLoadingState()
                }
                is Resource.Success -> {
                    AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                }
                is Resource.Error -> {
                    if (viewModel.getCurrentUser() == null || viewModel.isInvalidSessionError(resource.cause)) {
                        binding.sessionOverlay.visibility = View.GONE
                        showErrorBanner(resource.message)
                    } else {
                        showSessionErrorState(resource.message)
                    }
                }
            }
        }
    }

    private fun showForgotPasswordDialog() {
        val paddingPx = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(paddingPx, paddingPx / 2, paddingPx, 0)
        }
        val til = TextInputLayout(this).apply {
            hint = getString(R.string.email)
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        }
        val input = TextInputEditText(this).apply {
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(binding.etEmail.text?.toString()?.trim().orEmpty())
        }
        til.addView(input)
        container.addView(til)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reset_password_title)
            .setMessage(R.string.reset_password_message)
            .setView(container)
            .setPositiveButton(R.string.send, null)
            .setNegativeButton(R.string.no, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val email = input.text?.toString()?.trim().orEmpty()
                val validation = AuthValidator.validateEmail(email)
                if (!validation.isValid) {
                    til.error = validation.errorMessage
                    return@setOnClickListener
                }
                if (!NetworkUtils.isNetworkAvailable(this)) {
                    til.error = getString(R.string.no_internet_error)
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewModel.sendPasswordResetEmail(email)
            }
        }
        dialog.show()
    }

    private fun showSessionLoadingState() {
        binding.sessionOverlay.visibility = View.VISIBLE
        binding.sessionProgress.visibility = View.VISIBLE
        binding.tvSessionStatus.visibility = View.VISIBLE
        binding.layoutSessionError.visibility = View.GONE
    }

    private fun showSessionErrorState(message: String) {
        binding.sessionOverlay.visibility = View.VISIBLE
        binding.sessionProgress.visibility = View.GONE
        binding.tvSessionStatus.visibility = View.GONE
        binding.layoutSessionError.visibility = View.VISIBLE
        binding.tvSessionError.text = message
    }

    private fun showErrorBanner(message: String) {
        binding.cardError.visibility = View.VISIBLE
        binding.tvErrorMessage.text = message
    }

    private fun hideErrorBanner() {
        binding.cardError.visibility = View.GONE
    }
}
