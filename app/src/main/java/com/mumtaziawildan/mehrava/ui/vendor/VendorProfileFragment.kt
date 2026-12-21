package com.mumtaziawildan.mehrava.ui.vendor

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.databinding.FragmentVendorProfileBinding
import com.mumtaziawildan.mehrava.ui.client.ClientMainActivity
import com.mumtaziawildan.mehrava.ui.client.ProfileSettingsActivity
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
        binding.cardProfileIdentity.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileSettingsActivity::class.java))
        }
        binding.cardSwitchClient.setOnClickListener {
            startActivity(Intent(requireContext(), ClientMainActivity::class.java))
            requireActivity().finish()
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
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
