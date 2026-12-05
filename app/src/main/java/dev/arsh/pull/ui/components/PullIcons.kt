package dev.arsh.pull.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Hand-drawn 24px line set so the app doesn't inherit Material's stock icon voice. */
object PullIcons {

    val ArrowDown: ImageVector = strokeIcon("ArrowDown") {
        moveTo(12f, 3.5f); lineTo(12f, 16f)
        moveTo(6f, 10.2f); lineTo(12f, 16.2f); lineTo(18f, 10.2f)
        moveTo(5f, 20f); lineTo(19f, 20f)
    }

    val Layers: ImageVector = strokeIcon("Layers") {
        moveTo(12f, 3f); lineTo(21f, 7.6f); lineTo(12f, 12.2f); lineTo(3f, 7.6f); close()
        moveTo(3f, 12f); lineTo(12f, 16.6f); lineTo(21f, 12f)
        moveTo(3f, 16.4f); lineTo(12f, 21f); lineTo(21f, 16.4f)
    }

    val Sliders: ImageVector = strokeIcon("Sliders") {
        moveTo(3f, 6.5f); lineTo(8f, 6.5f)
        moveTo(11f, 6.5f); lineTo(21f, 6.5f)
        moveTo(8.4f, 5.4f); lineTo(10.6f, 5.4f); lineTo(10.6f, 7.6f); lineTo(8.4f, 7.6f); close()
        moveTo(3f, 12f); lineTo(14f, 12f)
        moveTo(17f, 12f); lineTo(21f, 12f)
        moveTo(14.4f, 10.9f); lineTo(16.6f, 10.9f); lineTo(16.6f, 13.1f); lineTo(14.4f, 13.1f); close()
        moveTo(3f, 17.5f); lineTo(5.5f, 17.5f)
        moveTo(8.5f, 17.5f); lineTo(21f, 17.5f)
        moveTo(5.9f, 16.4f); lineTo(8.1f, 16.4f); lineTo(8.1f, 18.6f); lineTo(5.9f, 18.6f); close()
    }

    val Close: ImageVector = strokeIcon("Close") {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }

    val Check: ImageVector = strokeIcon("Check") {
        moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f)
    }

    val Play: ImageVector = fillIcon("Play") {
        moveTo(8f, 5f); lineTo(19.5f, 12f); lineTo(8f, 19f); close()
    }

    val Export: ImageVector = strokeIcon("Export") {
        moveTo(12f, 3.5f); lineTo(12f, 14.5f)
        moveTo(8f, 7.5f); lineTo(12f, 3.5f); lineTo(16f, 7.5f)
        moveTo(5f, 11f); lineTo(5f, 20.5f); lineTo(19f, 20.5f); lineTo(19f, 11f)
    }

    val Trash: ImageVector = strokeIcon("Trash") {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(9.5f, 7f); lineTo(9.5f, 4.5f); lineTo(14.5f, 4.5f); lineTo(14.5f, 7f)
        moveTo(6.5f, 7f); lineTo(7.5f, 20.5f); lineTo(16.5f, 20.5f); lineTo(17.5f, 7f)
        moveTo(10.5f, 11f); lineTo(10.5f, 17f)
        moveTo(13.5f, 11f); lineTo(13.5f, 17f)
    }

    val Clipboard: ImageVector = strokeIcon("Clipboard") {
        moveTo(9f, 3.5f); lineTo(15f, 3.5f); lineTo(15f, 6.5f); lineTo(9f, 6.5f); close()
        moveTo(9f, 5f); lineTo(6f, 5f); lineTo(6f, 20.5f); lineTo(18f, 20.5f); lineTo(18f, 5f); lineTo(15f, 5f)
    }

    val Levels: ImageVector = strokeIcon("Levels") {
        moveTo(5f, 14f); lineTo(5f, 10f)
        moveTo(9f, 18f); lineTo(9f, 6f)
        moveTo(13f, 15f); lineTo(13f, 9f)
        moveTo(17f, 19f); lineTo(17f, 5f)
        moveTo(21f, 13f); lineTo(21f, 11f)
    }

    val Folder: ImageVector = strokeIcon("Folder") {
        moveTo(3f, 6.5f); lineTo(9.5f, 6.5f); lineTo(11.5f, 8.5f); lineTo(21f, 8.5f)
        lineTo(21f, 19.5f); lineTo(3f, 19.5f); close()
    }

    private fun strokeIcon(name: String, builder: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = builder
            )
        }.build()

    private fun fillIcon(name: String, builder: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                stroke = null,
                pathBuilder = builder
            )
        }.build()
}
