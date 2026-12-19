package com.mumtaziawildan.mehrava.utils

import android.app.Activity
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

object EdgeToEdgeHelper {
    fun enable(activity: ComponentActivity, rootView: View, applyBottomPadding: Boolean = true) {
        activity.enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottom = if (applyBottomPadding) maxOf(bars.bottom, ime.bottom) else 0
            view.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = bottom
            )
            insets
        }
    }

    fun applyTopInset(view: View) {
        val initialTop = view.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(top = initialTop + bars.top)
            insets
        }
    }

    fun applyBottomNavInset(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = bars.bottom)
            insets
        }
    }
}
