package com.zeroc.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeroc.app.R
import com.zeroc.app.data.SettingsRepository
import com.zeroc.app.data.ZerocSettings
import com.zeroc.app.event.CameraServiceState
import com.zeroc.app.event.ControlMode
import com.zeroc.app.event.GestureCommand
import com.zeroc.app.event.GestureEventBus
import com.zeroc.app.event.HandPose
import com.zeroc.app.service.CameraGestureService
import com.zeroc.app.service.ZerocAccessibilityService
import com.zeroc.app.ui.icons.MinimalIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class ZerocPalette(
    val canvas: Color,
    val card: Color,
    val tile: Color,
    val ink: Color,
    val onInk: Color,
    val muted: Color,
    val border: Color,
    val fluidWave: Color
)

private val LightPalette = ZerocPalette(
    canvas = Color(0xFFFAFAFA),
    card = Color(0xFFFFFFFF),
    tile = Color(0xFFF6F6F6),
    ink = Color(0xFF111111),
    onInk = Color(0xFFFFFFFF),
    muted = Color(0xFF767676),
    border = Color(0xFFE6E6E6),
    fluidWave = Color(0xFFF0F0F0)
)

private val DarkPalette = ZerocPalette(
    canvas = Color(0xFF0A0A0A),
    card = Color(0xFF141414),
    tile = Color(0xFF1C1C1C),
    ink = Color(0xFFF2F2F2),
    onInk = Color(0xFF0D0D0D),
    muted = Color(0xFF8E8E8E),
    border = Color(0xFF262626),
    fluidWave = Color(0xFF1D1D1D)
)

private val LocalZerocPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun ZerocTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.onInk,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.tile,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.onInk,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.card,
            onSurface = palette.ink,
            surfaceVariant = palette.tile,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalZerocPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

