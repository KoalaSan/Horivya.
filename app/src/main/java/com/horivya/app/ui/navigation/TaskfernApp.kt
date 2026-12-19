package com.horivya.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.data.prefs.Settings
import com.horivya.app.ui.common.LocalAnimationsEnabled
import com.horivya.app.ui.common.Motion
import com.horivya.app.ui.common.motionTween
import com.horivya.app.ui.common.rememberAnimationsEnabled
import com.horivya.app.ui.calendar.CalendarScreen
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.editor.TaskEditorScreen
import com.horivya.app.ui.focus.FocusScreen
import com.horivya.app.ui.quickadd.QuickAddDefaults
import com.horivya.app.ui.quickadd.QuickAddSheet
import com.horivya.app.ui.routines.RoutineDetailScreen
import com.horivya.app.ui.routines.RoutineEditorScreen
import com.horivya.app.ui.routines.RoutinesScreen
import com.horivya.app.ui.settings.AboutScreen
import com.horivya.app.ui.settings.BackupScreen
import com.horivya.app.ui.settings.InsightsScreen
import com.horivya.app.ui.settings.ReportsScreen
import com.horivya.app.ui.settings.SettingsScreen
import com.horivya.app.ui.settings.AiSettingsScreen
import com.horivya.app.ui.settings.TemplatesScreen
import com.horivya.app.ui.availability.AvailabilityScreen
import com.horivya.app.ui.ai.AiScreen
import com.horivya.app.ui.more.MoreScreen
import com.horivya.app.ui.planning.PlanningScreen
import com.horivya.app.ui.shopping.ShoppingHomeScreen
import com.horivya.app.ui.shopping.ShoppingListScreen
import com.horivya.app.ui.tasks.SearchScreen
import com.horivya.app.ui.tasks.TaskListScreen
import com.horivya.app.ui.tasks.TasksHomeScreen
import com.horivya.app.ui.today.TodayScreen
import com.horivya.app.ui.update.UpdatePrompts
import kotlin.reflect.KClass

