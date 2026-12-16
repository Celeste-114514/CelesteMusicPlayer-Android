package com.celeste.musicplayer.lyrics

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FloatingLyricState(
    val primaryLine: String = "CelesteMusic",
    val secondaryLine: String = "",
    val isPlaying: Boolean = false,
)

object FloatingLyricsBus {
    private val _state = MutableStateFlow(FloatingLyricState())
    val state: StateFlow<FloatingLyricState> = _state.asStateFlow()

    fun update(primaryLine: String, secondaryLine: String, isPlaying: Boolean) {
        val current = _state.value
        if (current.primaryLine == primaryLine &&
            current.secondaryLine == secondaryLine &&
            current.isPlaying == isPlaying
        ) return
        _state.value = FloatingLyricState(primaryLine, secondaryLine, isPlaying)
    }
}

/**
 * Android system-overlay floating lyrics service corresponding to Windows CelesteMusicPlayer's Desktop Lyrics.
 * Supports vertical dragging, touch-through lock mode, and dual-line bilingual lyrics display.
 */
class FloatingLyricsService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var rootView: LinearLayout? = null
    private var primaryText: TextView? = null
    private var secondaryText: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isLocked = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        setupOverlayView()
        scope.launch {
            FloatingLyricsBus.state.collect { lyric ->
                primaryText?.text = lyric.primaryLine.ifBlank { "CelesteMusic" }
                if (lyric.secondaryLine.isNotBlank()) {
                    secondaryText?.visibility = View.VISIBLE
                    secondaryText?.text = lyric.secondaryLine
                } else {
                    secondaryText?.visibility = View.GONE
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_LOCK -> {
                isLocked = !isLocked
                updateWindowFlags()
            }
            ACTION_UPDATE_FONT -> {
                val sp = intent.getIntExtra(EXTRA_FONT_SP, 16).coerceIn(12, 28)
                primaryText?.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
                secondaryText?.setTextSize(TypedValue.COMPLEX_UNIT_SP, (sp - 3).coerceAtLeast(10).toFloat())
            }
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun setupOverlayView() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 140
        }
        layoutParams = params

        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#B8111316"))
            cornerRadius = 36f
            setStroke(2, Color.parseColor("#38FFFFFF"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = bg
            setPadding(36, 20, 36, 20)
        }

        val primary = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            text = FloatingLyricsBus.state.value.primaryLine
        }
        val secondary = TextView(this).apply {
            setTextColor(Color.parseColor("#B8DCE6FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            visibility = View.GONE
        }

        container.addView(primary)
        container.addView(secondary)

        var initialY = 0
        var initialTouchY = 0f
        container.setOnTouchListener { _, event ->
            if (isLocked) return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        rootView = container
        primaryText = primary
        secondaryText = secondary
        runCatching { wm.addView(container, params) }
    }

    private fun updateWindowFlags() {
        val params = layoutParams ?: return
        val view = rootView ?: return
        params.flags = if (isLocked) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { windowManager?.updateViewLayout(view, params) }
    }

    override fun onDestroy() {
        scope.cancel()
        rootView?.let { runCatching { windowManager?.removeView(it) } }
        rootView = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_LOCK = "com.celeste.musicplayer.FLOATING_LYRICS_LOCK"
        const val ACTION_UPDATE_FONT = "com.celeste.musicplayer.FLOATING_LYRICS_FONT"
        const val ACTION_STOP = "com.celeste.musicplayer.FLOATING_LYRICS_STOP"
        const val EXTRA_FONT_SP = "font_sp"

        fun start(context: Context, fontSp: Int = 16) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingLyricsService::class.java).apply {
                action = ACTION_UPDATE_FONT
                putExtra(EXTRA_FONT_SP, fontSp)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingLyricsService::class.java))
        }
    }
}
