package com.thepoo7an.unimate.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Exact vector definitions for the subset of Material icons previously pulled from
 * material-icons-extended, allowing removal of that heavy dependency with zero visual change.
 */
object UniMateIcons {
    object AutoMirrored {
        object Outlined {
            private var _assignment: ImageVector? = null
            val Assignment: ImageVector
                get() {
                    _assignment?.let { return it }
                    return ImageVector.Builder(
                        name = "Icons.AutoMirrored.Outlined.Assignment",
                        defaultWidth = 24.dp,
                        defaultHeight = 24.dp,
                        viewportWidth = 24f,
                        viewportHeight = 24f, autoMirror = true
                    ).apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(7.0f, 15.0f)
                            horizontalLineToRelative(7.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(7.0f, 17.0f)
                            close()
                            moveTo(7.0f, 11.0f)
                            horizontalLineToRelative(10.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(7.0f, 13.0f)
                            close()
                            moveTo(7.0f, 7.0f)
                            horizontalLineToRelative(10.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(7.0f, 9.0f)
                            close()
                            moveTo(19.0f, 3.0f)
                            horizontalLineToRelative(-4.18f)
                            curveTo(14.4f, 1.84f, 13.3f, 1.0f, 12.0f, 1.0f)
                            curveToRelative(-1.3f, 0.0f, -2.4f, 0.84f, -2.82f, 2.0f)
                            lineTo(5.0f, 3.0f)
                            curveToRelative(-0.14f, 0.0f, -0.27f, 0.01f, -0.4f, 0.04f)
                            curveToRelative(-0.39f, 0.08f, -0.74f, 0.28f, -1.01f, 0.55f)
                            curveToRelative(-0.18f, 0.18f, -0.33f, 0.4f, -0.43f, 0.64f)
                            curveToRelative(-0.1f, 0.23f, -0.16f, 0.49f, -0.16f, 0.77f)
                            verticalLineToRelative(14.0f)
                            curveToRelative(0.0f, 0.27f, 0.06f, 0.54f, 0.16f, 0.78f)
                            reflectiveCurveToRelative(0.25f, 0.45f, 0.43f, 0.64f)
                            curveToRelative(0.27f, 0.27f, 0.62f, 0.47f, 1.01f, 0.55f)
                            curveToRelative(0.13f, 0.02f, 0.26f, 0.03f, 0.4f, 0.03f)
                            horizontalLineToRelative(14.0f)
                            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                            lineTo(21.0f, 5.0f)
                            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                            close()
                            moveTo(12.0f, 2.75f)
                            curveToRelative(0.41f, 0.0f, 0.75f, 0.34f, 0.75f, 0.75f)
                            reflectiveCurveToRelative(-0.34f, 0.75f, -0.75f, 0.75f)
                            reflectiveCurveToRelative(-0.75f, -0.34f, -0.75f, -0.75f)
                            reflectiveCurveToRelative(0.34f, -0.75f, 0.75f, -0.75f)
                            close()
                            moveTo(19.0f, 19.0f)
                            lineTo(5.0f, 19.0f)
                            lineTo(5.0f, 5.0f)
                            horizontalLineToRelative(14.0f)
                            verticalLineToRelative(14.0f)
                            close()
                        }
                    }.build().also { _assignment = it }
                }
            private var _eventNote: ImageVector? = null
            val EventNote: ImageVector
                get() {
                    _eventNote?.let { return it }
                    return ImageVector.Builder(
                        name = "Icons.AutoMirrored.Outlined.EventNote",
                        defaultWidth = 24.dp,
                        defaultHeight = 24.dp,
                        viewportWidth = 24f,
                        viewportHeight = 24f, autoMirror = true
                    ).apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(19.0f, 3.0f)
                            horizontalLineToRelative(-1.0f)
                            lineTo(18.0f, 1.0f)
                            horizontalLineToRelative(-2.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(8.0f, 3.0f)
                            lineTo(8.0f, 1.0f)
                            lineTo(6.0f, 1.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(5.0f, 3.0f)
                            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                            verticalLineToRelative(14.0f)
                            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                            horizontalLineToRelative(14.0f)
                            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                            lineTo(21.0f, 5.0f)
                            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                            close()
                            moveTo(19.0f, 19.0f)
                            lineTo(5.0f, 19.0f)
                            lineTo(5.0f, 9.0f)
                            horizontalLineToRelative(14.0f)
                            verticalLineToRelative(10.0f)
                            close()
                            moveTo(5.0f, 7.0f)
                            lineTo(5.0f, 5.0f)
                            horizontalLineToRelative(14.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(5.0f, 7.0f)
                            close()
                            moveTo(7.0f, 11.0f)
                            horizontalLineToRelative(10.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(7.0f, 13.0f)
                            close()
                            moveTo(7.0f, 15.0f)
                            horizontalLineToRelative(7.0f)
                            verticalLineToRelative(2.0f)
                            lineTo(7.0f, 17.0f)
                            close()
                        }
                    }.build().also { _eventNote = it }
                }
            private var _menuBook: ImageVector? = null
            val MenuBook: ImageVector
                get() {
                    _menuBook?.let { return it }
                    return ImageVector.Builder(
                        name = "Icons.AutoMirrored.Outlined.MenuBook",
                        defaultWidth = 24.dp,
                        defaultHeight = 24.dp,
                        viewportWidth = 24f,
                        viewportHeight = 24f, autoMirror = true
                    ).apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(21.0f, 5.0f)
                            curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                            curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
                            curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                            reflectiveCurveTo(2.45f, 4.9f, 1.0f, 6.0f)
                            verticalLineToRelative(14.65f)
                            curveToRelative(0.0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                            curveToRelative(0.1f, 0.0f, 0.15f, -0.05f, 0.25f, -0.05f)
                            curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
                            curveToRelative(1.95f, 0.0f, 4.05f, 0.4f, 5.5f, 1.5f)
                            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                            curveToRelative(1.65f, 0.0f, 3.35f, 0.3f, 4.75f, 1.05f)
                            curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                            curveToRelative(0.25f, 0.0f, 0.5f, -0.25f, 0.5f, -0.5f)
                            verticalLineTo(6.0f)
                            curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
                            close()
                            moveTo(21.0f, 18.5f)
                            curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                            curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
                            verticalLineTo(8.0f)
                            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                            curveToRelative(1.2f, 0.0f, 2.4f, 0.15f, 3.5f, 0.5f)
                            verticalLineTo(18.5f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(17.5f, 10.5f)
                            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineTo(9.24f)
                            curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
                            curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                            verticalLineToRelative(1.66f)
                            curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(13.0f, 12.49f)
                            verticalLineToRelative(1.66f)
                            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineTo(11.9f)
                            curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
                            curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(17.5f, 14.33f)
                            curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                            verticalLineToRelative(1.66f)
                            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                            verticalLineToRelative(-1.52f)
                            curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
                            close()
                        }
                    }.build().also { _menuBook = it }
                }
            private var _playlistAddCheck: ImageVector? = null
            val PlaylistAddCheck: ImageVector
                get() {
                    _playlistAddCheck?.let { return it }
                    return ImageVector.Builder(
                        name = "Icons.AutoMirrored.Outlined.PlaylistAddCheck",
                        defaultWidth = 24.dp,
                        defaultHeight = 24.dp,
                        viewportWidth = 24f,
                        viewportHeight = 24f, autoMirror = true
                    ).apply {
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(3.0f, 10.0f)
                            horizontalLineToRelative(11.0f)
                            verticalLineToRelative(2.0f)
                            horizontalLineToRelative(-11.0f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(3.0f, 6.0f)
                            horizontalLineToRelative(11.0f)
                            verticalLineToRelative(2.0f)
                            horizontalLineToRelative(-11.0f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(3.0f, 14.0f)
                            horizontalLineToRelative(7.0f)
                            verticalLineToRelative(2.0f)
                            horizontalLineToRelative(-7.0f)
                            close()
                        }
                        path(fill = SolidColor(Color.Black)) {
                            moveTo(20.59f, 11.93f)
                            lineToRelative(-4.25f, 4.24f)
                            lineToRelative(-2.12f, -2.12f)
                            lineToRelative(-1.41f, 1.41f)
                            lineToRelative(3.53f, 3.54f)
                            lineToRelative(5.66f, -5.66f)
                            close()
                        }
                    }.build().also { _playlistAddCheck = it }
                }
        }
    }
    object Filled {
        private var _autoGraph: ImageVector? = null
        val AutoGraph: ImageVector
            get() {
                _autoGraph?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Filled.AutoGraph",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14.06f, 9.94f)
                        lineTo(12.0f, 9.0f)
                        lineToRelative(2.06f, -0.94f)
                        lineTo(15.0f, 6.0f)
                        lineToRelative(0.94f, 2.06f)
                        lineTo(18.0f, 9.0f)
                        lineToRelative(-2.06f, 0.94f)
                        lineTo(15.0f, 12.0f)
                        lineTo(14.06f, 9.94f)
                        close()
                        moveTo(4.0f, 14.0f)
                        lineToRelative(0.94f, -2.06f)
                        lineTo(7.0f, 11.0f)
                        lineToRelative(-2.06f, -0.94f)
                        lineTo(4.0f, 8.0f)
                        lineToRelative(-0.94f, 2.06f)
                        lineTo(1.0f, 11.0f)
                        lineToRelative(2.06f, 0.94f)
                        lineTo(4.0f, 14.0f)
                        close()
                        moveTo(8.5f, 9.0f)
                        lineToRelative(1.09f, -2.41f)
                        lineTo(12.0f, 5.5f)
                        lineTo(9.59f, 4.41f)
                        lineTo(8.5f, 2.0f)
                        lineTo(7.41f, 4.41f)
                        lineTo(5.0f, 5.5f)
                        lineToRelative(2.41f, 1.09f)
                        lineTo(8.5f, 9.0f)
                        close()
                        moveTo(4.5f, 20.5f)
                        lineToRelative(6.0f, -6.01f)
                        lineToRelative(4.0f, 4.0f)
                        lineTo(23.0f, 8.93f)
                        lineToRelative(-1.41f, -1.41f)
                        lineToRelative(-7.09f, 7.97f)
                        lineToRelative(-4.0f, -4.0f)
                        lineTo(3.0f, 19.0f)
                        lineTo(4.5f, 20.5f)
                        close()
                    }
                }.build().also { _autoGraph = it }
            }
        private var _calendarMonth: ImageVector? = null
        val CalendarMonth: ImageVector
            get() {
                _calendarMonth?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Filled.CalendarMonth",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 4.0f)
                        horizontalLineToRelative(-1.0f)
                        verticalLineTo(2.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineTo(8.0f)
                        verticalLineTo(2.0f)
                        horizontalLineTo(6.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineTo(5.0f)
                        curveTo(3.89f, 4.0f, 3.01f, 4.9f, 3.01f, 6.0f)
                        lineTo(3.0f, 20.0f)
                        curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        verticalLineTo(6.0f)
                        curveTo(21.0f, 4.9f, 20.1f, 4.0f, 19.0f, 4.0f)
                        close()
                        moveTo(19.0f, 20.0f)
                        horizontalLineTo(5.0f)
                        verticalLineTo(10.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineTo(20.0f)
                        close()
                        moveTo(9.0f, 14.0f)
                        horizontalLineTo(7.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(13.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(17.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(9.0f, 18.0f)
                        horizontalLineTo(7.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                        moveTo(13.0f, 18.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                        moveTo(17.0f, 18.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                    }
                }.build().also { _calendarMonth = it }
            }
        private var _dashboard: ImageVector? = null
        val Dashboard: ImageVector
            get() {
                _dashboard?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Filled.Dashboard",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3.0f, 13.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(11.0f, 3.0f)
                        lineTo(3.0f, 3.0f)
                        verticalLineToRelative(10.0f)
                        close()
                        moveTo(3.0f, 21.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(-6.0f)
                        lineTo(3.0f, 15.0f)
                        verticalLineToRelative(6.0f)
                        close()
                        moveTo(13.0f, 21.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(21.0f, 11.0f)
                        horizontalLineToRelative(-8.0f)
                        verticalLineToRelative(10.0f)
                        close()
                        moveTo(13.0f, 3.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(21.0f, 3.0f)
                        horizontalLineToRelative(-8.0f)
                        close()
                    }
                }.build().also { _dashboard = it }
            }
        private var _menuBook: ImageVector? = null
        val MenuBook: ImageVector
            get() {
                _menuBook?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Filled.MenuBook",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(21.0f, 5.0f)
                        curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                        curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
                        curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                        reflectiveCurveTo(2.45f, 4.9f, 1.0f, 6.0f)
                        verticalLineToRelative(14.65f)
                        curveToRelative(0.0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                        curveToRelative(0.1f, 0.0f, 0.15f, -0.05f, 0.25f, -0.05f)
                        curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
                        curveToRelative(1.95f, 0.0f, 4.05f, 0.4f, 5.5f, 1.5f)
                        curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                        curveToRelative(1.65f, 0.0f, 3.35f, 0.3f, 4.75f, 1.05f)
                        curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                        curveToRelative(0.25f, 0.0f, 0.5f, -0.25f, 0.5f, -0.5f)
                        verticalLineTo(6.0f)
                        curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
                        close()
                        moveTo(21.0f, 18.5f)
                        curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                        curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
                        verticalLineTo(8.0f)
                        curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                        curveToRelative(1.2f, 0.0f, 2.4f, 0.15f, 3.5f, 0.5f)
                        verticalLineTo(18.5f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17.5f, 10.5f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineTo(9.24f)
                        curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
                        curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                        verticalLineToRelative(1.66f)
                        curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13.0f, 12.49f)
                        verticalLineToRelative(1.66f)
                        curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineTo(11.9f)
                        curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
                        curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17.5f, 14.33f)
                        curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                        verticalLineToRelative(1.66f)
                        curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineToRelative(-1.52f)
                        curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
                        close()
                    }
                }.build().also { _menuBook = it }
            }
        private var _schedule: ImageVector? = null
        val Schedule: ImageVector
            get() {
                _schedule?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Filled.Schedule",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11.99f, 2.0f)
                        curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.5f, 7.0f)
                        horizontalLineTo(11.0f)
                        verticalLineToRelative(6.0f)
                        lineToRelative(5.25f, 3.15f)
                        lineToRelative(0.75f, -1.23f)
                        lineToRelative(-4.5f, -2.67f)
                        close()
                    }
                }.build().also { _schedule = it }
            }
    }
    object Outlined {
        private var _attachFile: ImageVector? = null
        val AttachFile: ImageVector
            get() {
                _attachFile?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.AttachFile",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16.5f, 6.0f)
                        verticalLineToRelative(11.5f)
                        curveToRelative(0.0f, 2.21f, -1.79f, 4.0f, -4.0f, 4.0f)
                        reflectiveCurveToRelative(-4.0f, -1.79f, -4.0f, -4.0f)
                        verticalLineTo(5.0f)
                        curveToRelative(0.0f, -1.38f, 1.12f, -2.5f, 2.5f, -2.5f)
                        reflectiveCurveToRelative(2.5f, 1.12f, 2.5f, 2.5f)
                        verticalLineToRelative(10.5f)
                        curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                        reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                        verticalLineTo(6.0f)
                        horizontalLineTo(10.0f)
                        verticalLineToRelative(9.5f)
                        curveToRelative(0.0f, 1.38f, 1.12f, 2.5f, 2.5f, 2.5f)
                        reflectiveCurveToRelative(2.5f, -1.12f, 2.5f, -2.5f)
                        verticalLineTo(5.0f)
                        curveToRelative(0.0f, -2.21f, -1.79f, -4.0f, -4.0f, -4.0f)
                        reflectiveCurveTo(7.0f, 2.79f, 7.0f, 5.0f)
                        verticalLineToRelative(12.5f)
                        curveToRelative(0.0f, 3.04f, 2.46f, 5.5f, 5.5f, 5.5f)
                        reflectiveCurveToRelative(5.5f, -2.46f, 5.5f, -5.5f)
                        verticalLineTo(6.0f)
                        horizontalLineToRelative(-1.5f)
                        close()
                    }
                }.build().also { _attachFile = it }
            }
        private var _autoAwesome: ImageVector? = null
        val AutoAwesome: ImageVector
            get() {
                _autoAwesome?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.AutoAwesome",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 9.0f)
                        lineToRelative(1.25f, -2.75f)
                        lineToRelative(2.75f, -1.25f)
                        lineToRelative(-2.75f, -1.25f)
                        lineToRelative(-1.25f, -2.75f)
                        lineToRelative(-1.25f, 2.75f)
                        lineToRelative(-2.75f, 1.25f)
                        lineToRelative(2.75f, 1.25f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 15.0f)
                        lineToRelative(-1.25f, 2.75f)
                        lineToRelative(-2.75f, 1.25f)
                        lineToRelative(2.75f, 1.25f)
                        lineToRelative(1.25f, 2.75f)
                        lineToRelative(1.25f, -2.75f)
                        lineToRelative(2.75f, -1.25f)
                        lineToRelative(-2.75f, -1.25f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11.5f, 9.5f)
                        lineTo(9.0f, 4.0f)
                        lineTo(6.5f, 9.5f)
                        lineTo(1.0f, 12.0f)
                        lineToRelative(5.5f, 2.5f)
                        lineTo(9.0f, 20.0f)
                        lineToRelative(2.5f, -5.5f)
                        lineTo(17.0f, 12.0f)
                        lineTo(11.5f, 9.5f)
                        close()
                        moveTo(9.99f, 12.99f)
                        lineTo(9.0f, 15.17f)
                        lineToRelative(-0.99f, -2.18f)
                        lineTo(5.83f, 12.0f)
                        lineToRelative(2.18f, -0.99f)
                        lineTo(9.0f, 8.83f)
                        lineToRelative(0.99f, 2.18f)
                        lineTo(12.17f, 12.0f)
                        lineTo(9.99f, 12.99f)
                        close()
                    }
                }.build().also { _autoAwesome = it }
            }
        private var _autoGraph: ImageVector? = null
        val AutoGraph: ImageVector
            get() {
                _autoGraph?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.AutoGraph",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14.06f, 9.94f)
                        lineTo(12.0f, 9.0f)
                        lineToRelative(2.06f, -0.94f)
                        lineTo(15.0f, 6.0f)
                        lineToRelative(0.94f, 2.06f)
                        lineTo(18.0f, 9.0f)
                        lineToRelative(-2.06f, 0.94f)
                        lineTo(15.0f, 12.0f)
                        lineTo(14.06f, 9.94f)
                        close()
                        moveTo(4.0f, 14.0f)
                        lineToRelative(0.94f, -2.06f)
                        lineTo(7.0f, 11.0f)
                        lineToRelative(-2.06f, -0.94f)
                        lineTo(4.0f, 8.0f)
                        lineToRelative(-0.94f, 2.06f)
                        lineTo(1.0f, 11.0f)
                        lineToRelative(2.06f, 0.94f)
                        lineTo(4.0f, 14.0f)
                        close()
                        moveTo(8.5f, 9.0f)
                        lineToRelative(1.09f, -2.41f)
                        lineTo(12.0f, 5.5f)
                        lineTo(9.59f, 4.41f)
                        lineTo(8.5f, 2.0f)
                        lineTo(7.41f, 4.41f)
                        lineTo(5.0f, 5.5f)
                        lineToRelative(2.41f, 1.09f)
                        lineTo(8.5f, 9.0f)
                        close()
                        moveTo(4.5f, 20.5f)
                        lineToRelative(6.0f, -6.01f)
                        lineToRelative(4.0f, 4.0f)
                        lineTo(23.0f, 8.93f)
                        lineToRelative(-1.41f, -1.41f)
                        lineToRelative(-7.09f, 7.97f)
                        lineToRelative(-4.0f, -4.0f)
                        lineTo(3.0f, 19.0f)
                        lineTo(4.5f, 20.5f)
                        close()
                    }
                }.build().also { _autoGraph = it }
            }
        private var _backup: ImageVector? = null
        val Backup: ImageVector
            get() {
                _backup?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Backup",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.35f, 10.04f)
                        curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
                        curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
                        curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
                        curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
                        horizontalLineToRelative(13.0f)
                        curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
                        curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
                        close()
                        moveTo(19.0f, 18.0f)
                        horizontalLineTo(6.0f)
                        curveToRelative(-2.21f, 0.0f, -4.0f, -1.79f, -4.0f, -4.0f)
                        curveToRelative(0.0f, -2.05f, 1.53f, -3.76f, 3.56f, -3.97f)
                        lineToRelative(1.07f, -0.11f)
                        lineToRelative(0.5f, -0.95f)
                        curveTo(8.08f, 7.14f, 9.94f, 6.0f, 12.0f, 6.0f)
                        curveToRelative(2.62f, 0.0f, 4.88f, 1.86f, 5.39f, 4.43f)
                        lineToRelative(0.3f, 1.5f)
                        lineToRelative(1.53f, 0.11f)
                        curveToRelative(1.56f, 0.1f, 2.78f, 1.41f, 2.78f, 2.96f)
                        curveToRelative(0.0f, 1.65f, -1.35f, 3.0f, -3.0f, 3.0f)
                        close()
                        moveTo(8.0f, 13.0f)
                        horizontalLineToRelative(2.55f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(2.9f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(16.0f)
                        lineToRelative(-4.0f, -4.0f)
                        close()
                    }
                }.build().also { _backup = it }
            }
        private var _batteryAlert: ImageVector? = null
        val BatteryAlert: ImageVector
            get() {
                _batteryAlert?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.BatteryAlert",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15.67f, 4.0f)
                        lineTo(14.0f, 4.0f)
                        lineTo(14.0f, 2.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(8.33f, 4.0f)
                        curveTo(7.6f, 4.0f, 7.0f, 4.6f, 7.0f, 5.33f)
                        verticalLineToRelative(15.33f)
                        curveTo(7.0f, 21.4f, 7.6f, 22.0f, 8.33f, 22.0f)
                        horizontalLineToRelative(7.33f)
                        curveToRelative(0.74f, 0.0f, 1.34f, -0.6f, 1.34f, -1.33f)
                        lineTo(17.0f, 5.33f)
                        curveTo(17.0f, 4.6f, 16.4f, 4.0f, 15.67f, 4.0f)
                        close()
                        moveTo(13.0f, 18.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(2.0f)
                        close()
                        moveTo(13.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        lineTo(11.0f, 9.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(5.0f)
                        close()
                    }
                }.build().also { _batteryAlert = it }
            }
        private var _bolt: ImageVector? = null
        val Bolt: ImageVector
            get() {
                _bolt?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Bolt",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11.0f, 21.0f)
                        horizontalLineToRelative(-1.0f)
                        lineToRelative(1.0f, -7.0f)
                        horizontalLineTo(7.5f)
                        curveToRelative(-0.88f, 0.0f, -0.33f, -0.75f, -0.31f, -0.78f)
                        curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.01f, 3.0f)
                        horizontalLineToRelative(1.0f)
                        lineToRelative(-1.0f, 7.0f)
                        horizontalLineToRelative(3.51f)
                        curveToRelative(0.4f, 0.0f, 0.62f, 0.19f, 0.4f, 0.66f)
                        curveTo(12.97f, 17.55f, 11.0f, 21.0f, 11.0f, 21.0f)
                        close()
                    }
                }.build().also { _bolt = it }
            }
        private var _bugReport: ImageVector? = null
        val BugReport: ImageVector
            get() {
                _bugReport?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.BugReport",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20.0f, 8.0f)
                        horizontalLineToRelative(-2.81f)
                        curveToRelative(-0.45f, -0.78f, -1.07f, -1.45f, -1.82f, -1.96f)
                        lineTo(17.0f, 4.41f)
                        lineTo(15.59f, 3.0f)
                        lineToRelative(-2.17f, 2.17f)
                        curveTo(12.96f, 5.06f, 12.49f, 5.0f, 12.0f, 5.0f)
                        reflectiveCurveToRelative(-0.96f, 0.06f, -1.41f, 0.17f)
                        lineTo(8.41f, 3.0f)
                        lineTo(7.0f, 4.41f)
                        lineToRelative(1.62f, 1.63f)
                        curveTo(7.88f, 6.55f, 7.26f, 7.22f, 6.81f, 8.0f)
                        lineTo(4.0f, 8.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.09f)
                        curveToRelative(-0.05f, 0.33f, -0.09f, 0.66f, -0.09f, 1.0f)
                        verticalLineToRelative(1.0f)
                        lineTo(4.0f, 12.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(1.0f)
                        curveToRelative(0.0f, 0.34f, 0.04f, 0.67f, 0.09f, 1.0f)
                        lineTo(4.0f, 16.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.81f)
                        curveToRelative(1.04f, 1.79f, 2.97f, 3.0f, 5.19f, 3.0f)
                        reflectiveCurveToRelative(4.15f, -1.21f, 5.19f, -3.0f)
                        lineTo(20.0f, 18.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(-2.09f)
                        curveToRelative(0.05f, -0.33f, 0.09f, -0.66f, 0.09f, -1.0f)
                        verticalLineToRelative(-1.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-1.0f)
                        curveToRelative(0.0f, -0.34f, -0.04f, -0.67f, -0.09f, -1.0f)
                        lineTo(20.0f, 10.0f)
                        lineTo(20.0f, 8.0f)
                        close()
                        moveTo(16.0f, 12.0f)
                        verticalLineToRelative(3.0f)
                        curveToRelative(0.0f, 0.22f, -0.03f, 0.47f, -0.07f, 0.7f)
                        lineToRelative(-0.1f, 0.65f)
                        lineToRelative(-0.37f, 0.65f)
                        curveToRelative(-0.72f, 1.24f, -2.04f, 2.0f, -3.46f, 2.0f)
                        reflectiveCurveToRelative(-2.74f, -0.77f, -3.46f, -2.0f)
                        lineToRelative(-0.37f, -0.64f)
                        lineToRelative(-0.1f, -0.65f)
                        curveTo(8.03f, 15.48f, 8.0f, 15.23f, 8.0f, 15.0f)
                        verticalLineToRelative(-4.0f)
                        curveToRelative(0.0f, -0.23f, 0.03f, -0.48f, 0.07f, -0.7f)
                        lineToRelative(0.1f, -0.65f)
                        lineToRelative(0.37f, -0.65f)
                        curveToRelative(0.3f, -0.52f, 0.72f, -0.97f, 1.21f, -1.31f)
                        lineToRelative(0.57f, -0.39f)
                        lineToRelative(0.74f, -0.18f)
                        curveToRelative(0.31f, -0.08f, 0.63f, -0.12f, 0.94f, -0.12f)
                        curveToRelative(0.32f, 0.0f, 0.63f, 0.04f, 0.95f, 0.12f)
                        lineToRelative(0.68f, 0.16f)
                        lineToRelative(0.61f, 0.42f)
                        curveToRelative(0.5f, 0.34f, 0.91f, 0.78f, 1.21f, 1.31f)
                        lineToRelative(0.38f, 0.65f)
                        lineToRelative(0.1f, 0.65f)
                        curveToRelative(0.04f, 0.22f, 0.07f, 0.47f, 0.07f, 0.69f)
                        verticalLineToRelative(1.0f)
                        close()
                        moveTo(10.0f, 14.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(-4.0f)
                        close()
                        moveTo(10.0f, 10.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(-4.0f)
                        close()
                    }
                }.build().also { _bugReport = it }
            }
        private var _calculate: ImageVector? = null
        val Calculate: ImageVector
            get() {
                _calculate?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Calculate",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 3.0f)
                        horizontalLineTo(5.0f)
                        curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        verticalLineTo(5.0f)
                        curveTo(21.0f, 3.9f, 20.1f, 3.0f, 19.0f, 3.0f)
                        close()
                        moveTo(19.0f, 19.0f)
                        horizontalLineTo(5.0f)
                        verticalLineTo(5.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineTo(19.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6.25f, 7.72f)
                        horizontalLineToRelative(5.0f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(-5.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13.0f, 15.75f)
                        horizontalLineToRelative(5.0f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(-5.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13.0f, 13.25f)
                        horizontalLineToRelative(5.0f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(-5.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(8.0f, 18.0f)
                        lineToRelative(1.5f, 0.0f)
                        lineToRelative(0.0f, -2.0f)
                        lineToRelative(2.0f, 0.0f)
                        lineToRelative(0.0f, -1.5f)
                        lineToRelative(-2.0f, 0.0f)
                        lineToRelative(0.0f, -2.0f)
                        lineToRelative(-1.5f, 0.0f)
                        lineToRelative(0.0f, 2.0f)
                        lineToRelative(-2.0f, 0.0f)
                        lineToRelative(0.0f, 1.5f)
                        lineToRelative(2.0f, 0.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14.09f, 10.95f)
                        lineToRelative(1.41f, -1.41f)
                        lineToRelative(1.41f, 1.41f)
                        lineToRelative(1.06f, -1.06f)
                        lineToRelative(-1.41f, -1.42f)
                        lineToRelative(1.41f, -1.41f)
                        lineToRelative(-1.06f, -1.06f)
                        lineToRelative(-1.41f, 1.41f)
                        lineToRelative(-1.41f, -1.41f)
                        lineToRelative(-1.06f, 1.06f)
                        lineToRelative(1.41f, 1.41f)
                        lineToRelative(-1.41f, 1.42f)
                        close()
                    }
                }.build().also { _calculate = it }
            }
        private var _calendarMonth: ImageVector? = null
        val CalendarMonth: ImageVector
            get() {
                _calendarMonth?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.CalendarMonth",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 4.0f)
                        horizontalLineToRelative(-1.0f)
                        verticalLineTo(2.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineTo(8.0f)
                        verticalLineTo(2.0f)
                        horizontalLineTo(6.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineTo(5.0f)
                        curveTo(3.89f, 4.0f, 3.01f, 4.9f, 3.01f, 6.0f)
                        lineTo(3.0f, 20.0f)
                        curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        verticalLineTo(6.0f)
                        curveTo(21.0f, 4.9f, 20.1f, 4.0f, 19.0f, 4.0f)
                        close()
                        moveTo(19.0f, 20.0f)
                        horizontalLineTo(5.0f)
                        verticalLineTo(10.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineTo(20.0f)
                        close()
                        moveTo(19.0f, 8.0f)
                        horizontalLineTo(5.0f)
                        verticalLineTo(6.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineTo(8.0f)
                        close()
                        moveTo(9.0f, 14.0f)
                        horizontalLineTo(7.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(13.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(17.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(9.0f, 18.0f)
                        horizontalLineTo(7.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                        moveTo(13.0f, 18.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                        moveTo(17.0f, 18.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(18.0f)
                        close()
                    }
                }.build().also { _calendarMonth = it }
            }
        private var _calendarViewWeek: ImageVector? = null
        val CalendarViewWeek: ImageVector
            get() {
                _calendarViewWeek?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.CalendarViewWeek",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20.0f, 4.0f)
                        horizontalLineTo(4.0f)
                        curveTo(2.9f, 4.0f, 2.0f, 4.9f, 2.0f, 6.0f)
                        verticalLineToRelative(12.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(16.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        verticalLineTo(6.0f)
                        curveTo(22.0f, 4.9f, 21.1f, 4.0f, 20.0f, 4.0f)
                        close()
                        moveTo(13.0f, 6.0f)
                        horizontalLineToRelative(2.5f)
                        verticalLineToRelative(12.0f)
                        horizontalLineTo(13.0f)
                        verticalLineTo(6.0f)
                        close()
                        moveTo(11.0f, 18.0f)
                        horizontalLineTo(8.5f)
                        verticalLineTo(6.0f)
                        horizontalLineTo(11.0f)
                        verticalLineTo(18.0f)
                        close()
                        moveTo(4.0f, 6.0f)
                        horizontalLineToRelative(2.5f)
                        verticalLineToRelative(12.0f)
                        horizontalLineTo(4.0f)
                        verticalLineTo(6.0f)
                        close()
                        moveTo(20.0f, 18.0f)
                        horizontalLineToRelative(-2.5f)
                        verticalLineTo(6.0f)
                        horizontalLineTo(20.0f)
                        verticalLineTo(18.0f)
                        close()
                    }
                }.build().also { _calendarViewWeek = it }
            }
        private var _contentCopy: ImageVector? = null
        val ContentCopy: ImageVector
            get() {
                _contentCopy?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.ContentCopy",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(16.0f, 1.0f)
                        lineTo(4.0f, 1.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(14.0f)
                        horizontalLineToRelative(2.0f)
                        lineTo(4.0f, 3.0f)
                        horizontalLineToRelative(12.0f)
                        lineTo(16.0f, 1.0f)
                        close()
                        moveTo(19.0f, 5.0f)
                        lineTo(8.0f, 5.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(11.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(21.0f, 7.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(19.0f, 21.0f)
                        lineTo(8.0f, 21.0f)
                        lineTo(8.0f, 7.0f)
                        horizontalLineToRelative(11.0f)
                        verticalLineToRelative(14.0f)
                        close()
                    }
                }.build().also { _contentCopy = it }
            }
        private var _dashboard: ImageVector? = null
        val Dashboard: ImageVector
            get() {
                _dashboard?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Dashboard",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 5.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(-4.0f)
                        lineTo(15.0f, 5.0f)
                        horizontalLineToRelative(4.0f)
                        moveTo(9.0f, 5.0f)
                        verticalLineToRelative(6.0f)
                        lineTo(5.0f, 11.0f)
                        lineTo(5.0f, 5.0f)
                        horizontalLineToRelative(4.0f)
                        moveToRelative(10.0f, 8.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(-4.0f)
                        verticalLineToRelative(-6.0f)
                        horizontalLineToRelative(4.0f)
                        moveTo(9.0f, 17.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 19.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(4.0f)
                        moveTo(21.0f, 3.0f)
                        horizontalLineToRelative(-8.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(21.0f, 3.0f)
                        close()
                        moveTo(11.0f, 3.0f)
                        lineTo(3.0f, 3.0f)
                        verticalLineToRelative(10.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(11.0f, 3.0f)
                        close()
                        moveTo(21.0f, 11.0f)
                        horizontalLineToRelative(-8.0f)
                        verticalLineToRelative(10.0f)
                        horizontalLineToRelative(8.0f)
                        lineTo(21.0f, 11.0f)
                        close()
                        moveTo(11.0f, 15.0f)
                        lineTo(3.0f, 15.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(-6.0f)
                        close()
                    }
                }.build().also { _dashboard = it }
            }
        private var _deleteOutline: ImageVector? = null
        val DeleteOutline: ImageVector
            get() {
                _deleteOutline?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.DeleteOutline",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6.0f, 19.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(8.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(18.0f, 7.0f)
                        lineTo(6.0f, 7.0f)
                        verticalLineToRelative(12.0f)
                        close()
                        moveTo(8.0f, 9.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(10.0f)
                        lineTo(8.0f, 19.0f)
                        lineTo(8.0f, 9.0f)
                        close()
                        moveTo(15.5f, 4.0f)
                        lineToRelative(-1.0f, -1.0f)
                        horizontalLineToRelative(-5.0f)
                        lineToRelative(-1.0f, 1.0f)
                        lineTo(5.0f, 4.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(14.0f)
                        lineTo(19.0f, 4.0f)
                        horizontalLineToRelative(-3.5f)
                        close()
                    }
                }.build().also { _deleteOutline = it }
            }
        private var _description: ImageVector? = null
        val Description: ImageVector
            get() {
                _description?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Description",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(8.0f, 16.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(8.0f, 18.0f)
                        close()
                        moveTo(8.0f, 12.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(8.0f, 14.0f)
                        close()
                        moveTo(14.0f, 2.0f)
                        lineTo(6.0f, 2.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(16.0f)
                        curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 1.99f, 2.0f)
                        lineTo(18.0f, 22.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(20.0f, 8.0f)
                        lineToRelative(-6.0f, -6.0f)
                        close()
                        moveTo(18.0f, 20.0f)
                        lineTo(6.0f, 20.0f)
                        lineTo(6.0f, 4.0f)
                        horizontalLineToRelative(7.0f)
                        verticalLineToRelative(5.0f)
                        horizontalLineToRelative(5.0f)
                        verticalLineToRelative(11.0f)
                        close()
                    }
                }.build().also { _description = it }
            }
        private var _doneAll: ImageVector? = null
        val DoneAll: ImageVector
            get() {
                _doneAll?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.DoneAll",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(18.0f, 7.0f)
                        lineToRelative(-1.41f, -1.41f)
                        lineToRelative(-6.34f, 6.34f)
                        lineToRelative(1.41f, 1.41f)
                        lineTo(18.0f, 7.0f)
                        close()
                        moveTo(22.24f, 5.59f)
                        lineTo(11.66f, 16.17f)
                        lineTo(7.48f, 12.0f)
                        lineToRelative(-1.41f, 1.41f)
                        lineTo(11.66f, 19.0f)
                        lineToRelative(12.0f, -12.0f)
                        lineToRelative(-1.42f, -1.41f)
                        close()
                        moveTo(0.41f, 13.41f)
                        lineTo(6.0f, 19.0f)
                        lineToRelative(1.41f, -1.41f)
                        lineTo(1.83f, 12.0f)
                        lineTo(0.41f, 13.41f)
                        close()
                    }
                }.build().also { _doneAll = it }
            }
        private var _doNotDisturbOn: ImageVector? = null
        val DoNotDisturbOn: ImageVector
            get() {
                _doNotDisturbOn?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.DoNotDisturbOn",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(7.0f, 11.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(10.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineTo(7.0f)
                        close()
                        moveTo(12.0f, 2.0f)
                        curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                        reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                        reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                        reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
                        reflectiveCurveTo(16.41f, 20.0f, 12.0f, 20.0f)
                        close()
                    }
                }.build().also { _doNotDisturbOn = it }
            }
        private var _download: ImageVector? = null
        val Download: ImageVector
            get() {
                _download?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Download",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 9.0f)
                        horizontalLineToRelative(-4.0f)
                        lineTo(15.0f, 3.0f)
                        lineTo(9.0f, 3.0f)
                        verticalLineToRelative(6.0f)
                        lineTo(5.0f, 9.0f)
                        lineToRelative(7.0f, 7.0f)
                        lineToRelative(7.0f, -7.0f)
                        close()
                        moveTo(11.0f, 11.0f)
                        lineTo(11.0f, 5.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(1.17f)
                        lineTo(12.0f, 13.17f)
                        lineTo(9.83f, 11.0f)
                        lineTo(11.0f, 11.0f)
                        close()
                        moveTo(5.0f, 18.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 20.0f)
                        close()
                    }
                }.build().also { _download = it }
            }
        private var _errorOutline: ImageVector? = null
        val ErrorOutline: ImageVector
            get() {
                _errorOutline?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.ErrorOutline",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11.0f, 15.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        close()
                        moveTo(11.0f, 7.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(-2.0f)
                        lineTo(11.0f, 7.0f)
                        close()
                        moveTo(11.99f, 2.0f)
                        curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                        close()
                    }
                }.build().also { _errorOutline = it }
            }
        private var _eventAvailable: ImageVector? = null
        val EventAvailable: ImageVector
            get() {
                _eventAvailable?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.EventAvailable",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 3.0f)
                        horizontalLineToRelative(-1.0f)
                        lineTo(18.0f, 1.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(8.0f, 3.0f)
                        lineTo(8.0f, 1.0f)
                        lineTo(6.0f, 1.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 3.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(21.0f, 5.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(19.0f, 19.0f)
                        lineTo(5.0f, 19.0f)
                        lineTo(5.0f, 9.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(10.0f)
                        close()
                        moveTo(5.0f, 7.0f)
                        lineTo(5.0f, 5.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 7.0f)
                        close()
                        moveTo(10.56f, 17.46f)
                        lineToRelative(5.93f, -5.93f)
                        lineToRelative(-1.06f, -1.06f)
                        lineToRelative(-4.87f, 4.87f)
                        lineToRelative(-2.11f, -2.11f)
                        lineToRelative(-1.06f, 1.06f)
                        close()
                    }
                }.build().also { _eventAvailable = it }
            }
        private var _eventBusy: ImageVector? = null
        val EventBusy: ImageVector
            get() {
                _eventBusy?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.EventBusy",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 3.0f)
                        horizontalLineToRelative(-1.0f)
                        lineTo(18.0f, 1.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(8.0f, 3.0f)
                        lineTo(8.0f, 1.0f)
                        lineTo(6.0f, 1.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 3.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(21.0f, 5.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(19.0f, 19.0f)
                        lineTo(5.0f, 19.0f)
                        lineTo(5.0f, 9.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(10.0f)
                        close()
                        moveTo(5.0f, 7.0f)
                        lineTo(5.0f, 5.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(5.0f, 7.0f)
                        close()
                        moveTo(8.23f, 16.41f)
                        lineToRelative(1.06f, 1.06f)
                        lineToRelative(2.44f, -2.44f)
                        lineToRelative(2.44f, 2.44f)
                        lineToRelative(1.06f, -1.06f)
                        lineToRelative(-2.44f, -2.44f)
                        lineToRelative(2.44f, -2.44f)
                        lineToRelative(-1.06f, -1.06f)
                        lineToRelative(-2.44f, 2.44f)
                        lineToRelative(-2.44f, -2.44f)
                        lineToRelative(-1.06f, 1.06f)
                        lineToRelative(2.44f, 2.44f)
                        close()
                    }
                }.build().also { _eventBusy = it }
            }
        private var _eventSeat: ImageVector? = null
        val EventSeat: ImageVector
            get() {
                _eventSeat?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.EventSeat",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15.0f, 5.0f)
                        verticalLineToRelative(7.0f)
                        lineTo(9.0f, 12.0f)
                        lineTo(9.0f, 5.0f)
                        horizontalLineToRelative(6.0f)
                        moveToRelative(0.0f, -2.0f)
                        lineTo(9.0f, 3.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(9.0f)
                        horizontalLineToRelative(10.0f)
                        lineTo(17.0f, 5.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(22.0f, 10.0f)
                        horizontalLineToRelative(-3.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(-3.0f)
                        close()
                        moveTo(5.0f, 10.0f)
                        lineTo(2.0f, 10.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(-3.0f)
                        close()
                        moveTo(20.0f, 15.0f)
                        lineTo(4.0f, 15.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(12.0f)
                        verticalLineToRelative(4.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-6.0f)
                        close()
                    }
                }.build().also { _eventSeat = it }
            }
        private var _historyEdu: ImageVector? = null
        val HistoryEdu: ImageVector
            get() {
                _historyEdu?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.HistoryEdu",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(9.0f, 4.0f)
                        verticalLineToRelative(1.38f)
                        curveToRelative(-0.83f, -0.33f, -1.72f, -0.5f, -2.61f, -0.5f)
                        curveToRelative(-1.79f, 0.0f, -3.58f, 0.68f, -4.95f, 2.05f)
                        lineToRelative(3.33f, 3.33f)
                        horizontalLineToRelative(1.11f)
                        verticalLineToRelative(1.11f)
                        curveToRelative(0.86f, 0.86f, 1.98f, 1.31f, 3.11f, 1.36f)
                        verticalLineTo(15.0f)
                        horizontalLineTo(6.0f)
                        verticalLineToRelative(3.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(10.0f)
                        curveToRelative(1.66f, 0.0f, 3.0f, -1.34f, 3.0f, -3.0f)
                        verticalLineTo(4.0f)
                        horizontalLineTo(9.0f)
                        close()
                        moveTo(7.89f, 10.41f)
                        verticalLineTo(8.26f)
                        horizontalLineTo(5.61f)
                        lineTo(4.57f, 7.22f)
                        curveTo(5.14f, 7.0f, 5.76f, 6.88f, 6.39f, 6.88f)
                        curveToRelative(1.34f, 0.0f, 2.59f, 0.52f, 3.54f, 1.46f)
                        lineToRelative(1.41f, 1.41f)
                        lineToRelative(-0.2f, 0.2f)
                        curveToRelative(-0.51f, 0.51f, -1.19f, 0.8f, -1.92f, 0.8f)
                        curveTo(8.75f, 10.75f, 8.29f, 10.63f, 7.89f, 10.41f)
                        close()
                        moveTo(19.0f, 17.0f)
                        curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                        reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(-6.0f)
                        verticalLineToRelative(-2.59f)
                        curveToRelative(0.57f, -0.23f, 1.1f, -0.57f, 1.56f, -1.03f)
                        lineToRelative(0.2f, -0.2f)
                        lineTo(15.59f, 14.0f)
                        horizontalLineTo(17.0f)
                        verticalLineToRelative(-1.41f)
                        lineToRelative(-6.0f, -5.97f)
                        verticalLineTo(6.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineTo(17.0f)
                        close()
                    }
                }.build().also { _historyEdu = it }
            }
        private var _image: ImageVector? = null
        val Image: ImageVector
            get() {
                _image?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Image",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.0f, 5.0f)
                        verticalLineToRelative(14.0f)
                        lineTo(5.0f, 19.0f)
                        lineTo(5.0f, 5.0f)
                        horizontalLineToRelative(14.0f)
                        moveToRelative(0.0f, -2.0f)
                        lineTo(5.0f, 3.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(21.0f, 5.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(14.14f, 11.86f)
                        lineToRelative(-3.0f, 3.87f)
                        lineTo(9.0f, 13.14f)
                        lineTo(6.0f, 17.0f)
                        horizontalLineToRelative(12.0f)
                        lineToRelative(-3.86f, -5.14f)
                        close()
                    }
                }.build().also { _image = it }
            }
        private var _libraryAdd: ImageVector? = null
        val LibraryAdd: ImageVector
            get() {
                _libraryAdd?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.LibraryAdd",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4.0f, 6.0f)
                        lineTo(2.0f, 6.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(-2.0f)
                        lineTo(4.0f, 20.0f)
                        lineTo(4.0f, 6.0f)
                        close()
                        moveTo(20.0f, 2.0f)
                        lineTo(8.0f, 2.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(12.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(12.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(22.0f, 4.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(20.0f, 16.0f)
                        lineTo(8.0f, 16.0f)
                        lineTo(8.0f, 4.0f)
                        horizontalLineToRelative(12.0f)
                        verticalLineToRelative(12.0f)
                        close()
                        moveTo(13.0f, 14.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineToRelative(3.0f)
                        lineTo(18.0f, 9.0f)
                        horizontalLineToRelative(-3.0f)
                        lineTo(15.0f, 6.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(-3.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(3.0f)
                        close()
                    }
                }.build().also { _libraryAdd = it }
            }
        private var _menuBook: ImageVector? = null
        val MenuBook: ImageVector
            get() {
                _menuBook?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.MenuBook",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(21.0f, 5.0f)
                        curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
                        curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
                        curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
                        reflectiveCurveTo(2.45f, 4.9f, 1.0f, 6.0f)
                        verticalLineToRelative(14.65f)
                        curveToRelative(0.0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
                        curveToRelative(0.1f, 0.0f, 0.15f, -0.05f, 0.25f, -0.05f)
                        curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
                        curveToRelative(1.95f, 0.0f, 4.05f, 0.4f, 5.5f, 1.5f)
                        curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                        curveToRelative(1.65f, 0.0f, 3.35f, 0.3f, 4.75f, 1.05f)
                        curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
                        curveToRelative(0.25f, 0.0f, 0.5f, -0.25f, 0.5f, -0.5f)
                        verticalLineTo(6.0f)
                        curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
                        close()
                        moveTo(21.0f, 18.5f)
                        curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
                        curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
                        verticalLineTo(8.0f)
                        curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
                        curveToRelative(1.2f, 0.0f, 2.4f, 0.15f, 3.5f, 0.5f)
                        verticalLineTo(18.5f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17.5f, 10.5f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineTo(9.24f)
                        curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
                        curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                        verticalLineToRelative(1.66f)
                        curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(13.0f, 12.49f)
                        verticalLineToRelative(1.66f)
                        curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineTo(11.9f)
                        curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
                        curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17.5f, 14.33f)
                        curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
                        verticalLineToRelative(1.66f)
                        curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
                        curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
                        verticalLineToRelative(-1.52f)
                        curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
                        close()
                    }
                }.build().also { _menuBook = it }
            }
        private var _notificationsActive: ImageVector? = null
        val NotificationsActive: ImageVector
            get() {
                _notificationsActive?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.NotificationsActive",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.0f, 22.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        horizontalLineToRelative(-4.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        close()
                        moveTo(18.0f, 16.0f)
                        verticalLineToRelative(-5.0f)
                        curveToRelative(0.0f, -3.07f, -1.63f, -5.64f, -4.5f, -6.32f)
                        lineTo(13.5f, 4.0f)
                        curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                        reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                        verticalLineToRelative(0.68f)
                        curveTo(7.64f, 5.36f, 6.0f, 7.92f, 6.0f, 11.0f)
                        verticalLineToRelative(5.0f)
                        lineToRelative(-2.0f, 2.0f)
                        verticalLineToRelative(1.0f)
                        horizontalLineToRelative(16.0f)
                        verticalLineToRelative(-1.0f)
                        lineToRelative(-2.0f, -2.0f)
                        close()
                        moveTo(16.0f, 17.0f)
                        lineTo(8.0f, 17.0f)
                        verticalLineToRelative(-6.0f)
                        curveToRelative(0.0f, -2.48f, 1.51f, -4.5f, 4.0f, -4.5f)
                        reflectiveCurveToRelative(4.0f, 2.02f, 4.0f, 4.5f)
                        verticalLineToRelative(6.0f)
                        close()
                        moveTo(7.58f, 4.08f)
                        lineTo(6.15f, 2.65f)
                        curveTo(3.75f, 4.48f, 2.17f, 7.3f, 2.03f, 10.5f)
                        horizontalLineToRelative(2.0f)
                        curveToRelative(0.15f, -2.65f, 1.51f, -4.97f, 3.55f, -6.42f)
                        close()
                        moveTo(19.97f, 10.5f)
                        horizontalLineToRelative(2.0f)
                        curveToRelative(-0.15f, -3.2f, -1.73f, -6.02f, -4.12f, -7.85f)
                        lineToRelative(-1.42f, 1.43f)
                        curveToRelative(2.02f, 1.45f, 3.39f, 3.77f, 3.54f, 6.42f)
                        close()
                    }
                }.build().also { _notificationsActive = it }
            }
        private var _offlineBolt: ImageVector? = null
        val OfflineBolt: ImageVector
            get() {
                _offlineBolt?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.OfflineBolt",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.0f, 2.02f)
                        curveToRelative(-5.51f, 0.0f, -9.98f, 4.47f, -9.98f, 9.98f)
                        reflectiveCurveToRelative(4.47f, 9.98f, 9.98f, 9.98f)
                        reflectiveCurveToRelative(9.98f, -4.47f, 9.98f, -9.98f)
                        reflectiveCurveTo(17.51f, 2.02f, 12.0f, 2.02f)
                        close()
                        moveTo(12.0f, 19.98f)
                        curveToRelative(-4.4f, 0.0f, -7.98f, -3.58f, -7.98f, -7.98f)
                        reflectiveCurveTo(7.6f, 4.02f, 12.0f, 4.02f)
                        reflectiveCurveTo(19.98f, 7.6f, 19.98f, 12.0f)
                        reflectiveCurveTo(16.4f, 19.98f, 12.0f, 19.98f)
                        close()
                        moveTo(12.75f, 5.0f)
                        lineToRelative(-4.5f, 8.5f)
                        horizontalLineToRelative(3.14f)
                        lineTo(11.39f, 19.0f)
                        lineToRelative(4.36f, -8.5f)
                        horizontalLineToRelative(-3.0f)
                        close()
                    }
                }.build().also { _offlineBolt = it }
            }
        private var _palette: ImageVector? = null
        val Palette: ImageVector
            get() {
                _palette?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Palette",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.0f, 22.0f)
                        curveTo(6.49f, 22.0f, 2.0f, 17.51f, 2.0f, 12.0f)
                        reflectiveCurveTo(6.49f, 2.0f, 12.0f, 2.0f)
                        reflectiveCurveToRelative(10.0f, 4.04f, 10.0f, 9.0f)
                        curveToRelative(0.0f, 3.31f, -2.69f, 6.0f, -6.0f, 6.0f)
                        horizontalLineToRelative(-1.77f)
                        curveToRelative(-0.28f, 0.0f, -0.5f, 0.22f, -0.5f, 0.5f)
                        curveToRelative(0.0f, 0.12f, 0.05f, 0.23f, 0.13f, 0.33f)
                        curveToRelative(0.41f, 0.47f, 0.64f, 1.06f, 0.64f, 1.67f)
                        curveTo(14.5f, 20.88f, 13.38f, 22.0f, 12.0f, 22.0f)
                        close()
                        moveTo(12.0f, 4.0f)
                        curveToRelative(-4.41f, 0.0f, -8.0f, 3.59f, -8.0f, 8.0f)
                        reflectiveCurveToRelative(3.59f, 8.0f, 8.0f, 8.0f)
                        curveToRelative(0.28f, 0.0f, 0.5f, -0.22f, 0.5f, -0.5f)
                        curveToRelative(0.0f, -0.16f, -0.08f, -0.28f, -0.14f, -0.35f)
                        curveToRelative(-0.41f, -0.46f, -0.63f, -1.05f, -0.63f, -1.65f)
                        curveToRelative(0.0f, -1.38f, 1.12f, -2.5f, 2.5f, -2.5f)
                        horizontalLineTo(16.0f)
                        curveToRelative(2.21f, 0.0f, 4.0f, -1.79f, 4.0f, -4.0f)
                        curveTo(20.0f, 7.14f, 16.41f, 4.0f, 12.0f, 4.0f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6.5f, 11.5f)
                        moveToRelative(-1.5f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(9.5f, 7.5f)
                        moveToRelative(-1.5f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14.5f, 7.5f)
                        moveToRelative(-1.5f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(17.5f, 11.5f)
                        moveToRelative(-1.5f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, 3.0f, 0.0f)
                        arcToRelative(1.5f, 1.5f, 0.0f, true, true, -3.0f, 0.0f)
                    }
                }.build().also { _palette = it }
            }
        private var _photoLibrary: ImageVector? = null
        val PhotoLibrary: ImageVector
            get() {
                _photoLibrary?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.PhotoLibrary",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(20.0f, 4.0f)
                        verticalLineToRelative(12.0f)
                        lineTo(8.0f, 16.0f)
                        lineTo(8.0f, 4.0f)
                        horizontalLineToRelative(12.0f)
                        moveToRelative(0.0f, -2.0f)
                        lineTo(8.0f, 2.0f)
                        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                        verticalLineToRelative(12.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(12.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        lineTo(22.0f, 4.0f)
                        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                        close()
                        moveTo(11.5f, 11.67f)
                        lineToRelative(1.69f, 2.26f)
                        lineToRelative(2.48f, -3.1f)
                        lineTo(19.0f, 15.0f)
                        lineTo(9.0f, 15.0f)
                        close()
                        moveTo(2.0f, 6.0f)
                        verticalLineToRelative(14.0f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        horizontalLineToRelative(14.0f)
                        verticalLineToRelative(-2.0f)
                        lineTo(4.0f, 20.0f)
                        lineTo(4.0f, 6.0f)
                        lineTo(2.0f, 6.0f)
                        close()
                    }
                }.build().also { _photoLibrary = it }
            }
        private var _qrCode2: ImageVector? = null
        val QrCode2: ImageVector
            get() {
                _qrCode2?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.QrCode2",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15.0f, 21.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(21.0f)
                        close()
                        moveTo(13.0f, 14.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(5.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(21.0f, 12.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(4.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(12.0f)
                        close()
                        moveTo(19.0f, 10.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(10.0f)
                        close()
                        moveTo(7.0f, 12.0f)
                        horizontalLineTo(5.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(12.0f)
                        close()
                        moveTo(5.0f, 10.0f)
                        horizontalLineTo(3.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(10.0f)
                        close()
                        moveTo(12.0f, 5.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(3.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineTo(5.0f)
                        close()
                        moveTo(4.5f, 4.5f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(4.5f)
                        close()
                        moveTo(9.0f, 9.0f)
                        horizontalLineTo(3.0f)
                        verticalLineTo(3.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineTo(9.0f)
                        close()
                        moveTo(4.5f, 16.5f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(4.5f)
                        close()
                        moveTo(9.0f, 21.0f)
                        horizontalLineTo(3.0f)
                        verticalLineToRelative(-6.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineTo(21.0f)
                        close()
                        moveTo(16.5f, 4.5f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(3.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(16.5f)
                        close()
                        moveTo(21.0f, 9.0f)
                        horizontalLineToRelative(-6.0f)
                        verticalLineTo(3.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineTo(9.0f)
                        close()
                        moveTo(19.0f, 19.0f)
                        verticalLineToRelative(-3.0f)
                        lineToRelative(-4.0f, 0.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineTo(19.0f)
                        close()
                        moveTo(17.0f, 12.0f)
                        lineToRelative(-4.0f, 0.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineTo(12.0f)
                        close()
                        moveTo(13.0f, 10.0f)
                        horizontalLineTo(7.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(10.0f)
                        close()
                        moveTo(14.0f, 9.0f)
                        verticalLineTo(7.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineTo(5.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(4.0f)
                        lineTo(14.0f, 9.0f)
                        close()
                        moveTo(6.75f, 5.25f)
                        horizontalLineToRelative(-1.5f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(1.5f)
                        verticalLineTo(5.25f)
                        close()
                        moveTo(6.75f, 17.25f)
                        horizontalLineToRelative(-1.5f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(1.5f)
                        verticalLineTo(17.25f)
                        close()
                        moveTo(18.75f, 5.25f)
                        horizontalLineToRelative(-1.5f)
                        verticalLineToRelative(1.5f)
                        horizontalLineToRelative(1.5f)
                        verticalLineTo(5.25f)
                        close()
                    }
                }.build().also { _qrCode2 = it }
            }
        private var _schedule: ImageVector? = null
        val Schedule: ImageVector
            get() {
                _schedule?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Schedule",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(11.99f, 2.0f)
                        curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                        reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                        curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                        reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
                        reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                        reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                        reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                        close()
                        moveTo(12.5f, 7.0f)
                        lineTo(11.0f, 7.0f)
                        verticalLineToRelative(6.0f)
                        lineToRelative(5.25f, 3.15f)
                        lineToRelative(0.75f, -1.23f)
                        lineToRelative(-4.5f, -2.67f)
                        close()
                    }
                }.build().also { _schedule = it }
            }
        private var _school: ImageVector? = null
        val School: ImageVector
            get() {
                _school?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.School",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.0f, 3.0f)
                        lineTo(1.0f, 9.0f)
                        lineToRelative(4.0f, 2.18f)
                        verticalLineToRelative(6.0f)
                        lineTo(12.0f, 21.0f)
                        lineToRelative(7.0f, -3.82f)
                        verticalLineToRelative(-6.0f)
                        lineToRelative(2.0f, -1.09f)
                        lineTo(21.0f, 17.0f)
                        horizontalLineToRelative(2.0f)
                        lineTo(23.0f, 9.0f)
                        lineTo(12.0f, 3.0f)
                        close()
                        moveTo(18.82f, 9.0f)
                        lineTo(12.0f, 12.72f)
                        lineTo(5.18f, 9.0f)
                        lineTo(12.0f, 5.28f)
                        lineTo(18.82f, 9.0f)
                        close()
                        moveTo(17.0f, 15.99f)
                        lineToRelative(-5.0f, 2.73f)
                        lineToRelative(-5.0f, -2.73f)
                        verticalLineToRelative(-3.72f)
                        lineTo(12.0f, 15.0f)
                        lineToRelative(5.0f, -2.73f)
                        verticalLineToRelative(3.72f)
                        close()
                    }
                }.build().also { _school = it }
            }
        private var _swapHoriz: ImageVector? = null
        val SwapHoriz: ImageVector
            get() {
                _swapHoriz?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.SwapHoriz",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6.99f, 11.0f)
                        lineTo(3.0f, 15.0f)
                        lineToRelative(3.99f, 4.0f)
                        verticalLineToRelative(-3.0f)
                        horizontalLineTo(14.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineTo(6.99f)
                        verticalLineToRelative(-3.0f)
                        close()
                        moveTo(21.0f, 9.0f)
                        lineToRelative(-3.99f, -4.0f)
                        verticalLineToRelative(3.0f)
                        horizontalLineTo(10.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(7.01f)
                        verticalLineToRelative(3.0f)
                        lineTo(21.0f, 9.0f)
                        close()
                    }
                }.build().also { _swapHoriz = it }
            }
        private var _timeline: ImageVector? = null
        val Timeline: ImageVector
            get() {
                _timeline?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Timeline",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(23.0f, 8.0f)
                        curveToRelative(0.0f, 1.1f, -0.9f, 2.0f, -2.0f, 2.0f)
                        curveToRelative(-0.18f, 0.0f, -0.35f, -0.02f, -0.51f, -0.07f)
                        lineToRelative(-3.56f, 3.55f)
                        curveTo(16.98f, 13.64f, 17.0f, 13.82f, 17.0f, 14.0f)
                        curveToRelative(0.0f, 1.1f, -0.9f, 2.0f, -2.0f, 2.0f)
                        reflectiveCurveToRelative(-2.0f, -0.9f, -2.0f, -2.0f)
                        curveToRelative(0.0f, -0.18f, 0.02f, -0.36f, 0.07f, -0.52f)
                        lineToRelative(-2.55f, -2.55f)
                        curveTo(10.36f, 10.98f, 10.18f, 11.0f, 10.0f, 11.0f)
                        curveToRelative(-0.18f, 0.0f, -0.36f, -0.02f, -0.52f, -0.07f)
                        lineToRelative(-4.55f, 4.56f)
                        curveTo(4.98f, 15.65f, 5.0f, 15.82f, 5.0f, 16.0f)
                        curveToRelative(0.0f, 1.1f, -0.9f, 2.0f, -2.0f, 2.0f)
                        reflectiveCurveToRelative(-2.0f, -0.9f, -2.0f, -2.0f)
                        reflectiveCurveToRelative(0.9f, -2.0f, 2.0f, -2.0f)
                        curveToRelative(0.18f, 0.0f, 0.35f, 0.02f, 0.51f, 0.07f)
                        lineToRelative(4.56f, -4.55f)
                        curveTo(8.02f, 9.36f, 8.0f, 9.18f, 8.0f, 9.0f)
                        curveToRelative(0.0f, -1.1f, 0.9f, -2.0f, 2.0f, -2.0f)
                        reflectiveCurveToRelative(2.0f, 0.9f, 2.0f, 2.0f)
                        curveToRelative(0.0f, 0.18f, -0.02f, 0.36f, -0.07f, 0.52f)
                        lineToRelative(2.55f, 2.55f)
                        curveTo(14.64f, 12.02f, 14.82f, 12.0f, 15.0f, 12.0f)
                        curveToRelative(0.18f, 0.0f, 0.36f, 0.02f, 0.52f, 0.07f)
                        lineToRelative(3.55f, -3.56f)
                        curveTo(19.02f, 8.35f, 19.0f, 8.18f, 19.0f, 8.0f)
                        curveToRelative(0.0f, -1.1f, 0.9f, -2.0f, 2.0f, -2.0f)
                        reflectiveCurveTo(23.0f, 6.9f, 23.0f, 8.0f)
                        close()
                    }
                }.build().also { _timeline = it }
            }
        private var _timer: ImageVector? = null
        val Timer: ImageVector
            get() {
                _timer?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Timer",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15.0f, 1.0f)
                        horizontalLineTo(9.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineTo(1.0f)
                        close()
                        moveTo(11.0f, 14.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineTo(8.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineTo(14.0f)
                        close()
                        moveTo(19.03f, 7.39f)
                        lineToRelative(1.42f, -1.42f)
                        curveToRelative(-0.43f, -0.51f, -0.9f, -0.99f, -1.41f, -1.41f)
                        lineToRelative(-1.42f, 1.42f)
                        curveTo(16.07f, 4.74f, 14.12f, 4.0f, 12.0f, 4.0f)
                        curveToRelative(-4.97f, 0.0f, -9.0f, 4.03f, -9.0f, 9.0f)
                        reflectiveCurveToRelative(4.02f, 9.0f, 9.0f, 9.0f)
                        reflectiveCurveToRelative(9.0f, -4.03f, 9.0f, -9.0f)
                        curveTo(21.0f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f)
                        close()
                        moveTo(12.0f, 20.0f)
                        curveToRelative(-3.87f, 0.0f, -7.0f, -3.13f, -7.0f, -7.0f)
                        reflectiveCurveToRelative(3.13f, -7.0f, 7.0f, -7.0f)
                        reflectiveCurveToRelative(7.0f, 3.13f, 7.0f, 7.0f)
                        reflectiveCurveTo(15.87f, 20.0f, 12.0f, 20.0f)
                        close()
                    }
                }.build().also { _timer = it }
            }
        private var _trackChanges: ImageVector? = null
        val TrackChanges: ImageVector
            get() {
                _trackChanges?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.TrackChanges",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(19.07f, 4.93f)
                        lineToRelative(-1.41f, 1.41f)
                        curveTo(19.1f, 7.79f, 20.0f, 9.79f, 20.0f, 12.0f)
                        curveToRelative(0.0f, 4.42f, -3.58f, 8.0f, -8.0f, 8.0f)
                        reflectiveCurveToRelative(-8.0f, -3.58f, -8.0f, -8.0f)
                        curveToRelative(0.0f, -4.08f, 3.05f, -7.44f, 7.0f, -7.93f)
                        verticalLineToRelative(2.02f)
                        curveTo(8.16f, 6.57f, 6.0f, 9.03f, 6.0f, 12.0f)
                        curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
                        reflectiveCurveToRelative(6.0f, -2.69f, 6.0f, -6.0f)
                        curveToRelative(0.0f, -1.66f, -0.67f, -3.16f, -1.76f, -4.24f)
                        lineToRelative(-1.41f, 1.41f)
                        curveTo(15.55f, 9.9f, 16.0f, 10.9f, 16.0f, 12.0f)
                        curveToRelative(0.0f, 2.21f, -1.79f, 4.0f, -4.0f, 4.0f)
                        reflectiveCurveToRelative(-4.0f, -1.79f, -4.0f, -4.0f)
                        curveToRelative(0.0f, -1.86f, 1.28f, -3.41f, 3.0f, -3.86f)
                        verticalLineToRelative(2.14f)
                        curveToRelative(-0.6f, 0.35f, -1.0f, 0.98f, -1.0f, 1.72f)
                        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
                        reflectiveCurveToRelative(2.0f, -0.9f, 2.0f, -2.0f)
                        curveToRelative(0.0f, -0.74f, -0.4f, -1.38f, -1.0f, -1.72f)
                        verticalLineTo(2.0f)
                        horizontalLineToRelative(-1.0f)
                        curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
                        reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                        reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                        curveToRelative(0.0f, -2.76f, -1.12f, -5.26f, -2.93f, -7.07f)
                        close()
                    }
                }.build().also { _trackChanges = it }
            }
        private var _tune: ImageVector? = null
        val Tune: ImageVector
            get() {
                _tune?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.Tune",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3.0f, 17.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(6.0f)
                        verticalLineToRelative(-2.0f)
                        lineTo(3.0f, 17.0f)
                        close()
                        moveTo(3.0f, 5.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(10.0f)
                        lineTo(13.0f, 5.0f)
                        lineTo(3.0f, 5.0f)
                        close()
                        moveTo(13.0f, 21.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(8.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(-8.0f)
                        verticalLineToRelative(-2.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(6.0f)
                        horizontalLineToRelative(2.0f)
                        close()
                        moveTo(7.0f, 9.0f)
                        verticalLineToRelative(2.0f)
                        lineTo(3.0f, 11.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(4.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        lineTo(9.0f, 9.0f)
                        lineTo(7.0f, 9.0f)
                        close()
                        moveTo(21.0f, 13.0f)
                        verticalLineToRelative(-2.0f)
                        lineTo(11.0f, 11.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(10.0f)
                        close()
                        moveTo(15.0f, 9.0f)
                        horizontalLineToRelative(2.0f)
                        lineTo(17.0f, 7.0f)
                        horizontalLineToRelative(4.0f)
                        lineTo(21.0f, 5.0f)
                        horizontalLineToRelative(-4.0f)
                        lineTo(17.0f, 3.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(6.0f)
                        close()
                    }
                }.build().also { _tune = it }
            }
        private var _uploadFile: ImageVector? = null
        val UploadFile: ImageVector
            get() {
                _uploadFile?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.UploadFile",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(14.0f, 2.0f)
                        horizontalLineTo(6.0f)
                        curveTo(4.9f, 2.0f, 4.01f, 2.9f, 4.01f, 4.0f)
                        lineTo(4.0f, 20.0f)
                        curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 1.99f, 2.0f)
                        horizontalLineTo(18.0f)
                        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                        verticalLineTo(8.0f)
                        lineTo(14.0f, 2.0f)
                        close()
                        moveTo(18.0f, 20.0f)
                        horizontalLineTo(6.0f)
                        verticalLineTo(4.0f)
                        horizontalLineToRelative(7.0f)
                        verticalLineToRelative(5.0f)
                        horizontalLineToRelative(5.0f)
                        verticalLineTo(20.0f)
                        close()
                        moveTo(8.0f, 15.01f)
                        lineToRelative(1.41f, 1.41f)
                        lineTo(11.0f, 14.84f)
                        verticalLineTo(19.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-4.16f)
                        lineToRelative(1.59f, 1.59f)
                        lineTo(16.0f, 15.01f)
                        lineTo(12.01f, 11.0f)
                        lineTo(8.0f, 15.01f)
                        close()
                    }
                }.build().also { _uploadFile = it }
            }
        private var _viewDay: ImageVector? = null
        val ViewDay: ImageVector
            get() {
                _viewDay?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.ViewDay",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(21.0f, 18.0f)
                        lineTo(2.0f, 18.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(19.0f)
                        verticalLineToRelative(-2.0f)
                        close()
                        moveTo(19.0f, 10.0f)
                        verticalLineToRelative(4.0f)
                        lineTo(4.0f, 14.0f)
                        verticalLineToRelative(-4.0f)
                        horizontalLineToRelative(15.0f)
                        moveToRelative(1.0f, -2.0f)
                        lineTo(3.0f, 8.0f)
                        curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
                        verticalLineToRelative(6.0f)
                        curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
                        horizontalLineToRelative(17.0f)
                        curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
                        lineTo(21.0f, 9.0f)
                        curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                        close()
                        moveTo(21.0f, 4.0f)
                        lineTo(2.0f, 4.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(19.0f)
                        lineTo(21.0f, 4.0f)
                        close()
                    }
                }.build().also { _viewDay = it }
            }
        private var _warningAmber: ImageVector? = null
        val WarningAmber: ImageVector
            get() {
                _warningAmber?.let { return it }
                return ImageVector.Builder(
                    name = "Icons.Outlined.WarningAmber",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f
                ).apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(12.0f, 5.99f)
                        lineTo(19.53f, 19.0f)
                        lineTo(4.47f, 19.0f)
                        lineTo(12.0f, 5.99f)
                        moveTo(12.0f, 2.0f)
                        lineTo(1.0f, 21.0f)
                        horizontalLineToRelative(22.0f)
                        lineTo(12.0f, 2.0f)
                        close()
                        moveTo(13.0f, 16.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(2.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-2.0f)
                        close()
                        moveTo(13.0f, 10.0f)
                        horizontalLineToRelative(-2.0f)
                        verticalLineToRelative(4.0f)
                        horizontalLineToRelative(2.0f)
                        verticalLineToRelative(-4.0f)
                        close()
                    }
                }.build().also { _warningAmber = it }
            }
    }
}
