package com.thepoo7an.unimate.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.presentation.calendar.CalendarTasksScreen
import com.thepoo7an.unimate.presentation.components.UniMateTopAppBar
import com.thepoo7an.unimate.presentation.courses.CoursesScreen
import com.thepoo7an.unimate.presentation.dashboard.DashboardScreen
import com.thepoo7an.unimate.presentation.gpa.GpaScreen
import com.thepoo7an.unimate.presentation.settings.SettingsScreen
import com.thepoo7an.unimate.presentation.timetable.TimetableScreen
import com.thepoo7an.unimate.presentation.builder.ScheduleBuilderScreen
import com.thepoo7an.unimate.presentation.roadmap.DegreeRoadmapScreen
import com.thepoo7an.unimate.presentation.search.GlobalSearchDialog
import com.thepoo7an.unimate.presentation.search.destinationRoute

@Composable
fun UniMateNavHost(
    shellState: AppShellUiState.Ready,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCalendarType: (CalendarType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentDestination.isRoute(AppRoute.Settings())
    val isSecondaryRoute = isSettingsRoute ||
        currentDestination.isRoute(AppRoute.ScheduleBuilder) ||
        currentDestination.isRoute(AppRoute.DegreeRoadmap)
    var showSearch by rememberSaveable { mutableStateOf(false) }

    val navigateTopLevel: (AppRoute) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        val topBarTitle = when {
            currentDestination.isRoute(AppRoute.Timetable) -> stringResource(R.string.timetable_title)
            currentDestination.isRoute(AppRoute.Courses) -> stringResource(R.string.courses_title)
            currentDestination.isRoute(AppRoute.Gpa) -> stringResource(R.string.gpa_title)
            currentDestination.isRoute(AppRoute.CalendarTasks) -> stringResource(R.string.calendar_title)
            currentDestination.isRoute(AppRoute.ScheduleBuilder) -> stringResource(R.string.builder_title)
            currentDestination.isRoute(AppRoute.DegreeRoadmap) -> stringResource(R.string.roadmap_title)
            currentDestination.isRoute(AppRoute.Settings()) -> stringResource(R.string.settings_title)
            else -> stringResource(R.string.dashboard_title)
        }
        val topBarSubtitle = if (currentDestination == null || currentDestination.isRoute(AppRoute.Dashboard)) {
            shellState.todayFormatted
        } else {
            null
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.Start
                            )
                        )
                        .testTag("navigation_rail")
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentDestination.isRoute(destination.route)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = stringResource(destination.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(destination.testTag)
                        )
                    }
                }
            }

            if (showSearch) {
                GlobalSearchDialog(
                    onDismiss = { showSearch = false },
                    onOpen = { kind ->
                        showSearch = false
                        navigateTopLevel(kind.destinationRoute())
                    }
                )
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    UniMateTopAppBar(
                        title = topBarTitle,
                        subtitle = topBarSubtitle,
                        showBackButton = isSecondaryRoute,
                        showSettingsAction = !useNavigationRail && !isSecondaryRoute,
                        showSearchAction = !isSecondaryRoute,
                        onBackClick = { navController.popBackStack() },
                        onSearchClick = { showSearch = true },
                        onSettingsClick = {
                            navController.navigate(AppRoute.Settings()) {
                                launchSingleTop = true
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail && !isSecondaryRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            TopLevelDestination.entries
                                .filter { it.showInBottomBar }
                                .forEach { destination ->
                                    val selected = currentDestination.isRoute(destination.route)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(destination.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                contentDescription = stringResource(destination.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(destination.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(destination.testTag)
                                    )
                                }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Dashboard,
                    enterTransition = { fadeIn(animationSpec = tween(220)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable<AppRoute.Dashboard> {
                        DashboardScreen(
                            shellState = shellState,
                            onNavigate = { route ->
                                if (route is AppRoute.Settings ||
                                    route == AppRoute.ScheduleBuilder ||
                                    route == AppRoute.DegreeRoadmap
                                ) {
                                    navController.navigate(route) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navigateTopLevel(route)
                                }
                            }
                        )
                    }
                    composable<AppRoute.Timetable> {
                        TimetableScreen(
                            shellState = shellState,
                            onNavigateToCourses = { navigateTopLevel(AppRoute.Courses) },
                            onOpenScheduleBuilder = {
                                navController.navigate(AppRoute.ScheduleBuilder) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable<AppRoute.Courses> {
                        CoursesScreen(shellState = shellState)
                    }
                    composable<AppRoute.Gpa> {
                        GpaScreen(
                            shellState = shellState,
                            onNavigateToCourses = { navigateTopLevel(AppRoute.Courses) }
                        )
                    }
                    composable<AppRoute.CalendarTasks> {
                        CalendarTasksScreen(shellState = shellState)
                    }
                    composable<AppRoute.ScheduleBuilder> {
                        ScheduleBuilderScreen(shellState = shellState)
                    }
                    composable<AppRoute.DegreeRoadmap> {
                        DegreeRoadmapScreen(shellState = shellState)
                    }
                    composable<AppRoute.Settings> { backStackEntry ->
                        val settingsArgs = backStackEntry.toRoute<AppRoute.Settings>()
                        SettingsScreen(
                            shellState = shellState,
                            scrollToBackup = settingsArgs.scrollToBackup,
                            onSelectLanguage = onSelectLanguage,
                            onSelectCalendarType = onSelectCalendarType,
                            onSelectThemeMode = onSelectThemeMode
                        )
                    }
                }
            }
        }
    }
}

private fun NavDestination?.isRoute(route: AppRoute): Boolean {
    if (this == null) return false
    return when (route) {
        AppRoute.Dashboard -> hasRoute<AppRoute.Dashboard>()
        AppRoute.Timetable -> hasRoute<AppRoute.Timetable>()
        AppRoute.Courses -> hasRoute<AppRoute.Courses>()
        AppRoute.Gpa -> hasRoute<AppRoute.Gpa>()
        AppRoute.CalendarTasks -> hasRoute<AppRoute.CalendarTasks>()
        AppRoute.ScheduleBuilder -> hasRoute<AppRoute.ScheduleBuilder>()
        AppRoute.DegreeRoadmap -> hasRoute<AppRoute.DegreeRoadmap>()
        is AppRoute.Settings -> hasRoute<AppRoute.Settings>()
    }
}
