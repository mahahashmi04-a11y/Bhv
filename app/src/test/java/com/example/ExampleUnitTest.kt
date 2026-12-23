package com.example

import com.example.core.SensitiveActionGuard
import com.example.core.WakeWordMatcher
import com.example.data.GhostlySettings
import com.example.data.WakeWordPreset
import com.example.network.AgentAction
import com.example.network.DualAiRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `default wake word is Hey Ghostly and matches aliases`() {
        val settings = GhostlySettings()
        assertEquals("Hey Ghostly", settings.activeWakePhrase)
        assertTrue(WakeWordMatcher.matches("Hey Ghostly open Spotify", settings.activeWakePhrase))
        assertTrue(WakeWordMatcher.matches("hey ghost lee", settings.activeWakePhrase))
        assertFalse(WakeWordMatcher.matches("what is the weather today", settings.activeWakePhrase))
    }

    @Test
    fun `switching wake word to Hey Jarvis works accurately`() {
        val settings = GhostlySettings(wakeWordPreset = WakeWordPreset.HEY_JARVIS)
        assertEquals("Hey Jarvis", settings.activeWakePhrase)
        assertTrue(WakeWordMatcher.matches("ok jarvis install telegram", settings.activeWakePhrase))
        assertEquals("install telegram", WakeWordMatcher.stripWakePhrase("Hey Jarvis, install telegram", settings.activeWakePhrase))
    }

    @Test
    fun `custom wake word falls back safely if blank`() {
        val settings = GhostlySettings(wakeWordPreset = WakeWordPreset.CUSTOM, customWakeWord = "   ")
        assertEquals("Hey Ghostly", settings.activeWakePhrase)
    }

    @Test
    fun `device task intent detector separates commands from questions`() {
        assertTrue(WakeWordMatcher.looksLikeDeviceTask("Go to Play Store and search Spotify"))
        assertTrue(WakeWordMatcher.looksLikeDeviceTask("Install Telegram"))
        assertFalse(WakeWordMatcher.looksLikeDeviceTask("What can you automate on my phone?"))
        assertFalse(WakeWordMatcher.looksLikeDeviceTask("How do I turn on Wi-Fi?"))
    }

    @Test
    fun `sensitive action guard protects passwords, payments, and deletions`() {
        assertNotNull(SensitiveActionGuard.sensitiveTypingReason(isPasswordField = true, nodeLabel = "Input"))
        assertNotNull(SensitiveActionGuard.sensitiveTypingReason(isPasswordField = false, nodeLabel = "Enter OTP code"))
        assertNull(SensitiveActionGuard.sensitiveTypingReason(isPasswordField = false, nodeLabel = "Search apps"))

        assertNotNull(SensitiveActionGuard.sensitiveTapReason("Pay Now"))
        assertNotNull(SensitiveActionGuard.sensitiveTapReason("Delete account"))
        assertNull(SensitiveActionGuard.sensitiveTapReason("Install"))
        assertEquals("[REDACTED PASSWORD FIELD]", SensitiveActionGuard.sanitizeNodeLabel("secret123", true))
    }
}
