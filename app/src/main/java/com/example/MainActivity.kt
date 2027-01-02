package com.example

import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.google.firebase.FirebaseApp
import com.example.ui.screens.TimerFinishedBuzz
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CentralRepository
import com.example.data.PreferencesRepository
import com.example.security.AuthManager
import com.example.security.VaultCrypto
import com.example.security.configureAppCheck
import com.example.ui.CentralViewModel
import com.example.ui.ToolsAndAiViewModel
import com.example.ui.components.PreferencesSheet
import com.example.ui.components.StudioDotBackground
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.MotionTokens
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CentralHubScreen
import com.example.ui.screens.CentralTab
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.OrgTab
import com.example.ui.screens.OrganizationScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.ToolsTab
import com.example.ui.theme.AllInOneTheme
import com.example.ui.theme.StudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_ORG = "org"
    const val ROUTE_FINANCE = "finance"
    const val ROUTE_TOOLS = "tools"
    const val ROUTE_CENTRAL = "central"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    NavDestination(AppRoutes.ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(AppRoutes.ROUTE_ORG, R.string.nav_org, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_org"),
    NavDestination(AppRoutes.ROUTE_FINANCE, R.string.nav_finance, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    NavDestination(AppRoutes.ROUTE_TOOLS, R.string.nav_tools, Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
    NavDestination(AppRoutes.ROUTE_CENTRAL, R.string.nav_central, Icons.Rounded.Apps, Icons.Outlined.Apps, "nav_central")
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = com.example.data.UserPreferences())

            AllInOneTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset,
                uiScale = prefs.uiScale
            ) {
                AppNavigation(prefsRepo = prefsRepo)
            }
        }
    }
}

@Composable
private fun AppNavigation(prefsRepo: PreferencesRepository) {
    val appContext = LocalContext.current.applicationContext
    // Sem configuração do Firebase, qualquer chamada a Firebase.auth derruba o app
    val firebaseReady = remember { FirebaseApp.getApps(appContext).isNotEmpty() }
    var useLocalTools by rememberSaveable { mutableStateOf(false) }
    if (!firebaseReady) {
        LocalToolsShell(prefsRepo, onBack = null)
        return
    }
    if (useLocalTools) {
        LocalToolsShell(prefsRepo, onBack = { useLocalTools = false })
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUseLocalTools = { useLocalTools = true }
        )
    } else {
        val uid = user.uid
        val context = LocalContext.current.applicationContext
        key(uid) {
            val repo = remember(uid) { CentralRepository(context) }
            val vaultCrypto = remember(uid) { VaultCrypto(context) }

            val centralVm: CentralViewModel = viewModel(
                key = "central_$uid",
                factory = viewModelFactory {
                    initializer { CentralViewModel(uid, repo, prefsRepo) }
                }
            )
            val toolsVm: ToolsAndAiViewModel = viewModel(
                key = "tools_$uid",
                factory = viewModelFactory {
                    initializer { ToolsAndAiViewModel(uid, vaultCrypto) }
                }
            )

            CentralMainShell(
                userName = user.displayName ?: user.email?.substringBefore("@") ?: "Central",
                userEmail = user.email ?: "",
                centralVm = centralVm,
                toolsVm = toolsVm,
                vaultCrypto = vaultCrypto
            )
        }
    }
}

