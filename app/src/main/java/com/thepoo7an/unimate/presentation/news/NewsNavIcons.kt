package com.thepoo7an.unimate.presentation.news

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Crisp Material Newspaper icons for navigation without pulling in material-icons-extended. */
object NewsNavIcons {
    val Filled: ImageVector by lazy {
        ImageVector.Builder(
            name = "NewsNavFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22f, 3f)
                lineTo(20.33f, 4.67f)
                lineTo(18.67f, 3f)
                lineTo(17f, 4.67f)
                lineTo(15.33f, 3f)
                lineTo(13.67f, 4.67f)
                lineTo(12f, 3f)
                lineTo(10.33f, 4.67f)
                lineTo(8.67f, 3f)
                lineTo(7f, 4.67f)
                lineTo(5.33f, 3f)
                lineTo(3.67f, 4.67f)
                lineTo(2f, 3f)
                verticalLineTo(19f)
                curveTo(2f, 20.1f, 2.9f, 21f, 4f, 21f)
                horizontalLineTo(20f)
                curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
                verticalLineTo(3f)
                close()
                moveTo(11f, 19f)
                horizontalLineTo(4f)
                verticalLineTo(13f)
                horizontalLineTo(11f)
                verticalLineTo(19f)
                close()
                moveTo(20f, 19f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                close()
                moveTo(20f, 15f)
                horizontalLineTo(13f)
                verticalLineTo(13f)
                horizontalLineTo(20f)
                verticalLineTo(15f)
                close()
                moveTo(20f, 11f)
                horizontalLineTo(4f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
                verticalLineTo(11f)
                close()
            }
        }.build()
    }

    val Outlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "NewsNavOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22f, 3f)
                lineTo(20.33f, 4.67f)
                lineTo(18.67f, 3f)
                lineTo(17f, 4.67f)
                lineTo(15.33f, 3f)
                lineTo(13.67f, 4.67f)
                lineTo(12f, 3f)
                lineTo(10.33f, 4.67f)
                lineTo(8.67f, 3f)
                lineTo(7f, 4.67f)
                lineTo(5.33f, 3f)
                lineTo(3.67f, 4.67f)
                lineTo(2f, 3f)
                verticalLineTo(19f)
                curveTo(2f, 20.1f, 2.9f, 21f, 4f, 21f)
                horizontalLineTo(20f)
                curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
                verticalLineTo(3f)
                close()
                moveTo(20f, 19f)
                horizontalLineTo(4f)
                verticalLineTo(5.7f)
                lineTo(5.33f, 7.03f)
                lineTo(7f, 5.36f)
                lineTo(8.67f, 7.03f)
                lineTo(10.33f, 5.36f)
                lineTo(12f, 7.03f)
                lineTo(13.67f, 5.36f)
                lineTo(15.33f, 7.03f)
                lineTo(17f, 5.36f)
                lineTo(18.67f, 7.03f)
                lineTo(20f, 5.7f)
                verticalLineTo(19f)
                close()
                moveTo(6f, 9f)
                horizontalLineTo(18f)
                verticalLineTo(11f)
                horizontalLineTo(6f)
                verticalLineTo(9f)
                close()
                moveTo(6f, 13f)
                horizontalLineTo(11f)
                verticalLineTo(17f)
                horizontalLineTo(6f)
                verticalLineTo(13f)
                close()
                moveTo(13f, 13f)
                horizontalLineTo(18f)
                verticalLineTo(14.5f)
                horizontalLineTo(13f)
                verticalLineTo(13f)
                close()
                moveTo(13f, 15.5f)
                horizontalLineTo(18f)
                verticalLineTo(17f)
                horizontalLineTo(13f)
                verticalLineTo(15.5f)
                close()
            }
        }.build()
    }
}
