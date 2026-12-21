package com.mumtaziawildan.mehrava.utils

import android.app.Activity
import android.content.Intent
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.mumtaziawildan.mehrava.R
import com.mumtaziawildan.mehrava.data.model.User
import com.mumtaziawildan.mehrava.ui.auth.LoginActivity
import com.mumtaziawildan.mehrava.ui.client.ClientMainActivity
import com.mumtaziawildan.mehrava.ui.vendor.VendorMainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shared UI helpers for session guarding, role-based navigation, and logout confirmation.
 */
object AuthUiHelper {

    fun navigateToHomeByRole(activity: Activity, role: String) {
        val target = if (role == User.ROLE_VENDOR) {
            VendorMainActivity::class.java
        } else {
            ClientMainActivity::class.java
        }
        val intent = Intent(activity, target).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        activity.startActivity(intent)
        activity.finish()
    }

    fun navigateToLogin(activity: Activity) {
        val intent = Intent(activity, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        activity.startActivity(intent)
        activity.finish()
    }

    /**
     * Ensures a valid authenticated Firebase user exists for protected screens.
     * Redirects to LoginActivity and returns null if the session is missing.
     */
    fun requireAuthenticatedUser(activity: Activity): FirebaseUser? {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            SessionManager(activity).clearSession()
            navigateToLogin(activity)
            return null
        }
        return user
    }

    fun showLogoutConfirmation(
        fragment: Fragment,
        onPerformLogout: () -> Unit
    ) {
        showLogoutConfirmation(fragment.requireContext(), onPerformLogout)
    }

    fun showLogoutConfirmation(
        context: android.content.Context,
        onPerformLogout: () -> Unit
    ) {
        val hostActivity = context as? Activity
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.logout)
            .setMessage(R.string.confirm_logout)
            .setPositiveButton(R.string.yes) { _, _ ->
                val appContext = context.applicationContext
                CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
                    withContext(NonCancellable) {
                        GoogleAuthHelper.clearCredentialState(appContext)
                        onPerformLogout()
                        if (hostActivity != null && !hostActivity.isFinishing && !hostActivity.isDestroyed) {
                            navigateToLogin(hostActivity)
                        } else if (context is Activity) {
                            navigateToLogin(context)
                        }
                    }
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }
}