@Composable
fun MainScreen(settingsRepository: SettingsRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalZerocPalette.current

    val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
        initialValue = ZerocSettings()
    )
    val serviceState by GestureEventBus.serviceState.collectAsStateWithLifecycle()
    val accessibilityConnected by GestureEventBus.accessibilityConnected.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var isAccessibilityEnabled by remember {
        mutableStateOf(ZerocAccessibilityService.isServiceEnabled(context))
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        isAccessibilityEnabled = ZerocAccessibilityService.isServiceEnabled(context)
    }

    var nextShortCount by remember { mutableIntStateOf(0) }
    var previousShortCount by remember { mutableIntStateOf(0) }
    var playPauseCount by remember { mutableIntStateOf(0) }
    var volumeUpCount by remember { mutableIntStateOf(0) }
    var volumeDownCount by remember { mutableIntStateOf(0) }
    var lastGestureText by remember { mutableStateOf("대기 중") }
    var editingCommand by remember { mutableStateOf<GestureCommand?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        GestureEventBus.events.collect { command ->
            when (command) {
                GestureCommand.NEXT_SHORT -> {
                    nextShortCount += 1
                    lastGestureText = "다음 영상"
                }
                GestureCommand.PREVIOUS_SHORT -> {
                    previousShortCount += 1
                    lastGestureText = "이전 영상"
                }
                GestureCommand.PLAY_PAUSE -> {
                    playPauseCount += 1
                    lastGestureText = "재생 / 일시정지"
                }
                GestureCommand.VOLUME_UP -> {
                    volumeUpCount += 1
                    lastGestureText = "볼륨 올리기"
                }
                GestureCommand.VOLUME_DOWN -> {
                    volumeDownCount += 1
                    lastGestureText = "볼륨 내리기"
                }
                GestureCommand.TOGGLE_MODE -> {
                    lastGestureText = "모드 전환"
                }
            }
        }
    }

    val accessibilityReady = isAccessibilityEnabled || accessibilityConnected
    val canStart = hasCameraPermission && accessibilityReady

    Scaffold(
        containerColor = palette.canvas
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            EditorialHeader(
                isDarkMode = settings.isDarkMode,
                onToggleDarkMode = {
                    scope.launch { settingsRepository.updateDarkMode(!settings.isDarkMode) }
                }
            )

            FluidControlHeroCard(
                serviceState = serviceState,
                controlMode = settings.controlMode,
                onControlModeChange = { mode ->
                    scope.launch { settingsRepository.updateControlMode(mode) }
                },
                canStart = canStart,
                onStart = { CameraGestureService.start(context) },
                onPause = { CameraGestureService.pause(context) },
                onResume = { CameraGestureService.resume(context) },
                onStop = { CameraGestureService.stop(context) }
            )

            PermissionsChecklistCard(
                hasCameraPermission = hasCameraPermission,
                hasNotificationPermission = hasNotificationPermission,
                isAccessibilityEnabled = accessibilityReady,
                onRequestCamera = {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onRequestNotification = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenAccessibilitySettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            )

            PoseMappingCard(
                settings = settings,
                onSelectCommand = { command -> editingCommand = command },
                onResetMappings = {
                    scope.launch { settingsRepository.resetPoseMappings() }
                }
            )

            AppFilterCard(
                settings = settings,
                onOpenAppPicker = { showAppPicker = true }
            )

            GestureTestCounterCard(
                settings = settings,
                nextCount = nextShortCount,
                previousCount = previousShortCount,
                playPauseCount = playPauseCount,
                volumeUpCount = volumeUpCount,
                volumeDownCount = volumeDownCount,
                lastGestureText = lastGestureText,
                onReset = {
                    nextShortCount = 0
                    previousShortCount = 0
                    playPauseCount = 0
                    volumeUpCount = 0
                    volumeDownCount = 0
                    lastGestureText = "대기 중"
                }
            )

            SettingsCard(
                settings = settings,
                onPoseHoldChange = { value ->
                    scope.launch { settingsRepository.updatePoseHoldMs(value) }
                },
                onCooldownChange = { value ->
                    scope.launch { settingsRepository.updateCooldownMs(value) }
                },
                onAutoStopMinutesChange = { value ->
                    scope.launch { settingsRepository.updateAutoStopMinutes(value) }
                }
            )

            VersionFooter()

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    val commandToEdit = editingCommand
    if (commandToEdit != null) {
        PosePickerDialog(
            command = commandToEdit,
            settings = settings,
            onDismiss = { editingCommand = null },
            onSelectPose = { selectedPose ->
                scope.launch { settingsRepository.updatePoseMapping(commandToEdit, selectedPose) }
                editingCommand = null
            }
        )
    }

    if (showAppPicker) {
        AppPickerDialog(
            selectedPackages = settings.allowedPackages,
            onTogglePackage = { pkg ->
                scope.launch { settingsRepository.toggleAllowedPackage(pkg) }
            },
            onClearAll = {
                scope.launch { settingsRepository.clearAllowedPackages() }
            },
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun EditorialHeader(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val palette = LocalZerocPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zeroc_logo),
                    contentDescription = "zeroc logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                )
                Text(
                    text = "zeroc.",
                    fontFamily = FontFamily.Serif,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = palette.ink
                )
            }

            // Minimalist Light/Dark theme toggle button
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleDarkMode),
                color = palette.card,
                shape = CircleShape,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDarkMode) MinimalIcons.Sun else MinimalIcons.Moon,
                        contentDescription = if (isDarkMode) "라이트 모드" else "다크 모드",
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Text(
            text = "ZERO-NETWORK  ·  ZERO-STORAGE  ·  ON-DEVICE",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.6.sp,
            color = palette.muted
        )
    }
}

