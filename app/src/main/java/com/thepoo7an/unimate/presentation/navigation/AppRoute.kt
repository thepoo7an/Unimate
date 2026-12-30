package com.thepoo7an.unimate.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.thepoo7an.unimate.R
import kotlinx.serialization.Serializable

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
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_item_dashboard"
    ),
    TIMETABLE(
        route = AppRoute.Timetable,
        labelRes = R.string.nav_timetable,
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Outlined.Schedule,
        testTag = "nav_item_timetable"
    ),
    COURSES(
        route = AppRoute.Courses,
        labelRes = R.string.nav_courses,
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_item_courses"
    ),
    GPA(
        route = AppRoute.Gpa,
        labelRes = R.string.nav_gpa,
        selectedIcon = Icons.Filled.AutoGraph,
        unselectedIcon = Icons.Outlined.AutoGraph,
        testTag = "nav_item_gpa"
    ),
    CALENDAR_TASKS(
        route = AppRoute.CalendarTasks,
        labelRes = R.string.nav_calendar_tasks,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_item_calendar_tasks"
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
