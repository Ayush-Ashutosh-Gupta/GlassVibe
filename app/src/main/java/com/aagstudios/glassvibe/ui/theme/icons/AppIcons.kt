package com.aagstudios.glassvibe.ui.theme.icons

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Small local copies of the 61f icons this app uses (exact Material paths).
// Replaces the full extended icon set (about 87f MB of code before packing) with only these.

private var _directionsWalkAuto: ImageVector? = null

val Icons.AutoMirrored.Filled.DirectionsWalk: ImageVector
    get() {
        if (_directionsWalkAuto != null) return _directionsWalkAuto!!
        _directionsWalkAuto = ImageVector.Builder(name = "DirectionsWalk", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 5.5f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
                reflectiveCurveToRelative(-2f, 0.9f, -2f, 2f)
                reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                close()
                moveTo(9.8f, 8.9f)
                lineTo(7f, 23f)
                horizontalLineToRelative(2.1f)
                lineToRelative(1.8f, -8f)
                lineToRelative(2.1f, 2f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-7.5f)
                lineToRelative(-2.1f, -2f)
                lineToRelative(0.6f, -3f)
                curveTo(14.8f, 12f, 16.8f, 13f, 19f, 13f)
                verticalLineToRelative(-2f)
                curveToRelative(-1.9f, 0f, -3.5f, -1f, -4.3f, -2.4f)
                lineToRelative(-1f, -1.6f)
                curveToRelative(-0.4f, -0.6f, -1f, -1f, -1.7f, -1f)
                curveToRelative(-0.3f, 0f, -0.5f, 0.1f, -0.8f, 0.1f)
                lineTo(6f, 8.3f)
                verticalLineTo(13f)
                horizontalLineToRelative(2f)
                verticalLineTo(9.6f)
                lineToRelative(1.8f, -0.7f)
            }
        }.build()
        return _directionsWalkAuto!!
    }

private var _helpOutlineAuto: ImageVector? = null

val Icons.AutoMirrored.Filled.HelpOutline: ImageVector
    get() {
        if (_helpOutlineAuto != null) return _helpOutlineAuto!!
        _helpOutlineAuto = ImageVector.Builder(name = "HelpOutline", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 18f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2f)
                close()
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveToRelative(-4.41f, 0f, -8f, -3.59f, -8f, -8f)
                reflectiveCurveToRelative(3.59f, -8f, 8f, -8f)
                reflectiveCurveToRelative(8f, 3.59f, 8f, 8f)
                reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f)
                close()
                moveTo(12f, 6f)
                curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                horizontalLineToRelative(2f)
                curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f)
                reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
                curveToRelative(0f, 2f, -3f, 1.75f, -3f, 5f)
                horizontalLineToRelative(2f)
                curveToRelative(0f, -2.25f, 3f, -2.5f, 3f, -5f)
                curveToRelative(0f, -2.21f, -1.79f, -4f, -4f, -4f)
                close()
            }
        }.build()
        return _helpOutlineAuto!!
    }

private var _volumeOffAuto: ImageVector? = null

val Icons.AutoMirrored.Filled.VolumeOff: ImageVector
    get() {
        if (_volumeOffAuto != null) return _volumeOffAuto!!
        _volumeOffAuto = ImageVector.Builder(name = "VolumeOff", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16.5f, 12f)
                curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                verticalLineToRelative(2.21f)
                lineToRelative(2.45f, 2.45f)
                curveToRelative(0.03f, -0.2f, 0.05f, -0.41f, 0.05f, -0.63f)
                close()
                moveTo(19f, 12f)
                curveToRelative(0f, 0.94f, -0.2f, 1.82f, -0.54f, 2.64f)
                lineToRelative(1.51f, 1.51f)
                curveTo(20.63f, 14.91f, 21f, 13.5f, 21f, 12f)
                curveToRelative(0f, -4.28f, -2.99f, -7.86f, -7f, -8.77f)
                verticalLineToRelative(2.06f)
                curveToRelative(2.89f, 0.86f, 5f, 3.54f, 5f, 6.71f)
                close()
                moveTo(4.27f, 3f)
                lineTo(3f, 4.27f)
                lineTo(7.73f, 9f)
                lineTo(3f, 9f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(4f)
                lineToRelative(5f, 5f)
                verticalLineToRelative(-6.73f)
                lineToRelative(4.25f, 4.25f)
                curveToRelative(-0.67f, 0.52f, -1.42f, 0.93f, -2.25f, 1.18f)
                verticalLineToRelative(2.06f)
                curveToRelative(1.38f, -0.31f, 2.63f, -0.95f, 3.69f, -1.81f)
                lineTo(19.73f, 21f)
                lineTo(21f, 19.73f)
                lineToRelative(-9f, -9f)
                lineTo(4.27f, 3f)
                close()
                moveTo(12f, 4f)
                lineTo(9.91f, 6.09f)
                lineTo(12f, 8.18f)
                lineTo(12f, 4f)
                close()
            }
        }.build()
        return _volumeOffAuto!!
    }

private var _volumeUpAuto: ImageVector? = null

val Icons.AutoMirrored.Filled.VolumeUp: ImageVector
    get() {
        if (_volumeUpAuto != null) return _volumeUpAuto!!
        _volumeUpAuto = ImageVector.Builder(name = "VolumeUp", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(4f)
                lineToRelative(5f, 5f)
                lineTo(12f, 4f)
                lineTo(7f, 9f)
                lineTo(3f, 9f)
                close()
                moveTo(16.5f, 12f)
                curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
                verticalLineToRelative(8.05f)
                curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
                close()
                moveTo(14f, 3.23f)
                verticalLineToRelative(2.06f)
                curveToRelative(2.89f, 0.86f, 5f, 3.54f, 5f, 6.71f)
                reflectiveCurveToRelative(-2.11f, 5.85f, -5f, 6.71f)
                verticalLineToRelative(2.06f)
                curveToRelative(4.01f, -0.91f, 7f, -4.49f, 7f, -8.77f)
                reflectiveCurveToRelative(-2.99f, -7.86f, -7f, -8.77f)
                close()
            }
        }.build()
        return _volumeUpAuto!!
    }

private var _accessTime: ImageVector? = null

val Icons.Filled.AccessTime: ImageVector
    get() {
        if (_accessTime != null) return _accessTime!!
        _accessTime = ImageVector.Builder(name = "AccessTime", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.99f, 2f)
                curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                close()
                moveTo(12f, 20f)
                curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.5f, 7f)
                horizontalLineTo(11f)
                verticalLineToRelative(6f)
                lineToRelative(5.25f, 3.15f)
                lineToRelative(0.75f, -1.23f)
                lineToRelative(-4.5f, -2.67f)
                close()
            }
        }.build()
        return _accessTime!!
    }

private var _addHome: ImageVector? = null

val Icons.Filled.AddHome: ImageVector
    get() {
        if (_addHome != null) return _addHome!!
        _addHome = ImageVector.Builder(name = "AddHome", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 11f)
                curveToRelative(0.7f, 0f, 1.37f, 0.1f, 2f, 0.29f)
                verticalLineTo(9f)
                lineToRelative(-8f, -6f)
                lineTo(4f, 9f)
                verticalLineToRelative(12f)
                horizontalLineToRelative(7.68f)
                curveTo(11.25f, 20.09f, 11f, 19.08f, 11f, 18f)
                curveTo(11f, 14.13f, 14.13f, 11f, 18f, 11f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 13f)
                curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 5f)
                reflectiveCurveToRelative(2.24f, 5f, 5f, 5f)
                reflectiveCurveToRelative(5f, -2.24f, 5f, -5f)
                reflectiveCurveTo(20.76f, 13f, 18f, 13f)
                close()
                moveTo(21f, 18.5f)
                horizontalLineToRelative(-2.5f)
                verticalLineTo(21f)
                horizontalLineToRelative(-1f)
                verticalLineToRelative(-2.5f)
                horizontalLineTo(15f)
                verticalLineToRelative(-1f)
                horizontalLineToRelative(2.5f)
                verticalLineTo(15f)
                horizontalLineToRelative(1f)
                verticalLineToRelative(2.5f)
                horizontalLineTo(21f)
                verticalLineTo(18.5f)
                close()
            }
        }.build()
        return _addHome!!
    }

private var _air: ImageVector? = null