@Composable
private fun FluidControlHeroCard(
    serviceState: CameraServiceState,
    controlMode: ControlMode,
    onControlModeChange: (ControlMode) -> Unit,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    val palette = LocalZerocPalette.current
    val isActive = serviceState.isRunning && !serviceState.isPaused

    // Droplet horizontal glide: Left (0f, Standby) -> Right (1f, Active) -> Left (0f, Stopped)
    val slideProgress by animateFloatAsState(
        targetValue = when {
            isActive -> 1f
            serviceState.isPaused -> 0.5f
            else -> 0f
        },
        animationSpec = tween(
            durationMillis = 720,
            easing = FastOutSlowInEasing
        ),
        label = "dropletSlide"
    )

    // Continuous smooth liquid ripple phase (linear 0..2PI so there is never an abrupt reversal)
    val infiniteTransition = rememberInfiniteTransition(label = "liquidPhase")
    val liquidPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liquidPhaseValue"
    )

    // Gentle wobble intensity: subtle & calm while running, still when stopped/paused
    val wobbleStrength by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.18f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "wobbleStrength"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.card,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column {
            // Unified organic fluid toggle-capsule with seamless gliding droplet
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(palette.card)
            ) {
                val boxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val boxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val trackHeightPx = boxHeightPx * 0.74f
                val trackRadiusPx = trackHeightPx * 0.5f
                val trackWidthPx = minOf(boxWidthPx * 0.88f, trackHeightPx * 2.15f)
                val leftCxPx = (boxWidthPx - trackWidthPx) * 0.5f + trackRadiusPx
                val rightCxPx = (boxWidthPx + trackWidthPx) * 0.5f - trackRadiusPx
                val dropCxPx = leftCxPx + (rightCxPx - leftCxPx) * slideProgress

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val h = size.height
                    val cy = h * 0.54f

                    // 1. Single unified organic fluid capsule (continuous seamless loop)
                    val capsulePath = buildSmoothCapsulePath(
                        leftCx = leftCxPx,
                        rightCx = rightCxPx,
                        cy = cy,
                        radius = trackRadiusPx,
                        phase = liquidPhase,
                        wobble = if (isActive) 0.35f else 0.12f
                    )
                    drawPath(path = capsulePath, color = palette.fluidWave)

                    // 2. Inner rounded liquid droplet gliding Left <-> Right inside the capsule
                    val padding = trackHeightPx * 0.075f
                    val baseR = trackRadiusPx - padding
                    val transit = sin(slideProgress * PI.toFloat()).coerceIn(0f, 1f)
                    val knobRx = baseR * (1f + 0.14f * transit)
                    val knobRy = baseR * (1f - 0.055f * transit)

                    val mainDrop = buildSmoothDropletPath(
                        cx = dropCxPx,
                        cy = cy,
                        radiusX = knobRx,
                        radiusY = knobRy,
                        phase = liquidPhase,
                        wobble = wobbleStrength
                    )
                    drawPath(path = mainDrop, color = palette.ink)
                }

                // Serif status text stays mathematically centered inside the gliding droplet
                val heroStateKey = when {
                    !serviceState.isRunning -> "Standby"
                    serviceState.isPaused -> "Paused"
                    else -> "Active"
                }
                val textHorizontalBias = ((dropCxPx / boxWidthPx) * 2f - 1f).coerceIn(-0.9f, 0.9f)
                Column(
                    modifier = Modifier.align(BiasAlignment(textHorizontalBias, 0.08f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedContent(
                        targetState = heroStateKey,
                        transitionSpec = {
                            fadeIn(tween(280, easing = FastOutSlowInEasing))
                                .togetherWith(fadeOut(tween(180, easing = FastOutSlowInEasing)))
                        },
                        label = "heroStatusText"
                    ) { statusWord ->
                        Text(
                            text = statusWord,
                            fontFamily = FontFamily.Serif,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            color = palette.onInk
                        )
                    }
                    Text(
                        text = when {
                            !serviceState.isRunning -> "Touchless"
                            serviceState.remainingSeconds < 0 -> "Unlimited"
                            else -> formatSeconds(serviceState.remainingSeconds)
                        },
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = palette.onInk.copy(alpha = 0.72f)
                    )
                }

                // Live pose badge at top-left
                androidx.compose.animation.AnimatedVisibility(
                    visible = isActive,
                    enter = fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.90f),
                    exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    val hasPose = serviceState.detectedPose != HandPose.NONE
                    val poseLabel = if (hasPose) {
                        serviceState.detectedPose.label
                    } else if (serviceState.isHandDetected) {
                        "손 감지됨"
                    } else {
                        "탐색 중"
                    }
                    Surface(
                        color = if (hasPose) palette.ink else palette.card,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasPose) {
                                Icon(
                                    imageVector = MinimalIcons.forPose(serviceState.detectedPose),
                                    contentDescription = null,
                                    tint = palette.onInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (serviceState.isHandDetected) palette.ink else palette.muted
                                        )
                                )
                            }
                            Text(
                                text = poseLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasPose) palette.onInk else palette.ink
                            )
                        }
                    }
                }
            }

            // Card content & smooth rounded controls
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AnimatedContent(
                        targetState = when {
                            !serviceState.isRunning -> "손모양으로 화면을 제어하세요"
                            serviceState.isPaused -> "제스처 인식이 일시정지됨"
                            else -> "전면 카메라로 손모양 인식 중"
                        },
                        transitionSpec = {
                            fadeIn(tween(260)).togetherWith(fadeOut(tween(180)))
                        },
                        label = "heroHeadline"
                    ) { headline ->
                        Text(
                            text = headline,
                            fontFamily = FontFamily.Serif,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                    }
                    AnimatedContent(
                        targetState = if (canStart) {
                            controlMode.description
                        } else {
                            "아래 체크리스트에서 카메라 및 접근성 권한을 먼저 허용해 주세요."
                        },
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 8 })
                                .togetherWith(fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 8 })
                        },
                        label = "modeDescription"
                    ) { desc ->
                        Text(
                            text = desc,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = palette.muted
                        )
                    }
                }

                // Animated sliding pill toggle: Shorts <-> Regular Video
                AnimatedModeSwitch(
                    controlMode = controlMode,
                    onControlModeChange = onControlModeChange
                )

                if (serviceState.lastError != null) {
                    Surface(
                        color = palette.tile,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.ink)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = MinimalIcons.AlertCircle,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = serviceState.lastError,
                                fontSize = 12.sp,
                                color = palette.ink
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = serviceState.isRunning,
                    transitionSpec = {
                        fadeIn(tween(280, easing = FastOutSlowInEasing))
                            .togetherWith(fadeOut(tween(200, easing = FastOutSlowInEasing)))
                    },
                    label = "controlButtons"
                ) { running ->
                    if (!running) {
                        Button(
                            onClick = onStart,
                            enabled = canStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ink,
                                contentColor = palette.onInk,
                                disabledContainerColor = palette.border,
                                disabledContentColor = palette.muted
                            )
                        ) {
                            Icon(
                                imageVector = MinimalIcons.Play,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "제스처 제어 시작",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = if (serviceState.isPaused) onResume else onPause,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, palette.ink),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.card,
                                    contentColor = palette.ink
                                )
                            ) {
                                Icon(
                                    imageVector = if (serviceState.isPaused) {
                                        MinimalIcons.Play
                                    } else {
                                        MinimalIcons.Pause
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = if (serviceState.isPaused) "실행" else "일시정지",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = onStop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.ink,
                                    contentColor = palette.onInk
                                )
                            ) {
                                Icon(
                                    imageVector = MinimalIcons.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = "사용 중지",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Generates a single unified, seamless pill/capsule fluid track.
 * Uses strictly integer multiples of [phase] (0..2PI) so the loop never stutters.
 */
private fun buildSmoothCapsulePath(
    leftCx: Float,
    rightCx: Float,
    cy: Float,
    radius: Float,
    phase: Float,
    wobble: Float
): Path {
    val path = Path()
    val halfSteps = 32
    val pi = PI.toFloat()

    // Right semicircle: -PI/2 -> +PI/2
    for (i in 0..halfSteps) {
        val t = i.toFloat() / halfSteps
        val angle = -pi * 0.5f + t * pi
        val deform = 1f + wobble * 0.025f * sin(2f * angle + phase)
        val x = rightCx + cos(angle) * radius * deform
        val y = cy + sin(angle) * radius * deform
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    // Left semicircle: +PI/2 -> +3PI/2
    for (i in 0..halfSteps) {
        val t = i.toFloat() / halfSteps
        val angle = pi * 0.5f + t * pi
        val deform = 1f + wobble * 0.025f * sin(2f * angle + phase)
        val x = leftCx + cos(angle) * radius * deform
        val y = cy + sin(angle) * radius * deform
        path.lineTo(x, y)
    }

    path.close()
    return path
}

/**
 * Generates a completely smooth, rounded organic liquid droplet path.
 * Uses strictly integer multiples of [phase] (0..2PI) so looping is 100% seamless.
 */
private fun buildSmoothDropletPath(
    cx: Float,
    cy: Float,
    radiusX: Float,
    radiusY: Float,
    phase: Float,
    wobble: Float
): Path {
    val path = Path()
    val steps = 72
    val twoPi = (2.0 * PI).toFloat()
    for (i in 0..steps) {
        val angle = (i.toFloat() / steps) * twoPi
        val deform = 1f +
            wobble * 0.042f * sin(2f * angle + phase) +
            wobble * 0.024f * cos(3f * angle - 2f * phase)
        val x = cx + cos(angle) * radiusX * deform
        val y = cy + sin(angle) * radiusY * deform
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
private fun PermissionsChecklistCard(
    hasCameraPermission: Boolean,
    hasNotificationPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    onRequestCamera: () -> Unit,
    onRequestNotification: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val palette = LocalZerocPalette.current
    MonochromeSectionCard(
        title = "필수 권한",
        subtitle = "CHECKLIST"
    ) {
        PermissionChecklistRow(
            title = "카메라 권한",
            subtitle = "전면 카메라 손모양 인식 (메모리 전용)",
            granted = hasCameraPermission,
            actionLabel = "허용",
            onAction = onRequestCamera
        )

        HorizontalDivider(color = palette.border)

        PermissionChecklistRow(
            title = "접근성 서비스",
            subtitle = "화면 스와이프 및 볼륨 제어 실행",
            granted = isAccessibilityEnabled,
            actionLabel = "설정",
            onAction = onOpenAccessibilitySettings
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            HorizontalDivider(color = palette.border)
            PermissionChecklistRow(
                title = "알림 권한",
                subtitle = "상단바 상태 표시 및 일시정지/종료",
                granted = hasNotificationPermission,
                actionLabel = "허용",
                onAction = onRequestNotification
            )
        }
    }
}

@Composable
private fun PermissionChecklistRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = LocalZerocPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.muted
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (granted) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.ink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MinimalIcons.Check,
                    contentDescription = "완료",
                    tint = palette.onInk,
                    modifier = Modifier.size(17.dp)
                )
            }
        } else {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, palette.ink),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink)
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PoseMappingCard(
    settings: ZerocSettings,
    onSelectCommand: (GestureCommand) -> Unit,
    onResetMappings: () -> Unit
) {
    val palette = LocalZerocPalette.current
    MonochromeSectionCard(
        title = "손모양 매핑",
        subtitle = "CUSTOM GESTURES",
        trailingAction = {
            TextButton(
                onClick = onResetMappings,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.muted)
            ) {
                Text(
                    text = "기본값",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    ) {
        PoseMappingRow(
            icon = MinimalIcons.ArrowUp,
            command = GestureCommand.NEXT_SHORT,
            assignedPose = settings.nextShortPose,
            onClick = { onSelectCommand(GestureCommand.NEXT_SHORT) }
        )
        HorizontalDivider(color = palette.border)
        PoseMappingRow(
            icon = MinimalIcons.ArrowDown,
            command = GestureCommand.PREVIOUS_SHORT,
            assignedPose = settings.previousShortPose,
            onClick = { onSelectCommand(GestureCommand.PREVIOUS_SHORT) }
        )
        HorizontalDivider(color = palette.border)
        PoseMappingRow(
            icon = MinimalIcons.Pause,
            command = GestureCommand.PLAY_PAUSE,
            assignedPose = settings.playPausePose,
            onClick = { onSelectCommand(GestureCommand.PLAY_PAUSE) }
        )
        HorizontalDivider(color = palette.border)
        PoseMappingRow(
            icon = MinimalIcons.VolumeUp,
            command = GestureCommand.VOLUME_UP,
            assignedPose = settings.volumeUpPose,
            onClick = { onSelectCommand(GestureCommand.VOLUME_UP) }
        )
        HorizontalDivider(color = palette.border)
        PoseMappingRow(
            icon = MinimalIcons.VolumeDown,
            command = GestureCommand.VOLUME_DOWN,
            assignedPose = settings.volumeDownPose,
            onClick = { onSelectCommand(GestureCommand.VOLUME_DOWN) }
        )
        HorizontalDivider(color = palette.border)
        PoseMappingRow(
            icon = MinimalIcons.SwitchMode,
            command = GestureCommand.TOGGLE_MODE,
            assignedPose = settings.toggleModePose,
            onClick = { onSelectCommand(GestureCommand.TOGGLE_MODE) }
        )
    }
}

private data class InstalledAppItem(
    val packageName: String,
    val label: String
)

@Composable
private fun AppFilterCard(
    settings: ZerocSettings,
    onOpenAppPicker: () -> Unit
) {
    val palette = LocalZerocPalette.current
    val context = LocalContext.current
    val selectedLabels = remember(settings.allowedPackages) {
        val pm = context.packageManager
        settings.allowedPackages.map { pkg ->
            try {
                val appInfo = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)
                val baseLabel = pm.getApplicationLabel(appInfo).toString()
                if (!appInfo.enabled) "$baseLabel (사용 중지)" else baseLabel
            } catch (_: Exception) {
                "$pkg (사용 중지/미설치)"
            }
        }.sorted()
    }

    MonochromeSectionCard(
        title = "동작 앱 설정",
        subtitle = "TARGET APPS"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "선택한 앱에서만 동작",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = if (selectedLabels.isEmpty()) {
                        "선택된 앱이 없습니다 (앱을 선택해 주세요)"
                    } else {
                        "${selectedLabels.size}개 선택됨 · ${selectedLabels.joinToString(", ")}"
                    },
                    fontSize = 12.sp,
                    color = palette.muted,
                    maxLines = 2
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenAppPicker),
                color = palette.ink,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "앱 선택",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onInk
                )
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    selectedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalZerocPalette.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val enabledApps = pm.queryIntentActivities(launcherIntent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    InstalledAppItem(packageName = pkg, label = label)
                }
                .distinctBy { it.packageName }

            val enabledPackageSet = enabledApps.mapTo(HashSet()) { it.packageName }

            // Also include any already-selected apps that are currently disabled or uninstalled
            val missingSelectedApps = selectedPackages
                .filter { it !in enabledPackageSet }
                .map { pkg ->
                    val label = try {
                        val appInfo = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS)
                        val base = pm.getApplicationLabel(appInfo).toString()
                        if (!appInfo.enabled) "$base (사용 중지됨)" else base
                    } catch (_: Exception) {
                        "$pkg (사용 중지/미설치)"
                    }
                    InstalledAppItem(packageName = pkg, label = label)
                }

            (missingSelectedApps + enabledApps)
                .sortedWith(
                    compareByDescending<InstalledAppItem> { it.packageName in selectedPackages }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
                )
        }
    }

    val filteredApps = remember(apps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(20.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "동작할 앱 선택",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
                Text(
                    text = "${selectedPackages.size}개 선택됨",
                    fontSize = 12.sp,
                    color = palette.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "앱 이름 검색 (예: YouTube, Netflix)",
                            fontSize = 13.sp,
                            color = palette.muted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink,
                        cursorColor = palette.ink
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isSelected = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) palette.ink else palette.tile)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) palette.ink else palette.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onTogglePackage(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = app.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) palette.onInk else palette.ink,
                                    maxLines = 1
                                )
                                Text(
                                    text = app.packageName,
                                    fontSize = 10.sp,
                                    color = if (isSelected) palette.onInk.copy(alpha = 0.7f) else palette.muted,
                                    maxLines = 1
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = MinimalIcons.Check,
                                    contentDescription = "선택됨",
                                    tint = palette.onInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = if (selectedPackages.isNotEmpty()) {
            {
                TextButton(
                    onClick = onClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.muted)
                ) {
                    Text(text = "전체 해제", fontWeight = FontWeight.Medium)
                }
            }
        } else {
            null
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.ink)
            ) {
                Text(text = "완료", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun AnimatedModeSwitch(
    controlMode: ControlMode,
    onControlModeChange: (ControlMode) -> Unit
) {
    val palette = LocalZerocPalette.current
    val isVideo = controlMode == ControlMode.VIDEO

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.tile)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / 2f
        val indicatorOffset by animateDpAsState(
            targetValue = if (isVideo) segmentWidth else 0.dp,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "modePillOffset"
        )

        // Sliding ink indicator pill
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.ink)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            ControlMode.entries.forEach { mode ->
                val selected = mode == controlMode
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.onInk else palette.muted,
                    animationSpec = tween(220),
                    label = "modeTextColor_${mode.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onControlModeChange(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PoseMappingRow(
    icon: ImageVector,
    command: GestureCommand,
    assignedPose: HandPose,
    onClick: () -> Unit
) {
    val palette = LocalZerocPalette.current
    val isAssigned = assignedPose != HandPose.NONE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = command.label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick),
            color = if (isAssigned) palette.ink else palette.card,
            shape = RoundedCornerShape(8.dp),
            border = if (isAssigned) null else BorderStroke(1.dp, palette.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = MinimalIcons.forPose(assignedPose),
                    contentDescription = null,
                    tint = if (isAssigned) palette.onInk else palette.muted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = assignedPose.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isAssigned) palette.onInk else palette.muted
                )
            }
        }
    }
}

