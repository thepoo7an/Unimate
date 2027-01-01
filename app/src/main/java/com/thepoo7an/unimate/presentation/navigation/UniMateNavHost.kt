package com.thepoo7an.unimate.presentation.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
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
import com.thepoo7an.unimate.presentation.builder.ScheduleBuilderScreen
import com.thepoo7an.unimate.presentation.calendar.CalendarTasksScreen
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.PersianLatticeBackdrop
import com.thepoo7an.unimate.presentation.components.UniMateMotion
import com.thepoo7an.unimate.presentation.components.UniMateTopAppBar
import com.thepoo7an.unimate.presentation.courses.CoursesScreen
import com.thepoo7an.unimate.presentation.dashboard.DashboardScreen
import com.thepoo7an.unimate.presentation.gpa.GpaScreen
import com.thepoo7an.unimate.presentation.importer.PhotoImportScreen
import com.thepoo7an.unimate.presentation.importer.SharedImportPayload
import com.thepoo7an.unimate.presentation.news.StudentNewsScreen
import com.thepoo7an.unimate.data.update.ApkUpdateState
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.roadmap.DegreeRoadmapScreen
import com.thepoo7an.unimate.presentation.search.GlobalSearchDialog
import com.thepoo7an.unimate.presentation.search.destinationRoute
import com.thepoo7an.unimate.presentation.settings.SettingsScreen
import com.thepoo7an.unimate.presentation.timetable.TimetableScreen
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun UniMateNavHost(
    shellState: AppShellUiState.Ready,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCalendarType: (CalendarType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    updateState: ApkUpdateState = ApkUpdateState.Idle,
    newsUnreadCount: Int = 0,
    pendingShare: SharedImportPayload? = null,
    onShareConsumed: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    var dismissedUpdateVersion by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingShare?.nonce) {
        if (pendingShare != null && !pendingShare.isEmpty) {
            navController.navigate(AppRoute.PhotoImport) {
                launchSingleTop = true
            }
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isSettingsRoute = currentDestination.isRoute(AppRoute.Settings())
    val isSecondaryRoute = isSettingsRoute ||
        currentDestination.isRoute(AppRoute.ScheduleBuilder) ||
        currentDestination.isRoute(AppRoute.DegreeRoadmap) ||
        currentDestination.isRoute(AppRoute.PhotoImport)
    var showSearch by rememberSaveable { mutableStateOf(false) }

    val hazeState = rememberHazeState()
    val barHazeStyle = HazeMaterials.thin(containerColor = MaterialTheme.colorScheme.surface)
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val rtlSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1

    val navigateTopLevel: (AppRoute) -> Unit = { target ->
        val alreadyHere = currentDestination.isRoute(target)
        if (!alreadyHere) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val useNavigationRail = maxWidth >= 840.dp
        PersianLatticeBackdrop()

        val topBarTitle = when {
            currentDestination.isRoute(AppRoute.Timetable) -> stringResource(R.string.timetable_title)
            currentDestination.isRoute(AppRoute.Courses) -> stringResource(R.string.courses_title)
            currentDestination.isRoute(AppRoute.Gpa) -> stringResource(R.string.gpa_title)
            currentDestination.isRoute(AppRoute.CalendarTasks) -> stringResource(R.string.calendar_title)
            currentDestination.isRoute(AppRoute.ScheduleBuilder) -> stringResource(R.string.builder_title)
            currentDestination.isRoute(AppRoute.DegreeRoadmap) -> stringResource(R.string.roadmap_title)
            currentDestination.isRoute(AppRoute.PhotoImport) -> stringResource(R.string.photo_import_title)
            currentDestination.isRoute(AppRoute.StudentNews) -> stringResource(R.string.news_title)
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
                    containerColor = Color.Transparent,
                    modifier = Modifier
                        .hazeEffect(state = hazeState, style = barHazeStyle)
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
                                val iconVector = if (selected) destination.selectedIcon else destination.unselectedIcon
                                if (destination == TopLevelDestination.NEWS && newsUnreadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                val badgeText = if (newsUnreadCount > 99) "99+" else newsUnreadCount.toString()
                                                Text(PersianDigits.format(badgeText, shellState.language))
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = stringResource(destination.labelRes)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                }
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
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    androidx.compose.foundation.layout.Column {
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
                            },
                            isFrosted = true,
                            modifier = Modifier.hazeEffect(state = hazeState, style = barHazeStyle)
                        )
                        val available = (updateState as? ApkUpdateState.UpdateAvailable)?.update
                        if (available != null && !isSettingsRoute && dismissedUpdateVersion != available.versionName) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_updates_banner_text,
                                            PersianDigits.format(available.versionName, shellState.language)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            navController.navigate(AppRoute.Settings()) {
                                                launchSingleTop = true
                                            }
                                        }
                                    ) {
                                        Text(stringResource(R.string.settings_updates_banner_action))
                                    }
                                    TextButton(
                                        onClick = { dismissedUpdateVersion = available.versionName }
                                    ) {
                                        Text(stringResource(R.string.action_close))
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useNavigationRail && !isSecondaryRoute) {
                        val dockShape = RoundedCornerShape(28.dp)
                        val dockBorder = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                            )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                shape = dockShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, dockBorder),
                                tonalElevation = 0.dp,
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(dockShape)
                                    .hazeEffect(state = hazeState, style = barHazeStyle)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f),
                                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0),
                                    modifier = Modifier.testTag("bottom_navigation_bar")
                                ) {
                                    TopLevelDestination.entries
                                        .filter { it.showInBottomBar }
                                        .forEach { destination ->
                                            val selected = currentDestination.isRoute(destination.route)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTopLevel(destination.route) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                                    indicatorColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                icon = {
                                                    val iconScale by animateFloatAsState(
                                                        targetValue = if (selected) 1.12f else 0.94f,
                                                        animationSpec = UniMateMotion.TabIconSpring,
                                                        label = "nav_icon_scale"
                                                    )
                                                    AnimatedContent(
                                                        targetState = selected,
                                                        transitionSpec = {
                                                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                                                                .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.88f, animationSpec = tween(110)))
                                                        },
                                                        label = "nav_icon_morph",
                                                        modifier = Modifier.graphicsLayer {
                                                            scaleX = iconScale
                                                            scaleY = iconScale
                                                        }
                                                    ) { isSel ->
                                                        val navIconContent: @Composable () -> Unit = {
                                                            Icon(
                                                                imageVector = if (isSel) destination.selectedIcon else destination.unselectedIcon,
                                                                contentDescription = stringResource(destination.labelRes)
                                                            )
                                                        }
                                                        if (destination == TopLevelDestination.NEWS && newsUnreadCount > 0) {
                                                            BadgedBox(
                                                                badge = {
                                                                    Badge {
                                                                        val badgeText = if (newsUnreadCount > 99) "99+" else newsUnreadCount.toString()
                                                                        Text(PersianDigits.format(badgeText, shellState.language))
                                                                    }
                                                                }
                                                            ) {
                                                                navIconContent()
                                                            }
                                                        } else {
                                                            navIconContent()
                                                        }
                                                    }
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
                    }
                }
            ) { innerPadding ->
                val secondaryEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> androidx.compose.animation.EnterTransition = {
                    fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> rtlSign * (fullWidth / 5) }
                        )
                }
                val secondaryExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> androidx.compose.animation.ExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                        slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> rtlSign * (fullWidth / 6) }
                        )
                }

                val tabOrder = TopLevelDestination.entries.filter { it.showInBottomBar }
                fun NavDestination?.tabIndex(): Int =
                    tabOrder.indexOfFirst { dest -> this.isRoute(dest.route) }

                CompositionLocalProvider(LocalScaffoldContentPadding provides innerPadding) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Dashboard,
                        enterTransition = {
                            val fromIdx = initialState.destination.tabIndex()
                            val toIdx = targetState.destination.tabIndex()
                            val dir = if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                if (toIdx > fromIdx) 1 else -1
                            } else 0
                            if (dir != 0) {
                                fadeIn(animationSpec = tween(220, easing = UniMateMotion.DecelEasing)) +
                                    slideInHorizontally(
                                        animationSpec = tween(260, easing = UniMateMotion.DecelEasing),
                                        initialOffsetX = { fullWidth -> rtlSign * dir * (fullWidth / 14) }
                                    )
                            } else {
                                fadeIn(animationSpec = tween(210, easing = UniMateMotion.DecelEasing)) +
                                    scaleIn(
                                        initialScale = 0.985f,
                                        animationSpec = tween(210, easing = UniMateMotion.DecelEasing)
                                    )
                            }
                        },
                        exitTransition = {
                            val fromIdx = initialState.destination.tabIndex()
                            val toIdx = targetState.destination.tabIndex()
                            val dir = if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                if (toIdx > fromIdx) -1 else 1
                            } else 0
                            if (dir != 0) {
                                fadeOut(animationSpec = tween(150)) +
                                    slideOutHorizontally(
                                        animationSpec = tween(200, easing = UniMateMotion.DecelEasing),
                                        targetOffsetX = { fullWidth -> rtlSign * dir * (fullWidth / 18) }
                                    )
                            } else {
                                fadeOut(animationSpec = tween(150))
                            }
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(210, easing = UniMateMotion.DecelEasing)) +
                                scaleIn(
                                    initialScale = 0.988f,
                                    animationSpec = tween(210, easing = UniMateMotion.DecelEasing)
                                )
                        },
                        popExitTransition = { fadeOut(animationSpec = tween(150)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState)
                            .padding(
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection)
                            )
                    ) {
                        composable<AppRoute.Dashboard> {
                            DashboardScreen(
                                shellState = shellState,
                                onNavigate = { route ->
                                    if (route is AppRoute.Settings ||
                                        route == AppRoute.ScheduleBuilder ||
                                        route == AppRoute.DegreeRoadmap ||
                                        route == AppRoute.PhotoImport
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
                                },
                                onOpenPhotoImport = {
                                    navController.navigate(AppRoute.PhotoImport) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable<AppRoute.Courses> {
                            CoursesScreen(
                                shellState = shellState,
                                onOpenPhotoImport = {
                                    navController.navigate(AppRoute.PhotoImport) {
                                        launchSingleTop = true
                                    }
                                }
                            )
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
                        composable<AppRoute.ScheduleBuilder>(
                            enterTransition = secondaryEnter,
                            popExitTransition = secondaryExit
                        ) {
                            ScheduleBuilderScreen(shellState = shellState)
                        }
                        composable<AppRoute.DegreeRoadmap>(
                            enterTransition = secondaryEnter,
                            popExitTransition = secondaryExit
                        ) {
                            DegreeRoadmapScreen(shellState = shellState)
                        }
                        composable<AppRoute.PhotoImport>(
                            enterTransition = secondaryEnter,
                            popExitTransition = secondaryExit
                        ) {
                            PhotoImportScreen(
                                shellState = shellState,
                                onOpenTimetable = { navigateTopLevel(AppRoute.Timetable) },
                                onOpenCalendar = { navigateTopLevel(AppRoute.CalendarTasks) },
                                pendingShare = pendingShare,
                                onShareConsumed = onShareConsumed
                            )
                        }
                        composable<AppRoute.StudentNews> {
                            StudentNewsScreen(shellState = shellState)
                        }
                        composable<AppRoute.Settings>(
                            enterTransition = secondaryEnter,
                            popExitTransition = secondaryExit
                        ) { backStackEntry ->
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
        AppRoute.PhotoImport -> hasRoute<AppRoute.PhotoImport>()
        AppRoute.StudentNews -> hasRoute<AppRoute.StudentNews>()
        is AppRoute.Settings -> hasRoute<AppRoute.Settings>()
    }
}
