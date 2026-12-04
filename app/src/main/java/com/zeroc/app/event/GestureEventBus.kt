package com.zeroc.app.event

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ControlMode(val label: String, val description: String) {
    /** YouTube Shorts / Reels: swipe up/down & center tap */
    SHORTS("쇼츠", "스와이프 · 탭 (유튜브 쇼츠 · 릴스)"),

    /** Regular YouTube / Media apps: standard Android media key events */
    VIDEO("일반 영상", "미디어 제어 (일반 유튜브 · 음악)");

    companion object {
        fun fromNameOrDefault(name: String?, default: ControlMode): ControlMode {
            if (name == null) return default
            return entries.firstOrNull { it.name == name } ?: default
        }
    }
}

enum class GestureCommand(val label: String) {
    /** Next Short (swipe up) or Next Video (MEDIA_NEXT) */
    NEXT_SHORT("다음 영상"),

    /** Previous Short (swipe down) or Previous Video (MEDIA_PREVIOUS) */
    PREVIOUS_SHORT("이전 영상"),

    /** Center tap (Shorts) or MEDIA_PLAY_PAUSE (Regular Video) */
    PLAY_PAUSE("재생 / 일시정지"),

    /** Raise media volume by 1 step */
    VOLUME_UP("볼륨 올리기"),

    /** Lower media volume by 1 step */
    VOLUME_DOWN("볼륨 내리기"),

    /** Toggle between Shorts mode and Regular Video mode */
    TOGGLE_MODE("모드 전환 (쇼츠↔일반)")
}

enum class HandPose(val emoji: String, val label: String) {
    NONE("🚫", "사용 안 함"),
    ONE_FINGER("☝️", "검지 1개"),
    TWO_FINGERS("✌️", "브이 2개"),
    THREE_FINGERS("3️⃣", "세 손가락"),
    OPEN_PALM("🖐️", "손바닥 펴기"),
    FIST("✊", "주먹"),
    THUMBS_UP("👍", "엄지 위"),
    THUMBS_DOWN("👎", "엄지 아래"),
    BOTH_PALMS("🙌", "양손 펴기"),
    BOTH_FISTS("👊", "양손 주먹"),
    BOTH_PEACE("✌️", "양손 브이"),
    BOTH_THUMBS_UP("👍👍", "양손 엄지 위"),
    BOTH_THUMBS_DOWN("👎👎", "양손 엄지 아래");

    val displayText: String
        get() = "$emoji $label"

    companion object {
        val selectablePoses: List<HandPose> = listOf(
            ONE_FINGER,
            TWO_FINGERS,
            THREE_FINGERS,
            OPEN_PALM,
            FIST,
            THUMBS_UP,
            THUMBS_DOWN,
            BOTH_PALMS,
            BOTH_FISTS,
            BOTH_PEACE,
            BOTH_THUMBS_UP,
            BOTH_THUMBS_DOWN,
            NONE
        )

        fun fromNameOrDefault(name: String?, default: HandPose): HandPose {
            if (name == null) return default
            return entries.firstOrNull { it.name == name } ?: default
        }
    }
}

data class CameraServiceState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val remainingSeconds: Int = 0,
    val isHandDetected: Boolean = false,
    val detectedPose: HandPose = HandPose.NONE,
    val lastError: String? = null
)

/**
 * In-memory singleton event bus connecting CameraGestureService, ZerocAccessibilityService, and MainScreen.
 * Zero network, zero disk persistence.
 */
object GestureEventBus {

    private val _events = MutableSharedFlow<GestureCommand>(extraBufferCapacity = 8)
    val events: SharedFlow<GestureCommand> = _events.asSharedFlow()

    private val _serviceState = MutableStateFlow(CameraServiceState())
    val serviceState: StateFlow<CameraServiceState> = _serviceState.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    fun emit(command: GestureCommand): Boolean = _events.tryEmit(command)

    fun updateServiceState(transform: (CameraServiceState) -> CameraServiceState) {
        _serviceState.update(transform)
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }
}