@Composable
private fun GestureTestCounterCard(
    settings: ZerocSettings,
    nextCount: Int,
    previousCount: Int,
    playPauseCount: Int,
    volumeUpCount: Int,
    volumeDownCount: Int,
    lastGestureText: String,
    onReset: () -> Unit
) {
    val palette = LocalZerocPalette.current
    MonochromeSectionCard(
        title = "인식 테스트",
        subtitle = "최근 감지: $lastGestureText",
        trailingAction = {
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = MinimalIcons.RotateCcw,
                    contentDescription = "카운터 초기화",
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CounterTile(
                modifier = Modifier.weight(1f),
                icon = MinimalIcons.ArrowUp,
                pose = settings.nextShortPose,
                label = "다음 영상",
                count = nextCount
            )
            CounterTile(
                modifier = Modifier.weight(1f),
                icon = MinimalIcons.ArrowDown,
                pose = settings.previousShortPose,
                label = "이전 영상",
                count = previousCount
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CounterTile(
                modifier = Modifier.weight(1f),
                icon = MinimalIcons.VolumeUp,
                pose = settings.volumeUpPose,
                label = "볼륨 +",
                count = volumeUpCount
            )
            CounterTile(
                modifier = Modifier.weight(1f),
                icon = MinimalIcons.VolumeDown,
                pose = settings.volumeDownPose,
                label = "볼륨 -",
                count = volumeDownCount
            )
        }

        CounterTile(
            modifier = Modifier.fillMaxWidth(),
            icon = MinimalIcons.Pause,
            pose = settings.playPausePose,
            label = "영상 재생/일시정지",
            count = playPauseCount
        )
    }
}

@Composable
private fun CounterTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    pose: HandPose,
    label: String,
    count: Int
) {
    val palette = LocalZerocPalette.current
    Surface(
        modifier = modifier,
        color = palette.tile,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = MinimalIcons.forPose(pose),
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = count.toString(),
                fontFamily = FontFamily.Serif,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun SettingsCard(
    settings: ZerocSettings,
    onPoseHoldChange: (Long) -> Unit,
    onCooldownChange: (Long) -> Unit,
    onAutoStopMinutesChange: (Int) -> Unit
) {
    val palette = LocalZerocPalette.current
    MonochromeSectionCard(
        title = "감지 설정",
        subtitle = "PREFERENCES"
    ) {
        // Pose hold duration
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "손모양 유지 시간",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = "${settings.poseHoldMs} ms",
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
            Text(
                text = "지정한 손모양을 이 시간만큼 유지하면 동작이 실행됩니다",
                fontSize = 12.sp,
                color = palette.muted
            )
            Slider(
                value = settings.poseHoldMs.toFloat(),
                onValueChange = { raw ->
                    val stepped = ((raw / 50f).roundToInt() * 50L).coerceIn(150L, 800L)
                    onPoseHoldChange(stepped)
                },
                valueRange = 150f..800f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.ink,
                    activeTrackColor = palette.ink,
                    inactiveTrackColor = palette.border
                )
            )
        }

        HorizontalDivider(color = palette.border)

        // Cooldown
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "재인식 쿨다운",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = "${settings.cooldownMs} ms",
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
            Text(
                text = "오인식 방지를 위해 1회 인식 후 추가 입력을 무시하는 시간",
                fontSize = 12.sp,
                color = palette.muted
            )
            Slider(
                value = settings.cooldownMs.toFloat(),
                onValueChange = { raw ->
                    val stepped = ((raw / 100f).roundToInt() * 100L).coerceIn(500L, 3000L)
                    onCooldownChange(stepped)
                },
                valueRange = 500f..3000f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.ink,
                    activeTrackColor = palette.ink,
                    inactiveTrackColor = palette.border
                )
            )
        }

        HorizontalDivider(color = palette.border)

        // Auto-stop timer (5..60 min, or 65 -> Unlimited)
        val isUnlimited = settings.autoStopMinutes == ZerocSettings.UNLIMITED_AUTO_STOP_MINUTES
        val sliderTimerValue = if (isUnlimited) 65f else settings.autoStopMinutes.toFloat()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "자동 종료 타이머",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = if (isUnlimited) "무제한" else "${settings.autoStopMinutes}분",
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            }
            Text(
                text = "지정된 시간 또는 화면이 꺼지면 카메라와 서비스를 자동으로 종료합니다",
                fontSize = 12.sp,
                color = palette.muted
            )
            Slider(
                value = sliderTimerValue,
                onValueChange = { raw ->
                    val stepped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 65)
                    val minutes = if (stepped >= 65) {
                        ZerocSettings.UNLIMITED_AUTO_STOP_MINUTES
                    } else {
                        stepped
                    }
                    onAutoStopMinutesChange(minutes)
                },
                valueRange = 5f..65f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = palette.ink,
                    activeTrackColor = palette.ink,
                    inactiveTrackColor = palette.border
                )
            )
        }
    }
}