val Icons.Filled.Air: ImageVector
    get() {
        if (_air != null) return _air!!
        _air = ImageVector.Builder(name = "Air", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.5f, 17f)
                curveToRelative(0f, 1.65f, -1.35f, 3f, -3f, 3f)
                reflectiveCurveToRelative(-3f, -1.35f, -3f, -3f)
                horizontalLineToRelative(2f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                horizontalLineTo(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(9.5f)
                curveTo(13.15f, 14f, 14.5f, 15.35f, 14.5f, 17f)
                close()
                moveTo(19f, 6.5f)
                curveTo(19f, 4.57f, 17.43f, 3f, 15.5f, 3f)
                reflectiveCurveTo(12f, 4.57f, 12f, 6.5f)
                horizontalLineToRelative(2f)
                curveTo(14f, 5.67f, 14.67f, 5f, 15.5f, 5f)
                reflectiveCurveTo(17f, 5.67f, 17f, 6.5f)
                reflectiveCurveTo(16.33f, 8f, 15.5f, 8f)
                horizontalLineTo(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(13.5f)
                curveTo(17.43f, 10f, 19f, 8.43f, 19f, 6.5f)
                close()
                moveTo(18.5f, 11f)
                horizontalLineTo(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(16.5f)
                curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f)
                reflectiveCurveTo(19.33f, 16f, 18.5f, 16f)
                verticalLineToRelative(2f)
                curveToRelative(1.93f, 0f, 3.5f, -1.57f, 3.5f, -3.5f)
                reflectiveCurveTo(20.43f, 11f, 18.5f, 11f)
                close()
            }
        }.build()
        return _air!!
    }

private var _album: ImageVector? = null

val Icons.Filled.Album: ImageVector
    get() {
        if (_album != null) return _album!!
        _album = ImageVector.Builder(name = "Album", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 16.5f)
                curveToRelative(-2.49f, 0f, -4.5f, -2.01f, -4.5f, -4.5f)
                reflectiveCurveTo(9.51f, 7.5f, 12f, 7.5f)
                reflectiveCurveToRelative(4.5f, 2.01f, 4.5f, 4.5f)
                reflectiveCurveToRelative(-2.01f, 4.5f, -4.5f, 4.5f)
                close()
                moveTo(12f, 11f)
                curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                close()
            }
        }.build()
        return _album!!
    }

private var _apps: ImageVector? = null

val Icons.Filled.Apps: ImageVector
    get() {
        if (_apps != null) return _apps!!
        _apps = ImageVector.Builder(name = "Apps", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 8f)
                horizontalLineToRelative(4f)
                lineTo(8f, 4f)
                lineTo(4f, 4f)
                verticalLineToRelative(4f)
                close()
                moveTo(10f, 20f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(4f)
                close()
                moveTo(4f, 20f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                lineTo(4f, 16f)
                verticalLineToRelative(4f)
                close()
                moveTo(4f, 14f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                lineTo(4f, 10f)
                verticalLineToRelative(4f)
                close()
                moveTo(10f, 14f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(4f)
                close()
                moveTo(16f, 4f)
                verticalLineToRelative(4f)
                horizontalLineToRelative(4f)
                lineTo(20f, 4f)
                horizontalLineToRelative(-4f)
                close()
                moveTo(10f, 8f)
                horizontalLineToRelative(4f)
                lineTo(14f, 4f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(4f)
                close()
                moveTo(16f, 14f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(4f)
                close()
                moveTo(16f, 20f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-4f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(4f)
                close()
            }
        }.build()
        return _apps!!
    }

private var _autoAwesome: ImageVector? = null

val Icons.Filled.AutoAwesome: ImageVector
    get() {
        if (_autoAwesome != null) return _autoAwesome!!
        _autoAwesome = ImageVector.Builder(name = "AutoAwesome", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 9f)
                lineToRelative(1.25f, -2.75f)
                lineTo(23f, 5f)
                lineToRelative(-2.75f, -1.25f)
                lineTo(19f, 1f)
                lineToRelative(-1.25f, 2.75f)
                lineTo(15f, 5f)
                lineToRelative(2.75f, 1.25f)
                lineTo(19f, 9f)
                close()
                moveTo(11.5f, 9.5f)
                lineTo(9f, 4f)
                lineTo(6.5f, 9.5f)
                lineTo(1f, 12f)
                lineToRelative(5.5f, 2.5f)
                lineTo(9f, 20f)
                lineToRelative(2.5f, -5.5f)
                lineTo(17f, 12f)
                lineToRelative(-5.5f, -2.5f)
                close()
                moveTo(19f, 15f)
                lineToRelative(-1.25f, 2.75f)
                lineTo(15f, 19f)
                lineToRelative(2.75f, 1.25f)
                lineTo(19f, 23f)
                lineToRelative(1.25f, -2.75f)
                lineTo(23f, 19f)
                lineToRelative(-2.75f, -1.25f)
                lineTo(19f, 15f)
                close()
            }
        }.build()
        return _autoAwesome!!
    }

private var _batteryChargingFull: ImageVector? = null

val Icons.Filled.BatteryChargingFull: ImageVector
    get() {
        if (_batteryChargingFull != null) return _batteryChargingFull!!
        _batteryChargingFull = ImageVector.Builder(name = "BatteryChargingFull", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.67f, 4f)
                horizontalLineTo(14f)
                verticalLineTo(2f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(2f)
                horizontalLineTo(8.33f)
                curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f)
                verticalLineToRelative(15.33f)
                curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f)
                horizontalLineToRelative(7.33f)
                curveToRelative(0.74f, 0f, 1.34f, -0.6f, 1.34f, -1.33f)
                verticalLineTo(5.33f)
                curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f)
                close()
                moveTo(11f, 20f)
                verticalLineToRelative(-5.5f)
                horizontalLineTo(9f)
                lineTo(13f, 7f)
                verticalLineToRelative(5.5f)
                horizontalLineToRelative(2f)
                lineTo(11f, 20f)
                close()
            }
        }.build()
        return _batteryChargingFull!!
    }

private var _batteryStd: ImageVector? = null

val Icons.Filled.BatteryStd: ImageVector
    get() {
        if (_batteryStd != null) return _batteryStd!!
        _batteryStd = ImageVector.Builder(name = "BatteryStd", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.67f, 4f)
                horizontalLineTo(14f)
                verticalLineTo(2f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(2f)
                horizontalLineTo(8.33f)
                curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f)
                verticalLineToRelative(15.33f)
                curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f)
                horizontalLineToRelative(7.33f)
                curveToRelative(0.74f, 0f, 1.34f, -0.6f, 1.34f, -1.33f)
                verticalLineTo(5.33f)
                curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f)
                close()
            }
        }.build()
        return _batteryStd!!
    }

private var _bookmark: ImageVector? = null

val Icons.Filled.Bookmark: ImageVector
    get() {
        if (_bookmark != null) return _bookmark!!
        _bookmark = ImageVector.Builder(name = "Bookmark", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 3f)
                horizontalLineTo(7f)
                curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                lineTo(5f, 21f)
                lineToRelative(7f, -3f)
                lineToRelative(7f, 3f)
                verticalLineTo(5f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
            }
        }.build()
        return _bookmark!!
    }

private var _bookmarkAdd: ImageVector? = null

val Icons.Filled.BookmarkAdd: ImageVector
    get() {
        if (_bookmarkAdd != null) return _bookmarkAdd!!
        _bookmarkAdd = ImageVector.Builder(name = "BookmarkAdd", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 7f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(-2f)
                verticalLineTo(7f)
                horizontalLineToRelative(-2f)
                verticalLineTo(5f)
                horizontalLineToRelative(2f)
                verticalLineTo(3f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineTo(7f)
                close()
                moveTo(19f, 21f)
                lineToRelative(-7f, -3f)
                lineToRelative(-7f, 3f)
                verticalLineTo(5f)
                curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f)
                lineToRelative(7f, 0f)
                curveToRelative(-0.63f, 0.84f, -1f, 1.87f, -1f, 3f)
                curveToRelative(0f, 2.76f, 2.24f, 5f, 5f, 5f)
                curveToRelative(0.34f, 0f, 0.68f, -0.03f, 1f, -0.1f)
                verticalLineTo(21f)
                close()
            }
        }.build()
        return _bookmarkAdd!!
    }

private var _bookmarkBorder: ImageVector? = null

val Icons.Filled.BookmarkBorder: ImageVector
    get() {
        if (_bookmarkBorder != null) return _bookmarkBorder!!
        _bookmarkBorder = ImageVector.Builder(name = "BookmarkBorder", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 3f)
                lineTo(7f, 3f)
                curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                lineTo(5f, 21f)
                lineToRelative(7f, -3f)
                lineToRelative(7f, 3f)
                lineTo(19f, 5f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
                moveTo(17f, 18f)
                lineToRelative(-5f, -2.18f)
                lineTo(7f, 18f)
                lineTo(7f, 5f)
                horizontalLineToRelative(10f)
                verticalLineToRelative(13f)
                close()
            }
        }.build()
        return _bookmarkBorder!!
    }

private var _calendarToday: ImageVector? = null

