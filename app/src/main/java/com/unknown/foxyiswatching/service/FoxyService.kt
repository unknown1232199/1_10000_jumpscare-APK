package com.unknown.foxyiswatching.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import com.unknown.foxyiswatching.ChanceParser
import com.unknown.foxyiswatching.R
import com.unknown.foxyiswatching.overlay.FoxyAnimationView
import kotlin.random.Random

class FoxyService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var overlay: FoxyAnimationView? = null
    private var player: MediaPlayer? = null
    private var lastScareAt = 0L
    private var overlayTimeout: Runnable? = null
    private val checkTask = object : Runnable {
        override fun run() { checkChance(); handler.postDelayed(this, 1_000L) }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        handler.post(checkTask)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TEST) showJumpscare()
        return START_STICKY
    }

    private fun checkChance() {
        if (!Settings.canDrawOverlays(this)) return
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!power.isInteractive || keyguard.isKeyguardLocked || overlay != null) return
        val prefs = getSharedPreferences("foxy_settings", MODE_PRIVATE)
        val chance = ChanceParser.parse(prefs.getString("chance", "1/10000") ?: "1/10000")
        if (Random.nextDouble() < chance) showJumpscare()
    }

    private fun showJumpscare() {
        if (overlay != null || !Settings.canDrawOverlays(this)) return
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!power.isInteractive || keyguard.isKeyguardLocked) return
        val now = System.currentTimeMillis()
        if (now - lastScareAt < 5_000L) return
        lastScareAt = now
        val volume = getSharedPreferences("foxy_settings", MODE_PRIVATE)
            .getFloat("volume", 0.65f).coerceIn(0f, 1f)
        try {
            val view = FoxyAnimationView(this)
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                // Keep Foxy's artwork fully opaque while preserving transparent pixels in the animation.
                // Android 12+ may block pass-through touches for untrusted overlays above 0.8 opacity.
                alpha = 1.0f
            }
            wm.addView(view, params)
            overlay = view

            player?.release()
            player = MediaPlayer.create(this, R.raw.jumpscare)?.apply {
                setVolume(volume, volume)
                setOnCompletionListener {
                    it.release()
                    if (player === it) player = null
                }
                setOnErrorListener { mediaPlayer, _, _ ->
                    mediaPlayer.release()
                    if (player === mediaPlayer) player = null
                    true
                }
                start()
            }

            val timeout = Runnable { dismissOverlay() }
            overlayTimeout = timeout
            handler.postDelayed(timeout, view.durationMs)
        } catch (_: Exception) {
            player?.release()
            player = null
            dismissOverlay()
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Foxy is watching",
                NotificationManager.IMPORTANCE_LOW).apply {
                description = "Servicio activo de jumpscares aleatorios"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = Notification.Builder(this, CHANNEL_ID)
        return builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Foxy is watching")
            .setContentText("Foxy puede aparecer en cualquier momento.")
            .setOngoing(true).build()
    }

    private fun dismissOverlay() {
        overlayTimeout?.let(handler::removeCallbacks)
        overlayTimeout = null
        val current = overlay ?: return
        try {
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            if (current.isAttachedToWindow) wm.removeView(current)
        } catch (_: Exception) {
        } finally {
            if (overlay === current) overlay = null
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkTask)
        dismissOverlay()
        player?.release()
        player = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TEST = "com.unknown.foxyiswatching.TEST"
        private const val CHANNEL_ID = "foxy_watch_service"
        private const val NOTIFICATION_ID = 4102
    }
}