@Composable
private fun MonochromeSectionCard(
    title: String,
    subtitle: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalZerocPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        letterSpacing = 1.0.sp,
                        color = palette.muted
                    )
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }

            content()
        }
    }
}

@Composable
private fun PosePickerDialog(
    command: GestureCommand,
    settings: ZerocSettings,
    onDismiss: () -> Unit,
    onSelectPose: (HandPose) -> Unit
) {
    val palette = LocalZerocPalette.current
    val currentPose = settings.poseForCommand(command)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "${command.label} 손모양",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HandPose.selectablePoses.forEach { pose ->
                    val isSelected = pose == currentPose
                    val usedByOther = if (pose != HandPose.NONE) {
                        settings.commandForPose(pose)?.takeIf { it != command }
                    } else {
                        null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) palette.ink else palette.tile)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) palette.ink else palette.border,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectPose(pose) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = MinimalIcons.forPose(pose),
                                contentDescription = null,
                                tint = if (isSelected) palette.onInk else palette.ink,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = pose.label,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) palette.onInk else palette.ink
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = MinimalIcons.Check,
                                contentDescription = "선택됨",
                                tint = palette.onInk,
                                modifier = Modifier.size(17.dp)
                            )
                        } else if (usedByOther != null) {
                            Text(
                                text = "${usedByOther.label} 사용 중",
                                fontSize = 11.sp,
                                color = palette.muted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.ink)
            ) {
                Text(text = "닫기", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

private fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Composable
private fun VersionFooter() {
    val palette = LocalZerocPalette.current
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "zeroc.  v$versionName",
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = palette.muted
            )

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        try {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/SourceH0325")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // Ignore if no browser is installed
                        }
                    },
                color = palette.card,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = MinimalIcons.GitHub,
                        contentDescription = "GitHub",
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "GitHub",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink
                    )
                }
            }
        }

        Text(
            text = "100% ON-DEVICE · PRIVATE BY DESIGN",
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            color = palette.muted.copy(alpha = 0.7f)
        )
    }
}