val Icons.Filled.CalendarToday: ImageVector
    get() {
        if (_calendarToday != null) return _calendarToday!!
        _calendarToday = ImageVector.Builder(name = "CalendarToday", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 3f)
                horizontalLineToRelative(-1f)
                lineTo(19f, 1f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2f)
                lineTo(7f, 3f)
                lineTo(7f, 1f)
                lineTo(5f, 1f)
                verticalLineToRelative(2f)
                lineTo(4f, 3f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(16f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                lineTo(22f, 5f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
                moveTo(20f, 21f)
                lineTo(4f, 21f)
                lineTo(4f, 8f)
                horizontalLineToRelative(16f)
                verticalLineToRelative(13f)
                close()
            }
        }.build()
        return _calendarToday!!
    }

private var _contentCopy: ImageVector? = null

val Icons.Filled.ContentCopy: ImageVector
    get() {
        if (_contentCopy != null) return _contentCopy!!
        _contentCopy = ImageVector.Builder(name = "ContentCopy", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f)
                lineTo(4f, 1f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(14f)
                horizontalLineToRelative(2f)
                lineTo(4f, 3f)
                horizontalLineToRelative(12f)
                lineTo(16f, 1f)
                close()
                moveTo(19f, 5f)
                lineTo(8f, 5f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(14f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(11f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                lineTo(21f, 7f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                close()
                moveTo(19f, 21f)
                lineTo(8f, 21f)
                lineTo(8f, 7f)
                horizontalLineToRelative(11f)
                verticalLineToRelative(14f)
                close()
            }
        }.build()
        return _contentCopy!!
    }

private var _currencyBitcoin: ImageVector? = null

val Icons.Filled.CurrencyBitcoin: ImageVector
    get() {
        if (_currencyBitcoin != null) return _currencyBitcoin!!
        _currencyBitcoin = ImageVector.Builder(name = "CurrencyBitcoin", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.06f, 11.57f)
                curveTo(17.65f, 10.88f, 18f, 9.98f, 18f, 9f)
                curveToRelative(0f, -1.86f, -1.27f, -3.43f, -3f, -3.87f)
                lineTo(15f, 3f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(-2f)
                verticalLineTo(3f)
                horizontalLineTo(9f)
                verticalLineToRelative(2f)
                horizontalLineTo(6f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(10f)
                horizontalLineTo(6f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f)
                curveTo(19f, 13.55f, 18.22f, 12.27f, 17.06f, 11.57f)
                close()
                moveTo(10f, 7f)
                horizontalLineToRelative(4f)
                curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f)
                horizontalLineToRelative(-4f)
                verticalLineTo(7f)
                close()
                moveTo(15f, 17f)
                horizontalLineToRelative(-5f)
                verticalLineToRelative(-4f)
                horizontalLineToRelative(5f)
                curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                reflectiveCurveTo(16.1f, 17f, 15f, 17f)
                close()
            }
        }.build()
        return _currencyBitcoin!!
    }

private var _darkMode: ImageVector? = null

val Icons.Filled.DarkMode: ImageVector
    get() {
        if (_darkMode != null) return _darkMode!!
        _darkMode = ImageVector.Builder(name = "DarkMode", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
                reflectiveCurveToRelative(4.03f, 9f, 9f, 9f)
                reflectiveCurveToRelative(9f, -4.03f, 9f, -9f)
                curveToRelative(0f, -0.46f, -0.04f, -0.92f, -0.1f, -1.36f)
                curveToRelative(-0.98f, 1.37f, -2.58f, 2.26f, -4.4f, 2.26f)
                curveToRelative(-2.98f, 0f, -5.4f, -2.42f, -5.4f, -5.4f)
                curveToRelative(0f, -1.81f, 0.89f, -3.42f, 2.26f, -4.4f)
                curveTo(12.92f, 3.04f, 12.46f, 3f, 12f, 3f)
                lineTo(12f, 3f)
                close()
            }
        }.build()
        return _darkMode!!
    }

private var _editNote: ImageVector? = null

val Icons.Filled.EditNote: ImageVector
    get() {
        if (_editNote != null) return _editNote!!
        _editNote = ImageVector.Builder(name = "EditNote", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 10f)
                horizontalLineToRelative(11f)
                verticalLineToRelative(2f)
                horizontalLineTo(3f)
                verticalLineTo(10f)
                close()
                moveTo(3f, 8f)
                horizontalLineToRelative(11f)
                verticalLineTo(6f)
                horizontalLineTo(3f)
                verticalLineTo(8f)
                close()
                moveTo(3f, 16f)
                horizontalLineToRelative(7f)
                verticalLineToRelative(-2f)
                horizontalLineTo(3f)
                verticalLineTo(16f)
                close()
                moveTo(18.01f, 12.87f)
                lineToRelative(0.71f, -0.71f)
                curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0f)
                lineToRelative(0.71f, 0.71f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(-0.71f, 0.71f)
                lineTo(18.01f, 12.87f)
                close()
                moveTo(17.3f, 13.58f)
                lineToRelative(-5.3f, 5.3f)
                verticalLineTo(21f)
                horizontalLineToRelative(2.12f)
                lineToRelative(5.3f, -5.3f)
                lineTo(17.3f, 13.58f)
                close()
            }
        }.build()
        return _editNote!!
    }

private var _emojiEvents: ImageVector? = null

val Icons.Filled.EmojiEvents: ImageVector
    get() {
        if (_emojiEvents != null) return _emojiEvents!!
        _emojiEvents = ImageVector.Builder(name = "EmojiEvents", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 5f)
                horizontalLineToRelative(-2f)
                verticalLineTo(3f)
                horizontalLineTo(7f)
                verticalLineToRelative(2f)
                horizontalLineTo(5f)
                curveTo(3.9f, 5f, 3f, 5.9f, 3f, 7f)
                verticalLineToRelative(1f)
                curveToRelative(0f, 2.55f, 1.92f, 4.63f, 4.39f, 4.94f)
                curveToRelative(0.63f, 1.5f, 1.98f, 2.63f, 3.61f, 2.96f)
                verticalLineTo(19f)
                horizontalLineTo(7f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(10f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(-3.1f)
                curveToRelative(1.63f, -0.33f, 2.98f, -1.46f, 3.61f, -2.96f)
                curveTo(19.08f, 12.63f, 21f, 10.55f, 21f, 8f)
                verticalLineTo(7f)
                curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
                close()
                moveTo(5f, 8f)
                verticalLineTo(7f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(3.82f)
                curveTo(5.84f, 10.4f, 5f, 9.3f, 5f, 8f)
                close()
                moveTo(19f, 8f)
                curveToRelative(0f, 1.3f, -0.84f, 2.4f, -2f, 2.82f)
                verticalLineTo(7f)
                horizontalLineToRelative(2f)
                verticalLineTo(8f)
                close()
            }
        }.build()
        return _emojiEvents!!
    }

private var _expandLess: ImageVector? = null

val Icons.Filled.ExpandLess: ImageVector
    get() {
        if (_expandLess != null) return _expandLess!!
        _expandLess = ImageVector.Builder(name = "ExpandLess", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 8f)
                lineToRelative(-6f, 6f)
                lineToRelative(1.41f, 1.41f)
                lineTo(12f, 10.83f)
                lineToRelative(4.59f, 4.58f)
                lineTo(18f, 14f)
                close()
            }
        }.build()
        return _expandLess!!
    }

private var _explore: ImageVector? = null

val Icons.Filled.Explore: ImageVector
    get() {
        if (_explore != null) return _explore!!
        _explore = ImageVector.Builder(name = "Explore", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.9f)
                curveToRelative(-0.61f, 0f, -1.1f, 0.49f, -1.1f, 1.1f)
                reflectiveCurveToRelative(0.49f, 1.1f, 1.1f, 1.1f)
                curveToRelative(0.61f, 0f, 1.1f, -0.49f, 1.1f, -1.1f)
                reflectiveCurveToRelative(-0.49f, -1.1f, -1.1f, -1.1f)
                close()
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(14.19f, 14.19f)
                lineTo(6f, 18f)
                lineToRelative(3.81f, -8.19f)
                lineTo(18f, 6f)
                lineToRelative(-3.81f, 8.19f)
                close()
            }
        }.build()
        return _explore!!
    }

private var _flag: ImageVector? = null

val Icons.Filled.Flag: ImageVector
    get() {
        if (_flag != null) return _flag!!
        _flag = ImageVector.Builder(name = "Flag", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.4f, 6f)
                lineTo(14f, 4f)
                horizontalLineTo(5f)
                verticalLineToRelative(17f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-7f)
                horizontalLineToRelative(5.6f)
                lineToRelative(0.4f, 2f)
                horizontalLineToRelative(7f)
                verticalLineTo(6f)
                close()
            }
        }.build()
        return _flag!!
    }

private var _formatQuote: ImageVector? = null

