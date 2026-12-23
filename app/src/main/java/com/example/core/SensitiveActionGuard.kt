package com.example.core

/**
 * Deterministic client-side guard that enforces confirmation pauses on sensitive actions
 * (passwords, OTPs, payments, purchases, account deletions) regardless of LLM output.
 */
object SensitiveActionGuard {

    private val sensitiveNodeKeywords = listOf(
        "pay now", "buy now", "complete purchase", "place order", "confirm payment",
        "subscribe", "send money", "transfer money", "wire transfer", "checkout",
        "delete account", "remove account", "factory reset", "erase all", "wipe data",
        "allow all the time", "grant admin", "uninstall"
    )

    private val sensitiveInputHints = listOf(
        "password", "passcode", "pin", "otp", "verification code", "2fa",
        "cvv", "cvc", "card number", "credit card", "ssn", "social security",
        "bank account", "routing number"
    )

    fun sensitiveTapReason(nodeLabel: String, resourceId: String = ""): String? {
        val combined = "${nodeLabel.lowercase()} ${resourceId.lowercase()}"
        val matched = sensitiveNodeKeywords.firstOrNull { combined.contains(it) } ?: return null
        return "This action looks sensitive (\"$matched\"). Please review the screen and confirm before Ghostly proceeds."
    }

    fun sensitiveTypingReason(isPasswordField: Boolean, nodeLabel: String, resourceId: String = ""): String? {
        if (isPasswordField) {
            return "This is a password field. Please type your password directly for security, then tap Continue."
        }
        val combined = "${nodeLabel.lowercase()} ${resourceId.lowercase()}"
        val matched = sensitiveInputHints.firstOrNull { combined.contains(it) } ?: return null
        return "This field asks for sensitive info (\"$matched\"). Please enter it yourself, then tap Continue."
    }

    fun sanitizeNodeLabel(label: String, isPasswordField: Boolean): String {
        if (isPasswordField) return "[REDACTED PASSWORD FIELD]"
        return label.take(70)
    }
}
