package com.example.core

/**
 * Pure Kotlin matcher for wake phrases, trailing command extraction,
 * and deciding whether a spoken/typed request should launch the autonomous Device Agent.
 */
object WakeWordMatcher {

    private val deviceTaskPrefixes = listOf(
        "play store", "install ", "download ", "sign up", "open ", "go to ",
        "click ", "tap ", "scroll ", "turn on ", "turn off ", "search for ",
        "launch ", "navigate to ", "uninstall ", "check battery", "wifi settings",
        "bluetooth settings", "display settings"
    )

    fun normalize(input: String): String {
        return input.lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun matches(heardText: String, targetWakePhrase: String): Boolean {
        val norm = normalize(heardText)
        if (norm.isEmpty()) return false
        val target = normalize(targetWakePhrase).ifEmpty { "hey ghostly" }
        if (norm.contains(target)) return true

        return when {
            target.contains("ghostly") -> listOf(
                "hey ghostly", "hi ghostly", "ok ghostly", "a ghostly", "hey ghost lee", "hey ghost", "ghost lee"
            ).any { norm.contains(it) }

            target.contains("jarvis") -> listOf(
                "hey jarvis", "hi jarvis", "ok jarvis", "a jarvis", "hey jar vis", "jarvis"
            ).any { norm.contains(it) }

            else -> false
        }
    }

    fun stripWakePhrase(heardText: String, targetWakePhrase: String): String {
        val lower = heardText.lowercase()
        val target = targetWakePhrase.trim().lowercase()
        val candidates = buildList {
            if (target.isNotEmpty()) add(target)
            addAll(listOf("hey ghostly", "hi ghostly", "hey ghost lee", "hey jarvis", "hi jarvis", "ghostly", "jarvis"))
        }
        for (phrase in candidates) {
            val idx = lower.indexOf(phrase)
            if (idx != -1) {
                val after = heardText.substring((idx + phrase.length).coerceAtMost(heardText.length))
                return after.trim(' ', ',', '.', '!', '?')
            }
        }
        return ""
    }

    fun looksLikeDeviceTask(command: String): Boolean {
        val norm = normalize(command)
        if (norm.isEmpty()) return false
        // Questions asking about capabilities shouldn't launch the agent
        if (norm.startsWith("what ") || norm.startsWith("how ") || norm.startsWith("why ") || norm.startsWith("who ")) {
            return false
        }
        return deviceTaskPrefixes.any { norm.contains(it.trim()) }
    }
}