val Icons.Filled.FormatQuote: ImageVector
    get() {
        if (_formatQuote != null) return _formatQuote!!
        _formatQuote = ImageVector.Builder(name = "FormatQuote", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 17f)
                horizontalLineToRelative(3f)
                lineToRelative(2f, -4f)
                lineTo(11f, 7f)
                lineTo(5f, 7f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(3f)
                close()
                moveTo(14f, 17f)
                horizontalLineToRelative(3f)
                lineToRelative(2f, -4f)
                lineTo(19f, 7f)
                horizontalLineToRelative(-6f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(3f)
                close()
            }
        }.build()
        return _formatQuote!!
    }

private var _headphones: ImageVector? = null

val Icons.Filled.Headphones: ImageVector
    get() {
        if (_headphones != null) return _headphones!!
        _headphones = ImageVector.Builder(name = "Headphones", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
                verticalLineToRelative(7f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(-8f)
                horizontalLineTo(5f)
                verticalLineToRelative(-1f)
                curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f)
                reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
                verticalLineToRelative(1f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(8f)
                horizontalLineToRelative(4f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineToRelative(-7f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                close()
            }
        }.build()
        return _headphones!!
    }

private var _hourglassTop: ImageVector? = null

val Icons.Filled.HourglassTop: ImageVector
    get() {
        if (_hourglassTop != null) return _hourglassTop!!
        _hourglassTop = ImageVector.Builder(name = "HourglassTop", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 2f)
                lineToRelative(0.01f, 6f)
                lineTo(10f, 12f)
                lineToRelative(-3.99f, 4.01f)
                lineTo(6f, 22f)
                horizontalLineToRelative(12f)
                verticalLineToRelative(-6f)
                lineToRelative(-4f, -4f)
                lineToRelative(4f, -3.99f)
                verticalLineTo(2f)
                horizontalLineTo(6f)
                close()
                moveTo(16f, 16.5f)
                verticalLineTo(20f)
                horizontalLineTo(8f)
                verticalLineToRelative(-3.5f)
                lineToRelative(4f, -4f)
                lineTo(16f, 16.5f)
                close()
            }
        }.build()
        return _hourglassTop!!
    }

private var _layers: ImageVector? = null

val Icons.Filled.Layers: ImageVector
    get() {
        if (_layers != null) return _layers!!
        _layers = ImageVector.Builder(name = "Layers", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.99f, 18.54f)
                lineToRelative(-7.37f, -5.73f)
                lineTo(3f, 14.07f)
                lineToRelative(9f, 7f)
                lineToRelative(9f, -7f)
                lineToRelative(-1.63f, -1.27f)
                lineToRelative(-7.38f, 5.74f)
                close()
                moveTo(12f, 16f)
                lineToRelative(7.36f, -5.73f)
                lineTo(21f, 9f)
                lineToRelative(-9f, -7f)
                lineToRelative(-9f, 7f)
                lineToRelative(1.63f, 1.27f)
                lineTo(12f, 16f)
                close()
            }
        }.build()
        return _layers!!
    }

private var _lightMode: ImageVector? = null

