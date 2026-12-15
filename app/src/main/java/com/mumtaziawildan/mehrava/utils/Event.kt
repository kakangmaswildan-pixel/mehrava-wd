package com.mumtaziawildan.mehrava.utils

/**
 * Wrapper for data exposed via LiveData that represents a one-time event
 * (e.g., navigation, Snackbar/Toast messages) so configuration changes
 * do not re-trigger the action.
 */
open class Event<out T>(private val content: T) {

    var hasBeenHandled = false
        private set

    fun getContentIfNotHandled(): T? {
        return if (hasBeenHandled) {
            null
        } else {
            hasBeenHandled = true
            content
        }
    }

    fun peekContent(): T = content
}
