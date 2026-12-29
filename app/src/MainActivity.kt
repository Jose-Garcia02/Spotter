package com.josegarcia.appgym

import android.content.Context
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.ui.exercises.ExerciseManagementScreen
import com.josegarcia.appgym.ui.history.HistoryScreen
import com.josegarcia.appgym.ui.home.*
import com.josegarcia.appgym.ui.navigation.SpotterRoutes
import com.josegarcia.appgym.ui.settings.SettingsScreen
import com.josegarcia.appgym.ui.splits.MySplitsScreen
import com.josegarcia.appgym.ui.splits.wizard.*
import com.josegarcia.appgym.ui.stats.*
import com.josegarcia.appgym.ui.theme.SpotterTheme
import com.josegarcia.appgym.ui.train.TrainScreen
import com.josegarcia.appgym.ui.workout.*
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        private const val PREFS_NAME = "app_prefs"
        private const val KEY_SETUP_COMPLETED = "is_setup_completed"
        private const val PREF_THEME = "pref_theme"
        private const val KEY_SELECTED_EXERCISE = "selected_exercise_result"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppDatabase.getDatabase(applicationContext)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTheme = prefs.getInt(PREF_THEME, AppCompatDelegate.MODE_NIGHT_YES)
        val initialTheme = if (savedTheme == 100) {
            com.josegarcia.appgym.ui.theme.SpotterThemeMode.DARK
        } else {
            savedTheme
        }
        val isSetupCompleted = prefs.getBoolean(KEY_SETUP_COMPLETED, false)

        setContent {
            val captureLayer = rememberGraphicsLayer()
            val themeScope = rememberCoroutineScope()
            var themeMode by remember { mutableIntStateOf(initialTheme) }
            var recordForCapture by remember { mutableStateOf(false) }
            var themeSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
            val revealProgress = remember { Animatable(0f) }
            val revealPath = remember { Path() }
            var isAnimatingTheme by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                delay(600)
                if (!isAnimatingTheme && themeSnapshot == null) {
                    recordForCapture = true
                    withFrameNanos { }
                    withFrameNanos { }
                    recordForCapture = false
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                themeSnapshot?.let { snapshot ->
                    Image(
                        bitmap = snapshot,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (themeSnapshot != null) {
                                clip = true
                                shape = CircularRevealShape(
                                    progress = revealProgress.value,
                                    reusablePath = revealPath
                                )
                            }
                        }
                        .drawWithContent {
                            if (recordForCapture) {
                                captureLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(captureLayer)
                            } else {
                                drawContent()
                            }
                        }
                ) {
                    SpotterTheme(themeMode = themeMode) {
                        SpotterApp(
                            isSetupCompleted = isSetupCompleted,
                            onThemeChanged = { newMode ->
                                if (newMode != themeMode && !isAnimatingTheme) {
                                    themeScope.launch {
                                        isAnimatingTheme = true
                                        try {
                                            recordForCapture = true
                                            withFrameNanos { }
                                            withFrameNanos { }
                                            val captured = runCatching {
                                                captureLayer.toImageBitmap()
                                            }.getOrNull()
                                            recordForCapture = false
                                            revealProgress.snapTo(0f)
                                            themeSnapshot = captured
                                            themeMode = newMode
                                            withFrameNanos { }
                                            if (captured != null) {
                                                revealProgress.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(
                                                        durationMillis = 1000,
                                                        easing = CubicBezierEasing(0.7f, 0f, 0.84f, 0f)
                                                    )
                                                )
                                            }
                                        } finally {
                                            recordForCapture = false
                                            themeSnapshot = null
                                            isAnimatingTheme = false
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private class CircularRevealShape(
    private val progress: Float,
    private val reusablePath: Path
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val origin = Offset(0f, size.height)
        val maxRadius = hypot(size.width, size.height)
        val radius = maxRadius * progress
        reusablePath.reset()
        reusablePath.addOval(Rect(center = origin, radius = radius))
        return Outline.Generic(reusablePath)
    }
}

private data class BottomNavItem(
    val label: String,
    val icon: ImageVector
)

@Composable
private fun SpotterApp(
    isSetupCompleted: Boolean,
    onThemeChanged: (Int) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomItems = remember {
        listOf(
            BottomNavItem("Inicio", Icons.Default.Home),
            BottomNavItem("Entrenar", Icons.Default.FitnessCenter),
            BottomNavItem("Historial", Icons.Default.History),
            BottomNavItem("Gráficas", Icons.Default.BarChart),
            BottomNavItem("Ajustes", Icons.Default.Settings)
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { bottomItems.size })
    val pagerScope = rememberCoroutineScope()
    var tabScrollJob by remember { mutableStateOf<Job?>(null) }
    val showBottomBar = currentRoute == SpotterRoutes.HOME
    val sharedHomeViewModel: HomeViewModel = viewModel()
    val navigateBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }

    fun animateToTab(targetPage: Int) {
        val startPage = pagerState.currentPage
        val distance = abs(targetPage - startPage)
        if (distance == 0) return
        tabScrollJob?.cancel()
        tabScrollJob = pagerScope.launch {
            if (distance == 1) {
                pagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = tween(
                        durationMillis = 340,
                        easing = FastOutSlowInEasing
                    )
                )
            } else {
                val pageSizePx = pagerState.layoutInfo.pageSize + pagerState.layoutInfo.pageSpacing
                if (pageSizePx > 0) {
                    val deltaPx = ((targetPage - startPage) - pagerState.currentPageOffsetFraction) * pageSizePx
                    pagerState.animateScrollBy(
                        value = deltaPx,
                        animationSpec = tween(
                            durationMillis = 280 + distance * 70,
                            easing = FastOutSlowInEasing
                        )
                    )
                    if (pagerState.currentPage != targetPage || pagerState.currentPageOffsetFraction != 0f) {
                        pagerState.scrollToPage(targetPage)
                    }
                } else {
                    pagerState.animateScrollToPage(
                        page = targetPage,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    BackHandler(
        enabled = currentRoute == SpotterRoutes.HOME && pagerState.currentPage != 0
    ) {
        animateToTab(0)
    }

    val startDestination = if (isSetupCompleted) {
        SpotterRoutes.HOME
    } else {
        SpotterRoutes.setupSplit(initial = true)
    }

    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val reservedBottomPadding = if (bottomBarHeightPx > 0) {
        with(density) { bottomBarHeightPx.toDp() }
    } else {
        80.dp
    }

    var hasLeftHome by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        if (currentRoute != SpotterRoutes.HOME) {
            hasLeftHome = true
        } else if (hasLeftHome) {
            sharedHomeViewModel.loadWeeklyVolume()
            sharedHomeViewModel.loadHeatmap(13)
            sharedHomeViewModel.loadHistory()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Capa 1: Pestañas principales persistentes (nunca se destruyen al navegar a pantallas secundarias)
        if (isSetupCompleted || currentRoute == SpotterRoutes.HOME) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 4,
                userScrollEnabled = showBottomBar,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = reservedBottomPadding)
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = abs(pagerState.getOffsetDistanceInPages(page)).coerceIn(0f, 1f)
                            val scale = 1f - 0.03f * pageOffset
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.25f * pageOffset
                        }
                ) {
                when (page) {
                    0 -> HomeScreen(
                        onOpenSettings = {
                            animateToTab(4)
                        },
                        onOpenWeight = { navController.navigate(SpotterRoutes.BODY_WEIGHT) },
                        onOpenPerformance = {
                            navController.navigate(SpotterRoutes.PERFORMANCE)
                        },
                        onOpenMySplits = { navController.navigate(SpotterRoutes.MY_SPLITS) },
                        onOpenRoutine = { routineId, routineName ->
                            navController.navigate(
                                SpotterRoutes.tracker(routineId, routineName)
                            )
                        },
                        onOpenFrequency = {
                            navController.navigate(SpotterRoutes.YEARLY_FREQUENCY)
                        },
                        viewModel = sharedHomeViewModel
                    )

                    1 -> TrainScreen(
                        onOpenRoutine = { routineId, routineName ->
                            navController.navigate(
                                SpotterRoutes.tracker(routineId, routineName)
                            )
                        },
                        onOpenMySplits = { navController.navigate(SpotterRoutes.MY_SPLITS) },
                        viewModel = sharedHomeViewModel
                    )

                    2 -> HistoryScreen(
                        onEditSession = { routineId, routineName, sessionId ->
                            navController.navigate(
                                SpotterRoutes.tracker(routineId, routineName, sessionId)
                            )
                        },
                        viewModel = sharedHomeViewModel
                    )

                    3 -> StatsScreen()

                    4 -> SettingsScreen(
                        onBack = {
                            animateToTab(0)
                        },
                        onOpenExercises = { navController.navigate(SpotterRoutes.EXERCISES) },
                        onOpenMySplits = { navController.navigate(SpotterRoutes.MY_SPLITS) },
                        onThemeChanged = onThemeChanged
                    )
                }
                }
            }
        }

        // Capa 2: Pantallas secundarias animadas sobre la capa base
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it / 3 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(animationSpec = tween(320, easing = FastOutSlowInEasing)) { it / 3 }
            }
        ) {
            composable(SpotterRoutes.HOME) {
                Box(modifier = Modifier.fillMaxSize())
            }

                composable(SpotterRoutes.BODY_WEIGHT) {
                    BodyWeightScreen(onBack = navigateBack)
                }

                composable(SpotterRoutes.YEARLY_FREQUENCY) {
                    YearlyFrequencyScreen(
                        onBack = navigateBack,
                        viewModel = sharedHomeViewModel
                    )
                }

                composable(SpotterRoutes.PERFORMANCE) {
                    PerformanceScreen(onBack = navigateBack)
                }

                composable(SpotterRoutes.EXERCISES) {
                    ExerciseManagementScreen(onBack = navigateBack)
                }

                composable(SpotterRoutes.MY_SPLITS) {
                    MySplitsScreen(
                        onBack = navigateBack,
                        onCreateSplit = {
                            navController.navigate(SpotterRoutes.setupSplit(initial = false))
                        },
                        onEditSplit = { splitId ->
                            navController.navigate(
                                SpotterRoutes.customWizard(splitId = splitId, initial = false)
                            )
                        }
                    )
                }

                composable(
                    route = SpotterRoutes.SETUP_SPLIT,
                    arguments = listOf(
                        navArgument("initial") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { entry ->
                    val isInitial = entry.arguments?.getBoolean("initial") ?: false
                    SetupSplitScreen(
                        isInitialSetup = isInitial,
                        onBack = if (isInitial) null else ({ navController.popBackStack() }),
                        onChooseClassic = {
                            navController.navigate(SpotterRoutes.classicSplits(initial = isInitial))
                        },
                        onChooseCustom = {
                            navController.navigate(SpotterRoutes.customWizard(initial = isInitial))
                        },
                        onFinished = {
                            navController.navigate(SpotterRoutes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }

                composable(
                    route = SpotterRoutes.CLASSIC_SPLITS,
                    arguments = listOf(
                        navArgument("initial") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { entry ->
                    val isInitial = entry.arguments?.getBoolean("initial") ?: false
                    ClassicSplitListScreen(
                        isInitialSetup = isInitial,
                        onBack = { navController.popBackStack() },
                        onSelectTemplate = { templateType ->
                            navController.navigate(
                                SpotterRoutes.configureSplit(
                                    template = templateType,
                                    initial = isInitial
                                )
                            )
                        }
                    )
                }

                composable(
                    route = SpotterRoutes.CONFIGURE_SPLIT,
                    arguments = listOf(
                        navArgument("template") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("splitId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("initial") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { entry ->
                    val template = entry.arguments?.getString("template").orEmpty()
                    val splitId = entry.arguments?.getLong("splitId") ?: -1L
                    val isInitial = entry.arguments?.getBoolean("initial") ?: false
                    ConfigureSplitScreen(
                        templateType = template,
                        splitId = splitId,
                        isInitialSetup = isInitial,
                        onBack = { navController.popBackStack() },
                        onFinished = {
                            if (isInitial) {
                                navController.navigate(SpotterRoutes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            } else {
                                navController.popBackStack(SpotterRoutes.MY_SPLITS, inclusive = false)
                            }
                        }
                    )
                }

                composable(
                    route = SpotterRoutes.CUSTOM_WIZARD,
                    arguments = listOf(
                        navArgument("splitId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("initial") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { entry ->
                    val splitId = entry.arguments?.getLong("splitId") ?: -1L
                    val isInitial = entry.arguments?.getBoolean("initial") ?: false
                    CustomSplitWizardScreen(
                        splitId = splitId,
                        isInitialSetup = isInitial,
                        onBack = { navController.popBackStack() },
                        onFinished = {
                            if (isInitial) {
                                navController.navigate(SpotterRoutes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            } else {
                                navController.popBackStack(SpotterRoutes.MY_SPLITS, inclusive = false)
                            }
                        }
                    )
                }

                composable(
                    route = SpotterRoutes.TRACKER,
                    arguments = listOf(
                        navArgument("routineId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("routineName") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("sessionId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    )
                ) { entry ->
                    val routineId = entry.arguments?.getLong("routineId") ?: -1L
                    val routineName = entry.arguments?.getString("routineName").orEmpty()
                    val sessionId = entry.arguments?.getLong("sessionId") ?: -1L
                    val selectedExercise = entry.savedStateHandle.get<String>("selected_exercise_result")

                    TrackerScreen(
                        routineId = routineId,
                        routineName = routineName,
                        sessionId = sessionId,
                        selectedExerciseResult = selectedExercise,
                        onConsumeSelectedExercise = {
                            entry.savedStateHandle.remove<String>("selected_exercise_result")
                        },
                        onOpenExerciseSelection = {
                            navController.navigate(SpotterRoutes.EXERCISE_SELECTION)
                        },
                        onBack = navigateBack
                    )
                }

                composable(SpotterRoutes.EXERCISE_SELECTION) {
                    ExerciseSelectionScreen(
                        onBack = navigateBack,
                        onExerciseSelected = { exerciseName ->
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("selected_exercise_result", exerciseName)
                            navController.popBackStack()
                        }
                    )
                }
        }

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 340, easing = EaseOutCubic)
            ) { it },
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 280, easing = EaseInCubic)
            ) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.onSizeChanged { size ->
                    if (size.height > 0) bottomBarHeightPx = size.height
                }
            ) {
                bottomItems.forEachIndexed { index, item ->
                    val selected = pagerState.currentPage == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            animateToTab(index)
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}