val Icons.Filled.LightMode: ImageVector
    get() {
        if (_lightMode != null) return _lightMode!!
        _lightMode = ImageVector.Builder(name = "LightMode", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f)
                curveToRelative(-2.76f, 0f, -5f, 2.24f, -5f, 5f)
                reflectiveCurveToRelative(2.24f, 5f, 5f, 5f)
                reflectiveCurveToRelative(5f, -2.24f, 5f, -5f)
                reflectiveCurveTo(14.76f, 7f, 12f, 7f)
                lineTo(12f, 7f)
                close()
                moveTo(2f, 13f)
                lineToRelative(2f, 0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                lineToRelative(-2f, 0f)
                curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                reflectiveCurveTo(1.45f, 13f, 2f, 13f)
                close()
                moveTo(20f, 13f)
                lineToRelative(2f, 0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                reflectiveCurveToRelative(-0.45f, -1f, -1f, -1f)
                lineToRelative(-2f, 0f)
                curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
                reflectiveCurveTo(19.45f, 13f, 20f, 13f)
                close()
                moveTo(11f, 2f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                verticalLineTo(2f)
                curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                reflectiveCurveTo(11f, 1.45f, 11f, 2f)
                close()
                moveTo(11f, 20f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
                verticalLineToRelative(-2f)
                curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                curveTo(11.45f, 19f, 11f, 19.45f, 11f, 20f)
                close()
                moveTo(5.99f, 4.58f)
                curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                lineToRelative(1.06f, 1.06f)
                curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                reflectiveCurveToRelative(0.39f, -1.03f, 0f, -1.41f)
                lineTo(5.99f, 4.58f)
                close()
                moveTo(18.36f, 16.95f)
                curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                lineToRelative(1.06f, 1.06f)
                curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.41f, 0f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                lineTo(18.36f, 16.95f)
                close()
                moveTo(19.42f, 5.99f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                lineToRelative(-1.06f, 1.06f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                lineTo(19.42f, 5.99f)
                close()
                moveTo(7.05f, 18.36f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.03f, 0f, -1.41f)
                curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.41f, 0f)
                lineToRelative(-1.06f, 1.06f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0f, 1.41f)
                reflectiveCurveToRelative(1.03f, 0.39f, 1.41f, 0f)
                lineTo(7.05f, 18.36f)
                close()
            }
        }.build()
        return _lightMode!!
    }

private var _localFireDepartment: ImageVector? = null

val Icons.Filled.LocalFireDepartment: ImageVector
    get() {
        if (_localFireDepartment != null) return _localFireDepartment!!
        _localFireDepartment = ImageVector.Builder(name = "LocalFireDepartment", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 12.9f)
                lineToRelative(-2.13f, 2.09f)
                curveTo(9.31f, 15.55f, 9f, 16.28f, 9f, 17.06f)
                curveTo(9f, 18.68f, 10.35f, 20f, 12f, 20f)
                reflectiveCurveToRelative(3f, -1.32f, 3f, -2.94f)
                curveToRelative(0f, -0.78f, -0.31f, -1.52f, -0.87f, -2.07f)
                lineTo(12f, 12.9f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 6f)
                lineToRelative(-0.44f, 0.55f)
                curveTo(14.38f, 8.02f, 12f, 7.19f, 12f, 5.3f)
                verticalLineTo(2f)
                curveToRelative(0f, 0f, -8f, 4f, -8f, 11f)
                curveToRelative(0f, 2.92f, 1.56f, 5.47f, 3.89f, 6.86f)
                curveTo(7.33f, 19.07f, 7f, 18.1f, 7f, 17.06f)
                curveToRelative(0f, -1.32f, 0.52f, -2.56f, 1.47f, -3.5f)
                lineTo(12f, 10.1f)
                lineToRelative(3.53f, 3.47f)
                curveToRelative(0.95f, 0.93f, 1.47f, 2.17f, 1.47f, 3.5f)
                curveToRelative(0f, 1.02f, -0.31f, 1.96f, -0.85f, 2.75f)
                curveToRelative(1.89f, -1.15f, 3.29f, -3.06f, 3.71f, -5.3f)
                curveTo(20.52f, 10.97f, 18.79f, 7.62f, 16f, 6f)
                close()
            }
        }.build()
        return _localFireDepartment!!
    }

private var _memory: ImageVector? = null

val Icons.Filled.Memory: ImageVector
    get() {
        if (_memory != null) return _memory!!
        _memory = ImageVector.Builder(name = "Memory", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 9f)
                lineTo(9f, 9f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(6f)
                lineTo(15f, 9f)
                close()
                moveTo(13f, 13f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                close()
                moveTo(21f, 11f)
                lineTo(21f, 9f)
                horizontalLineToRelative(-2f)
                lineTo(19f, 7f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                horizontalLineToRelative(-2f)
                lineTo(15f, 3f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(-2f)
                lineTo(11f, 3f)
                lineTo(9f, 3f)
                verticalLineToRelative(2f)
                lineTo(7f, 5f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(2f)
                lineTo(3f, 9f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                lineTo(3f, 13f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                close()
                moveTo(17f, 17f)
                lineTo(7f, 17f)
                lineTo(7f, 7f)
                horizontalLineToRelative(10f)
                verticalLineToRelative(10f)
                close()
            }
        }.build()
        return _memory!!
    }

private var _musicNote: ImageVector? = null

val Icons.Filled.MusicNote: ImageVector
    get() {
        if (_musicNote != null) return _musicNote!!
        _musicNote = ImageVector.Builder(name = "MusicNote", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                verticalLineToRelative(10.55f)
                curveToRelative(-0.59f, -0.34f, -1.27f, -0.55f, -2f, -0.55f)
                curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
                reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
                verticalLineTo(7f)
                horizontalLineToRelative(4f)
                verticalLineTo(3f)
                horizontalLineToRelative(-6f)
                close()
            }
        }.build()
        return _musicNote!!
    }

private var _myLocation: ImageVector? = null

val Icons.Filled.MyLocation: ImageVector
    get() {
        if (_myLocation != null) return _myLocation!!
        _myLocation = ImageVector.Builder(name = "MyLocation", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 8f)
                curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
                reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
                reflectiveCurveToRelative(-1.79f, -4f, -4f, -4f)
                close()
                moveTo(20.94f, 11f)
                curveToRelative(-0.46f, -4.17f, -3.77f, -7.48f, -7.94f, -7.94f)
                lineTo(13f, 1f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2.06f)
                curveTo(6.83f, 3.52f, 3.52f, 6.83f, 3.06f, 11f)
                lineTo(1f, 11f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2.06f)
                curveToRelative(0.46f, 4.17f, 3.77f, 7.48f, 7.94f, 7.94f)
                lineTo(11f, 23f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(-2.06f)
                curveToRelative(4.17f, -0.46f, 7.48f, -3.77f, 7.94f, -7.94f)
                lineTo(23f, 13f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-2.06f)
                close()
                moveTo(12f, 19f)
                curveToRelative(-3.87f, 0f, -7f, -3.13f, -7f, -7f)
                reflectiveCurveToRelative(3.13f, -7f, 7f, -7f)
                reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
                reflectiveCurveToRelative(-3.13f, 7f, -7f, 7f)
                close()
            }
        }.build()
        return _myLocation!!
    }

private var _nightsStay: ImageVector? = null

val Icons.Filled.NightsStay: ImageVector
    get() {
        if (_nightsStay != null) return _nightsStay!!
        _nightsStay = ImageVector.Builder(name = "NightsStay", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.1f, 12.08f)
                curveTo(8.77f, 7.57f, 10.6f, 3.6f, 11.63f, 2.01f)
                curveTo(6.27f, 2.2f, 1.98f, 6.59f, 1.98f, 12f)
                curveToRelative(0f, 0.14f, 0.02f, 0.28f, 0.02f, 0.42f)
                curveTo(2.62f, 12.15f, 3.29f, 12f, 4f, 12f)
                curveToRelative(1.66f, 0f, 3.18f, 0.83f, 4.1f, 2.15f)
                curveTo(9.77f, 14.63f, 11f, 16.17f, 11f, 18f)
                curveToRelative(0f, 1.52f, -0.87f, 2.83f, -2.12f, 3.51f)
                curveToRelative(0.98f, 0.32f, 2.03f, 0.5f, 3.11f, 0.5f)
                curveToRelative(3.5f, 0f, 6.58f, -1.8f, 8.37f, -4.52f)
                curveTo(18f, 17.72f, 13.38f, 16.52f, 11.1f, 12.08f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 16f)
                lineToRelative(-0.18f, 0f)
                curveTo(6.4f, 14.84f, 5.3f, 14f, 4f, 14f)
                curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
                reflectiveCurveToRelative(1.34f, 3f, 3f, 3f)
                curveToRelative(0.62f, 0f, 2.49f, 0f, 3f, 0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                curveTo(9f, 16.9f, 8.1f, 16f, 7f, 16f)
                close()
            }
        }.build()
        return _nightsStay!!
    }

private var _notificationsActive: ImageVector? = null

val Icons.Filled.NotificationsActive: ImageVector
    get() {
        if (_notificationsActive != null) return _notificationsActive!!
        _notificationsActive = ImageVector.Builder(name = "NotificationsActive", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.58f, 4.08f)
                lineTo(6.15f, 2.65f)
                curveTo(3.75f, 4.48f, 2.17f, 7.3f, 2.03f, 10.5f)
                horizontalLineToRelative(2f)
                curveToRelative(0.15f, -2.65f, 1.51f, -4.97f, 3.55f, -6.42f)
                close()
                moveTo(19.97f, 10.5f)
                horizontalLineToRelative(2f)
                curveToRelative(-0.15f, -3.2f, -1.73f, -6.02f, -4.12f, -7.85f)
                lineToRelative(-1.42f, 1.43f)
                curveToRelative(2.02f, 1.45f, 3.39f, 3.77f, 3.54f, 6.42f)
                close()
                moveTo(18f, 11f)
                curveToRelative(0f, -3.07f, -1.64f, -5.64f, -4.5f, -6.32f)
                lineTo(13.5f, 4f)
                curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                verticalLineToRelative(0.68f)
                curveTo(7.63f, 5.36f, 6f, 7.92f, 6f, 11f)
                verticalLineToRelative(5f)
                lineToRelative(-2f, 2f)
                verticalLineToRelative(1f)
                horizontalLineToRelative(16f)
                verticalLineToRelative(-1f)
                lineToRelative(-2f, -2f)
                verticalLineToRelative(-5f)
                close()
                moveTo(12f, 22f)
                curveToRelative(0.14f, 0f, 0.27f, -0.01f, 0.4f, -0.04f)
                curveToRelative(0.65f, -0.14f, 1.18f, -0.58f, 1.44f, -1.18f)
                curveToRelative(0.1f, -0.24f, 0.15f, -0.5f, 0.15f, -0.78f)
                horizontalLineToRelative(-4f)
                curveToRelative(0.01f, 1.1f, 0.9f, 2f, 2.01f, 2f)
                close()
            }
        }.build()
        return _notificationsActive!!
    }

private var _palette: ImageVector? = null

val Icons.Filled.Palette: ImageVector
    get() {
        if (_palette != null) return _palette!!
        _palette = ImageVector.Builder(name = "Palette", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.49f, 2f, 2f, 6.49f, 2f, 12f)
                reflectiveCurveToRelative(4.49f, 10f, 10f, 10f)
                curveToRelative(1.38f, 0f, 2.5f, -1.12f, 2.5f, -2.5f)
                curveToRelative(0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
                curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
                curveToRelative(0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                horizontalLineTo(16f)
                curveToRelative(3.31f, 0f, 6f, -2.69f, 6f, -6f)
                curveTo(22f, 6.04f, 17.51f, 2f, 12f, 2f)
                close()
                moveTo(17.5f, 13f)
                curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
                reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                curveTo(19f, 12.33f, 18.33f, 13f, 17.5f, 13f)
                close()
                moveTo(14.5f, 9f)
                curveTo(13.67f, 9f, 13f, 8.33f, 13f, 7.5f)
                curveTo(13f, 6.67f, 13.67f, 6f, 14.5f, 6f)
                reflectiveCurveTo(16f, 6.67f, 16f, 7.5f)
                curveTo(16f, 8.33f, 15.33f, 9f, 14.5f, 9f)
                close()
                moveTo(5f, 11.5f)
                curveTo(5f, 10.67f, 5.67f, 10f, 6.5f, 10f)
                reflectiveCurveTo(8f, 10.67f, 8f, 11.5f)
                curveTo(8f, 12.33f, 7.33f, 13f, 6.5f, 13f)
                reflectiveCurveTo(5f, 12.33f, 5f, 11.5f)
                close()
                moveTo(11f, 7.5f)
                curveTo(11f, 8.33f, 10.33f, 9f, 9.5f, 9f)
                reflectiveCurveTo(8f, 8.33f, 8f, 7.5f)
                curveTo(8f, 6.67f, 8.67f, 6f, 9.5f, 6f)
                reflectiveCurveTo(11f, 6.67f, 11f, 7.5f)
                close()
            }
        }.build()
        return _palette!!
    }

private var _pause: ImageVector? = null

val Icons.Filled.Pause: ImageVector
    get() {
        if (_pause != null) return _pause!!
        _pause = ImageVector.Builder(name = "Pause", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f)
                horizontalLineToRelative(4f)
                lineTo(10f, 5f)
                lineTo(6f, 5f)
                verticalLineToRelative(14f)
                close()
                moveTo(14f, 5f)
                verticalLineToRelative(14f)
                horizontalLineToRelative(4f)
                lineTo(18f, 5f)
                horizontalLineToRelative(-4f)
                close()
            }
        }.build()
        return _pause!!
    }

private var _phoneAndroid: ImageVector? = null

val Icons.Filled.PhoneAndroid: ImageVector
    get() {
        if (_phoneAndroid != null) return _phoneAndroid!!
        _phoneAndroid = ImageVector.Builder(name = "PhoneAndroid", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f)
                lineTo(8f, 1f)
                curveTo(6.34f, 1f, 5f, 2.34f, 5f, 4f)
                verticalLineToRelative(16f)
                curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
                horizontalLineToRelative(8f)
                curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
                lineTo(19f, 4f)
                curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
                close()
                moveTo(14f, 21f)
                horizontalLineToRelative(-4f)
                verticalLineToRelative(-1f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(1f)
                close()
                moveTo(17.25f, 18f)
                lineTo(6.75f, 18f)
                lineTo(6.75f, 4f)
                horizontalLineToRelative(10.5f)
                verticalLineToRelative(14f)
                close()
            }
        }.build()
        return _phoneAndroid!!
    }

