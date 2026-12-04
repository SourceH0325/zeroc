package com.zeroc.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.zeroc.app.MainActivity
import com.zeroc.app.data.SettingsRepository
import com.zeroc.app.data.ZerocSettings
import com.zeroc.app.event.CameraServiceState
import com.zeroc.app.event.GestureEventBus
import com.zeroc.app.event.HandPose
import com.zeroc.app.ml.HandGestureAnalyzer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraGestureService : LifecycleService() {

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var cameraExecutor: ExecutorService

    private var cameraProvider: ProcessCameraProvider? = null
    private var handGestureAnalyzer: HandGestureAnalyzer? = null

    @Volatile
    private var currentSettings: ZerocSettings = ZerocSettings()

    private var autoStopJob: Job? = null
    private var isPaused: Boolean = false
    private var remainingSeconds: Int = 0
    private var isScreenOffReceiverRegistered: Boolean = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                stopServiceCleanly()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        cameraExecutor = Executors.newSingleThreadExecutor()
        createNotificationChannel()
        registerScreenOffReceiver()

        lifecycleScope.launch {
            settingsRepository.settingsFlow.collect { updated ->
                val modeChanged = updated.controlMode != currentSettings.controlMode
                currentSettings = updated
                if (modeChanged && GestureEventBus.serviceState.value.isRunning) {
                    updateNotification()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            ACTION_PAUSE -> handlePause()
            ACTION_RESUME -> handleResume()
            ACTION_STOP -> stopServiceCleanly()
            ACTION_START, null -> handleStart()
        }

        return START_NOT_STICKY
    }

    private fun handleStart() {
        isPaused = false
        val initialSeconds = if (currentSettings.autoStopMinutes == ZerocSettings.UNLIMITED_AUTO_STOP_MINUTES) {
            UNLIMITED_SECONDS
        } else {
            currentSettings.autoStopMinutes * 60
        }
        remainingSeconds = initialSeconds

        startForegroundWithCameraType(buildNotification(paused = false, remainingSec = remainingSeconds))

        GestureEventBus.updateServiceState {
            CameraServiceState(
                isRunning = true,
                isPaused = false,
                remainingSeconds = remainingSeconds,
                isHandDetected = false,
                lastError = null
            )
        }

        lifecycleScope.launch {
            val latest = settingsRepository.settingsFlow.first()
            currentSettings = latest
            remainingSeconds = if (latest.autoStopMinutes == ZerocSettings.UNLIMITED_AUTO_STOP_MINUTES) {
                UNLIMITED_SECONDS
            } else {
                latest.autoStopMinutes * 60
            }
            GestureEventBus.updateServiceState { it.copy(remainingSeconds = remainingSeconds) }
            updateNotification()
            startCameraAnalysis()
            startAutoStopTimer()
        }
    }

    private fun handlePause() {
        if (isPaused) return
        isPaused = true
        unbindCamera()

        GestureEventBus.updateServiceState {
            it.copy(isPaused = true, isHandDetected = false, detectedPose = HandPose.NONE)
        }
        updateNotification()
    }

    private fun handleResume() {
        if (!isPaused) return
        isPaused = false

        GestureEventBus.updateServiceState {
            it.copy(isPaused = false, lastError = null)
        }
        updateNotification()
        startCameraAnalysis()
    }

    private fun startCameraAnalysis() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            if (isPaused) return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()

                handGestureAnalyzer?.close()
                val analyzer = HandGestureAnalyzer(
                    context = applicationContext,
                    settingsProvider = { currentSettings },
                    onGestureDetected = { command ->
                        GestureEventBus.emit(command)
                    },
                    onHandPresenceChanged = { detected ->
                        GestureEventBus.updateServiceState { it.copy(isHandDetected = detected) }
                    },
                    onPoseChanged = { pose ->
                        GestureEventBus.updateServiceState { it.copy(detectedPose = pose) }
                    },
                    onError = { message ->
                        GestureEventBus.updateServiceState { it.copy(lastError = message) }
                    }
                )
                handGestureAnalyzer = analyzer

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(480, 360),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        )
                    )
                    .build()

                // Strictly ImageAnalysis ONLY (no ImageCapture, no VideoCapture)
                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor, analyzer)
                    }

                provider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    imageAnalysis
                )
            } catch (e: Exception) {
                GestureEventBus.updateServiceState {
                    it.copy(lastError = "전면 카메라 바인딩 실패: ${e.message}")
                }
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun unbindCamera() {
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
            // Ignore
        }
        handGestureAnalyzer?.close()
        handGestureAnalyzer = null
    }

    private fun startAutoStopTimer() {
        autoStopJob?.cancel()
        if (remainingSeconds == UNLIMITED_SECONDS) {
            autoStopJob = null
            return
        }
        autoStopJob = lifecycleScope.launch {
            while (remainingSeconds > 0) {
                delay(1000L)
                if (!isPaused) {
                    remainingSeconds -= 1
                    GestureEventBus.updateServiceState {
                        it.copy(remainingSeconds = remainingSeconds)
                    }
                    if (remainingSeconds % 60 == 0 && remainingSeconds > 0) {
                        updateNotification()
                    }
                }
            }
            stopServiceCleanly()
        }
    }

    private fun stopServiceCleanly() {
        autoStopJob?.cancel()
        autoStopJob = null
        unbindCamera()
        GestureEventBus.updateServiceState { CameraServiceState() }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        unregisterScreenOffReceiver()
        autoStopJob?.cancel()
        unbindCamera()
        if (::cameraExecutor.isInitialized) {
            cameraExecutor.shutdown()
        }
        GestureEventBus.updateServiceState { CameraServiceState() }
        super.onDestroy()
    }

    private fun registerScreenOffReceiver() {
        if (isScreenOffReceiverRegistered) return
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        isScreenOffReceiverRegistered = true
    }

    private fun unregisterScreenOffReceiver() {
        if (!isScreenOffReceiverRegistered) return
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: IllegalArgumentException) {
            // Ignore if already unregistered
        } finally {
            isScreenOffReceiverRegistered = false
        }
    }

    private fun startForegroundWithCameraType(notification: Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(paused = isPaused, remainingSec = remainingSeconds))
    }

    private fun buildServicePendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, CameraGestureService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, requestCode, intent, flags)
        } else {
            PendingIntent.getService(this, requestCode, intent, flags)
        }
    }

    private fun buildNotification(paused: Boolean, remainingSec: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val resumePendingIntent = buildServicePendingIntent(1, ACTION_RESUME)
        val pausePendingIntent = buildServicePendingIntent(2, ACTION_PAUSE)
        val stopPendingIntent = buildServicePendingIntent(3, ACTION_STOP)

        val modeTag = currentSettings.controlMode.label
        val timeText = if (remainingSec == UNLIMITED_SECONDS) {
            "무제한 (화면 꺼짐 시 종료)"
        } else {
            val minutesLeft = (remainingSec + 59) / 60
            "남은 시간 약 ${minutesLeft}분"
        }
        val statusText = if (paused) {
            "[$modeTag] 일시정지됨 · $timeText"
        } else {
            "[$modeTag] 손모양 인식 실행 중 · $timeText"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("zeroc 제스처 제어")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, "실행", resumePendingIntent)
            .addAction(0, "일시정지", pausePendingIntent)
            .addAction(0, "사용 중지", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "zeroc 제스처 제어",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "샤워 중 손모양 인식 상태 및 실행/일시정지/사용 중지 제어"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "zeroc_camera_gesture_channel_v2"
        private const val NOTIFICATION_ID = 1001
        const val UNLIMITED_SECONDS = -1

        const val ACTION_START = "com.zeroc.app.action.START"
        const val ACTION_PAUSE = "com.zeroc.app.action.PAUSE"
        const val ACTION_RESUME = "com.zeroc.app.action.RESUME"
        const val ACTION_STOP = "com.zeroc.app.action.STOP"

        fun start(context: Context) {
            val intent = Intent(context, CameraGestureService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, CameraGestureService::class.java).setAction(ACTION_PAUSE)
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, CameraGestureService::class.java).setAction(ACTION_RESUME)
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, CameraGestureService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
