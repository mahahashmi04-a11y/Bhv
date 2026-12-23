package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.GhostlyApplication
import com.example.MainActivity
import com.example.R
import com.example.core.AgentRunStatus
import com.example.core.GhostlyRuntimeBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Gemini-style floating assistant popup anchored at the bottom-right of the screen
 * over other apps via WindowManager + SYSTEM_ALERT_WINDOW. Supports dragging, collapsing,
 * quick voice commands, live agent monitoring, and inline confirmation for sensitive steps.
 */
class GhostlyOverlayService : Service() {

    companion object {
        const val ACTION_SHOW_COLLAPSED = "com.example.overlay.SHOW_COLLAPSED"
        const val ACTION_SHOW_EXPANDED = "com.example.overlay.SHOW_EXPANDED"
        const val ACTION_HIDE = "com.example.overlay.HIDE"
        private const val NOTIFICATION_ID = 1002

        fun showCollapsed(context: Context) = send(context, ACTION_SHOW_COLLAPSED)
        fun showExpanded(context: Context) = send(context, ACTION_SHOW_EXPANDED)
        fun hide(context: Context) {
            runCatching {
                context.stopService(Intent(context, GhostlyOverlayService::class.java))
            }
            GhostlyRuntimeBus.updateAssistant {
                it.copy(isOverlayServiceActive = false, isPopupVisible = false)
            }
        }

        private fun send(context: Context, action: String) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, GhostlyOverlayService::class.java).setAction(action)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }

    private lateinit var windowManager: WindowManager
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpanded = true
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var titleText: TextView? = null
    private var statusText: TextView? = null
    private var bodyText: TextView? = null
    private var continueBtn: TextView? = null
    private var stopAgentBtn: TextView? = null
    private var cardContainer: LinearLayout? = null
    private var orbPill: FrameLayout? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        startForegroundSafely()
        buildOverlayView()
        observeRuntimeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_HIDE -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_COLLAPSED -> {
                if (rootView == null) buildOverlayView()
                isExpanded = false
                applyExpandedState()
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(isOverlayServiceActive = true, isPopupVisible = true, isPopupExpanded = false)
                }
            }
            else -> {
                if (rootView == null) buildOverlayView()
                isExpanded = true
                applyExpandedState()
                GhostlyRuntimeBus.updateAssistant {
                    it.copy(isOverlayServiceActive = true, isPopupVisible = true, isPopupExpanded = true)
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafely() {
        val notif = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val hideIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, GhostlyOverlayService::class.java).setAction(ACTION_HIDE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, GhostlyApplication.CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_stat_ghostly)
            .setContentTitle("Ghostly floating popup active")
            .setContentText("Anchored at bottom-right over your screen")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Close", hideIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun buildOverlayView() {
        if (!Settings.canDrawOverlays(this) || rootView != null) return

        val wrapper = FrameLayout(this)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24).toFloat()
                colors = intArrayOf(Color.parseColor("#F20C1220"), Color.parseColor("#F4131B2E"))
                setStroke(dp(1), Color.parseColor("#B029E3D8"))
            }
            elevation = dp(12).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val orbIcon = ImageView(this).apply {
            setImageResource(R.drawable.img_ghostly_orb)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.parseColor("#FF29E3D8"))
            }
            clipToOutline = true
        }
        header.addView(orbIcon, LinearLayout.LayoutParams(dp(34), dp(34)))

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
        }
        val title = TextView(this).apply {
            text = "Ghostly"
            setTextColor(Color.parseColor("#EAF2FF"))
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        val status = TextView(this).apply {
            text = "Ready"
            setTextColor(Color.parseColor("#29E3D8"))
            textSize = 11f
        }
        titleCol.addView(title)
        titleCol.addView(status)
        header.addView(titleCol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val minimizeBtn = TextView(this).apply {
            text = "–"
            contentDescription = "Minimize popup"
            setTextColor(Color.parseColor("#9FB0CA"))
            textSize = 22f
            gravity = Gravity.CENTER
            setOnClickListener {
                isExpanded = false
                applyExpandedState()
                GhostlyRuntimeBus.updateAssistant { it.copy(isPopupExpanded = false) }
            }
        }
        header.addView(minimizeBtn, LinearLayout.LayoutParams(dp(48), dp(48)))

        val closeBtn = TextView(this).apply {
            text = "×"
            contentDescription = "Close popup"
            setTextColor(Color.parseColor("#9FB0CA"))
            textSize = 22f
            gravity = Gravity.CENTER
            setOnClickListener { stopSelf() }
        }
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(48), dp(48)))

        card.addView(header)

        val body = TextView(this).apply {
            text = "Tap Speak or say your wake word to command Ghostly."
            setTextColor(Color.parseColor("#CBD6E8"))
            textSize = 12.5f
            maxLines = 4
            setPadding(0, dp(6), 0, dp(12))
        }
        card.addView(body)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val micBtn = makeChipButton("Speak", "#0B3A3D", "#29E3D8") {
            WakeWordService.listenForCommandNow(this)
        }
        actions.addView(micBtn, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) })

        val openBtn = makeChipButton("Open", "#231D54", "#D2CBFF") {
            runCatching {
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        actions.addView(openBtn, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(6) })

        val contBtn = makeChipButton("Continue", "#3E2908", "#FFB84D") {
            (application as GhostlyApplication).agentController.submitUserConfirmation("Confirmed via floating popup")
        }.apply { visibility = View.GONE }
        actions.addView(contBtn, LinearLayout.LayoutParams(0, dp(48), 1.2f).apply { marginEnd = dp(6) })

        val stopBtn = makeChipButton("Stop", "#421220", "#FF5E7E") {
            (application as GhostlyApplication).agentController.stopTask()
        }.apply { visibility = View.GONE }
        actions.addView(stopBtn, LinearLayout.LayoutParams(0, dp(48), 0.9f))

        card.addView(actions)

        val pill = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(Color.parseColor("#FF29E3D8"), Color.parseColor("#FF7C6BFF"))
                setStroke(dp(2), Color.parseColor("#CCFFFFFF"))
            }
            elevation = dp(12).toFloat()
            val img = ImageView(context).apply {
                setImageResource(R.drawable.img_ghostly_orb)
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL }
            }
            addView(img, FrameLayout.LayoutParams(dp(50), dp(50), Gravity.CENTER))
        }

        wrapper.addView(card, FrameLayout.LayoutParams(dp(310), FrameLayout.LayoutParams.WRAP_CONTENT))
        wrapper.addView(pill, FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM or Gravity.END))

        cardContainer = card
        orbPill = pill
        titleText = title
        statusText = status
        bodyText = body
        continueBtn = contBtn
        stopAgentBtn = stopBtn
        rootView = wrapper

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = dp(14)
            y = dp(34)
        }
        layoutParams = params

        // Smooth drag-to-reposition on both the collapsed orb and expanded header
        attachDragListener(pill, params, onTap = {
            isExpanded = true
            applyExpandedState()
            GhostlyRuntimeBus.updateAssistant { it.copy(isPopupExpanded = true) }
        })
        attachDragListener(titleCol, params, onTap = null)

        runCatching { windowManager.addView(wrapper, params) }
        applyExpandedState()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachDragListener(target: View, params: WindowManager.LayoutParams, onTap: (() -> Unit)?) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        target.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (touchY - event.rawY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    if (moved) {
                        params.x = (initialX + dx).coerceAtLeast(dp(6))
                        params.y = (initialY + dy).coerceAtLeast(dp(18))
                        rootView?.let { runCatching { windowManager.updateViewLayout(it, params) } }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    private fun makeChipButton(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor(bgHex))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun applyExpandedState() {
        cardContainer?.visibility = if (isExpanded) View.VISIBLE else View.GONE
        orbPill?.visibility = if (isExpanded) View.GONE else View.VISIBLE
    }

    private fun observeRuntimeState() {
        serviceScope.launch {
            combine(GhostlyRuntimeBus.assistant, GhostlyRuntimeBus.agent) { assistant, agent ->
                assistant to agent
            }.collect { (assistant, agent) ->
                val isWaiting = agent.status == AgentRunStatus.WAITING_USER
                val isAgentActive = agent.status == AgentRunStatus.RUNNING ||
                    agent.status == AgentRunStatus.PAUSED ||
                    isWaiting

                if (isAgentActive) {
                    statusText?.text = if (isWaiting) {
                        "Needs confirmation • Step ${agent.currentStep}"
                    } else {
                        "Step ${agent.currentStep}/${agent.maxSteps} • ${agent.activeProvider.ifBlank { "Agent" }}"
                    }
                    statusText?.setTextColor(Color.parseColor(if (isWaiting) "#FFB84D" else "#32E696"))
                    bodyText?.text = agent.userPromptQuestion ?: "${agent.lastAction}\n${agent.lastThought}"
                    continueBtn?.visibility = if (isWaiting) View.VISIBLE else View.GONE
                    stopAgentBtn?.visibility = View.VISIBLE
                } else {
                    statusText?.setTextColor(Color.parseColor("#29E3D8"))
                    statusText?.text = when {
                        assistant.isCommandListening -> "Listening to you…"
                        assistant.isSpeaking -> "Speaking…"
                        assistant.isThinking -> "Thinking…"
                        assistant.latestProvider.isNotBlank() -> assistant.latestProvider
                        else -> assistant.statusLine
                    }
                    bodyText?.text = when {
                        assistant.isCommandListening && assistant.partialTranscript.isNotBlank() ->
                            "\"${assistant.partialTranscript}\""
                        assistant.latestReply.isNotBlank() -> assistant.latestReply
                        else -> "Say your wake word or tap Speak to command Ghostly."
                    }
                    continueBtn?.visibility = View.GONE
                    stopAgentBtn?.visibility = View.GONE
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        rootView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        rootView = null
        GhostlyRuntimeBus.updateAssistant {
            it.copy(isOverlayServiceActive = false, isPopupVisible = false)
        }
        super.onDestroy()
    }
}