private var _photoCamera: ImageVector? = null

val Icons.Filled.PhotoCamera: ImageVector
    get() {
        if (_photoCamera != null) return _photoCamera!!
        _photoCamera = ImageVector.Builder(name = "PhotoCamera", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 12f)
                moveToRelative(-3.2f, 0f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 6.4f, 0f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, -6.4f, 0f)
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 2f)
                lineTo(7.17f, 4f)
                lineTo(4f, 4f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(12f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                lineTo(22f, 6f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                horizontalLineToRelative(-3.17f)
                lineTo(15f, 2f)
                lineTo(9f, 2f)
                close()
                moveTo(12f, 17f)
                curveToRelative(-2.76f, 0f, -5f, -2.24f, -5f, -5f)
                reflectiveCurveToRelative(2.24f, -5f, 5f, -5f)
                reflectiveCurveToRelative(5f, 2.24f, 5f, 5f)
                reflectiveCurveToRelative(-2.24f, 5f, -5f, 5f)
                close()
            }
        }.build()
        return _photoCamera!!
    }

private var _photoLibrary: ImageVector? = null

val Icons.Filled.PhotoLibrary: ImageVector
    get() {
        if (_photoLibrary != null) return _photoLibrary!!
        _photoLibrary = ImageVector.Builder(name = "PhotoLibrary", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22f, 16f)
                lineTo(22f, 4f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
                lineTo(8f, 2f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(12f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(12f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                close()
                moveTo(11f, 12f)
                lineToRelative(2.03f, 2.71f)
                lineTo(16f, 11f)
                lineToRelative(4f, 5f)
                lineTo(8f, 16f)
                lineToRelative(3f, -4f)
                close()
                moveTo(2f, 6f)
                verticalLineToRelative(14f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(14f)
                verticalLineToRelative(-2f)
                lineTo(4f, 20f)
                lineTo(4f, 6f)
                lineTo(2f, 6f)
                close()
            }
        }.build()
        return _photoLibrary!!
    }

private var _public: ImageVector? = null

val Icons.Filled.Public: ImageVector
    get() {
        if (_public != null) return _public!!
        _public = ImageVector.Builder(name = "Public", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(11f, 19.93f)
                curveToRelative(-3.95f, -0.49f, -7f, -3.85f, -7f, -7.93f)
                curveToRelative(0f, -0.62f, 0.08f, -1.21f, 0.21f, -1.79f)
                lineTo(9f, 15f)
                verticalLineToRelative(1f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                verticalLineToRelative(1.93f)
                close()
                moveTo(17.9f, 17.39f)
                curveToRelative(-0.26f, -0.81f, -1f, -1.39f, -1.9f, -1.39f)
                horizontalLineToRelative(-1f)
                verticalLineToRelative(-3f)
                curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f)
                lineTo(8f, 12f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(2f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
                lineTo(11f, 7f)
                horizontalLineToRelative(2f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineToRelative(-0.41f)
                curveToRelative(2.93f, 1.19f, 5f, 4.06f, 5f, 7.41f)
                curveToRelative(0f, 2.08f, -0.8f, 3.97f, -2.1f, 5.39f)
                close()
            }
        }.build()
        return _public!!
    }

private var _radioButtonUnchecked: ImageVector? = null

val Icons.Filled.RadioButtonUnchecked: ImageVector
    get() {
        if (_radioButtonUnchecked != null) return _radioButtonUnchecked!!
        _radioButtonUnchecked = ImageVector.Builder(name = "RadioButtonUnchecked", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
                reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 20f)
                curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f)
                reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
                reflectiveCurveToRelative(8f, 3.58f, 8f, 8f)
                reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f)
                close()
            }
        }.build()
        return _radioButtonUnchecked!!
    }

private var _remove: ImageVector? = null

val Icons.Filled.Remove: ImageVector
    get() {
        if (_remove != null) return _remove!!
        _remove = ImageVector.Builder(name = "Remove", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 13f)
                horizontalLineTo(5f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(14f)
                verticalLineToRelative(2f)
                close()
            }
        }.build()
        return _remove!!
    }

private var _restartAlt: ImageVector? = null

val Icons.Filled.RestartAlt: ImageVector
    get() {
        if (_restartAlt != null) return _restartAlt!!
        _restartAlt = ImageVector.Builder(name = "RestartAlt", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 5f)
                verticalLineTo(2f)
                lineTo(8f, 6f)
                lineToRelative(4f, 4f)
                verticalLineTo(7f)
                curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f)
                curveToRelative(0f, 2.97f, -2.17f, 5.43f, -5f, 5.91f)
                verticalLineToRelative(2.02f)
                curveToRelative(3.95f, -0.49f, 7f, -3.85f, 7f, -7.93f)
                curveTo(20f, 8.58f, 16.42f, 5f, 12f, 5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 13f)
                curveToRelative(0f, -1.65f, 0.67f, -3.15f, 1.76f, -4.24f)
                lineTo(6.34f, 7.34f)
                curveTo(4.9f, 8.79f, 4f, 10.79f, 4f, 13f)
                curveToRelative(0f, 4.08f, 3.05f, 7.44f, 7f, 7.93f)
                verticalLineToRelative(-2.02f)
                curveTo(8.17f, 18.43f, 6f, 15.97f, 6f, 13f)
                close()
            }
        }.build()
        return _restartAlt!!
    }

private var _science: ImageVector? = null

val Icons.Filled.Science: ImageVector
    get() {
        if (_science != null) return _science!!
        _science = ImageVector.Builder(name = "Science", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.8f, 18.4f)
                lineTo(14f, 10.67f)
                verticalLineTo(6.5f)
                lineToRelative(1.35f, -1.69f)
                curveTo(15.61f, 4.48f, 15.38f, 4f, 14.96f, 4f)
                horizontalLineTo(9.04f)
                curveTo(8.62f, 4f, 8.39f, 4.48f, 8.65f, 4.81f)
                lineTo(10f, 6.5f)
                verticalLineToRelative(4.17f)
                lineTo(4.2f, 18.4f)
                curveTo(3.71f, 19.06f, 4.18f, 20f, 5f, 20f)
                horizontalLineToRelative(14f)
                curveTo(19.82f, 20f, 20.29f, 19.06f, 19.8f, 18.4f)
                close()
            }
        }.build()
        return _science!!
    }

private var _security: ImageVector? = null

val Icons.Filled.Security: ImageVector
    get() {
        if (_security != null) return _security!!
        _security = ImageVector.Builder(name = "Security", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 1f)
                lineTo(3f, 5f)
                verticalLineToRelative(6f)
                curveToRelative(0f, 5.55f, 3.84f, 10.74f, 9f, 12f)
                curveToRelative(5.16f, -1.26f, 9f, -6.45f, 9f, -12f)
                lineTo(21f, 5f)
                lineToRelative(-9f, -4f)
                close()
                moveTo(12f, 11.99f)
                horizontalLineToRelative(7f)
                curveToRelative(-0.53f, 4.12f, -3.28f, 7.79f, -7f, 8.94f)
                lineTo(12f, 12f)
                lineTo(5f, 12f)
                lineTo(5f, 6.3f)
                lineToRelative(7f, -3.11f)
                verticalLineToRelative(8.8f)
                close()
            }
        }.build()
        return _security!!
    }

private var _sensors: ImageVector? = null

val Icons.Filled.Sensors: ImageVector
    get() {
        if (_sensors != null) return _sensors!!
        _sensors = ImageVector.Builder(name = "Sensors", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.76f, 16.24f)
                curveTo(6.67f, 15.16f, 6f, 13.66f, 6f, 12f)
                reflectiveCurveToRelative(0.67f, -3.16f, 1.76f, -4.24f)
                lineToRelative(1.42f, 1.42f)
                curveTo(8.45f, 9.9f, 8f, 10.9f, 8f, 12f)
                curveToRelative(0f, 1.1f, 0.45f, 2.1f, 1.17f, 2.83f)
                lineTo(7.76f, 16.24f)
                close()
                moveTo(16.24f, 16.24f)
                curveTo(17.33f, 15.16f, 18f, 13.66f, 18f, 12f)
                reflectiveCurveToRelative(-0.67f, -3.16f, -1.76f, -4.24f)
                lineToRelative(-1.42f, 1.42f)
                curveTo(15.55f, 9.9f, 16f, 10.9f, 16f, 12f)
                curveToRelative(0f, 1.1f, -0.45f, 2.1f, -1.17f, 2.83f)
                lineTo(16.24f, 16.24f)
                close()
                moveTo(12f, 10f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                reflectiveCurveTo(13.1f, 10f, 12f, 10f)
                close()
                moveTo(20f, 12f)
                curveToRelative(0f, 2.21f, -0.9f, 4.21f, -2.35f, 5.65f)
                lineToRelative(1.42f, 1.42f)
                curveTo(20.88f, 17.26f, 22f, 14.76f, 22f, 12f)
                reflectiveCurveToRelative(-1.12f, -5.26f, -2.93f, -7.07f)
                lineToRelative(-1.42f, 1.42f)
                curveTo(19.1f, 7.79f, 20f, 9.79f, 20f, 12f)
                close()
                moveTo(6.35f, 6.35f)
                lineTo(4.93f, 4.93f)
                curveTo(3.12f, 6.74f, 2f, 9.24f, 2f, 12f)
                reflectiveCurveToRelative(1.12f, 5.26f, 2.93f, 7.07f)
                lineToRelative(1.42f, -1.42f)
                curveTo(4.9f, 16.21f, 4f, 14.21f, 4f, 12f)
                reflectiveCurveTo(4.9f, 7.79f, 6.35f, 6.35f)
                close()
            }
        }.build()
        return _sensors!!
    }

