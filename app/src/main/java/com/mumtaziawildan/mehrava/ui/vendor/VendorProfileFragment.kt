package com.mumtaziawildan.mehrava.ui.vendor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorProfileBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorProfileFragment : Fragment() {

    private var _binding: FragmentVendorProfileBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(requireContext()) }
    private var currentUid: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVendorProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUser = AuthUiHelper.requireAuthenticatedUser(requireActivity()) ?: return
        currentUid = currentUser.uid

        setupListeners()
        observeData()
        authViewModel.loadUserProfile(currentUid)
    }

    private fun setupListeners() {
        binding.btnSaveProfile.setOnClickListener {
            if (currentUid.isEmpty()) return@setOnClickListener
            val fullName = binding.etFullName.text.toString().trim()
            val phoneRaw = binding.etPhone.text.toString().trim()

            val nameResult = AuthValidator.validateFullName(fullName)
            if (!nameResult.isValid) {
                binding.etFullName.error = nameResult.errorMessage
                return@setOnClickListener
            }

            val phoneResult = AuthValidator.validatePhone(phoneRaw)
            if (!phoneResult.isValid) {
                binding.etPhone.error = phoneResult.errorMessage
                return@setOnClickListener
            }

            authViewModel.updateProfile(currentUid, fullName, AuthValidator.normalizePhone(phoneRaw))
        }

        binding.btnLogout.setOnClickListener {
            AuthUiHelper.showLogoutConfirmation(this) {
                authViewModel.logout()
            }
        }
    }

    private fun observeData() {
        authViewModel.profileState.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.btnSaveProfile.isEnabled = false
                }
                is Resource.Success -> {
                    binding.btnSaveProfile.isEnabled = true
                    val user = resource.data
                    binding.tvProfileName.text = user.fullName
                    binding.tvProfileEmail.text = user.email
                    binding.tvProfileRole.text = "ROLE: ${user.role}"
                    binding.etFullName.setText(user.fullName)
                    binding.etPhone.setText(user.phone)
                }
                is Resource.Error -> {
                    binding.btnSaveProfile.isEnabled = true
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        authViewModel.isUpdateLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.btnSaveProfile.isEnabled = !isLoading
        }

        authViewModel.updateEvent.observe(viewLifecycleOwner) { event ->
            val resource = event.getContentIfNotHandled() ?: return@observe
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(requireContext(), "Profil vendor berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    authViewModel.loadUserProfile(currentUid)
                }
                is Resource.Error -> {
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
                }
                is Resource.Loading -> Unit
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
