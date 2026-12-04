package com.zeroc.app.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.zeroc.app.data.ZerocSettings
import com.zeroc.app.event.GestureCommand
import com.zeroc.app.event.HandPose
import kotlin.math.abs
import kotlin.math.hypot

/**
 * On-device MediaPipe Hand Landmarker pose analyzer for CameraX ImageAnalysis.
 *
 * Recognized static hand poses:
 * - ONE_FINGER (☝️): Index extended, middle/ring/pinky curled -> NEXT_SHORT
 * - TWO_FINGERS (✌️): Index & middle extended, ring/pinky curled -> PREVIOUS_SHORT
 *
 * Privacy guarantee:
 * - Processes frames strictly in RAM.
 * - Never writes images or logs to disk.
 * - Always releases ImageProxy in finally block.
 */
class HandGestureAnalyzer(
    context: Context,
    private val settingsProvider: () -> ZerocSettings,
    private val onGestureDetected: (GestureCommand) -> Unit,
    private val onHandPresenceChanged: (Boolean) -> Unit,
    private val onPoseChanged: (HandPose) -> Unit,
    private val onError: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private var handLandmarker: HandLandmarker? = null

    private var lastAnalyzedTimeMs: Long = 0L
    private var lastVideoTimestampMs: Long = 0L
    private var lastGestureTriggerMs: Long = 0L

    private var activePose: HandPose = HandPose.NONE
    private var poseStartTimeMs: Long = 0L
    private var consecutiveMissedFrames: Int = 0

    private var lastHandDetected: Boolean = false
    private var lastReportedPose: HandPose = HandPose.NONE

    @Volatile
    private var isClosed: Boolean = false

    init {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_PATH)
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(2)
                .setMinHandDetectionConfidence(0.50f)
                .setMinHandPresenceConfidence(0.45f)
                .setMinTrackingConfidence(0.40f)
                .build()

            handLandmarker = HandLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            onError("MediaPipe 모델 로드 실패: app/src/main/assets/$MODEL_ASSET_PATH 파일을 확인하세요. (${e.message})")
        }
    }

    override fun analyze(imageProxy: ImageProxy) {
        try {
            if (isClosed) return
            val landmarker = handLandmarker ?: return

            val nowMs = SystemClock.uptimeMillis()
            // Throttle inference to ~15 FPS (within 10~15 FPS target)
            if (nowMs - lastAnalyzedTimeMs < MIN_FRAME_INTERVAL_MS) {
                return
            }
            lastAnalyzedTimeMs = nowMs

            val sourceBitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val uprightBitmap = rotateBitmapIfNeeded(sourceBitmap, rotationDegrees)

            try {
                // Ensure strictly increasing timestamp for MediaPipe VIDEO mode
                val videoTs = if (nowMs <= lastVideoTimestampMs) lastVideoTimestampMs + 1L else nowMs
                lastVideoTimestampMs = videoTs

                val mpImage = BitmapImageBuilder(uprightBitmap).build()
                val result = landmarker.detectForVideo(mpImage, videoTs)
                processLandmarkerResult(
                    result = result,
                    imageWidth = uprightBitmap.width.toFloat(),
                    imageHeight = uprightBitmap.height.toFloat(),
                    nowMs = nowMs
                )
            } finally {
                if (uprightBitmap !== sourceBitmap) {
                    uprightBitmap.recycle()
                }
                sourceBitmap.recycle()
            }
        } catch (_: Exception) {
            resetPoseHold()
        } finally {
            // Strictly release frame buffer immediately after inference
            imageProxy.close()
        }
    }

    private fun processLandmarkerResult(
        result: HandLandmarkerResult,
        imageWidth: Float,
        imageHeight: Float,
        nowMs: Long
    ) {
        val settings = settingsProvider()
        val landmarksList = result.landmarks()

        if (landmarksList.isEmpty()) {
            handleMissedFrame()
            return
        }

        val validHands = landmarksList.filter { it.size >= TOTAL_LANDMARKS }
        if (validHands.isEmpty()) {
            handleMissedFrame()
            return
        }

        consecutiveMissedFrames = 0
        notifyHandPresence(true)

        val pose = classifyHands(validHands, imageWidth, imageHeight)
        notifyPose(pose)

        val mappedCommand = settings.commandForPose(pose)
        if (mappedCommand == null) {
            resetPoseHold()
            return
        }

        // Cooldown guard after triggering a gesture
        if (nowMs - lastGestureTriggerMs < settings.cooldownMs) {
            resetPoseHold()
            return
        }

        if (pose != activePose) {
            activePose = pose
            poseStartTimeMs = nowMs
            return
        }

        if (nowMs - poseStartTimeMs >= settings.poseHoldMs) {
            lastGestureTriggerMs = nowMs
            resetPoseHold()
            onGestureDetected(mappedCommand)
        }
    }

    /**
     * Classifies two-handed combinations first when 2 hands are visible, then falls back
     * to single-hand poses if only one hand is forming a recognized pose.
     */
    private fun classifyHands(
        hands: List<List<NormalizedLandmark>>,
        imageWidth: Float,
        imageHeight: Float
    ): HandPose {
        if (hands.size >= 2) {
            val poseA = classifyPose(hands[0], imageWidth, imageHeight)
            val poseB = classifyPose(hands[1], imageWidth, imageHeight)

            val twoHandPose = when {
                poseA == HandPose.OPEN_PALM && poseB == HandPose.OPEN_PALM -> HandPose.BOTH_PALMS
                poseA == HandPose.FIST && poseB == HandPose.FIST -> HandPose.BOTH_FISTS
                poseA == HandPose.TWO_FINGERS && poseB == HandPose.TWO_FINGERS -> HandPose.BOTH_PEACE
                poseA == HandPose.THUMBS_UP && poseB == HandPose.THUMBS_UP -> HandPose.BOTH_THUMBS_UP
                poseA == HandPose.THUMBS_DOWN && poseB == HandPose.THUMBS_DOWN -> HandPose.BOTH_THUMBS_DOWN
                else -> HandPose.NONE
            }
            if (twoHandPose != HandPose.NONE) return twoHandPose

            // Fallback: if only one of the two visible hands is making a recognized pose
            return when {
                poseA != HandPose.NONE && poseB == HandPose.NONE -> poseA
                poseB != HandPose.NONE && poseA == HandPose.NONE -> poseB
                else -> HandPose.NONE
            }
        }
        return classifyPose(hands[0], imageWidth, imageHeight)
    }

    /**
     * Classifies 7 distinct single-hand poses using isotropic pixel distances
     * from the wrist and palm scale so slight hand tilt does not hurt accuracy.
     */
    private fun classifyPose(
        landmarks: List<NormalizedLandmark>,
        imageWidth: Float,
        imageHeight: Float
    ): HandPose {
        val wrist = landmarks[WRIST]

        val indexExtended = isFingerExtended(wrist, landmarks[INDEX_MCP], landmarks[INDEX_PIP], landmarks[INDEX_TIP], imageWidth, imageHeight)
        val indexCurled = isFingerCurled(wrist, landmarks[INDEX_MCP], landmarks[INDEX_PIP], landmarks[INDEX_TIP], imageWidth, imageHeight)
        val middleExtended = isFingerExtended(wrist, landmarks[MIDDLE_MCP], landmarks[MIDDLE_PIP], landmarks[MIDDLE_TIP], imageWidth, imageHeight)
        val middleCurled = isFingerCurled(wrist, landmarks[MIDDLE_MCP], landmarks[MIDDLE_PIP], landmarks[MIDDLE_TIP], imageWidth, imageHeight)
        val ringExtended = isFingerExtended(wrist, landmarks[RING_MCP], landmarks[RING_PIP], landmarks[RING_TIP], imageWidth, imageHeight)
        val ringCurled = isFingerCurled(wrist, landmarks[RING_MCP], landmarks[RING_PIP], landmarks[RING_TIP], imageWidth, imageHeight)
        val pinkyExtended = isFingerExtended(wrist, landmarks[PINKY_MCP], landmarks[PINKY_PIP], landmarks[PINKY_TIP], imageWidth, imageHeight)
        val pinkyCurled = isFingerCurled(wrist, landmarks[PINKY_MCP], landmarks[PINKY_PIP], landmarks[PINKY_TIP], imageWidth, imageHeight)

        if (indexExtended && middleCurled && ringCurled && pinkyCurled) {
            return HandPose.ONE_FINGER
        }
        if (indexExtended && middleExtended && ringCurled && pinkyCurled) {
            return HandPose.TWO_FINGERS
        }
        if (indexExtended && middleExtended && ringExtended && pinkyCurled) {
            return HandPose.THREE_FINGERS
        }
        if (indexExtended && middleExtended && ringExtended && pinkyExtended) {
            return HandPose.OPEN_PALM
        }

        // All 4 fingers curled -> distinguish THUMBS_UP, THUMBS_DOWN, and FIST
        if (indexCurled && middleCurled && ringCurled && pinkyCurled) {
            val palmScale = distancePx(wrist, landmarks[MIDDLE_MCP], imageWidth, imageHeight)
            if (palmScale < 1f) return HandPose.NONE

            val thumbMcp = landmarks[THUMB_MCP]
            val thumbIp = landmarks[THUMB_IP]
            val thumbTip = landmarks[THUMB_TIP]
            val indexMcp = landmarks[INDEX_MCP]

            val thumbTipToIndexMcp = distancePx(thumbTip, indexMcp, imageWidth, imageHeight)
            val thumbTipToMcp = distancePx(thumbTip, thumbMcp, imageWidth, imageHeight)
            val thumbIpToMcp = distancePx(thumbIp, thumbMcp, imageWidth, imageHeight)

            val thumbExtended = thumbTipToIndexMcp > palmScale * THUMB_EXTENDED_INDEX_RATIO &&
                thumbTipToMcp > thumbIpToMcp * THUMB_EXTENDED_IP_RATIO

            if (thumbExtended) {
                val dy = (thumbTip.y() - thumbMcp.y()) * imageHeight
                val dx = abs(thumbTip.x() - thumbMcp.x()) * imageWidth
                return when {
                    dy < -palmScale * THUMB_VERTICAL_MIN_RATIO && abs(dy) > dx * THUMB_VERTICAL_SLOPE_RATIO -> HandPose.THUMBS_UP
                    dy > palmScale * THUMB_VERTICAL_MIN_RATIO && abs(dy) > dx * THUMB_VERTICAL_SLOPE_RATIO -> HandPose.THUMBS_DOWN
                    else -> HandPose.NONE
                }
            }

            if (thumbTipToIndexMcp <= palmScale * FIST_THUMB_MAX_RATIO) {
                return HandPose.FIST
            }
        }

        return HandPose.NONE
    }

    private fun isFingerExtended(
        wrist: NormalizedLandmark,
        mcp: NormalizedLandmark,
        pip: NormalizedLandmark,
        tip: NormalizedLandmark,
        w: Float,
        h: Float
    ): Boolean {
        val tipDist = distancePx(wrist, tip, w, h)
        val pipDist = distancePx(wrist, pip, w, h)
        val mcpDist = distancePx(wrist, mcp, w, h)
        return tipDist > pipDist * EXTENDED_PIP_RATIO && tipDist > mcpDist * EXTENDED_MCP_RATIO
    }

    private fun isFingerCurled(
        wrist: NormalizedLandmark,
        mcp: NormalizedLandmark,
        pip: NormalizedLandmark,
        tip: NormalizedLandmark,
        w: Float,
        h: Float
    ): Boolean {
        val tipDist = distancePx(wrist, tip, w, h)
        val pipDist = distancePx(wrist, pip, w, h)
        val mcpDist = distancePx(wrist, mcp, w, h)
        return tipDist < pipDist * CURLED_PIP_RATIO || tipDist < mcpDist * CURLED_MCP_RATIO
    }

    private fun distancePx(
        a: NormalizedLandmark,
        b: NormalizedLandmark,
        w: Float,
        h: Float
    ): Float {
        val dx = (a.x() - b.x()) * w
        val dy = (a.y() - b.y()) * h
        return hypot(dx, dy)
    }

    private fun handleMissedFrame() {
        consecutiveMissedFrames += 1
        if (consecutiveMissedFrames > MAX_CONSECUTIVE_MISSES) {
            resetPoseHold()
            notifyHandPresence(false)
            notifyPose(HandPose.NONE)
        }
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return bitmap
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, false)
    }

    private fun resetPoseHold() {
        activePose = HandPose.NONE
        poseStartTimeMs = 0L
    }

    private fun notifyHandPresence(detected: Boolean) {
        if (lastHandDetected != detected) {
            lastHandDetected = detected
            onHandPresenceChanged(detected)
        }
    }

    private fun notifyPose(pose: HandPose) {
        if (lastReportedPose != pose) {
            lastReportedPose = pose
            onPoseChanged(pose)
        }
    }

    fun close() {
        isClosed = true
        resetPoseHold()
        try {
            handLandmarker?.close()
        } catch (_: Exception) {
            // Ignore close errors
        } finally {
            handLandmarker = null
        }
    }

    companion object {
        const val MODEL_ASSET_PATH = "hand_landmarker.task"

        private const val TOTAL_LANDMARKS = 21
        private const val WRIST = 0
        private const val THUMB_MCP = 2
        private const val THUMB_IP = 3
        private const val THUMB_TIP = 4
        private const val INDEX_MCP = 5
        private const val INDEX_PIP = 6
        private const val INDEX_TIP = 8
        private const val MIDDLE_MCP = 9
        private const val MIDDLE_PIP = 10
        private const val MIDDLE_TIP = 12
        private const val RING_MCP = 13
        private const val RING_PIP = 14
        private const val RING_TIP = 16
        private const val PINKY_MCP = 17
        private const val PINKY_PIP = 18
        private const val PINKY_TIP = 20

        private const val EXTENDED_PIP_RATIO = 1.15f
        private const val EXTENDED_MCP_RATIO = 1.35f
        private const val CURLED_PIP_RATIO = 1.05f
        private const val CURLED_MCP_RATIO = 1.15f

        private const val THUMB_EXTENDED_INDEX_RATIO = 0.65f
        private const val THUMB_EXTENDED_IP_RATIO = 1.15f
        private const val THUMB_VERTICAL_MIN_RATIO = 0.40f
        private const val THUMB_VERTICAL_SLOPE_RATIO = 0.75f
        private const val FIST_THUMB_MAX_RATIO = 0.60f

        private const val MIN_FRAME_INTERVAL_MS = 66L // ~15 FPS
        private const val MAX_CONSECUTIVE_MISSES = 2
    }
}
