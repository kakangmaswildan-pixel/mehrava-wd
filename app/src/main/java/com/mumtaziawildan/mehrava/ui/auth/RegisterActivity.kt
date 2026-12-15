package com.mumtaziawildan.mehrava.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.databinding.ActivityRegisterBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.NetworkUtils
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.etFullName.doAfterTextChanged {
            binding.tilFullName.error = null
            hideErrorBanner()
        }
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            hideErrorBanner()
        }
        binding.etPhone.doAfterTextChanged {
            binding.tilPhone.error = null
            hideErrorBanner()
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            hideErrorBanner()
        }
        binding.etConfirmPassword.doAfterTextChanged {
            binding.tilConfirmPassword.error = null
            hideErrorBanner()
        }

        binding.btnRegister.setOnClickListener {
            hideErrorBanner()
            val fullName = binding.etFullName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val phoneRaw = binding.etPhone.text.toString().trim()
            val password = binding.etPassword.text.toString()
            val confirmPassword = binding.etConfirmPassword.text.toString()

            val role = if (binding.rbVendor.isChecked) {
                User.ROLE_VENDOR
            } else {
                User.ROLE_CLIENT
            }

            val nameResult = AuthValidator.validateFullName(fullName)
            if (!nameResult.isValid) {
                binding.tilFullName.error = nameResult.errorMessage
                binding.etFullName.requestFocus()
                return@setOnClickListener
            }

            val emailResult = AuthValidator.validateEmail(email)
            if (!emailResult.isValid) {
                binding.tilEmail.error = emailResult.errorMessage
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            val phoneResult = AuthValidator.validatePhone(phoneRaw)
            if (!phoneResult.isValid) {
                binding.tilPhone.error = phoneResult.errorMessage
                binding.etPhone.requestFocus()
                return@setOnClickListener
            }

            val passwordResult = AuthValidator.validateRegisterPassword(password)
            if (!passwordResult.isValid) {
                binding.tilPassword.error = passwordResult.errorMessage
                binding.etPassword.requestFocus()
                return@setOnClickListener
            }

            val confirmResult = AuthValidator.validateConfirmPassword(password, confirmPassword)
            if (!confirmResult.isValid) {
                binding.tilConfirmPassword.error = confirmResult.errorMessage
                binding.etConfirmPassword.requestFocus()
                return@setOnClickListener
            }

            if (!NetworkUtils.isNetworkAvailable(this)) {
                showErrorBanner(getString(R.string.no_internet_error))
                return@setOnClickListener
            }

            val user = User(
                fullName = fullName,
                email = email,
                phone = AuthValidator.normalizePhone(phoneRaw),
                role = role
            )

            viewModel.register(user, password)
        }

        binding.tvGoToLogin.setOnClickListener {
            finish()
        }
    }

    private fun observeViewModel() {
        viewModel.isAuthLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.btnRegister.isEnabled = !isLoading
            binding.tvGoToLogin.isEnabled = !isLoading
        }

        viewModel.authEvent.observe(this) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(this, "Registrasi berhasil!", Toast.LENGTH_SHORT).show()
                    AuthUiHelper.navigateToHomeByRole(this, resource.data.role)
                }
                is Resource.Error -> {
                    showErrorBanner(resource.message)
                }
                is Resource.Loading -> Unit
            }
        }
    }

    private fun showErrorBanner(message: String) {
        binding.cardError.visibility = View.VISIBLE
        binding.tvErrorMessage.text = message
    }

    private fun hideErrorBanner() {
        binding.cardError.visibility = View.GONE
    }
}