private var _signalCellularAlt: ImageVector? = null

val Icons.Filled.SignalCellularAlt: ImageVector
    get() {
        if (_signalCellularAlt != null) return _signalCellularAlt!!
        _signalCellularAlt = ImageVector.Builder(name = "SignalCellularAlt", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 4f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(16f)
                horizontalLineToRelative(-3f)
                close()
                moveTo(5f, 14f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(6f)
                lineTo(5f, 20f)
                close()
                moveTo(11f, 9f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(11f)
                horizontalLineToRelative(-3f)
                close()
            }
        }.build()
        return _signalCellularAlt!!
    }

private var _skipNext: ImageVector? = null

val Icons.Filled.SkipNext: ImageVector
    get() {
        if (_skipNext != null) return _skipNext!!
        _skipNext = ImageVector.Builder(name = "SkipNext", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 18f)
                lineToRelative(8.5f, -6f)
                lineTo(6f, 6f)
                verticalLineToRelative(12f)
                close()
                moveTo(16f, 6f)
                verticalLineToRelative(12f)
                horizontalLineToRelative(2f)
                verticalLineTo(6f)
                horizontalLineToRelative(-2f)
                close()
            }
        }.build()
        return _skipNext!!
    }

private var _skipPrevious: ImageVector? = null

val Icons.Filled.SkipPrevious: ImageVector
    get() {
        if (_skipPrevious != null) return _skipPrevious!!
        _skipPrevious = ImageVector.Builder(name = "SkipPrevious", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 6f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(12f)
                lineTo(6f, 18f)
                close()
                moveTo(9.5f, 12f)
                lineToRelative(8.5f, 6f)
                lineTo(18f, 6f)
                close()
            }
        }.build()
        return _skipPrevious!!
    }

private var _speed: ImageVector? = null

val Icons.Filled.Speed: ImageVector
    get() {
        if (_speed != null) return _speed!!
        _speed = ImageVector.Builder(name = "Speed", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.38f, 8.57f)
                lineToRelative(-1.23f, 1.85f)
                arcToRelative(8f, 8f, 0f, false, true, -0.22f, 7.58f)
                lineTo(5.07f, 18f)
                arcTo(8f, 8f, 0f, false, true, 15.58f, 6.85f)
                lineToRelative(1.85f, -1.23f)
                arcTo(10f, 10f, 0f, false, false, 3.35f, 19f)
                arcToRelative(2f, 2f, 0f, false, false, 1.72f, 1f)
                horizontalLineToRelative(13.85f)
                arcToRelative(2f, 2f, 0f, false, false, 1.74f, -1f)
                arcToRelative(10f, 10f, 0f, false, false, -0.27f, -10.44f)
                close()
                moveTo(10.59f, 15.41f)
                arcToRelative(2f, 2f, 0f, false, false, 2.83f, 0f)
                lineToRelative(5.66f, -8.49f)
                lineToRelative(-8.49f, 5.66f)
                arcToRelative(2f, 2f, 0f, false, false, 0f, 2.83f)
                close()
            }
        }.build()
        return _speed!!
    }

private var _sportsEsports: ImageVector? = null

val Icons.Filled.SportsEsports: ImageVector
    get() {
        if (_sportsEsports != null) return _sportsEsports!!
        _sportsEsports = ImageVector.Builder(name = "SportsEsports", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21.58f, 16.09f)
                lineToRelative(-1.09f, -7.66f)
                curveTo(20.21f, 6.46f, 18.52f, 5f, 16.53f, 5f)
                horizontalLineTo(7.47f)
                curveTo(5.48f, 5f, 3.79f, 6.46f, 3.51f, 8.43f)
                lineToRelative(-1.09f, 7.66f)
                curveTo(2.2f, 17.63f, 3.39f, 19f, 4.94f, 19f)
                horizontalLineToRelative(0f)
                curveToRelative(0.68f, 0f, 1.32f, -0.27f, 1.8f, -0.75f)
                lineTo(9f, 16f)
                horizontalLineToRelative(6f)
                lineToRelative(2.25f, 2.25f)
                curveToRelative(0.48f, 0.48f, 1.13f, 0.75f, 1.8f, 0.75f)
                horizontalLineToRelative(0f)
                curveTo(20.61f, 19f, 21.8f, 17.63f, 21.58f, 16.09f)
                close()
                moveTo(11f, 11f)
                horizontalLineTo(9f)
                verticalLineToRelative(2f)
                horizontalLineTo(8f)
                verticalLineToRelative(-2f)
                horizontalLineTo(6f)
                verticalLineToRelative(-1f)
                horizontalLineToRelative(2f)
                verticalLineTo(8f)
                horizontalLineToRelative(1f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                verticalLineTo(11f)
                close()
                moveTo(15f, 10f)
                curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                curveTo(16f, 9.55f, 15.55f, 10f, 15f, 10f)
                close()
                moveTo(17f, 13f)
                curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
                curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f)
                reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                curveTo(18f, 12.55f, 17.55f, 13f, 17f, 13f)
                close()
            }
        }.build()
        return _sportsEsports!!
    }

private var _storage: ImageVector? = null

val Icons.Filled.Storage: ImageVector
    get() {
        if (_storage != null) return _storage!!
        _storage = ImageVector.Builder(name = "Storage", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2f, 20f)
                horizontalLineToRelative(20f)
                verticalLineToRelative(-4f)
                lineTo(2f, 16f)
                verticalLineToRelative(4f)
                close()
                moveTo(4f, 17f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                lineTo(4f, 19f)
                verticalLineToRelative(-2f)
                close()
                moveTo(2f, 4f)
                verticalLineToRelative(4f)
                horizontalLineToRelative(20f)
                lineTo(22f, 4f)
                lineTo(2f, 4f)
                close()
                moveTo(6f, 7f)
                lineTo(4f, 7f)
                lineTo(4f, 5f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                close()
                moveTo(2f, 14f)
                horizontalLineToRelative(20f)
                verticalLineToRelative(-4f)
                lineTo(2f, 10f)
                verticalLineToRelative(4f)
                close()
                moveTo(4f, 11f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                lineTo(4f, 13f)
                verticalLineToRelative(-2f)
                close()
            }
        }.build()
        return _storage!!
    }

private var _timer: ImageVector? = null

val Icons.Filled.Timer: ImageVector
    get() {
        if (_timer != null) return _timer!!
        _timer = ImageVector.Builder(name = "Timer", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 1f)
                horizontalLineToRelative(6f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(-6f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.03f, 7.39f)
                lineToRelative(1.42f, -1.42f)
                curveToRelative(-0.43f, -0.51f, -0.9f, -0.99f, -1.41f, -1.41f)
                lineToRelative(-1.42f, 1.42f)
                curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
                curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
                curveToRelative(0f, 4.97f, 4.02f, 9f, 9f, 9f)
                reflectiveCurveToRelative(9f, -4.03f, 9f, -9f)
                curveTo(21f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f)
                close()
                moveTo(13f, 14f)
                horizontalLineToRelative(-2f)
                verticalLineTo(8f)
                horizontalLineToRelative(2f)
                verticalLineTo(14f)
                close()
            }
        }.build()
        return _timer!!
    }

private var _tune: ImageVector? = null

