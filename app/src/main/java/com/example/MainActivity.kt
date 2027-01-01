package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AllInOneViewModel
import com.example.ui.StudioTab
import com.example.ui.components.PreferencesSheet
import com.example.ui.components.StudioDotBackground
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.AllInOneTheme
import com.example.ui.theme.StudioTheme
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_HUB = "hub"
    const val ROUTE_CALC = "calc"
    const val ROUTE_CONVERT = "convert"
    const val ROUTE_TIMER = "timer"
    const val ROUTE_STUDIO = "studio"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    NavDestination(AppRoutes.ROUTE_HUB, R.string.nav_hub, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_hub"),
    NavDestination(AppRoutes.ROUTE_CALC, R.string.nav_calc, Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calc"),
    NavDestination(AppRoutes.ROUTE_CONVERT, R.string.nav_convert, Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz, "nav_convert"),
    NavDestination(AppRoutes.ROUTE_TIMER, R.string.nav_timer, Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_timer"),
    NavDestination(AppRoutes.ROUTE_STUDIO, R.string.nav_studio, Icons.Rounded.Handyman, Icons.Outlined.Handyman, "nav_studio")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AllInOneViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            AllInOneTheme(themeMode = prefs.themeMode) {
                AllInOneApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AllInOneApp(viewModel: AllInOneViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.ROUTE_HUB
    val reducedMotion = LocalReducedMotion.current
    val studioColors = StudioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMsg = stringResource(R.string.copied_toast)

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val calcState by viewModel.calcState.collectAsStateWithLifecycle()
    val converterState by viewModel.converterState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val studioTab by viewModel.studioTab.collectAsStateWithLifecycle()
    val scratchState by viewModel.scratchState.collectAsStateWithLifecycle()
    val genState by viewModel.genState.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("All-in-One", text))
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMsg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        StudioDotBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        val hairline = studioColors.glassBorder
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            tonalElevation = 0.dp,
                            modifier = Modifier.drawBehind {
                                drawLine(
                                    color = hairline,
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        ) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        val hairline = studioColors.glassBorder
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surface)
                                .drawBehind {
                                    drawLine(
                                        color = hairline,
                                        start = Offset(size.width, 0f),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                        ) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTop(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.ROUTE_HUB,
                            enterTransition = { MotionTokens.screenEnterTransition(reducedMotion) },
                            exitTransition = { MotionTokens.screenExitTransition(reducedMotion) },
                            popEnterTransition = { MotionTokens.screenEnterTransition(reducedMotion) },
                            popExitTransition = { MotionTokens.screenExitTransition(reducedMotion) }
                        ) {
                            composable(AppRoutes.ROUTE_HUB) {
                                HubScreen(
                                    calcState = calcState,
                                    converterState = converterState,
                                    timerState = timerState,
                                    scratchState = scratchState,
                                    genState = genState,
                                    showImportNotice = !prefs.importNoticeDismissed,
                                    onDismissImportNotice = viewModel::dismissImportNotice,
                                    onOpenSettings = { showSettings = true },
                                    onNavigateCalc = { navigateTop(AppRoutes.ROUTE_CALC) },
                                    onNavigateConvert = { navigateTop(AppRoutes.ROUTE_CONVERT) },
                                    onNavigateTimer = { navigateTop(AppRoutes.ROUTE_TIMER) },
                                    onNavigateScratch = {
                                        viewModel.setStudioTab(StudioTab.SCRATCHPAD)
                                        navigateTop(AppRoutes.ROUTE_STUDIO)
                                    },
                                    onNavigateGen = {
                                        viewModel.setStudioTab(StudioTab.GENERATORS)
                                        navigateTop(AppRoutes.ROUTE_STUDIO)
                                    }
                                )
                            }

                            composable(AppRoutes.ROUTE_CALC) {
                                CalculatorScreen(
                                    state = calcState,
                                    hapticsEnabled = prefs.hapticsEnabled,
                                    onToken = viewModel::appendCalcToken,
                                    onParen = viewModel::appendParenthesis,
                                    onBackspace = viewModel::backspaceCalc,
                                    onClear = viewModel::clearCalc,
                                    onEvaluate = viewModel::evaluateCalc,
                                    onClearTape = viewModel::clearCalcTape,
                                    onReuseEntry = viewModel::reuseTapeEntry,
                                    onCopyResult = ::copyToClipboard
                                )
                            }

                            composable(AppRoutes.ROUTE_CONVERT) {
                                ConverterScreen(
                                    state = converterState,
                                    onSelectCategory = viewModel::selectConverterCategory,
                                    onInputChange = viewModel::updateConverterInput,
                                    onSelectFrom = viewModel::setFromUnit,
                                    onSelectTo = viewModel::setToUnit,
                                    onSwap = viewModel::swapConverterUnits,
                                    onChangeDecimals = viewModel::setConverterDecimals,
                                    onCopy = ::copyToClipboard
                                )
                            }

                            composable(AppRoutes.ROUTE_TIMER) {
                                TimerScreen(
                                    state = timerState,
                                    onSelectMode = viewModel::setTimerMode,
                                    onSelectPreset = viewModel::setTimerPreset,
                                    onToggleCountdown = viewModel::toggleCountdown,
                                    onResetCountdown = viewModel::resetCountdown,
                                    onToggleStopwatch = viewModel::toggleStopwatch,
                                    onRecordLap = viewModel::recordLap,
                                    onResetStopwatch = viewModel::resetStopwatch
                                )
                            }

                            composable(AppRoutes.ROUTE_STUDIO) {
                                StudioScreen(
                                    activeTab = studioTab,
                                    scratchState = scratchState,
                                    genState = genState,
                                    onSelectTab = viewModel::setStudioTab,
                                    onScratchChange = viewModel::updateScratchText,
                                    onScratchTransform = viewModel::transformScratch,
                                    onUpdatePasswordOptions = viewModel::updatePasswordOptions,
                                    onRegeneratePassword = viewModel::regeneratePassword,
                                    onRollDie = viewModel::rollDie,
                                    onFlipCoin = viewModel::flipCoin,
                                    onRangeMinChange = viewModel::updateRangeMin,
                                    onRangeMaxChange = viewModel::updateRangeMax,
                                    onDrawRange = viewModel::drawRandomInRange,
                                    onCopy = ::copyToClipboard
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        PreferencesSheet(
            prefs = prefs,
            onSelectTheme = viewModel::setThemeMode,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onSelectDefaultCategory = viewModel::setDefaultCategory,
            onDismiss = { showSettings = false }
        )
    }
}
