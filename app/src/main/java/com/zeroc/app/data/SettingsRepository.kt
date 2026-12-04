package com.zeroc.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zeroc.app.event.ControlMode
import com.zeroc.app.event.GestureCommand
import com.zeroc.app.event.HandPose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zeroc_settings")

data class ZerocSettings(
    /** Duration in milliseconds a hand pose must be held before triggering. */
    val poseHoldMs: Long = DEFAULT_POSE_HOLD_MS,
    /** Cooldown duration in milliseconds after a gesture is triggered. */
    val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    /** Auto-stop timer in minutes for the foreground camera service. */
    val autoStopMinutes: Int = DEFAULT_AUTO_STOP_MINUTES,
    /** Customizable hand pose mappings */
    val nextShortPose: HandPose = DEFAULT_NEXT_SHORT_POSE,
    val previousShortPose: HandPose = DEFAULT_PREVIOUS_SHORT_POSE,
    val playPausePose: HandPose = DEFAULT_PLAY_PAUSE_POSE,
    val volumeUpPose: HandPose = DEFAULT_VOLUME_UP_POSE,
    val volumeDownPose: HandPose = DEFAULT_VOLUME_DOWN_POSE,
    val toggleModePose: HandPose = DEFAULT_TOGGLE_MODE_POSE,
    /** Editorial Light (false) / Dark (true) monochrome theme */
    val isDarkMode: Boolean = false,
    /** Target control mode: Shorts (swipe/tap) vs Regular Video (media keys) */
    val controlMode: ControlMode = ControlMode.SHORTS,
    /** Package names explicitly allowed by the user */
    val allowedPackages: Set<String> = DEFAULT_ALLOWED_PACKAGES
) {
    fun poseForCommand(command: GestureCommand): HandPose = when (command) {
        GestureCommand.NEXT_SHORT -> nextShortPose
        GestureCommand.PREVIOUS_SHORT -> previousShortPose
        GestureCommand.PLAY_PAUSE -> playPausePose
        GestureCommand.VOLUME_UP -> volumeUpPose
        GestureCommand.VOLUME_DOWN -> volumeDownPose
        GestureCommand.TOGGLE_MODE -> toggleModePose
    }

    fun commandForPose(pose: HandPose): GestureCommand? {
        if (pose == HandPose.NONE) return null
        return when (pose) {
            nextShortPose -> GestureCommand.NEXT_SHORT
            previousShortPose -> GestureCommand.PREVIOUS_SHORT
            playPausePose -> GestureCommand.PLAY_PAUSE
            volumeUpPose -> GestureCommand.VOLUME_UP
            volumeDownPose -> GestureCommand.VOLUME_DOWN
            toggleModePose -> GestureCommand.TOGGLE_MODE
            else -> null
        }
    }

    companion object {
        const val DEFAULT_POSE_HOLD_MS = 350L
        const val DEFAULT_COOLDOWN_MS = 1500L
        const val DEFAULT_AUTO_STOP_MINUTES = 20
        const val UNLIMITED_AUTO_STOP_MINUTES = 0

        val DEFAULT_NEXT_SHORT_POSE = HandPose.ONE_FINGER
        val DEFAULT_PREVIOUS_SHORT_POSE = HandPose.TWO_FINGERS
        val DEFAULT_PLAY_PAUSE_POSE = HandPose.OPEN_PALM
        val DEFAULT_VOLUME_UP_POSE = HandPose.THUMBS_UP
        val DEFAULT_VOLUME_DOWN_POSE = HandPose.THUMBS_DOWN
        val DEFAULT_TOGGLE_MODE_POSE = HandPose.THREE_FINGERS

        val DEFAULT_ALLOWED_PACKAGES: Set<String> = emptySet()
    }
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val POSE_HOLD_MS = longPreferencesKey("pose_hold_ms")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
        val AUTO_STOP_MINUTES = intPreferencesKey("auto_stop_minutes")
        val NEXT_SHORT_POSE = stringPreferencesKey("next_short_pose")
        val PREVIOUS_SHORT_POSE = stringPreferencesKey("previous_short_pose")
        val PLAY_PAUSE_POSE = stringPreferencesKey("play_pause_pose")
        val VOLUME_UP_POSE = stringPreferencesKey("volume_up_pose")
        val VOLUME_DOWN_POSE = stringPreferencesKey("volume_down_pose")
        val TOGGLE_MODE_POSE = stringPreferencesKey("toggle_mode_pose")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
    }

    val settingsFlow: Flow<ZerocSettings> = context.dataStore.data.map { prefs ->
        ZerocSettings(
            poseHoldMs = prefs[Keys.POSE_HOLD_MS] ?: ZerocSettings.DEFAULT_POSE_HOLD_MS,
            cooldownMs = prefs[Keys.COOLDOWN_MS] ?: ZerocSettings.DEFAULT_COOLDOWN_MS,
            autoStopMinutes = prefs[Keys.AUTO_STOP_MINUTES] ?: ZerocSettings.DEFAULT_AUTO_STOP_MINUTES,
            nextShortPose = HandPose.fromNameOrDefault(
                prefs[Keys.NEXT_SHORT_POSE],
                ZerocSettings.DEFAULT_NEXT_SHORT_POSE
            ),
            previousShortPose = HandPose.fromNameOrDefault(
                prefs[Keys.PREVIOUS_SHORT_POSE],
                ZerocSettings.DEFAULT_PREVIOUS_SHORT_POSE
            ),
            playPausePose = HandPose.fromNameOrDefault(
                prefs[Keys.PLAY_PAUSE_POSE],
                ZerocSettings.DEFAULT_PLAY_PAUSE_POSE
            ),
            volumeUpPose = HandPose.fromNameOrDefault(
                prefs[Keys.VOLUME_UP_POSE],
                ZerocSettings.DEFAULT_VOLUME_UP_POSE
            ),
            volumeDownPose = HandPose.fromNameOrDefault(
                prefs[Keys.VOLUME_DOWN_POSE],
                ZerocSettings.DEFAULT_VOLUME_DOWN_POSE
            ),
            toggleModePose = HandPose.fromNameOrDefault(
                prefs[Keys.TOGGLE_MODE_POSE],
                ZerocSettings.DEFAULT_TOGGLE_MODE_POSE
            ),
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
            controlMode = ControlMode.fromNameOrDefault(
                prefs[Keys.CONTROL_MODE],
                ControlMode.SHORTS
            ),
            allowedPackages = prefs[Keys.ALLOWED_PACKAGES] ?: ZerocSettings.DEFAULT_ALLOWED_PACKAGES
        )
    }

    suspend fun toggleAllowedPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ALLOWED_PACKAGES] ?: ZerocSettings.DEFAULT_ALLOWED_PACKAGES).toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.ALLOWED_PACKAGES] = current
        }
    }

    suspend fun clearAllowedPackages() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ALLOWED_PACKAGES] = emptySet()
        }
    }

    suspend fun updateControlMode(mode: ControlMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CONTROL_MODE] = mode.name
        }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_MODE] = enabled
        }
    }

    suspend fun updatePoseHoldMs(value: Long) {
        val clamped = value.coerceIn(150L, 800L)
        context.dataStore.edit { prefs ->
            prefs[Keys.POSE_HOLD_MS] = clamped
        }
    }

    suspend fun updateCooldownMs(value: Long) {
        val clamped = value.coerceIn(500L, 3000L)
        context.dataStore.edit { prefs ->
            prefs[Keys.COOLDOWN_MS] = clamped
        }
    }

    suspend fun updateAutoStopMinutes(value: Int) {
        val normalized = if (value <= 0) {
            ZerocSettings.UNLIMITED_AUTO_STOP_MINUTES
        } else {
            value.coerceIn(5, 60)
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_STOP_MINUTES] = normalized
        }
    }

    /**
     * Assigns [pose] to [command]. If another command was using the same non-NONE pose,
     * that other command is automatically cleared to [HandPose.NONE] to prevent conflicts.
     */
    suspend fun updatePoseMapping(command: GestureCommand, pose: HandPose) {
        context.dataStore.edit { prefs ->
            var next = HandPose.fromNameOrDefault(prefs[Keys.NEXT_SHORT_POSE], ZerocSettings.DEFAULT_NEXT_SHORT_POSE)
            var prev = HandPose.fromNameOrDefault(prefs[Keys.PREVIOUS_SHORT_POSE], ZerocSettings.DEFAULT_PREVIOUS_SHORT_POSE)
            var playPause = HandPose.fromNameOrDefault(prefs[Keys.PLAY_PAUSE_POSE], ZerocSettings.DEFAULT_PLAY_PAUSE_POSE)
            var volUp = HandPose.fromNameOrDefault(prefs[Keys.VOLUME_UP_POSE], ZerocSettings.DEFAULT_VOLUME_UP_POSE)
            var volDown = HandPose.fromNameOrDefault(prefs[Keys.VOLUME_DOWN_POSE], ZerocSettings.DEFAULT_VOLUME_DOWN_POSE)
            var toggleMode = HandPose.fromNameOrDefault(prefs[Keys.TOGGLE_MODE_POSE], ZerocSettings.DEFAULT_TOGGLE_MODE_POSE)

            if (pose != HandPose.NONE) {
                if (next == pose) next = HandPose.NONE
                if (prev == pose) prev = HandPose.NONE
                if (playPause == pose) playPause = HandPose.NONE
                if (volUp == pose) volUp = HandPose.NONE
                if (volDown == pose) volDown = HandPose.NONE
                if (toggleMode == pose) toggleMode = HandPose.NONE
            }

            when (command) {
                GestureCommand.NEXT_SHORT -> next = pose
                GestureCommand.PREVIOUS_SHORT -> prev = pose
                GestureCommand.PLAY_PAUSE -> playPause = pose
                GestureCommand.VOLUME_UP -> volUp = pose
                GestureCommand.VOLUME_DOWN -> volDown = pose
                GestureCommand.TOGGLE_MODE -> toggleMode = pose
            }

            prefs[Keys.NEXT_SHORT_POSE] = next.name
            prefs[Keys.PREVIOUS_SHORT_POSE] = prev.name
            prefs[Keys.PLAY_PAUSE_POSE] = playPause.name
            prefs[Keys.VOLUME_UP_POSE] = volUp.name
            prefs[Keys.VOLUME_DOWN_POSE] = volDown.name
            prefs[Keys.TOGGLE_MODE_POSE] = toggleMode.name
        }
    }

    suspend fun resetPoseMappings() {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEXT_SHORT_POSE] = ZerocSettings.DEFAULT_NEXT_SHORT_POSE.name
            prefs[Keys.PREVIOUS_SHORT_POSE] = ZerocSettings.DEFAULT_PREVIOUS_SHORT_POSE.name
            prefs[Keys.PLAY_PAUSE_POSE] = ZerocSettings.DEFAULT_PLAY_PAUSE_POSE.name
            prefs[Keys.VOLUME_UP_POSE] = ZerocSettings.DEFAULT_VOLUME_UP_POSE.name
            prefs[Keys.VOLUME_DOWN_POSE] = ZerocSettings.DEFAULT_VOLUME_DOWN_POSE.name
            prefs[Keys.TOGGLE_MODE_POSE] = ZerocSettings.DEFAULT_TOGGLE_MODE_POSE.name
        }
    }
}
