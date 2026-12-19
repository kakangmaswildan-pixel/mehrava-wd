package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.ActivityVendorOnboardingBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.LocationAutocompleteHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.utils.VendorStoreValidator
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorOnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVendorOnboardingBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private var cityAutocomplete: LocationAutocompleteHelper? = null
    private var finishOnly: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val firebaseUser = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        binding = ActivityVendorOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        finishOnly = intent.getBooleanExtra(EXTRA_FINISH_ONLY, false)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.etBusinessName.doAfterTextChanged { binding.tilBusinessName.error = null }
        binding.etOwnerTitle.doAfterTextChanged { binding.tilOwnerTitle.error = null }
        binding.etContactPhone.doAfterTextChanged { binding.tilContactPhone.error = null }
        binding.etCity.doAfterTextChanged { binding.tilCity.error = null }
        binding.etYearsExperience.doAfterTextChanged { binding.tilYearsExperience.error = null }
        binding.etBio.doAfterTextChanged { binding.tilBio.error = null }

        cityAutocomplete = LocationAutocompleteHelper(
            context = this,
            scope = lifecycleScope,
            inputView = binding.etCity,
            fetchDetailsOnSelect = false,
            onStatusMessage = { msg ->
                Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
            }
        )

        binding.btnActivateVendor.setOnClickListener { submitOnboarding(firebaseUser.uid) }

        observeViewModel()
        authViewModel.loadUserProfile(firebaseUser.uid)
    }

    private fun observeViewModel() {
        authViewModel.profileState.observe(this) { res ->
            if (res is Resource.Success) {
                val u = res.data
                if (binding.etOwnerTitle.text.isNullOrBlank()) {
                    binding.etOwnerTitle.setText(u.vendorOwnerTitle.ifBlank { u.fullName })
                }
                if (binding.etContactPhone.text.isNullOrBlank()) {
                    binding.etContactPhone.setText(u.vendorContactPhone.ifBlank { u.phone })
                }
                if (binding.etBusinessName.text.isNullOrBlank() && u.vendorBusinessName.isNotBlank()) {
                    binding.etBusinessName.setText(u.vendorBusinessName)
                }
                if (binding.etCity.text.isNullOrBlank() && u.vendorCity.isNotBlank()) {
                    cityAutocomplete?.setTextSilently(u.vendorCity) ?: binding.etCity.setText(u.vendorCity)
                }
                if (binding.etBio.text.isNullOrBlank() && u.vendorBio.isNotBlank()) {
                    binding.etBio.setText(u.vendorBio)
                }
                if (binding.etYearsExperience.text.isNullOrBlank() && u.vendorYearsExperience > 0) {
                    binding.etYearsExperience.setText(u.vendorYearsExperience.toString())
                }
                if (binding.etInstagram.text.isNullOrBlank() && u.vendorInstagram.isNotBlank()) {
                    binding.etInstagram.setText(u.vendorInstagram)
                }
            }
        }

        authViewModel.isUpdateLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnActivateVendor.isEnabled = !loading
        }

        authViewModel.vendorOnboardingEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Toast.makeText(this, R.string.vendor_onboarding_success, Toast.LENGTH_LONG).show()
                    if (finishOnly) {
                        setResult(RESULT_OK)
                        finish()
                    } else {
                        val intent = Intent(this, VendorMainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            putExtra(VendorMainActivity.EXTRA_OPEN_TAB, R.id.nav_catalog)
                        }
                        startActivity(intent)
                        finish()
                    }
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun submitOnboarding(uid: String) {
        val businessName = binding.etBusinessName.text?.toString()?.trim().orEmpty()
        val ownerTitle = binding.etOwnerTitle.text?.toString()?.trim().orEmpty()
        val phoneRaw = binding.etContactPhone.text?.toString()?.trim().orEmpty()
        val city = binding.etCity.text?.toString()?.trim().orEmpty()
        val yearsRaw = binding.etYearsExperience.text?.toString()?.trim().orEmpty()
        val instagram = binding.etInstagram.text?.toString()?.trim().orEmpty()
        val bio = binding.etBio.text?.toString()?.trim().orEmpty()

        val bizRes = VendorStoreValidator.validateBusinessName(businessName)
        val ownerRes = VendorStoreValidator.validateOwnerTitle(ownerTitle)
        val phoneRes = VendorStoreValidator.validateContactPhone(phoneRaw)
        val cityRes = VendorStoreValidator.validateCity(city)
        val yearsRes = VendorStoreValidator.validateYearsExperience(yearsRaw)
        val bioRes = VendorStoreValidator.validateBio(bio)

        binding.tilBusinessName.error = bizRes.errorMessage
        binding.tilOwnerTitle.error = ownerRes.errorMessage
        binding.tilContactPhone.error = phoneRes.errorMessage
        binding.tilCity.error = cityRes.errorMessage
        binding.tilYearsExperience.error = yearsRes.errorMessage
        binding.tilBio.error = bioRes.errorMessage

        if (!bizRes.isValid || !ownerRes.isValid || !phoneRes.isValid ||
            !cityRes.isValid || !yearsRes.isValid || !bioRes.isValid
        ) {
            return
        }

        if (!binding.cbAgreeVendorTerms.isChecked) {
            Snackbar.make(binding.root, R.string.vendor_terms_required, Snackbar.LENGTH_LONG).show()
            return
        }

        authViewModel.completeVendorOnboarding(
            uid = uid,
            businessName = businessName,
            ownerTitle = ownerTitle,
            contactPhone = AuthValidator.normalizePhone(phoneRaw),
            city = city,
            bio = bio,
            yearsExperience = yearsRaw.toIntOrNull() ?: 0,
            instagram = instagram
        )
    }

    companion object {
        const val EXTRA_FINISH_ONLY = "extra_finish_only"
    }
}
