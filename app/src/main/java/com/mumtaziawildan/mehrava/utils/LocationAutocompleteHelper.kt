package com.mumtaziawildan.mehrava.utils

import android.content.Context
import android.widget.AutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout

object LocationAutocompleteHelper {

    fun setupAutocomplete(
        context: Context,
        autoCompleteTextView: AutoCompleteTextView,
        textInputLayout: TextInputLayout? = null,
        onMapIconClicked: (() -> Unit)? = null
    ) {
        val adapter = LocationAutocompleteAdapter(context)
        autoCompleteTextView.threshold = 2
        autoCompleteTextView.setAdapter(adapter)

        textInputLayout?.setEndIconOnClickListener {
            onMapIconClicked?.invoke()
        }
    }
}
