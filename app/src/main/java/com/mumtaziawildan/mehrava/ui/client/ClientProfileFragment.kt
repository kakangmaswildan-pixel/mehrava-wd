package com.mumtaziawildan.mehrava.ui.client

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
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.databinding.FragmentClientProfileBinding
import com.mumtaziawildan.mehrava.ui.notification.NotificationActivity
import com.mumtaziawildan.mehrava.ui.vendor.VendorMainActivity
import com.mumtaziawildan.mehrava.ui.vendor.VendorOnboardingActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.AuthValidator
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ClientProfileFragment : Fragment() {

    private var _binding: FragmentClientProfileBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels { ViewModelFactory(requireContext()) }
    private var currentUserData: User? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentClientProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = authViewModel.getCurrentUser() ?: return

        binding.tvUserEmail.text = user.email
        binding.btnSaveProfile.setOnClickListener { saveProfile(user.uid) }
        binding.cardSwitchVendor.setOnClickListener { switchToVendor(user.uid) }
        binding.cardSavedItems.setOnClickListener {
            startActivity(Intent(requireContext(), SavedActivity::class.java))
        }
        binding.cardMyQuotations.setOnClickListener {
            startActivity(
                Intent(requireContext(), com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity::class.java)
                    .putExtra(com.mumtaziawildan.mehrava.ui.quotation.QuotationListActivity.EXTRA_IS_VENDOR, false)
            )
        }
        binding.btnTheme.setOnClickListener { showThemeDialog() }
        binding.btnNotifications.setOnClickListener {
            startActivity(
                Intent(requireContext(), NotificationActivity::class.java)
                    .putExtra(NotificationActivity.EXTRA_IS_VENDOR, false)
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
                currentUserData = u
                binding.tvUserName.text = u.fullName.ifBlank { getString(R.string.default_profile_name) }
                binding.tvUserEmail.text = u.email
                binding.tvInitials.text = u.fullName.trim().firstOrNull()?.uppercase() ?: "M"
                binding.etFullName.setText(u.fullName)
                binding.etPhone.setText(u.phone)
                val canSwitchVendor = u.canAccessVendorStudio() && u.vendorOnboarded
                binding.tvSwitchTitle.setText(
                    if (canSwitchVendor) R.string.switch_to_vendor_mode
                    else R.string.open_vendor_store
                )
                binding.tvSwitchSubtitle.setText(
                    if (canSwitchVendor) R.string.switch_to_vendor_desc
                    else R.string.open_vendor_store_desc
                )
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

    private fun switchToVendor(uid: String) {
        val u = currentUserData
        val isReady = u != null && u.canAccessVendorStudio() && u.vendorOnboarded
        if (isReady) {
            startActivity(Intent(requireContext(), VendorMainActivity::class.java))
            requireActivity().finish()
        } else {
            startActivity(Intent(requireContext(), VendorOnboardingActivity::class.java))
        }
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
