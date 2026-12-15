package com.medicineapp.util

import android.util.Patterns

data class PasswordRules(
    val length: Boolean,
    val upper: Boolean,
    val lower: Boolean,
    val special: Boolean
) {
    val isValid get() = length && upper && lower && special
}

object Validators {
    fun isEmail(value: String) = Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()
    fun passwordRules(value: String) = PasswordRules(
        length  = value.length >= 8,
        upper   = value.any { it.isUpperCase() },
        lower   = value.any { it.isLowerCase() },
        special = value.any { !it.isLetterOrDigit() }
    )
    fun isPassword(value: String) = passwordRules(value).isValid
    /** Optional field: empty is fine, otherwise 7–15 digits (spaces, +, - allowed). */
    fun isPhoneOrEmpty(value: String): Boolean {
        val digits = value.filter { it.isDigit() }
        return value.isBlank() || digits.length in 7..15
    }
    fun isServerUrl(value: String) =
        (value.startsWith("http://") || value.startsWith("https://")) &&
            Patterns.WEB_URL.matcher(value.trim()).matches()
}
