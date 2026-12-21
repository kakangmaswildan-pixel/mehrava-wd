package com.mumtaziawildan.mehrava.ui.client

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.databinding.FragmentClientProfileBinding
import com.mumtaziawildan.mehrava.ui.vendor.VendorMainActivity
import com.mumtaziawildan.mehrava.ui.vendor.VendorOnboardingActivity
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
        binding.cardProfileIdentity.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileSettingsActivity::class.java))
        }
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
