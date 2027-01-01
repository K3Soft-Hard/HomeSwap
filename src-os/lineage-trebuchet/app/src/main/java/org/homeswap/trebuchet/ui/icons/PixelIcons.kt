package org.homeswap.trebuchet.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight built-in vector icons (replaces the 15 MB material-icons-extended dependency).
 */
object PixelIcons {
    private fun makeIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }

    private fun ImageVector.Builder.fillPath(pathData: String) {
        // Not used directly; each icon uses explicit path calls below
    }

    val ArrowBack: ImageVector by lazy {
        makeIcon("ArrowBack") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 11f); horizontalLineTo(7.83f); lineTo(13.42f, 5.41f); lineTo(12f, 4f)
                lineTo(4f, 12f); lineTo(12f, 20f); lineTo(13.41f, 18.59f); lineTo(7.83f, 13f)
                horizontalLineTo(20f); verticalLineTo(11f); close()
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        makeIcon("ArrowLeft") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.41f, 16.59f); lineTo(10.83f, 12f); lineTo(15.41f, 7.41f); lineTo(14f, 6f)
                lineTo(8f, 12f); lineTo(14f, 18f); close()
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        makeIcon("ArrowRight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8.59f, 16.59f); lineTo(13.17f, 12f); lineTo(8.59f, 7.41f); lineTo(10f, 6f)
                lineTo(16f, 12f); lineTo(10f, 18f); close()
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        makeIcon("ArrowUp") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 12f); lineTo(5.41f, 13.41f); lineTo(11f, 7.83f); verticalLineTo(20f)
                horizontalLineTo(13f); verticalLineTo(7.83f); lineTo(18.58f, 13.42f); lineTo(20f, 12f)
                lineTo(12f, 4f); close()
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        makeIcon("ArrowDown") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 12f); lineTo(18.59f, 10.59f); lineTo(13f, 16.17f); verticalLineTo(4f)
                horizontalLineTo(11f); verticalLineTo(16.17f); lineTo(5.42f, 10.58f); lineTo(4f, 12f)
                lineTo(12f, 20f); close()
            }
        }
    }

    val Search: ImageVector by lazy {
        makeIcon("Search") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.5f, 14f); horizontalLineToRelative(-0.79f); lineToRelative(-0.28f, -0.27f)
                curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
                curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
                reflectiveCurveTo(3f, 5.91f, 3f, 9.5f); reflectiveCurveTo(5.91f, 16f, 9.5f, 16f)
                curveToRelative(1.61f, 0f, 3.09f, -0.59f, 4.23f, -1.57f); lineToRelative(0.27f, 0.28f)
                verticalLineToRelative(0.79f); lineToRelative(5f, 4.99f); lineTo(20.49f, 19f)
                lineToRelative(-4.99f, -5f); close()
                moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
                reflectiveCurveTo(7.01f, 5f, 9.5f, 5f); reflectiveCurveTo(14f, 7.01f, 14f, 9.5f)
                reflectiveCurveTo(11.99f, 14f, 9.5f, 14f); close()
            }
        }
    }

    val Close: ImageVector by lazy {
        makeIcon("Close") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 6.41f); lineTo(17.59f, 5f); lineTo(12f, 10.59f); lineTo(6.41f, 5f)
                lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f); lineTo(6.41f, 19f)
                lineTo(12f, 13.41f); lineTo(17.59f, 19f); lineTo(19f, 17.59f); lineTo(13.41f, 12f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        makeIcon("Check") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 16.17f); lineTo(4.83f, 12f); lineToRelative(-1.42f, 1.41f)
                lineTo(9f, 19f); lineTo(21f, 7f); lineToRelative(-1.41f, -1.41f); close()
            }
        }
    }

    val Add: ImageVector by lazy {
        makeIcon("Add") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 13f); horizontalLineToRelative(-6f); verticalLineToRelative(6f)
                horizontalLineToRelative(-2f); verticalLineToRelative(-6f); horizontalLineTo(5f)
                verticalLineToRelative(-2f); horizontalLineToRelative(6f); verticalLineTo(5f)
                horizontalLineToRelative(2f); verticalLineToRelative(6f); horizontalLineToRelative(6f); close()
            }
        }
    }

    val Edit: ImageVector by lazy {
        makeIcon("Edit") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 17.25f); verticalLineTo(21f); horizontalLineToRelative(3.75f)
                lineTo(17.81f, 9.94f); lineToRelative(-3.75f, -3.75f); lineTo(3f, 17.25f); close()
                moveTo(20.71f, 7.04f); curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                lineToRelative(-2.34f, -2.34f); curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                lineToRelative(-1.83f, 1.83f); lineToRelative(3.75f, 3.75f); lineToRelative(1.83f, -1.83f); close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        makeIcon("Settings") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.14f, 12.94f); curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
                curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f); lineToRelative(2.03f, -1.58f)
                curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f); lineToRelative(-1.92f, -3.32f)
                curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f); lineToRelative(-2.39f, 0.96f)
                curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f); lineTo(14.4f, 2.81f)
                curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f); horizontalLineToRelative(-3.84f)
                curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f); lineTo(9.25f, 5.35f)
                curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f); lineTo(5.24f, 5.33f)
                curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f); lineTo(2.74f, 8.87f)
                curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f); lineToRelative(2.03f, 1.58f)
                curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f); reflectiveCurveToRelative(0.02f, 0.64f, 0.07f, 0.94f)
                lineToRelative(-2.03f, 1.58f); curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
                lineToRelative(1.92f, 3.32f); curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
                lineToRelative(2.39f, -0.96f); curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
                lineToRelative(0.36f, 2.54f); curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
                horizontalLineToRelative(3.84f); curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
                lineToRelative(0.36f, -2.54f); curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
                lineToRelative(2.39f, 0.96f); curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
                lineToRelative(1.92f, -3.32f); curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
                lineTo(19.14f, 12.94f); close()
                moveTo(12f, 15.6f); curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
                reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f); reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
                reflectiveCurveTo(13.98f, 15.6f, 12f, 15.6f); close()
            }
        }
    }

    val Home: ImageVector by lazy {
        makeIcon("Home") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(10f, 20f); verticalLineToRelative(-6f); horizontalLineToRelative(4f); verticalLineToRelative(6f)
                horizontalLineToRelative(5f); verticalLineToRelative(-8f); horizontalLineToRelative(3f)
                lineTo(12f, 3f); lineTo(2f, 12f); horizontalLineToRelative(3f); verticalLineToRelative(8f); close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        makeIcon("Sun") {
            path(fill = SolidColor(Color.Black)) {
                // Center disc
                moveTo(12f, 7f)
                curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 5f)
                reflectiveCurveToRelative(2.24f, 5f, 5f, 5f)
                reflectiveCurveToRelative(5f, -2.24f, 5f, -5f)
                reflectiveCurveToRelative(-2.24f, -5f, -5f, -5f)
                close()
                // Top ray
                moveTo(12f, 1.5f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                verticalLineTo(4.2f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                verticalLineTo(2.5f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                close()
                // Bottom ray
                moveTo(12f, 18.8f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                verticalLineTo(21.5f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f)
                reflectiveCurveToRelative(-1f, -0.45f, -1f, -1f)
                verticalLineTo(19.8f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                close()
                // Left ray
                moveTo(1.5f, 12f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                horizontalLineTo(4.2f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                horizontalLineTo(2.5f)
                curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                close()
                // Right ray
                moveTo(18.8f, 12f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                horizontalLineTo(21.5f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                reflectiveCurveToRelative(-0.45f, 1f, -1f, 1f)
                horizontalLineTo(19.8f)
                curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                close()
                // Top-Left diagonal ray
                moveTo(4.58f, 4.58f)
                curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                lineToRelative(1.2f, 1.2f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                reflectiveCurveToRelative(-1.02f, 0.39f, -1.41f, 0f)
                lineToRelative(-1.2f, -1.2f)
                curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                close()
                // Top-Right diagonal ray
                moveTo(19.42f, 4.58f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(-1.2f, 1.2f)
                curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                reflectiveCurveToRelative(-0.39f, -1.02f, 0f, -1.41f)
                lineToRelative(1.2f, -1.2f)
                curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                close()
                // Bottom-Left diagonal ray
                moveTo(7.19f, 16.81f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(-1.2f, 1.2f)
                curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                reflectiveCurveToRelative(-0.39f, -1.02f, 0f, -1.41f)
                lineToRelative(1.2f, -1.2f)
                curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                close()
                // Bottom-Right diagonal ray
                moveTo(16.81f, 16.81f)
                curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                lineToRelative(1.2f, 1.2f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                reflectiveCurveToRelative(-1.02f, 0.39f, -1.41f, 0f)
                lineToRelative(-1.2f, -1.2f)
                curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0f, -1.41f)
                close()
            }
        }
    }

    val Cloud: ImageVector by lazy {
        makeIcon("Cloud") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.35f, 10.04f); curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
                curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
                curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f); curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f)
                horizontalLineToRelative(13f); curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f)
                curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f); close()
            }
        }
    }

    val Wifi: ImageVector by lazy {
        makeIcon("Wifi") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(1f, 9f); lineToRelative(2f, 2f); curveToRelative(4.97f, -4.97f, 13.03f, -4.97f, 18f, 0f)
                lineToRelative(2f, -2f); curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f); close()
                moveTo(9f, 17f); lineToRelative(3f, 3f); lineToRelative(3f, -3f)
                curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6f, 0f); close()
                moveTo(5f, 13f); lineToRelative(2f, 2f); curveToRelative(2.76f, -2.76f, 7.24f, -2.76f, 10f, 0f)
                lineToRelative(2f, -2f); curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f); close()
            }
        }
    }

    val Bluetooth: ImageVector by lazy {
        makeIcon("Bluetooth") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.71f, 7.71f); lineTo(12f, 2f); horizontalLineToRelative(-1f); verticalLineToRelative(7.59f)
                lineTo(6.41f, 5f); lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f)
                lineTo(6.41f, 19f); lineTo(11f, 14.41f); verticalLineTo(22f); horizontalLineToRelative(1f)
                lineToRelative(5.71f, -5.71f); lineToRelative(-4.3f, -4.29f); lineToRelative(4.3f, -4.29f); close()
                moveTo(13f, 5.83f); lineToRelative(1.88f, 1.88f); lineTo(13f, 9.59f); verticalLineTo(5.83f); close()
                moveTo(14.88f, 16.29f); lineTo(13f, 18.17f); verticalLineToRelative(-3.76f); lineToRelative(1.88f, 1.88f); close()
            }
        }
    }

    val Volume: ImageVector by lazy {
        makeIcon("Volume") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f); verticalLineToRelative(6f); horizontalLineToRelative(4f); lineToRelative(5f, 5f)
                verticalLineTo(4f); lineTo(7f, 9f); horizontalLineTo(3f); close()
                moveTo(16.5f, 12f); curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                verticalLineToRelative(8.05f); curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f); close()
            }
        }
    }

    val Flashlight: ImageVector by lazy {
        makeIcon("Flashlight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 2f); horizontalLineToRelative(12f); verticalLineToRelative(3f); lineToRelative(-2f, 3f)
                verticalLineToRelative(14f); horizontalLineTo(8f); verticalLineTo(8f); lineTo(6f, 5f); close()
                moveTo(12f, 12f); curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
                reflectiveCurveToRelative(0.67f, 1.5f, 1.5f, 1.5f); reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
                reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f); close()
            }
        }
    }

    val Grid: ImageVector by lazy {
        makeIcon("Grid") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(3f); close()
                moveTo(13f, 3f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineToRelative(-8f); close()
                moveTo(3f, 13f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineTo(3f); close()
                moveTo(13f, 13f); horizontalLineToRelative(8f); verticalLineToRelative(8f); horizontalLineToRelative(-8f); close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        makeIcon("Palette") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f); curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
                reflectiveCurveToRelative(4.03f, 9f, 9f, 9f); curveToRelative(0.83f, 0f, 1.5f, -0.67f, 1.5f, -1.5f)
                curveToRelative(0f, -0.39f, -0.15f, -0.74f, -0.39f, -1.01f)
                curveToRelative(-0.23f, -0.26f, -0.38f, -0.61f, -0.38f, -0.99f)
                curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f); horizontalLineTo(16f)
                curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f)
                curveToRelative(0f, -4.42f, -4.03f, -8f, -9f, -8f); close()
            }
        }
    }

    val Wallpaper: ImageVector by lazy {
        makeIcon("Wallpaper") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 19f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); close()
                moveTo(8.5f, 13.5f); lineToRelative(2.5f, 3.01f); lineTo(14.5f, 12f)
                lineToRelative(4.5f, 6f); horizontalLineTo(5f); lineToRelative(3.5f, -4.5f); close()
            }
        }
    }

    val Battery: ImageVector by lazy {
        makeIcon("Battery") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.67f, 4f); horizontalLineTo(14f); verticalLineTo(2f); horizontalLineToRelative(-4f)
                verticalLineToRelative(2f); horizontalLineTo(8.33f); curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f)
                verticalLineToRelative(15.33f); curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f)
                horizontalLineToRelative(7.33f); curveToRelative(0.74f, 0f, 1.34f, -0.6f, 1.34f, -1.33f)
                verticalLineTo(5.33f); curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f); close()
            }
        }
    }

    val Calendar: ImageVector by lazy {
        makeIcon("Calendar") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 3f); horizontalLineToRelative(-1f); verticalLineTo(1f); horizontalLineToRelative(-2f)
                verticalLineToRelative(2f); horizontalLineTo(8f); verticalLineTo(1f); horizontalLineTo(6f)
                verticalLineToRelative(2f); horizontalLineTo(5f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(8f); horizontalLineToRelative(14f); verticalLineToRelative(11f); close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        makeIcon("Clock") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f); curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
                moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                reflectiveCurveToRelative(3.58f, -8f, 8f, -8f); reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
                moveTo(12.5f, 7f); horizontalLineTo(11f); verticalLineToRelative(6f); lineToRelative(5.25f, 3.15f)
                lineToRelative(0.75f, -1.23f); lineToRelative(-4.5f, -2.67f); close()
            }
        }
    }

    val Info: ImageVector by lazy {
        makeIcon("Info") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f); reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
                moveTo(13f, 17f); horizontalLineToRelative(-2f); verticalLineToRelative(-6f); horizontalLineToRelative(2f)
                verticalLineToRelative(6f); close()
                moveTo(13f, 9f); horizontalLineToRelative(-2f); verticalLineTo(7f); horizontalLineToRelative(2f)
                verticalLineToRelative(2f); close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        makeIcon("Delete") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(8f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(7f); horizontalLineTo(6f)
                verticalLineToRelative(12f); close()
                moveTo(19f, 4f); horizontalLineToRelative(-3.5f); lineToRelative(-1f, -1f)
                horizontalLineToRelative(-5f); lineToRelative(-1f, 1f); horizontalLineTo(5f)
                verticalLineToRelative(2f); horizontalLineToRelative(14f); verticalLineTo(4f); close()
            }
        }
    }

    val Pin: ImageVector by lazy {
        makeIcon("Pin") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 12f); verticalLineTo(4f); horizontalLineToRelative(1f); verticalLineTo(2f)
                horizontalLineTo(7f); verticalLineToRelative(2f); horizontalLineToRelative(1f); verticalLineToRelative(8f)
                lineToRelative(-2f, 2f); verticalLineToRelative(2f); horizontalLineToRelative(5.2f); verticalLineToRelative(6f)
                horizontalLineToRelative(1.6f); verticalLineToRelative(-6f); horizontalLineTo(18f)
                verticalLineToRelative(-2f); lineToRelative(-2f, -2f); close()
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        makeIcon("VisibilityOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f); curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f)
                curveToRelative(0f, 0.65f, -0.13f, 1.26f, -0.36f, 1.83f); lineToRelative(2.92f, 2.92f)
                curveToRelative(1.51f, -1.26f, 2.7f, -2.89f, 3.43f, -4.75f)
                curveToRelative(-1.73f, -4.39f, -6f, -7.5f, -11f, -7.5f)
                curveToRelative(-1.4f, 0f, -2.74f, 0.25f, -3.98f, 0.7f); lineToRelative(2.16f, 2.16f)
                curveTo(10.74f, 7.13f, 11.35f, 7f, 12f, 7f); close()
                moveTo(2f, 4.27f); lineToRelative(2.28f, 2.28f); lineToRelative(0.46f, 0.46f)
                curveTo(3.08f, 8.3f, 1.78f, 10.02f, 1f, 12f)
                curveToRelative(1.73f, 4.39f, 6f, 7.5f, 11f, 7.5f)
                curveToRelative(1.55f, 0f, 3.03f, -0.3f, 4.38f, -0.84f); lineToRelative(0.42f, 0.42f)
                lineTo(19.73f, 22f); lineTo(21f, 20.73f); lineTo(3.27f, 3f); lineTo(2f, 4.27f); close()
            }
        }
    }

    val Location: ImageVector by lazy {
        makeIcon("Location") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
                curveToRelative(0f, 5.25f, 7f, 13f, 7f, 13f); reflectiveCurveToRelative(7f, -7.75f, 7f, -13f)
                curveToRelative(0f, -3.87f, -3.13f, -7f, -7f, -7f); close()
                moveTo(12f, 11.5f); curveToRelative(-1.38f, 0f, -2.5f, -1.12f, -2.5f, -2.5f)
                reflectiveCurveToRelative(1.12f, -2.5f, 2.5f, -2.5f); reflectiveCurveToRelative(2.5f, 1.12f, 2.5f, 2.5f)
                reflectiveCurveToRelative(-1.12f, 2.5f, -2.5f, 2.5f); close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        makeIcon("Refresh") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.65f, 6.35f); curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
                curveToRelative(-4.42f, 0f, -7.99f, 3.58f, -7.99f, 8f); reflectiveCurveToRelative(3.57f, 8f, 7.99f, 8f)
                curveToRelative(3.73f, 0f, 6.84f, -2.55f, 7.73f, -6f); horizontalLineToRelative(-2.08f)
                curveToRelative(-0.82f, 2.33f, -3.04f, 4f, -5.65f, 4f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
                reflectiveCurveToRelative(2.69f, -6f, 6f, -6f); curveToRelative(1.66f, 0f, 3.14f, 0.69f, 4.22f, 1.78f)
                lineTo(13f, 11f); horizontalLineToRelative(7f); verticalLineTo(4f); lineToRelative(-2.35f, 2.35f); close()
            }
        }
    }

    val Display: ImageVector by lazy {
        makeIcon("Display") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 8.69f); verticalLineTo(4f); horizontalLineToRelative(-4.69f); lineTo(12f, 0.69f)
                lineTo(8.69f, 4f); horizontalLineTo(4f); verticalLineToRelative(4.69f); lineTo(0.69f, 12f)
                lineTo(4f, 15.31f); verticalLineTo(20f); horizontalLineToRelative(4.69f); lineTo(12f, 23.31f)
                lineTo(15.31f, 20f); horizontalLineTo(20f); verticalLineToRelative(-4.69f); lineTo(23.31f, 12f)
                lineTo(20f, 8.69f); close()
                moveTo(12f, 18f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
                reflectiveCurveToRelative(2.69f, -6f, 6f, -6f); reflectiveCurveToRelative(6f, 2.69f, 6f, 6f)
                reflectiveCurveToRelative(-2.69f, 6f, -6f, 6f); close()
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        makeIcon("MusicNote") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f); verticalLineToRelative(10.55f)
                curveToRelative(-0.59f, -0.34f, -1.27f, -0.55f, -2f, -0.55f)
                curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
                reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
                verticalLineTo(7f); horizontalLineToRelative(4f); verticalLineTo(3f); horizontalLineToRelative(-6f); close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        makeIcon("Mic") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 14f)
                curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
                verticalLineTo(5f)
                curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
                reflectiveCurveTo(9f, 3.34f, 9f, 5f)
                verticalLineToRelative(6f)
                curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f); close()
                moveTo(17.3f, 11f)
                curveToRelative(0f, 3f, -2.54f, 5.1f, -5.3f, 5.1f)
                reflectiveCurveTo(6.7f, 14f, 6.7f, 11f)
                horizontalLineTo(5f)
                curveToRelative(0f, 3.41f, 2.72f, 6.23f, 6f, 6.72f)
                verticalLineTo(21f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-3.28f)
                curveToRelative(3.28f, -0.49f, 6f, -3.31f, 6f, -6.72f)
                horizontalLineToRelative(-1.7f); close()
            }
        }
    }

    val AppsGrid: ImageVector by lazy {
        makeIcon("AppsGrid") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 4f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineTo(4f); close()
                moveTo(10f, 4f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
                moveTo(16f, 4f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
                moveTo(4f, 10f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineTo(4f); close()
                moveTo(10f, 10f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
                moveTo(16f, 10f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
                moveTo(4f, 16f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineTo(4f); close()
                moveTo(10f, 16f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
                moveTo(16f, 16f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(-4f); close()
            }
        }
    }

    val Widgets: ImageVector by lazy {
        makeIcon("Widgets") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13f, 13f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineToRelative(-8f); horizontalLineToRelative(-8f); close()
                moveTo(3f, 21f); horizontalLineToRelative(8f); verticalLineToRelative(-8f); horizontalLineTo(3f); verticalLineToRelative(8f); close()
                moveTo(3f, 3f); verticalLineToRelative(8f); horizontalLineToRelative(8f); verticalLineTo(3f); horizontalLineTo(3f); close()
                moveTo(16.66f, 1.69f); lineTo(11f, 7.34f); lineTo(16.66f, 13f); lineToRelative(5.66f, -5.66f); lineToRelative(-5.66f, -5.65f); close()
            }
        }
    }

    val SwapArrows: ImageVector by lazy {
        makeIcon("SwapArrows") {
            path(fill = SolidColor(Color.Black)) {
                // Top arrow pointing right (->)
                moveTo(16f, 7f); horizontalLineTo(4f); verticalLineTo(9f); horizontalLineTo(16f)
                verticalLineTo(11.5f); lineTo(20f, 8f); lineTo(16f, 4.5f); close()
                // Bottom arrow pointing left (<-)
                moveTo(8f, 17f); horizontalLineTo(20f); verticalLineTo(15f); horizontalLineTo(8f)
                verticalLineTo(12.5f); lineTo(4f, 16f); lineTo(8f, 19.5f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        makeIcon("Lock") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 8f); horizontalLineToRelative(-1f); verticalLineTo(6f)
                curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f)
                reflectiveCurveTo(7f, 3.24f, 7f, 6f); verticalLineToRelative(2f); horizontalLineTo(6f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(10f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(10f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(12f, 17f); curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
                reflectiveCurveToRelative(0.9f, -2f, 2f, -2f); reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
                reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f); close()
                moveTo(15.1f, 8f); horizontalLineTo(8.9f); verticalLineTo(6f)
                curveToRelative(0f, -1.71f, 1.39f, -3.1f, 3.1f, -3.1f)
                curveToRelative(1.71f, 0f, 3.1f, 1.39f, 3.1f, 3.1f); verticalLineToRelative(2f); close()
            }
        }
    }
}
