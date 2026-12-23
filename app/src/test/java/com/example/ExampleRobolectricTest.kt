package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.PermissionHelper
import com.example.network.AgentAction
import com.example.network.DualAiRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Ghostly branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Ghostly", context.getString(R.string.app_name))
    }

    @Test
    fun `permission snapshot reports cleanly on fresh install`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val snap = PermissionHelper.snapshot(context)
        assertEquals(5, snap.totalCount)
        assertFalse(snap.hasAccessibility)
    }

    @Test
    fun `dual ai router parses markdown-wrapped agent JSON actions`() {
        val router = DualAiRouter()
        val raw = """
            ```json
            {"thought":"Search Play Store","action":"play_store_search","query":"Spotify"}
            ```
        """.trimIndent()
        val decision = router.parseDecision(raw, "Groq")
        assertNotNull(decision)
        assertTrue(decision!!.action is AgentAction.PlayStoreSearch)
        assertEquals("Spotify", (decision.action as AgentAction.PlayStoreSearch).query)
        assertEquals("Groq", decision.provider)
    }
}
