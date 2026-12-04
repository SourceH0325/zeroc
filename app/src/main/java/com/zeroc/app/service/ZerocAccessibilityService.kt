package com.zeroc.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.zeroc.app.data.SettingsRepository
import com.zeroc.app.data.ZerocSettings
import com.zeroc.app.event.ControlMode
import com.zeroc.app.event.GestureCommand
import com.zeroc.app.event.GestureEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ZerocAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private lateinit var settingsRepository: SettingsRepository

    @Volatile
    private var currentSettings: ZerocSettings = ZerocSettings()

    @Volatile
    private var currentForegroundPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        GestureEventBus.setAccessibilityConnected(true)

        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope

        settingsRepository = SettingsRepository(applicationContext)
        scope.launch {
            settingsRepository.settingsFlow.collect { updated ->
                currentSettings = updated
            }
        }

        scope.launch {
            GestureEventBus.events.collect { command ->
                handleCommand(command)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Strictly reads foreground package name only (no window content / text access).
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (isIgnoredOverlayPackage(pkg)) return

        currentForegroundPackage = pkg
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        GestureEventBus.setAccessibilityConnected(false)
        serviceScope?.cancel()
        serviceScope = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        GestureEventBus.setAccessibilityConnected(false)
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    private fun handleCommand(command: GestureCommand) {
        val foregroundPkg = currentForegroundPackage

        // Inside zeroc itself: allow mode toggle testing, skip screen swipes/taps so UI isn't scrolled
        if (foregroundPkg == packageName) {
            if (command == GestureCommand.TOGGLE_MODE) {
                toggleControlMode()
            }
            return
        }

        if (!isGestureAllowedForCurrentApp(foregroundPkg)) {
            return
        }

        val mode = currentSettings.controlMode
        when (command) {
            GestureCommand.NEXT_SHORT -> {
                if (mode == ControlMode.VIDEO) {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                } else {
                    performSwipeForCommand(command)
                }
            }
            GestureCommand.PREVIOUS_SHORT -> {
                if (mode == ControlMode.VIDEO) {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                } else {
                    performSwipeForCommand(command)
                }
            }
            GestureCommand.PLAY_PAUSE -> {
                if (mode == ControlMode.VIDEO) {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                } else {
                    performCenterTap()
                }
            }
            GestureCommand.VOLUME_UP -> adjustMediaVolume(AudioManager.ADJUST_RAISE)
            GestureCommand.VOLUME_DOWN -> adjustMediaVolume(AudioManager.ADJUST_LOWER)
            GestureCommand.TOGGLE_MODE -> toggleControlMode()
        }
    }

    private fun isGestureAllowedForCurrentApp(foregroundPkg: String?): Boolean {
        // Strictly allow ONLY apps explicitly selected by the user.
        return foregroundPkg != null && foregroundPkg in currentSettings.allowedPackages
    }

    private fun isIgnoredOverlayPackage(pkg: String): Boolean {
        return pkg == "com.android.systemui" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("honeyboard", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true)
    }

    private fun toggleControlMode() {
        val nextMode = if (currentSettings.controlMode == ControlMode.SHORTS) {
            ControlMode.VIDEO
        } else {
            ControlMode.SHORTS
        }
        currentSettings = currentSettings.copy(controlMode = nextMode)
        serviceScope?.launch {
            if (::settingsRepository.isInitialized) {
                settingsRepository.updateControlMode(nextMode)
            }
        }
        showModeChangedNotification(nextMode)
        Toast.makeText(
            applicationContext,
            "zeroc · ${nextMode.label} 모드로 변경됨",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun showModeChangedNotification(mode: ControlMode) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                MODE_ALERT_CHANNEL_ID,
                "zeroc 모드 전환 알림",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "제스처로 쇼츠/일반 영상 모드 전환 시 상단 배너 알림"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, MODE_ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("zeroc · ${mode.label} 모드로 전환됨")
            .setContentText(mode.description)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setTimeoutAfter(MODE_ALERT_TIMEOUT_MS)
            .setSilent(true)
            .build()

        try {
            manager.notify(MODE_ALERT_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignore if POST_NOTIFICATIONS permission is not granted
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val audioManager = getSystemService(AudioManager::class.java) ?: return
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun performCenterTap() {
        val (screenWidth, screenHeight) = getScreenSize()
        if (screenWidth <= 0 || screenHeight <= 0) return

        val centerX = screenWidth * 0.50f
        val centerY = screenHeight * 0.50f

        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(centerX, centerY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, TAP_DURATION_MS)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun adjustMediaVolume(direction: Int) {
        val audioManager = getSystemService(AudioManager::class.java) ?: return
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun performSwipeForCommand(command: GestureCommand) {
        val (screenWidth, screenHeight) = getScreenSize()
        if (screenWidth <= 0 || screenHeight <= 0) return

        val centerX = screenWidth * 0.50f
        val topY = screenHeight * 0.25f
        val bottomY = screenHeight * 0.75f

        val path = Path().apply {
            when (command) {
                GestureCommand.NEXT_SHORT -> {
                    // Bottom (75%) -> Top (25%)
                    moveTo(centerX, bottomY)
                    lineTo(centerX, topY)
                }
                GestureCommand.PREVIOUS_SHORT -> {
                    // Top (25%) -> Bottom (75%)
                    moveTo(centerX, topY)
                    lineTo(centerX, bottomY)
                }
                else -> return
            }
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, SWIPE_DURATION_MS)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = getSystemService(WindowManager::class.java)
            val bounds = wm.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
    }

    companion object {
        private const val SWIPE_DURATION_MS = 200L
        private const val TAP_DURATION_MS = 50L
        private const val MODE_ALERT_CHANNEL_ID = "zeroc_mode_switch_alert_channel"
        private const val MODE_ALERT_NOTIFICATION_ID = 1002
        private const val MODE_ALERT_TIMEOUT_MS = 2800L

        fun isServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, ZerocAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            return enabledServices.split(':')
                .mapNotNull { ComponentName.unflattenFromString(it) }
                .any { it == expectedComponent }
        }
    }
}
