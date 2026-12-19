package com.mumtaziawildan.mehrava.ui.client

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.databinding.ActivitySavedBinding
import com.mumtaziawildan.mehrava.utils.AuthUiHelper
import com.mumtaziawildan.mehrava.utils.EdgeToEdgeHelper
import com.mumtaziawildan.mehrava.utils.ThemePreferenceManager

class SavedActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySavedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferenceManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        if (AuthUiHelper.requireAuthenticatedUser(this) == null) return

        binding = ActivitySavedBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EdgeToEdgeHelper.enable(this, binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.savedFragmentContainer, SavedFragment())
                .commit()
        }
    }
}
