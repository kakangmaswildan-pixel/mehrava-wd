package com.mumtaziawildan.mehrava.ui.client

import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.remote.SupabaseStorageService
import com.mumtaziawildan.mehrava.databinding.ActivityEditProfileBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory
import kotlinx.coroutines.launch

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }
    private var selectedPhotoUri: Uri? = null
    private var existingPhotoUrl: String = ""

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
            Glide.with(this)
                .load(uri)
                .placeholder(R.drawable.img_launcher_monogram)
                .error(R.drawable.img_launcher_monogram)
                .centerCrop()
                .into(binding.ivProfilePhoto)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        val user = AuthUiHelper.requireAuthenticatedUser(this) ?: return

        enableEdgeToEdge()
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val launchPicker = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.containerPhoto.setOnClickListener { launchPicker() }

        binding.btnSave.setOnClickListener {
            val name = binding.etFullName.text?.toString()?.trim().orEmpty()
            val phone = binding.etPhone.text?.toString().orEmpty()
            val nameRes = AuthValidator.validateFullName(name)
            val phoneRes = AuthValidator.validatePhone(phone)
            binding.tilFullName.error = nameRes.errorMessage
            binding.tilPhone.error = phoneRes.errorMessage
            if (!nameRes.isValid || !phoneRes.isValid) return@setOnClickListener

            saveProfileChanges(user.uid, name, AuthValidator.normalizePhone(phone))
        }

        observeViewModel()
        authViewModel.loadUserProfile(user.uid)
    }

    private fun saveProfileChanges(uid: String, name: String, phone: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            var photoUrl = existingPhotoUrl
            if (selectedPhotoUri != null) {
                try {
                    val storageService = SupabaseStorageService(applicationContext)
                    photoUrl = storageService.uploadServiceImage(selectedPhotoUri!!, uid)
                } catch (_: Exception) {
                    photoUrl = selectedPhotoUri.toString()
                }
            }
            authViewModel.updateProfile(uid, name, phone, photoUrl)
        }
    }

    private fun observeViewModel() {
        authViewModel.profileState.observe(this) { res ->
            if (res is Resource.Success) {
                val u = res.data
                binding.etFullName.setText(u.fullName)
                binding.etEmail.setText(u.email)
                binding.etPhone.setText(u.phone)
                existingPhotoUrl = u.photoUrl
                if (u.photoUrl.isNotBlank()) {
                    Glide.with(this)
                        .load(u.photoUrl)
                        .placeholder(R.drawable.img_launcher_monogram)
                        .error(R.drawable.img_launcher_monogram)
                        .centerCrop()
                        .into(binding.ivProfilePhoto)
                }
            }
        }

        authViewModel.isUpdateLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSave.isEnabled = !loading
        }

        authViewModel.updateEvent.observe(this) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> {
                    Snackbar.make(binding.root, R.string.status_updated, Snackbar.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }
}
