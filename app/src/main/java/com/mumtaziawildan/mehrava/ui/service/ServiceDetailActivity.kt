package com.mumtaziawildan.mehrava.ui.service

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.Resource
import com.mumtaziawildan.mehrava.data.model.Service
import com.mumtaziawildan.mehrava.databinding.ActivityServiceDetailBinding
import com.mumtaziawildan.mehrava.databinding.DialogWhatsappPreviewBinding
import com.mumtaziawildan.mehrava.ui.booking.BookingActivity
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.CurrencyUtils
import com.mumtaziawildan.mehrava.utils.WhatsAppContactLauncher
import com.mumtaziawildan.mehrava.utils.WhatsAppTemplateBuilder
import com.mumtaziawildan.mehrava.utils.WhatsAppTemplateData
import com.mumtaziawildan.mehrava.viewmodel.AuthViewModel
import com.mumtaziawildan.mehrava.viewmodel.ServiceViewModel
import com.mumtaziawildan.mehrava.viewmodel.ViewModelFactory

class ServiceDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityServiceDetailBinding
    private val serviceViewModel: ServiceViewModel by viewModels { ViewModelFactory(this) }
    private val authViewModel: AuthViewModel by viewModels { ViewModelFactory(this) }

    private var currentService: Service? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        binding = ActivityServiceDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val serviceId = intent.getStringExtra("SERVICE_ID") ?: ""
        if (serviceId.isEmpty()) {
            Toast.makeText(this, "ID Layanan tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupListeners()
        observeViewModel()

        if (savedInstanceState == null || serviceViewModel.serviceDetail.value !is Resource.Success) {
            serviceViewModel.loadServiceDetail(serviceId)
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnOpenMaps.setOnClickListener {
            openLocationInMaps()
        }

        binding.btnContactWhatsapp.setOnClickListener {
            showWhatsAppPreviewDialog()
        }

        binding.btnBookNow.setOnClickListener {
            val service = currentService ?: return@setOnClickListener
            val intent = Intent(this, BookingActivity::class.java).apply {
                putExtra("SERVICE_ID", service.serviceId)
                putExtra("SERVICE_NAME", service.name)
                putExtra("VENDOR_ID", service.vendorId)
                putExtra("VENDOR_NAME", service.vendorName)
                putExtra("SERVICE_PRICE", service.price)
            }
            startActivity(intent)
        }
    }

    private fun showWhatsAppPreviewDialog() {
        val service = currentService ?: return

        // Fetch vendor profile to retrieve contact phone number without displaying raw number on public screen
        authViewModel.loadUserProfile(service.vendorId)

        authViewModel.profileState.observe(this) { resource ->
            if (resource is Resource.Success) {
                val vendorUser = resource.data
                val vendorPhone = vendorUser.phone

                if (vendorPhone.isBlank()) {
                    Toast.makeText(this, "Vendor belum menyertakan nomor kontak WhatsApp", Toast.LENGTH_LONG).show()
                    return@observe
                }

                val templateData = WhatsAppTemplateData(
                    vendorName = service.vendorName,
                    packageName = service.name,
                    packagePrice = service.price,
                    eventDate = "",
                    eventLocation = service.location
                )

                val generatedMessage = WhatsAppTemplateBuilder.build(templateData)

                // Inflate dialog
                val dialogBinding = DialogWhatsappPreviewBinding.inflate(LayoutInflater.from(this))
                dialogBinding.etMessagePreview.setText(generatedMessage)

                val dialog = AlertDialog.Builder(this)
                    .setView(dialogBinding.root)
                    .create()

                dialogBinding.btnCancel.setOnClickListener {
                    dialog.dismiss()
                }

                dialogBinding.btnSendWhatsapp.setOnClickListener {
                    val finalMessage = dialogBinding.etMessagePreview.text.toString().trim()
                    dialog.dismiss()
                    val launcher = WhatsAppContactLauncher(this)
                    launcher.openWhatsApp(vendorPhone, finalMessage)
                }

                dialog.show()
            }
        }
    }

    private fun openLocationInMaps() {
        val service = currentService ?: return
        val mapsRegex = Regex("""https?://(?:maps\.app\.goo\.gl|www\.google\.com/maps|maps\.google\.com)\S+""")
        val matchedUrl = mapsRegex.find(service.description)?.value?.trimEnd('.', ',', ')')
        val targetUri = if (!matchedUrl.isNullOrBlank()) {
            Uri.parse(matchedUrl)
        } else {
            val query = "${service.vendorName} ${service.location}".trim()
            Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        }

        try {
            startActivity(Intent(Intent.ACTION_VIEW, targetUri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.maps_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        serviceViewModel.serviceDetail.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.scrollContent.visibility = View.GONE
                    binding.layoutBottomBar.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.scrollContent.visibility = View.VISIBLE
                    binding.layoutBottomBar.visibility = View.VISIBLE
                    val service = resource.data
                    currentService = service

                    binding.apply {
                        tvServiceName.text = service.name
                        tvCategoryBadge.text = service.category
                        tvVendorName.text = "Oleh: ${service.vendorName}"
                        tvLocation.text = service.location
                        tvDescription.text = service.description
                        tvPrice.text = CurrencyUtils.formatRupiah(service.price)

                        Glide.with(this@ServiceDetailActivity)
                            .load(service.imageUrl.ifEmpty { R.drawable.ic_image_placeholder })
                            .placeholder(R.drawable.ic_image_placeholder)
                            .error(R.drawable.ic_image_placeholder)
                            .into(ivServiceImage)
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }
    }
}