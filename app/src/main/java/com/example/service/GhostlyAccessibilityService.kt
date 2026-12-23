package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.core.GhostlyRuntimeBus
import com.example.core.SensitiveActionGuard
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

data class IndexedUiNode(
    val id: Int,
    val label: String,
    val className: String,
    val resourceId: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val isScrollable: Boolean,
    val isPassword: Boolean,
    val bounds: Rect,
    val nodeInfo: AccessibilityNodeInfo
)

data class ScreenSnapshot(
    val packageName: String,
    val nodes: List<IndexedUiNode>,
    val serializedTree: String
)

class GhostlyAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: GhostlyAccessibilityService? = null
            private set
    }

    @Volatile
    private var currentNodes: List<IndexedUiNode> = emptyList()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        GhostlyRuntimeBus.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank() && pkg != packageName) {
            GhostlyRuntimeBus.updateAgent { state ->
                if (state.activePackage != pkg) state.copy(activePackage = pkg) else state
            }
        }
    }

    override fun onInterrupt() {
        // No-op; gestures handle interruption cleanly.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        currentNodes = emptyList()
        GhostlyRuntimeBus.setAccessibilityConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        currentNodes = emptyList()
        GhostlyRuntimeBus.setAccessibilityConnected(false)
    }

    fun captureScreenSnapshot(maxNodes: Int = 65): ScreenSnapshot {
        val root = runCatching { rootInActiveWindow }.getOrNull()
            ?: return ScreenSnapshot("", emptyList(), "")
        val pkg = runCatching { root.packageName?.toString().orEmpty() }.getOrDefault("")
        val collected = mutableListOf<IndexedUiNode>()

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 22 || collected.size >= maxNodes) return
            val nodePkg = runCatching { node.packageName?.toString().orEmpty() }.getOrDefault("")
            if (nodePkg == packageName && pkg != packageName) return

            val rect = Rect()
            val gotBounds = runCatching { node.getBoundsInScreen(rect); true }.getOrDefault(false)
            if (!gotBounds) return

            val isPassword = runCatching { node.isPassword }.getOrDefault(false)
            val text = runCatching { node.text?.toString()?.trim().orEmpty() }.getOrDefault("")
            val desc = runCatching { node.contentDescription?.toString()?.trim().orEmpty() }.getOrDefault("")
            val rawLabel = when {
                isPassword -> ""
                text.isNotEmpty() && desc.isNotEmpty() && text != desc -> "$text ($desc)"
                text.isNotEmpty() -> text
                desc.isNotEmpty() -> desc
                else -> ""
            }
            val label = SensitiveActionGuard.sanitizeNodeLabel(rawLabel, isPassword)
            val resId = runCatching { node.viewIdResourceName?.substringAfterLast("/")?.take(36).orEmpty() }.getOrDefault("")
            val cls = runCatching { node.className?.toString()?.substringAfterLast(".").orEmpty() }.getOrDefault("")
            val clickable = runCatching { node.isClickable }.getOrDefault(false)
            val editable = runCatching { node.isEditable }.getOrDefault(false)
            val scrollable = runCatching { node.isScrollable }.getOrDefault(false)

            val interesting = (clickable || editable || scrollable || label.isNotEmpty()) &&
                rect.width() > 0 && rect.height() > 0

            if (interesting && (label.isNotEmpty() || editable || scrollable || resId.isNotEmpty())) {
                collected.add(
                    IndexedUiNode(
                        id = collected.size,
                        label = label,
                        className = cls,
                        resourceId = resId,
                        isClickable = clickable,
                        isEditable = editable,
                        isScrollable = scrollable,
                        isPassword = isPassword,
                        bounds = rect,
                        nodeInfo = node
                    )
                )
            }

            val count = runCatching { node.childCount }.getOrDefault(0)
            for (i in 0 until count) {
                val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
                traverse(child, depth + 1)
            }
        }

        traverse(root, 0)
        currentNodes = collected

        val serialized = buildString {
            for (n in collected) {
                val flags = buildList {
                    if (n.isClickable) add("click")
                    if (n.isEditable) add("edit")
                    if (n.isScrollable) add("scroll")
                    if (n.isPassword) add("password")
                }.joinToString(",")
                val cx = n.bounds.centerX()
                val cy = n.bounds.centerY()
                append("[${n.id}] ${n.className}")
                if (flags.isNotEmpty()) append(" ($flags)")
                if (n.label.isNotEmpty()) append(" \"${n.label.replace('\n', ' ')}\"")
                if (n.resourceId.isNotEmpty()) append(" id=${n.resourceId}")
                appendLine(" @($cx,$cy)")
            }
        }
        return ScreenSnapshot(packageName = pkg, nodes = collected, serializedTree = serialized)
    }

    suspend fun captureScreenshotJpeg(): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return suspendCancellableCoroutine { cont ->
            runCatching {
                takeScreenshot(
                    Display.DEFAULT_DISPLAY,
                    mainExecutor,
                    object : TakeScreenshotCallback {
                        override fun onSuccess(screenshot: ScreenshotResult) {
                            val bytes = runCatching {
                                val hw = Bitmap.wrapHardwareBuffer(
                                    screenshot.hardwareBuffer,
                                    screenshot.colorSpace
                                )
                                val software = hw?.copy(Bitmap.Config.ARGB_8888, false)
                                screenshot.hardwareBuffer.close()
                                if (software == null) return@runCatching null
                                val scaledWidth = 540
                                val scaledHeight = (software.height.toFloat() / software.width * scaledWidth)
                                    .toInt().coerceAtLeast(1)
                                val scaled = Bitmap.createScaledBitmap(software, scaledWidth, scaledHeight, true)
                                val out = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                                software.recycle()
                                if (scaled !== software) scaled.recycle()
                                out.toByteArray()
                            }.getOrNull()
                            if (cont.isActive) cont.resume(bytes)
                        }

                        override fun onFailure(errorCode: Int) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                )
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun clickNode(nodeId: Int): Boolean {
        val target = currentNodes.firstOrNull { it.id == nodeId } ?: return false
        var node: AccessibilityNodeInfo? = target.nodeInfo
        var depth = 0
        while (node != null && depth < 5) {
            val clicked = runCatching {
                node.refresh()
                node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }.getOrDefault(false)
            if (clicked) return true
            node = runCatching { node.parent }.getOrNull()
            depth++
        }
        return tapAt(target.bounds.centerX().toFloat(), target.bounds.centerY().toFloat())
    }

    fun typeText(nodeId: Int?, text: String, submit: Boolean): Boolean {
        val target = if (nodeId != null) {
            currentNodes.firstOrNull { it.id == nodeId }
        } else {
            currentNodes.firstOrNull { it.isEditable }
        } ?: return false
        if (target.isPassword) return false // Hard block password injection

        val targetNode = target.nodeInfo
        return runCatching {
            targetNode.refresh()
            targetNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            targetNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }
            val typed = targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (submit && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                targetNode.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
            typed
        }.getOrDefault(false)
    }

    fun tapAt(x: Float, y: Float): Boolean {
        val metrics = resources.displayMetrics
        val safeX = x.coerceIn(1f, (metrics.widthPixels - 1).coerceAtLeast(1).toFloat())
        val safeY = y.coerceIn(1f, (metrics.heightPixels - 1).coerceAtLeast(1).toFloat())
        val path = Path().apply { moveTo(safeX, safeY) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 90)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    fun scroll(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        val (sx, sy, ex, ey) = when (direction.lowercase()) {
            "up" -> listOf(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.78f)
            "left" -> listOf(w * 0.20f, h * 0.5f, w * 0.85f, h * 0.5f)
            "right" -> listOf(w * 0.85f, h * 0.5f, w * 0.20f, h * 0.5f)
            else -> listOf(w * 0.5f, h * 0.78f, w * 0.5f, h * 0.28f)
        }
        val path = Path().apply {
            moveTo(sx, sy)
            lineTo(ex, ey)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 320)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    fun executeGlobal(name: String): Boolean {
        val actionId = when (name.uppercase()) {
            "HOME" -> GLOBAL_ACTION_HOME
            "BACK" -> GLOBAL_ACTION_BACK
            "RECENTS" -> GLOBAL_ACTION_RECENTS
            "NOTIFICATIONS" -> GLOBAL_ACTION_NOTIFICATIONS
            "QUICK_SETTINGS" -> GLOBAL_ACTION_QUICK_SETTINGS
            else -> return false
        }
        return runCatching { performGlobalAction(actionId) }.getOrDefault(false)
    }

    fun openPlayStoreSearch(query: String): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) return openApp("com.android.vending")
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=${Uri.encode(clean)}&c=apps"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            startActivity(marketIntent)
            true
        }.getOrElse {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/search?q=${Uri.encode(clean)}&c=apps")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching {
                startActivity(webIntent)
                true
            }.getOrDefault(false)
        }
    }

    fun openApp(target: String): Boolean {
        val clean = target.trim()
        if (clean.isEmpty()) return false
        val lower = clean.lowercase()

        // Direct Android System Settings shortcuts
        val settingsAction = when {
            lower == "wifi" || lower == "wi-fi" || lower.contains("wifi settings") -> Settings.ACTION_WIFI_SETTINGS
            lower == "bluetooth" || lower.contains("bluetooth settings") -> Settings.ACTION_BLUETOOTH_SETTINGS
            lower == "display" || lower.contains("display settings") -> Settings.ACTION_DISPLAY_SETTINGS
            lower == "sound" || lower.contains("sound settings") -> Settings.ACTION_SOUND_SETTINGS
            lower == "battery" || lower.contains("battery settings") -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            lower.contains("location") -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            lower.contains("accessibility") -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            lower == "apps" || lower.contains("app settings") -> Settings.ACTION_APPLICATION_SETTINGS
            lower == "settings" || lower == "android settings" -> Settings.ACTION_SETTINGS
            else -> null
        }
        if (settingsAction != null) {
            return runCatching {
                startActivity(Intent(settingsAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }

        if (lower == "play store" || lower == "google play" || clean == "com.android.vending") {
            val intent = packageManager.getLaunchIntentForPackage("com.android.vending")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                return runCatching { startActivity(intent); true }.getOrDefault(false)
            }
        }

        packageManager.getLaunchIntentForPackage(clean)?.let {
            return runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = runCatching {
            packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())
        val match = apps.firstOrNull {
            it.loadLabel(packageManager).toString().equals(clean, ignoreCase = true)
        } ?: apps.firstOrNull {
            it.loadLabel(packageManager).toString().contains(clean, ignoreCase = true)
        }
        return match?.activityInfo?.packageName?.let { pkg ->
            packageManager.getLaunchIntentForPackage(pkg)?.let {
                runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
            }
        } ?: false
    }
}
