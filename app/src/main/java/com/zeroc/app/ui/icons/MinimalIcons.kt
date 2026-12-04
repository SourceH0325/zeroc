package com.zeroc.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.zeroc.app.event.HandPose

/**
 * Custom Lucide/Feather-inspired ultra-minimal monochrome stroke icon pack (24x24, 1.65dp stroke).
 * Zero external icon dependencies, 100% consistent line weight across all UI and hand-pose glyphs.
 */
object MinimalIcons {

    private const val STROKE = 1.7f

    private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()
    }

    val Play: ImageVector by lazy {
        strokeIcon("Play") {
            moveTo(6.5f, 4.5f)
            lineTo(19.5f, 12f)
            lineTo(6.5f, 19.5f)
            close()
        }
    }

    val Pause: ImageVector by lazy {
        strokeIcon("Pause") {
            moveTo(7.5f, 5f)
            verticalLineTo(19f)
            moveTo(16.5f, 5f)
            verticalLineTo(19f)
        }
    }

    val Stop: ImageVector by lazy {
        strokeIcon("Stop") {
            moveTo(6.5f, 6.5f)
            horizontalLineTo(17.5f)
            verticalLineTo(17.5f)
            horizontalLineTo(6.5f)
            close()
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(20f, 6.5f)
            lineTo(9.5f, 17f)
            lineTo(4.5f, 12f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp") {
            moveTo(12f, 19f)
            verticalLineTo(5f)
            moveTo(6f, 11f)
            lineTo(12f, 5f)
            lineTo(18f, 11f)
        }
    }

    val ArrowDown: ImageVector by lazy {
        strokeIcon("ArrowDown") {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(18f, 13f)
            lineTo(12f, 19f)
            lineTo(6f, 13f)
        }
    }

    val VolumeUp: ImageVector by lazy {
        strokeIcon("VolumeUp") {
            moveTo(11f, 5f)
            lineTo(6f, 9f)
            horizontalLineTo(2.5f)
            verticalLineTo(15f)
            horizontalLineTo(6f)
            lineTo(11f, 19f)
            close()
            moveTo(15.5f, 8.8f)
            curveTo(16.8f, 10.2f, 16.8f, 13.8f, 15.5f, 15.2f)
            moveTo(18.8f, 6f)
            curveTo(21.4f, 8.8f, 21.4f, 15.2f, 18.8f, 18f)
        }
    }

    val VolumeDown: ImageVector by lazy {
        strokeIcon("VolumeDown") {
            moveTo(11f, 5f)
            lineTo(6f, 9f)
            horizontalLineTo(2.5f)
            verticalLineTo(15f)
            horizontalLineTo(6f)
            lineTo(11f, 19f)
            close()
            moveTo(15.8f, 9f)
            curveTo(17.1f, 10.4f, 17.1f, 13.6f, 15.8f, 15f)
        }
    }

    val RotateCcw: ImageVector by lazy {
        strokeIcon("RotateCcw") {
            moveTo(4f, 12f)
            curveTo(4f, 16.4f, 7.6f, 20f, 12f, 20f)
            curveTo(16.4f, 20f, 20f, 16.4f, 20f, 12f)
            curveTo(20f, 7.6f, 16.4f, 4f, 12f, 4f)
            curveTo(9.2f, 4f, 6.8f, 5.4f, 5.4f, 7.6f)
            moveTo(4.5f, 4f)
            verticalLineTo(8.2f)
            horizontalLineTo(8.7f)
        }
    }

    val AlertCircle: ImageVector by lazy {
        strokeIcon("AlertCircle") {
            moveTo(12f, 3f)
            curveTo(17f, 3f, 21f, 7f, 21f, 12f)
            curveTo(21f, 17f, 17f, 21f, 12f, 21f)
            curveTo(7f, 21f, 3f, 17f, 3f, 12f)
            curveTo(3f, 7f, 7f, 3f, 12f, 3f)
            close()
            moveTo(12f, 8f)
            verticalLineTo(12.5f)
            moveTo(12f, 16f)
            verticalLineTo(16.2f)
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("Sun") {
            moveTo(12f, 8f)
            curveTo(14.2f, 8f, 16f, 9.8f, 16f, 12f)
            curveTo(16f, 14.2f, 14.2f, 16f, 12f, 16f)
            curveTo(9.8f, 16f, 8f, 14.2f, 8f, 12f)
            curveTo(8f, 9.8f, 9.8f, 8f, 12f, 8f)
            close()
            moveTo(12f, 2.5f); verticalLineTo(4.5f)
            moveTo(12f, 19.5f); verticalLineTo(21.5f)
            moveTo(2.5f, 12f); horizontalLineTo(4.5f)
            moveTo(19.5f, 12f); horizontalLineTo(21.5f)
            moveTo(5.3f, 5.3f); lineTo(6.7f, 6.7f)
            moveTo(17.3f, 17.3f); lineTo(18.7f, 18.7f)
            moveTo(18.7f, 5.3f); lineTo(17.3f, 6.7f)
            moveTo(6.7f, 17.3f); lineTo(5.3f, 18.7f)
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            moveTo(20.2f, 14.2f)
            curveTo(19.2f, 17.8f, 15.8f, 20.5f, 11.8f, 20.5f)
            curveTo(7f, 20.5f, 3.2f, 16.7f, 3.2f, 11.9f)
            curveTo(3.2f, 7.9f, 5.9f, 4.5f, 9.5f, 3.5f)
            curveTo(8.5f, 5.1f, 8.2f, 7.2f, 8.9f, 9.2f)
            curveTo(9.9f, 12.1f, 12.6f, 14.1f, 15.7f, 14.3f)
            curveTo(17.3f, 14.4f, 18.8f, 14.3f, 20.2f, 14.2f)
            close()
        }
    }

    val Slash: ImageVector by lazy {
        strokeIcon("Slash") {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
            moveTo(6.2f, 6.2f)
            lineTo(17.8f, 17.8f)
        }
    }

    val SwitchMode: ImageVector by lazy {
        strokeIcon("SwitchMode") {
            moveTo(4f, 8.5f)
            horizontalLineTo(19.5f)
            moveTo(15.5f, 4.5f)
            lineTo(19.5f, 8.5f)
            lineTo(15.5f, 12.5f)
            moveTo(20f, 15.5f)
            horizontalLineTo(4.5f)
            moveTo(8.5f, 11.5f)
            lineTo(4.5f, 15.5f)
            lineTo(8.5f, 19.5f)
        }
    }

    val GitHub: ImageVector by lazy {
        strokeIcon("GitHub") {
            // Minimalist Lucide-style GitHub Octocat outline
            moveTo(15f, 21f)
            verticalLineTo(17.5f)
            curveTo(15f, 16.5f, 15.1f, 16.1f, 14.5f, 15.5f)
            curveTo(17.3f, 15.2f, 20f, 14.1f, 20f, 9.5f)
            curveTo(20f, 8.3f, 19.6f, 7.2f, 18.8f, 6.4f)
            curveTo(19.1f, 5.5f, 19.1f, 4.4f, 18.7f, 3.5f)
            curveTo(18.7f, 3.5f, 17.6f, 3.2f, 15.2f, 4.8f)
            curveTo(13.1f, 4.2f, 10.9f, 4.2f, 8.8f, 4.8f)
            curveTo(6.4f, 3.2f, 5.3f, 3.5f, 5.3f, 3.5f)
            curveTo(4.9f, 4.4f, 4.9f, 5.5f, 5.2f, 6.4f)
            curveTo(4.4f, 7.2f, 4f, 8.3f, 4f, 9.5f)
            curveTo(4f, 14.1f, 6.7f, 15.2f, 9.5f, 15.5f)
            curveTo(8.9f, 16.1f, 9f, 16.7f, 9f, 17.5f)
            verticalLineTo(21f)
            moveTo(9f, 18.2f)
            curveTo(5.5f, 19.3f, 5.5f, 16.5f, 4f, 16f)
        }
    }

    // Minimalist monochrome hand-pose line icons
    val PoseOneFinger: ImageVector by lazy {
        strokeIcon("PoseOneFinger") {
            // Single raised index finger + palm base
            moveTo(12f, 3.5f)
            verticalLineTo(12.5f)
            moveTo(7.5f, 13.5f)
            curveTo(7.5f, 12f, 9f, 11.5f, 12f, 11.5f)
            curveTo(15f, 11.5f, 16.5f, 12f, 16.5f, 13.5f)
            verticalLineTo(16.5f)
            curveTo(16.5f, 18.8f, 14.5f, 20.5f, 12f, 20.5f)
            curveTo(9.5f, 20.5f, 7.5f, 18.8f, 7.5f, 16.5f)
            close()
        }
    }

    val PoseTwoFingers: ImageVector by lazy {
        strokeIcon("PoseTwoFingers") {
            // V-sign: two angled fingers + palm base
            moveTo(8.5f, 4f)
            lineTo(10.8f, 12f)
            moveTo(15.5f, 4f)
            lineTo(13.2f, 12f)
            moveTo(7.5f, 13.5f)
            curveTo(7.5f, 12f, 9f, 11.8f, 12f, 11.8f)
            curveTo(15f, 11.8f, 16.5f, 12f, 16.5f, 13.5f)
            verticalLineTo(16.5f)
            curveTo(16.5f, 18.8f, 14.5f, 20.5f, 12f, 20.5f)
            curveTo(9.5f, 20.5f, 7.5f, 18.8f, 7.5f, 16.5f)
            close()
        }
    }

    val PoseThreeFingers: ImageVector by lazy {
        strokeIcon("PoseThreeFingers") {
            moveTo(8f, 4.8f)
            lineTo(9.4f, 12f)
            moveTo(12f, 3.5f)
            verticalLineTo(12f)
            moveTo(16f, 4.8f)
            lineTo(14.6f, 12f)
            moveTo(7.5f, 13.5f)
            curveTo(7.5f, 12f, 9f, 11.8f, 12f, 11.8f)
            curveTo(15f, 11.8f, 16.5f, 12f, 16.5f, 13.5f)
            verticalLineTo(16.5f)
            curveTo(16.5f, 18.8f, 14.5f, 20.5f, 12f, 20.5f)
            curveTo(9.5f, 20.5f, 7.5f, 18.8f, 7.5f, 16.5f)
            close()
        }
    }

    val PoseOpenPalm: ImageVector by lazy {
        strokeIcon("PoseOpenPalm") {
            moveTo(6.5f, 7f); lineTo(8f, 12.5f)
            moveTo(9.8f, 4f); lineTo(10.4f, 12f)
            moveTo(13.8f, 4f); lineTo(13.2f, 12f)
            moveTo(17.5f, 6.5f); lineTo(15.8f, 12.5f)
            moveTo(6.5f, 14f)
            curveTo(6.5f, 12.4f, 8.5f, 12f, 12f, 12f)
            curveTo(15.5f, 12f, 17.5f, 12.4f, 17.5f, 14f)
            verticalLineTo(16.2f)
            curveTo(17.5f, 18.8f, 15.2f, 20.5f, 12f, 20.5f)
            curveTo(8.8f, 20.5f, 6.5f, 18.8f, 6.5f, 16.2f)
            close()
        }
    }

    val PoseFist: ImageVector by lazy {
        strokeIcon("PoseFist") {
            moveTo(7f, 9.5f)
            curveTo(7f, 7.5f, 8.8f, 6.5f, 12f, 6.5f)
            curveTo(15.2f, 6.5f, 17f, 7.5f, 17f, 9.5f)
            verticalLineTo(15f)
            curveTo(17f, 17.8f, 14.8f, 19.5f, 12f, 19.5f)
            curveTo(9.2f, 19.5f, 7f, 17.8f, 7f, 15f)
            close()
            moveTo(7.5f, 11.5f)
            horizontalLineTo(16.5f)
        }
    }

    val PoseThumbsUp: ImageVector by lazy {
        strokeIcon("PoseThumbsUp") {
            moveTo(7f, 11f)
            horizontalLineTo(4.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(7f)
            close()
            moveTo(7f, 11f)
            lineTo(10.8f, 4.2f)
            curveTo(11.3f, 3.3f, 12.7f, 3.5f, 12.9f, 4.6f)
            lineTo(13.2f, 9.5f)
            horizontalLineTo(18f)
            curveTo(19.2f, 9.5f, 20f, 10.6f, 19.7f, 11.8f)
            lineTo(18.4f, 17.6f)
            curveTo(18.1f, 18.7f, 17.1f, 19.5f, 16f, 19.5f)
            horizontalLineTo(7f)
        }
    }

    val PoseThumbsDown: ImageVector by lazy {
        strokeIcon("PoseThumbsDown") {
            moveTo(7f, 13f)
            horizontalLineTo(4.5f)
            verticalLineTo(4.5f)
            horizontalLineTo(7f)
            close()
            moveTo(7f, 13f)
            lineTo(10.8f, 19.8f)
            curveTo(11.3f, 20.7f, 12.7f, 20.5f, 12.9f, 19.4f)
            lineTo(13.2f, 14.5f)
            horizontalLineTo(18f)
            curveTo(19.2f, 14.5f, 20f, 13.4f, 19.7f, 12.2f)
            lineTo(18.4f, 6.4f)
            curveTo(18.1f, 5.3f, 17.1f, 4.5f, 16f, 4.5f)
            horizontalLineTo(7f)
        }
    }

    val PoseBothPalms: ImageVector by lazy {
        strokeIcon("PoseBothPalms") {
            // Left palm
            moveTo(3.5f, 8.5f); verticalLineTo(14.5f)
            moveTo(6f, 6f); verticalLineTo(14f)
            moveTo(8.5f, 7f); verticalLineTo(14.5f)
            moveTo(3.5f, 14.5f)
            curveTo(3.5f, 17.2f, 4.8f, 19f, 6.2f, 19f)
            curveTo(7.8f, 19f, 8.8f, 17.2f, 8.8f, 14.5f)
            // Right palm
            moveTo(15.5f, 7f); verticalLineTo(14.5f)
            moveTo(18f, 6f); verticalLineTo(14f)
            moveTo(20.5f, 8.5f); verticalLineTo(14.5f)
            moveTo(15.2f, 14.5f)
            curveTo(15.2f, 17.2f, 16.2f, 19f, 17.8f, 19f)
            curveTo(19.2f, 19f, 20.5f, 17.2f, 20.5f, 14.5f)
        }
    }

    val PoseBothFists: ImageVector by lazy {
        strokeIcon("PoseBothFists") {
            // Left fist
            moveTo(3f, 10f)
            curveTo(3f, 8.4f, 4.2f, 7.5f, 6.5f, 7.5f)
            curveTo(8.8f, 7.5f, 10f, 8.4f, 10f, 10f)
            verticalLineTo(14.5f)
            curveTo(10f, 16.5f, 8.5f, 17.8f, 6.5f, 17.8f)
            curveTo(4.5f, 17.8f, 3f, 16.5f, 3f, 14.5f)
            close()
            // Right fist
            moveTo(14f, 10f)
            curveTo(14f, 8.4f, 15.2f, 7.5f, 17.5f, 7.5f)
            curveTo(19.8f, 7.5f, 21f, 8.4f, 21f, 10f)
            verticalLineTo(14.5f)
            curveTo(21f, 16.5f, 19.5f, 17.8f, 17.5f, 17.8f)
            curveTo(15.5f, 17.8f, 14f, 16.5f, 14f, 14.5f)
            close()
        }
    }

    val PoseBothPeace: ImageVector by lazy {
        strokeIcon("PoseBothPeace") {
            // Left V
            moveTo(4f, 5.5f); lineTo(5.8f, 12.5f)
            moveTo(8.8f, 5.5f); lineTo(7f, 12.5f)
            moveTo(3.8f, 13.5f)
            curveTo(3.8f, 17f, 5f, 19f, 6.4f, 19f)
            curveTo(7.8f, 19f, 9f, 17f, 9f, 13.5f)
            // Right V
            moveTo(15.2f, 5.5f); lineTo(17f, 12.5f)
            moveTo(20f, 5.5f); lineTo(18.2f, 12.5f)
            moveTo(15f, 13.5f)
            curveTo(15f, 17f, 16.2f, 19f, 17.6f, 19f)
            curveTo(19f, 19f, 20.2f, 17f, 20.2f, 13.5f)
        }
    }

    val PoseBothThumbsUp: ImageVector by lazy {
        strokeIcon("PoseBothThumbsUp") {
            // Left thumb up
            moveTo(6.5f, 18.5f); verticalLineTo(12f); lineTo(8.5f, 6.5f)
            moveTo(3.5f, 12.5f); horizontalLineTo(9.5f); verticalLineTo(18.5f); horizontalLineTo(3.5f); close()
            // Right thumb up
            moveTo(17.5f, 18.5f); verticalLineTo(12f); lineTo(15.5f, 6.5f)
            moveTo(14.5f, 12.5f); horizontalLineTo(20.5f); verticalLineTo(18.5f); horizontalLineTo(14.5f); close()
        }
    }

    val PoseBothThumbsDown: ImageVector by lazy {
        strokeIcon("PoseBothThumbsDown") {
            // Left thumb down
            moveTo(6.5f, 5.5f); verticalLineTo(12f); lineTo(8.5f, 17.5f)
            moveTo(3.5f, 5.5f); horizontalLineTo(9.5f); verticalLineTo(11.5f); horizontalLineTo(3.5f); close()
            // Right thumb down
            moveTo(17.5f, 5.5f); verticalLineTo(12f); lineTo(15.5f, 17.5f)
            moveTo(14.5f, 5.5f); horizontalLineTo(20.5f); verticalLineTo(11.5f); horizontalLineTo(14.5f); close()
        }
    }

    fun forPose(pose: HandPose): ImageVector = when (pose) {
        HandPose.NONE -> Slash
        HandPose.ONE_FINGER -> PoseOneFinger
        HandPose.TWO_FINGERS -> PoseTwoFingers
        HandPose.THREE_FINGERS -> PoseThreeFingers
        HandPose.OPEN_PALM -> PoseOpenPalm
        HandPose.FIST -> PoseFist
        HandPose.THUMBS_UP -> PoseThumbsUp
        HandPose.THUMBS_DOWN -> PoseThumbsDown
        HandPose.BOTH_PALMS -> PoseBothPalms
        HandPose.BOTH_FISTS -> PoseBothFists
        HandPose.BOTH_PEACE -> PoseBothPeace
        HandPose.BOTH_THUMBS_UP -> PoseBothThumbsUp
        HandPose.BOTH_THUMBS_DOWN -> PoseBothThumbsDown
    }
}