private data class TopLevel(
    val route: Route,
    val routeClass: KClass<out Route>,
    val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val topLevels = listOf(
    TopLevel(Route.Today, Route.Today::class, R.string.nav_today, Icons.Outlined.WbSunny, Icons.Filled.WbSunny),
    TopLevel(Route.Calendar, Route.Calendar::class, R.string.nav_calendar, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    TopLevel(Route.Ai, Route.Ai::class, R.string.nav_ai, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    TopLevel(Route.TasksHome, Route.TasksHome::class, R.string.nav_tasks, Icons.AutoMirrored.Outlined.FormatListBulleted, Icons.AutoMirrored.Filled.FormatListBulleted),
    TopLevel(Route.More, Route.More::class, R.string.nav_more, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz),
)

private class NavControllerNavigator(
    private val nav: NavHostController,
    private val onQuickAdd: (QuickAddDefaults) -> Unit,
    private val onOpenAi: (String?, Boolean) -> Unit = { _, _ -> },
) : AppNavigator {
    override fun back() { if (!nav.popBackStack()) Unit }
    override fun openTask(taskId: Long) = nav.navigate(Route.TaskEditor(taskId)) { launchSingleTop = true }
    override fun openAi(prefill: String?, voice: Boolean) { onOpenAi(prefill, voice); switchTab(Route.Ai) }
    override fun openTaskList(view: String, listId: Long) = nav.navigate(Route.TaskList(view, listId)) { launchSingleTop = true }
    override fun openSearch() = nav.navigate(Route.Search) { launchSingleTop = true }
    override fun openCalendar() = switchTab(Route.Calendar)
    override fun openShoppingList(listId: Long) = nav.navigate(Route.ShoppingList(listId)) { launchSingleTop = true }
    override fun openShopping() = switchTab(Route.ShoppingHome)
    override fun openRoutine(routineId: Long) = nav.navigate(Route.RoutineDetail(routineId)) { launchSingleTop = true }
    override fun openRoutines() = switchTab(Route.Routines)
    override fun editRoutine(routineId: Long) = nav.navigate(Route.RoutineEditor(routineId)) { launchSingleTop = true }
    override fun openSettings() = nav.navigate(Route.Settings) { launchSingleTop = true }
    override fun openAiSettings() = nav.navigate(Route.AiSettings) { launchSingleTop = true }
    override fun openAvailability() = nav.navigate(Route.Availability) { launchSingleTop = true }
    override fun openPlanning() = nav.navigate(Route.Planning) { launchSingleTop = true }
    override fun openBackup() = nav.navigate(Route.Backup) { launchSingleTop = true }
    override fun openTemplates() = nav.navigate(Route.Templates) { launchSingleTop = true }
    override fun openInsights() = nav.navigate(Route.Insights) { launchSingleTop = true }
    override fun openReports() = nav.navigate(Route.Reports) { launchSingleTop = true }
    override fun openFocus(taskId: Long) = nav.navigate(Route.Focus(taskId)) { launchSingleTop = true }
    override fun openAbout() = nav.navigate(Route.About) { launchSingleTop = true }
    override fun openOneStep() = nav.navigate(Route.OneStep) { launchSingleTop = true }
    override fun openNightReview() = nav.navigate(Route.NightReview) { launchSingleTop = true }
    override fun quickAdd(listId: Long?, dueToday: Boolean, dueDate: java.time.LocalDate?) =
        onQuickAdd(QuickAddDefaults(listId = listId, dueToday = dueToday, dueDate = dueDate))

    /** Bottom-bar navigation: each tab keeps its own back stack. */
    fun switchTab(route: Route) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    /** Deep links (notifications, widgets, shortcuts) land on the tab's first screen, never on a saved sub-screen. */
    fun openTabRoot(route: Route) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id)
        launchSingleTop = true
    }
}

/** Handles horivya:// deep links from notifications, widgets and shortcuts. */
fun handleDeepLink(uri: Uri, navigator: AppNavigator, switchTab: (Route) -> Unit) {
    if (uri.scheme != "horivya") return
    val segments = uri.pathSegments
    val id = segments.firstOrNull()?.toLongOrNull()
    when (uri.host) {
        "today" -> switchTab(Route.Today)
        "tasks" -> switchTab(Route.TasksHome)
        "calendar" -> switchTab(Route.Calendar)
        "task" -> if (id != null) navigator.openTask(id)
        "shopping" -> { switchTab(Route.ShoppingHome); if (id != null) navigator.openShoppingList(id) }
        "routines" -> switchTab(Route.Routines)
        "routine" -> { switchTab(Route.Routines); if (id != null) navigator.openRoutine(id) }
        // AI widget: prefill only fills the draft for the user to review and send; voice opens the microphone.
        "ai" -> navigator.openAi(
            prefill = uri.getQueryParameter("prefill")?.take(1000)?.takeIf { it.isNotBlank() },
            voice = uri.getQueryParameter("voice") == "1",
        )
        "progress", "insights" -> { switchTab(Route.More); navigator.openInsights() }
        "reports" -> { switchTab(Route.More); navigator.openReports() }
        "focus" -> navigator.openFocus(0)
        "quickadd" -> navigator.quickAdd()
        "backup" -> navigator.openBackup()
        "onestep" -> { switchTab(Route.More); navigator.openOneStep() }
        "night" -> { switchTab(Route.More); navigator.openNightReview() }
        // Shared capture: text from another app becomes an AI draft to confirm, never auto-saved.
        "capture" -> navigator.openAi(prefill = uri.getQueryParameter("prefill")?.take(1000)?.takeIf { it.isNotBlank() })
    }
}

@Composable
fun HorivyaAppRoot(pendingDeepLink: Uri?, onDeepLinkHandled: () -> Unit) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    var quickAdd by rememberSaveable(stateSaver = QuickAddDefaults.Saver) { mutableStateOf<QuickAddDefaults?>(null) }
    // A request handed to Horivya AI from another screen (e.g. "Organízamelo" on Today):
    // kept here, not in the route, so tab state restoration can never swallow it.
    var aiPrefill by rememberSaveable { mutableStateOf<String?>(null) }
    var aiVoice by rememberSaveable { mutableStateOf(false) }
    val navigator = remember(nav) {
        NavControllerNavigator(nav, onQuickAdd = { quickAdd = it }, onOpenAi = { prefill, voice ->
            aiPrefill = prefill; aiVoice = voice
        })
    }

    LaunchedEffect(pendingDeepLink) {
        if (pendingDeepLink != null) {
            handleDeepLink(pendingDeepLink, navigator, navigator::openTabRoot)
            onDeepLinkHandled()
        }
    }

    // The user's animations preference, provided to the whole tree; Motion also applies the
    // system "remove animations" setting on top of it. Defaults match Settings() until the
    // first DataStore emission, and the system check is synchronous, so reduced-motion
    // users never see a flash of animation.
    val app = LocalContext.current.applicationContext as HorivyaApp
    val settings by remember(app) { app.container.settings.settings }
        .collectAsStateWithLifecycle(Settings())

    val backStack by nav.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val isTopLevel = topLevels.any { t -> destination?.hierarchy?.any { it.hasRoute(t.routeClass) } == true }

    CompositionLocalProvider(
        LocalSnackbarHost provides snackbar,
        LocalAnimationsEnabled provides settings.animationsEnabled,
    ) {
        // Themed selection pill: the suite default (secondaryContainer) reads as a
        // foreign navy block under dynamic colour; primaryContainer matches the app.
        val navItemColors = NavigationSuiteDefaults.itemColors(
            navigationBarItemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            navigationRailItemColors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                topLevels.forEach { item ->
                    val selected = destination?.hierarchy?.any { it.hasRoute(item.routeClass) } == true
                    item(
                        selected = selected,
                        onClick = { navigator.switchTab(item.route) },
                        colors = navItemColors,
                        icon = {
                            if (item.routeClass == Route.Ai::class) {
                                // Horivya AI is the centre of the app: a raised, filled medallion
                                // instead of a plain tab icon, like the prototype. It grows a
                                // touch when selected (instantly when animations are off).
                                val animations = rememberAnimationsEnabled()
                                val medallionScale by animateFloatAsState(
                                    targetValue = if (selected) 1.06f else 1f,
                                    animationSpec = motionTween(animations, Motion.MediumMillis),
                                    label = "aiMedallion",
                                )
                                Box(
                                    Modifier.size(48.dp)
                                        .graphicsLayer { scaleX = medallionScale; scaleY = medallionScale }
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (selected) item.selectedIcon else item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            } else {
                                Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null)
                            }
                        },
                        // One line even at the largest font sizes: never break a label mid-word.
                        label = {
                            Text(
                                stringResource(item.label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected || item.routeClass == Route.Ai::class) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            },
            layoutType = when {
                !isTopLevel && destination != null -> NavigationSuiteType.None
                // Landscape phones and tablets: a side rail keeps the full height for content.
                LocalConfiguration.current.screenWidthDp >= 600 -> NavigationSuiteType.NavigationRail
                else -> NavigationSuiteType.NavigationBar
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(snackbar) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.inversePrimary,
                            dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                },
                contentWindowInsets = WindowInsets(0),
                containerColor = MaterialTheme.colorScheme.surface,
            ) { padding ->
                // On wide screens content is centred at a comfortable reading width instead of stretching edge to edge.
                Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        HorivyaNavHost(nav, navigator, aiPrefill, aiVoice) { aiPrefill = null; aiVoice = false }
                    }
                }
            }
        }
        quickAdd?.let { defaults ->
            QuickAddSheet(defaults = defaults, onDismiss = { quickAdd = null })
        }
        // Update question and popup, above every screen.
        UpdatePrompts()
    }
}

