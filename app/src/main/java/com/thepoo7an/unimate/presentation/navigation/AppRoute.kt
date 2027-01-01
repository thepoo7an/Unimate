package com.thepoo7an.unimate.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.thepoo7an.unimate.R
import kotlinx.serialization.Serializable
import com.thepoo7an.unimate.presentation.news.NewsNavIcons
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

sealed interface AppRoute {
    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Timetable : AppRoute

    @Serializable
    data object Courses : AppRoute

    @Serializable
    data object Gpa : AppRoute

    @Serializable
    data object CalendarTasks : AppRoute

    @Serializable
    data class Settings(val scrollToBackup: Boolean = false) : AppRoute

    @Serializable
    data object ScheduleBuilder : AppRoute

    @Serializable
    data object DegreeRoadmap : AppRoute

    @Serializable
    data object PhotoImport : AppRoute

    @Serializable
    data object StudentNews : AppRoute
}

enum class TopLevelDestination(
    val route: AppRoute,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val showInBottomBar: Boolean = true
) {
    DASHBOARD(
        route = AppRoute.Dashboard,
        labelRes = R.string.nav_dashboard,
        selectedIcon = UniMateIcons.Filled.Dashboard,
        unselectedIcon = UniMateIcons.Outlined.Dashboard,
        testTag = "nav_item_dashboard"
    ),
    TIMETABLE(
        route = AppRoute.Timetable,
        labelRes = R.string.nav_timetable,
        selectedIcon = UniMateIcons.Filled.Schedule,
        unselectedIcon = UniMateIcons.Outlined.Schedule,
        testTag = "nav_item_timetable"
    ),
    COURSES(
        route = AppRoute.Courses,
        labelRes = R.string.nav_courses,
        selectedIcon = UniMateIcons.Filled.MenuBook,
        unselectedIcon = UniMateIcons.Outlined.MenuBook,
        testTag = "nav_item_courses"
    ),
    GPA(
        route = AppRoute.Gpa,
        labelRes = R.string.nav_gpa,
        selectedIcon = UniMateIcons.Filled.AutoGraph,
        unselectedIcon = UniMateIcons.Outlined.AutoGraph,
        testTag = "nav_item_gpa"
    ),
    CALENDAR_TASKS(
        route = AppRoute.CalendarTasks,
        labelRes = R.string.nav_calendar_tasks,
        selectedIcon = UniMateIcons.Filled.CalendarMonth,
        unselectedIcon = UniMateIcons.Outlined.CalendarMonth,
        testTag = "nav_item_calendar_tasks"
    ),
    NEWS(
        route = AppRoute.StudentNews,
        labelRes = R.string.nav_news,
        selectedIcon = NewsNavIcons.Filled,
        unselectedIcon = NewsNavIcons.Outlined,
        testTag = "nav_item_news"
    ),
    SETTINGS(
        route = AppRoute.Settings(),
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_item_settings",
        showInBottomBar = false
    )
}