val Icons.Filled.Tune: ImageVector
    get() {
        if (_tune != null) return _tune!!
        _tune = ImageVector.Builder(name = "Tune", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 17f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(6f)
                verticalLineToRelative(-2f)
                lineTo(3f, 17f)
                close()
                moveTo(3f, 5f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(10f)
                lineTo(13f, 5f)
                lineTo(3f, 5f)
                close()
                moveTo(13f, 21f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(8f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-8f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(2f)
                close()
                moveTo(7f, 9f)
                verticalLineToRelative(2f)
                lineTo(3f, 11f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(4f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                lineTo(9f, 9f)
                lineTo(7f, 9f)
                close()
                moveTo(21f, 13f)
                verticalLineToRelative(-2f)
                lineTo(11f, 11f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(10f)
                close()
                moveTo(15f, 9f)
                horizontalLineToRelative(2f)
                lineTo(17f, 7f)
                horizontalLineToRelative(4f)
                lineTo(21f, 5f)
                horizontalLineToRelative(-4f)
                lineTo(17f, 3f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(6f)
                close()
            }
        }.build()
        return _tune!!
    }

private var _vibration: ImageVector? = null

val Icons.Filled.Vibration: ImageVector
    get() {
        if (_vibration != null) return _vibration!!
        _vibration = ImageVector.Builder(name = "Vibration", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(0f, 15f)
                horizontalLineToRelative(2f)
                lineTo(2f, 9f)
                lineTo(0f, 9f)
                verticalLineToRelative(6f)
                close()
                moveTo(3f, 17f)
                horizontalLineToRelative(2f)
                lineTo(5f, 7f)
                lineTo(3f, 7f)
                verticalLineToRelative(10f)
                close()
                moveTo(22f, 9f)
                verticalLineToRelative(6f)
                horizontalLineToRelative(2f)
                lineTo(24f, 9f)
                horizontalLineToRelative(-2f)
                close()
                moveTo(19f, 17f)
                horizontalLineToRelative(2f)
                lineTo(21f, 7f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(10f)
                close()
                moveTo(16.5f, 3f)
                horizontalLineToRelative(-9f)
                curveTo(6.67f, 3f, 6f, 3.67f, 6f, 4.5f)
                verticalLineToRelative(15f)
                curveToRelative(0f, 0.83f, 0.67f, 1.5f, 1.5f, 1.5f)
                horizontalLineToRelative(9f)
                curveToRelative(0.83f, 0f, 1.5f, -0.67f, 1.5f, -1.5f)
                verticalLineToRelative(-15f)
                curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                close()
                moveTo(16f, 19f)
                lineTo(8f, 19f)
                lineTo(8f, 5f)
                horizontalLineToRelative(8f)
                verticalLineToRelative(14f)
                close()
            }
        }.build()
        return _vibration!!
    }

private var _waterDrop: ImageVector? = null

val Icons.Filled.WaterDrop: ImageVector
    get() {
        if (_waterDrop != null) return _waterDrop!!
        _waterDrop = ImageVector.Builder(name = "WaterDrop", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveToRelative(-5.33f, 4.55f, -8f, 8.48f, -8f, 11.8f)
                curveToRelative(0f, 4.98f, 3.8f, 8.2f, 8f, 8.2f)
                reflectiveCurveToRelative(8f, -3.22f, 8f, -8.2f)
                curveTo(20f, 10.48f, 17.33f, 6.55f, 12f, 2f)
                close()
                moveTo(7.83f, 14f)
                curveToRelative(0.37f, 0f, 0.67f, 0.26f, 0.74f, 0.62f)
                curveToRelative(0.41f, 2.22f, 2.28f, 2.98f, 3.64f, 2.87f)
                curveToRelative(0.43f, -0.02f, 0.79f, 0.32f, 0.79f, 0.75f)
                curveToRelative(0f, 0.4f, -0.32f, 0.73f, -0.72f, 0.75f)
                curveToRelative(-2.13f, 0.13f, -4.62f, -1.09f, -5.19f, -4.12f)
                curveTo(7.01f, 14.42f, 7.37f, 14f, 7.83f, 14f)
                close()
            }
        }.build()
        return _waterDrop!!
    }

private var _wbSunny: ImageVector? = null

val Icons.Filled.WbSunny: ImageVector
    get() {
        if (_wbSunny != null) return _wbSunny!!
        _wbSunny = ImageVector.Builder(name = "WbSunny", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.76f, 4.84f)
                lineToRelative(-1.8f, -1.79f)
                lineToRelative(-1.41f, 1.41f)
                lineToRelative(1.79f, 1.79f)
                lineToRelative(1.42f, -1.41f)
                close()
                moveTo(4f, 10.5f)
                lineTo(1f, 10.5f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(-2f)
                close()
                moveTo(13f, 0.55f)
                horizontalLineToRelative(-2f)
                lineTo(11f, 3.5f)
                horizontalLineToRelative(2f)
                lineTo(13f, 0.55f)
                close()
                moveTo(20.45f, 4.46f)
                lineToRelative(-1.41f, -1.41f)
                lineToRelative(-1.79f, 1.79f)
                lineToRelative(1.41f, 1.41f)
                lineToRelative(1.79f, -1.79f)
                close()
                moveTo(17.24f, 18.16f)
                lineToRelative(1.79f, 1.8f)
                lineToRelative(1.41f, -1.41f)
                lineToRelative(-1.8f, -1.79f)
                lineToRelative(-1.4f, 1.4f)
                close()
                moveTo(20f, 10.5f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(3f)
                verticalLineToRelative(-2f)
                horizontalLineToRelative(-3f)
                close()
                moveTo(12f, 5.5f)
                curveToRelative(-3.31f, 0f, -6f, 2.69f, -6f, 6f)
                reflectiveCurveToRelative(2.69f, 6f, 6f, 6f)
                reflectiveCurveToRelative(6f, -2.69f, 6f, -6f)
                reflectiveCurveToRelative(-2.69f, -6f, -6f, -6f)
                close()
                moveTo(11f, 22.45f)
                horizontalLineToRelative(2f)
                lineTo(13f, 19.5f)
                horizontalLineToRelative(-2f)
                verticalLineToRelative(2.95f)
                close()
                moveTo(3.55f, 18.54f)
                lineToRelative(1.41f, 1.41f)
                lineToRelative(1.79f, -1.8f)
                lineToRelative(-1.41f, -1.41f)
                lineToRelative(-1.79f, 1.8f)
                close()
            }
        }.build()
        return _wbSunny!!
    }

private var _wbTwilight: ImageVector? = null

val Icons.Filled.WbTwilight: ImageVector
    get() {
        if (_wbTwilight != null) return _wbTwilight!!
        _wbTwilight = ImageVector.Builder(name = "WbTwilight", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16.955f, 8.662f)
                lineToRelative(2.121f, -2.122f)
                lineToRelative(1.415f, 1.414f)
                lineToRelative(-2.121f, 2.122f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(2f, 18f)
                horizontalLineToRelative(20f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(-20f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 4f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(3f)
                horizontalLineToRelative(-2f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.543f, 7.925f)
                lineToRelative(1.414f, -1.414f)
                lineToRelative(2.121f, 2.121f)
                lineToRelative(-1.414f, 1.414f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 16f)
                horizontalLineToRelative(14f)
                curveToRelative(0f, -3.87f, -3.13f, -7f, -7f, -7f)
                reflectiveCurveTo(5f, 12.13f, 5f, 16f)
                close()
            }
        }.build()
        return _wbTwilight!!
    }

private var _widgets: ImageVector? = null

val Icons.Filled.Widgets: ImageVector
    get() {
        if (_widgets != null) return _widgets!!
        _widgets = ImageVector.Builder(name = "Widgets", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13f, 13f)
                verticalLineToRelative(8f)
                horizontalLineToRelative(8f)
                verticalLineToRelative(-8f)
                horizontalLineToRelative(-8f)
                close()
                moveTo(3f, 21f)
                horizontalLineToRelative(8f)
                verticalLineToRelative(-8f)
                lineTo(3f, 13f)
                verticalLineToRelative(8f)
                close()
                moveTo(3f, 3f)
                verticalLineToRelative(8f)
                horizontalLineToRelative(8f)
                lineTo(11f, 3f)
                lineTo(3f, 3f)
                close()
                moveTo(16.66f, 1.69f)
                lineTo(11f, 7.34f)
                lineTo(16.66f, 13f)
                lineToRelative(5.66f, -5.66f)
                lineToRelative(-5.66f, -5.65f)
                close()
            }
        }.build()
        return _widgets!!
    }

private var _wifi: ImageVector? = null

val Icons.Filled.Wifi: ImageVector
    get() {
        if (_wifi != null) return _wifi!!
        _wifi = ImageVector.Builder(name = "Wifi", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(1f, 9f)
                lineToRelative(2f, 2f)
                curveToRelative(4.97f, -4.97f, 13.03f, -4.97f, 18f, 0f)
                lineToRelative(2f, -2f)
                curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f)
                close()
                moveTo(9f, 17f)
                lineToRelative(3f, 3f)
                lineToRelative(3f, -3f)
                curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6f, 0f)
                close()
                moveTo(5f, 13f)
                lineToRelative(2f, 2f)
                curveToRelative(2.76f, -2.76f, 7.24f, -2.76f, 10f, 0f)
                lineToRelative(2f, -2f)
                curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f)
                close()
            }
        }.build()
        return _wifi!!
    }