@Composable
private fun HorivyaNavHost(
    nav: NavHostController,
    navigator: AppNavigator,
    aiPrefill: String?,
    aiVoice: Boolean,
    onAiRequestConsumed: () -> Unit,
) {
    // Subtle fade with a short slide (a sixteenth of the width, so it reads as direction,
    // not travel); popping slides back the other way. No transition at all when the user or
    // the system has animations off.
    val animations = rememberAnimationsEnabled()
    NavHost(
        navController = nav,
        startDestination = Route.Today,
        enterTransition = {
            if (animations) fadeIn(tween(Motion.MediumMillis)) +
                slideInHorizontally(tween(Motion.MediumMillis)) { it / 16 }
            else EnterTransition.None
        },
        exitTransition = {
            if (animations) fadeOut(tween(Motion.FastMillis)) +
                slideOutHorizontally(tween(Motion.FastMillis)) { -it / 16 }
            else ExitTransition.None
        },
        popEnterTransition = {
            if (animations) fadeIn(tween(Motion.MediumMillis)) +
                slideInHorizontally(tween(Motion.MediumMillis)) { -it / 16 }
            else EnterTransition.None
        },
        popExitTransition = {
            if (animations) fadeOut(tween(Motion.FastMillis)) +
                slideOutHorizontally(tween(Motion.FastMillis)) { it / 16 }
            else ExitTransition.None
        },
    ) {
        composable<Route.Today> { TodayScreen(navigator) }
        composable<Route.Ai> { AiScreen(navigator::openFocus, navigator::openAiSettings, aiPrefill, aiVoice, onAiRequestConsumed, navigator::openSearch, navigator::openNightReview, navigator::openRoutines) }
        composable<Route.More> { MoreScreen(navigator) }
        composable<Route.TasksHome> { TasksHomeScreen(navigator) }
        composable<Route.TaskList> { val r = it.toRoute<Route.TaskList>(); TaskListScreen(navigator, r.view, r.listId) }
        composable<Route.TaskEditor> { TaskEditorScreen(navigator, it.toRoute<Route.TaskEditor>().taskId) }
        composable<Route.Search> { SearchScreen(navigator) }
        composable<Route.Calendar> { CalendarScreen(navigator) }
        composable<Route.ShoppingHome> { ShoppingHomeScreen(navigator) }
        composable<Route.ShoppingList> { ShoppingListScreen(navigator, it.toRoute<Route.ShoppingList>().listId) }
        composable<Route.Routines> { RoutinesScreen(navigator) }
        composable<Route.RoutineDetail> { RoutineDetailScreen(navigator, it.toRoute<Route.RoutineDetail>().routineId) }
        composable<Route.RoutineEditor> { RoutineEditorScreen(navigator, it.toRoute<Route.RoutineEditor>().routineId) }
        composable<Route.Settings> { SettingsScreen(navigator) }
        composable<Route.AiSettings> { AiSettingsScreen(navigator) }
        composable<Route.Availability> { AvailabilityScreen(navigator) }
        composable<Route.Planning> { PlanningScreen(navigator) }
        composable<Route.Backup> { BackupScreen(navigator) }
        composable<Route.Templates> { TemplatesScreen(navigator) }
        composable<Route.Insights> { InsightsScreen(navigator) }
        composable<Route.Reports> { ReportsScreen(navigator) }
        composable<Route.Focus> { FocusScreen(navigator, it.toRoute<Route.Focus>().taskId) }
        composable<Route.About> { AboutScreen(navigator) }
        composable<Route.OneStep> { com.horivya.app.ui.more.OneStepScreen(navigator) }
        composable<Route.NightReview> { com.horivya.app.ui.more.NightReviewScreen(navigator) }
    }
}
