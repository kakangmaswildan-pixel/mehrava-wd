package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorProfileBinding
import com.mumtaziawildan.mehrava.ui.client.ClientMainActivity
import com.mumtaziawildan.mehrava.ui.notification.NotificationActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class VendorProfileFragment : Fragment() {

    private var _binding: FragmentVendorProfileBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVendorProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = authViewModel.getCurrentUser() ?: return

        binding.tvUserEmail.text = user.email
        binding.btnSaveProfile.setOnClickListener { saveProfile(user.uid) }
        binding.cardSwitchClient.setOnClickListener {
            startActivity(Intent(requireContext(), ClientMainActivity::class.java))
            requireActivity().finish()
        }
        binding.btnTheme.setOnClickListener { showThemeDialog() }
        binding.btnNotifications.setOnClickListener {
            startActivity(
                Intent(requireContext(), NotificationActivity::class.java)
                    .putExtra(NotificationActivity.EXTRA_IS_VENDOR, true)
            )
        }
        binding.btnTerms.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.terms_title)
                .setMessage(R.string.info_marketplace_terms)
                .setPositiveButton(R.string.close, null)
                .show()
        }
        binding.btnLogout.setOnClickListener {
            AuthUiHelper.showLogoutConfirmation(this) { authViewModel.logout() }
        }

        observeProfile()
        authViewModel.loadUserProfile(user.uid)
    }

    private fun observeProfile() {
        authViewModel.profileState.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                val u = res.data
                binding.tvUserName.text = u.fullName.ifBlank { getString(R.string.vendor_fallback) }
                binding.tvUserEmail.text = u.email
                binding.tvInitials.text = u.fullName.trim().firstOrNull()?.uppercase() ?: "V"
                binding.etFullName.setText(u.fullName)
                binding.etPhone.setText(u.phone)
            }
        }

        authViewModel.isUpdateLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnSaveProfile.isEnabled = !loading
        }

        authViewModel.updateEvent.observe(viewLifecycleOwner) { event ->
            val res = event.getContentIfNotHandled() ?: return@observe
            when (res) {
                is Resource.Success -> Snackbar.make(binding.root, R.string.status_updated, Snackbar.LENGTH_SHORT).show()
                is Resource.Error -> Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                is Resource.Loading -> Unit
            }
        }
    }

    private fun saveProfile(uid: String) {
        val name = binding.etFullName.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString().orEmpty()
        val nameRes = AuthValidator.validateFullName(name)
        val phoneRes = AuthValidator.validatePhone(phone)
        binding.tilFullName.error = nameRes.errorMessage
        binding.tilPhone.error = phoneRes.errorMessage
        if (!nameRes.isValid || !phoneRes.isValid) return
        authViewModel.updateProfile(uid, name, AuthValidator.normalizePhone(phone))
    }

    private fun showThemeDialog() {
        val items = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        val current = ThemePreferenceManager.getThemeMode(requireContext())
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.theme_setting)
            .setSingleChoiceItems(items, current) { dialog, which ->
                ThemePreferenceManager.setThemeMode(requireContext(), which)
                dialog.dismiss()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