@Composable
private fun CentralMainShell(
    userName: String,
    userEmail: String,
    centralVm: CentralViewModel,
    toolsVm: ToolsAndAiViewModel,
    vaultCrypto: VaultCrypto
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.ROUTE_HOME
    val reducedMotion = LocalReducedMotion.current
    val studioColors = StudioTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMsg = stringResource(R.string.copied_toast)

    val prefs by centralVm.preferences.collectAsStateWithLifecycle()
    val tasksState by centralVm.tasksState.collectAsStateWithLifecycle()
    val projectsState by centralVm.projectsState.collectAsStateWithLifecycle()
    val eventsState by centralVm.eventsState.collectAsStateWithLifecycle()
    val habitsState by centralVm.habitsState.collectAsStateWithLifecycle()
    val transactionsState by centralVm.transactionsState.collectAsStateWithLifecycle()
    val notesState by centralVm.notesState.collectAsStateWithLifecycle()
    val documentsState by centralVm.documentsState.collectAsStateWithLifecycle()
    val contactsState by centralVm.contactsState.collectAsStateWithLifecycle()
    val homeItemsState by centralVm.homeItemsState.collectAsStateWithLifecycle()
    val lifeItemsState by centralVm.lifeItemsState.collectAsStateWithLifecycle()
    val spacesState by centralVm.spacesState.collectAsStateWithLifecycle()
    val activeSpace by centralVm.activeSpace.collectAsStateWithLifecycle()
    val sharedItemsState by centralVm.sharedItemsState.collectAsStateWithLifecycle()
    val messagesState by centralVm.messagesState.collectAsStateWithLifecycle()

    TimerFinishedBuzz(toolsVm, prefs.hapticsEnabled)

    var showSettings by remember { mutableStateOf(false) }
    var orgTabHint by remember { mutableStateOf(OrgTab.CALENDAR) }
    var toolsTabHint by rememberSaveable { mutableStateOf<ToolsTab?>(null) }
    var toolsRequest by rememberSaveable { mutableIntStateOf(0) }
    var centralTabHint by remember { mutableStateOf(CentralTab.NOTES) }

    LaunchedEffect(centralVm) {
        centralVm.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateWithHint(route: String, subTab: String) {
        when (route) {
            AppRoutes.ROUTE_ORG -> {
                orgTabHint = OrgTab.entries.firstOrNull { it.name == subTab } ?: OrgTab.CALENDAR
            }
            AppRoutes.ROUTE_TOOLS -> {
                toolsTabHint = ToolsTab.entries.firstOrNull { it.name == subTab }
                toolsRequest++
            }
            AppRoutes.ROUTE_CENTRAL -> {
                centralTabHint = CentralTab.entries.firstOrNull { it.name == subTab } ?: CentralTab.NOTES
            }
        }
        navigateTop(route)
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Central", text))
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
                                    onClick = {
                                        if (dest.route == AppRoutes.ROUTE_TOOLS) {
                                            toolsTabHint = null
                                            toolsRequest++
                                        }
                                        navigateTop(dest.route)
                                    },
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
                                    onClick = {
                                        if (dest.route == AppRoutes.ROUTE_TOOLS) {
                                            toolsTabHint = null
                                            toolsRequest++
                                        }
                                        navigateTop(dest.route)
                                    },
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
                            startDestination = AppRoutes.ROUTE_HOME,
                            enterTransition = { MotionTokens.screenEnterTransition(reducedMotion) },
                            exitTransition = { MotionTokens.screenExitTransition(reducedMotion) },
                            popEnterTransition = { MotionTokens.screenEnterTransition(reducedMotion) },
                            popExitTransition = { MotionTokens.screenExitTransition(reducedMotion) }
                        ) {
                            composable(AppRoutes.ROUTE_HOME) {
                                DashboardScreen(
                                    userName = userName,
                                    prefs = prefs,
                                    tasksState = tasksState,
                                    eventsState = eventsState,
                                    transactionsState = transactionsState,
                                    notesState = notesState,
                                    documentsState = documentsState,
                                    homeItemsState = homeItemsState,
                                    activeSpace = activeSpace,
                                    onSearch = centralVm::searchAll,
                                    onToggleTask = centralVm::toggleTask,
                                    onNavigate = ::navigateWithHint,
                                    onOpenSettings = { showSettings = true }
                                )
                            }

                            composable(AppRoutes.ROUTE_ORG) {
                                OrganizationScreen(
                                    initialTab = orgTabHint,
                                    tasksState = tasksState,
                                    projectsState = projectsState,
                                    eventsState = eventsState,
                                    habitsState = habitsState,
                                    onAddTask = centralVm::addTask,
                                    onToggleTask = centralVm::toggleTask,
                                    onAddTaskComment = centralVm::addTaskComment,
                                    onShareTask = centralVm::shareTaskToSpace,
                                    onDeleteTask = centralVm::deleteTask,
                                    onAddProject = centralVm::addProject,
                                    onUpdateProjectStatus = centralVm::updateProjectStatus,
                                    onDeleteProject = centralVm::deleteProject,
                                    onAddEvent = centralVm::addEvent,
                                    onToggleEvent = centralVm::toggleEventComplete,
                                    onCreateTaskFromEvent = centralVm::createTaskFromEvent,
                                    onDeleteEvent = centralVm::deleteEvent,
                                    onAddHabit = centralVm::addHabit,
                                    onToggleHabit = centralVm::toggleHabitToday,
                                    onDeleteHabit = centralVm::deleteHabit
                                )
                            }

                            composable(AppRoutes.ROUTE_FINANCE) {
                                FinanceScreen(
                                    transactionsState = transactionsState,
                                    sharedItemsState = sharedItemsState,
                                    activeSpace = activeSpace,
                                    onAddTransaction = centralVm::addTransaction,
                                    onTogglePaid = centralVm::toggleBillPaid,
                                    onAddGoalDeposit = centralVm::addGoalDeposit,
                                    onLogSubscriptionExpense = centralVm::logSubscriptionExpense,
                                    onDeleteTransaction = centralVm::deleteTransaction,
                                    onAddSharedSplit = centralVm::addSharedItem,
                                    onSettleSharedSplit = centralVm::settleSharedExpense
                                )
                            }

                            composable(AppRoutes.ROUTE_TOOLS) {
                                // Um novo pedido recria o hub; voltar de outra aba mantém a ferramenta aberta
                                key(toolsRequest) {
                                    ToolsHubScreen(
                                        toolsVm = toolsVm,
                                        vaultCrypto = vaultCrypto,
                                        initialTab = toolsTabHint,
                                        hapticsEnabled = prefs.hapticsEnabled,
                                        defaultCategory = prefs.defaultCategory,
                                        aiAvailable = true,
                                        onInsertTasks = { drafted -> drafted.forEach { centralVm.addTask(it) } },
                                        onCopy = ::copyToClipboard
                                    )
                                }
                            }

                            composable(AppRoutes.ROUTE_CENTRAL) {
                                CentralHubScreen(
                                    initialTab = centralTabHint,
                                    currentUid = centralVm.currentUid,
                                    notesState = notesState,
                                    spacesState = spacesState,
                                    activeSpace = activeSpace,
                                    sharedItemsState = sharedItemsState,
                                    messagesState = messagesState,
                                    documentsState = documentsState,
                                    contactsState = contactsState,
                                    homeItemsState = homeItemsState,
                                    lifeItemsState = lifeItemsState,
                                    onAddNote = centralVm::addNote,
                                    onUpdateNote = centralVm::updateNote,
                                    onDeleteNote = centralVm::deleteNote,
                                    onCreateSpace = centralVm::createSpace,
                                    onJoinSpace = centralVm::joinSpace,
                                    onSelectSpace = centralVm::selectActiveSpace,
                                    onAddSharedItem = centralVm::addSharedItem,
                                    onToggleSharedItem = centralVm::toggleSharedItemCompleted,
                                    onDeleteSharedItem = centralVm::deleteSharedItem,
                                    onSendMessage = centralVm::sendMessage,
                                    onReactMessage = centralVm::reactMessage,
                                    onAddDocument = centralVm::addDocument,
                                    onToggleDocImportant = centralVm::toggleDocumentImportant,
                                    onDeleteDocument = centralVm::deleteDocument,
                                    onAddContact = centralVm::addContact,
                                    onDeleteContact = centralVm::deleteContact,
                                    onAddHomeItem = centralVm::addHomeItem,
                                    onToggleHomeItem = centralVm::toggleHomeItemComplete,
                                    onAdjustPantry = centralVm::adjustPantryQuantity,
                                    onAddToShopping = centralVm::addPantryToShoppingList,
                                    onDeleteHomeItem = centralVm::deleteHomeItem,
                                    onAddLifeItem = centralVm::addLifeItem,
                                    onUpdateLifeProgress = centralVm::updateLifeItemProgress,
                                    onDeleteLifeItem = centralVm::deleteLifeItem,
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
            userEmail = userEmail,
            onSelectTheme = centralVm::setThemeMode,
            onSelectAccent = centralVm::setAccentPreset,
            onChangeScale = centralVm::setUiScale,
            onToggleHaptics = centralVm::setHapticsEnabled,
            onSelectDefaultCategory = centralVm::setDefaultCategory,
            onToggleWidget = centralVm::toggleDashboardWidget,
            onToggleFavoriteTool = centralVm::toggleFavoriteTool,
            onSignOut = {
                showSettings = false
                AuthManager.signOut(credentialManager = credentialManager, scope = scope)
            },
            onDismiss = { showSettings = false }
        )
    }
}

/** Ferramentas que funcionam no aparelho, sem conta nem nuvem. */
@Composable
private fun LocalToolsShell(prefsRepo: PreferencesRepository, onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val vaultCrypto = remember { VaultCrypto(context.applicationContext) }
    val toolsVm: ToolsAndAiViewModel = viewModel(
        key = "tools_local",
        factory = viewModelFactory { initializer { ToolsAndAiViewModel("local", vaultCrypto) } }
    )
    val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = com.example.data.UserPreferences())
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(R.string.copied_toast)

    TimerFinishedBuzz(toolsVm, prefs.hapticsEnabled)
    StudioDotBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                ToolsHubScreen(
                    toolsVm = toolsVm,
                    vaultCrypto = vaultCrypto,
                    initialTab = null,
                    hapticsEnabled = prefs.hapticsEnabled,
                    defaultCategory = prefs.defaultCategory,
                    aiAvailable = false,
                    onInsertTasks = {},
                    onCopy = { text ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Central", text))
                        scope.launch { snackbar.showSnackbar(copiedMsg) }
                    },
                    notice = "Modo local: sem conta e sem sincronização."
                )
                if (onBack != null) {
                    TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopEnd)) { Text("Entrar") }
                }
            }
        }
    }
}
