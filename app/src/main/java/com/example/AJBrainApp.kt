package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.Workspace
import com.example.ui.components.QuickCaptureBottomSheet
import com.example.ui.screens.AiBrainScreen
import com.example.ui.screens.ClipboardScreen
import com.example.ui.screens.FileHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksCalendarScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.WorkspaceOpsScreen
import com.example.ui.state.BrainViewModel
import com.example.ui.theme.AJBrainTheme

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopNavItem("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopNavItem("ai", "AI Brain", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopNavItem("notes", "Notes", Icons.Rounded.Description, Icons.Outlined.Description),
    TopNavItem("tasks", "Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
    TopNavItem("hub", "Hub", Icons.Rounded.GridView, Icons.Outlined.GridView)
)

@Composable
fun AJBrainApp(viewModel: BrainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val vaultEntries by viewModel.vaultEntries.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val allOpsItems by viewModel.allOpsItems.collectAsStateWithLifecycle()

    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val dailyPulseState by viewModel.dailyPulseState.collectAsStateWithLifecycle()
    val bulletinState by viewModel.bulletinState.collectAsStateWithLifecycle()
    val noteAnalysisState by viewModel.noteAnalysisState.collectAsStateWithLifecycle()
    val quickCaptureState by viewModel.quickCaptureState.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val vaultError by viewModel.vaultError.collectAsStateWithLifecycle()
    val incomingSharedText by viewModel.incomingSharedText.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickCapture by remember { mutableStateOf(false) }
    var quickCaptureInitialText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(incomingSharedText) {
        val shared = incomingSharedText
        if (!shared.isNullOrBlank()) {
            quickCaptureInitialText = shared
            showQuickCapture = true
            viewModel.consumeIncomingSharedText()
        }
    }

    AJBrainTheme(themeMode = settings.themeMode) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "home"
        val isTopLevel = TOP_DESTINATIONS.any { it.route == currentRoute }

        val navigateToRoute: (String) -> Unit = { route ->
            if (TOP_DESTINATIONS.any { it.route == route }) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && isTopLevel) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TOP_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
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
                    if (useRail && isTopLevel) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            TOP_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(navController = navController, startDestination = "home") {
                            composable("home") {
                                HomeScreen(
                                    settings = settings,
                                    notes = notes,
                                    tasks = tasks,
                                    projects = projects,
                                    vaultCount = vaultEntries.size,
                                    dailyPulseState = dailyPulseState,
                                    onGenerateDailyPulse = { viewModel.generateDailyPulse() },
                                    onOpenQuickCapture = {
                                        quickCaptureInitialText = ""
                                        showQuickCapture = true
                                    },
                                    onToggleTask = { viewModel.toggleTaskComplete(it) },
                                    onNavigateToRoute = navigateToRoute
                                )
                            }
                            composable("ai") {
                                AiBrainScreen(
                                    settings = settings,
                                    messages = chatMessages,
                                    chatAiState = chatAiState,
                                    bulletinState = bulletinState,
                                    onLanguageChange = { viewModel.setAiLanguage(it) },
                                    onSendMessage = { prompt, bmp -> viewModel.sendChatMessage(prompt, bmp) },
                                    onClearChat = { viewModel.clearChatHistory() },
                                    onAnalyseBulletin = { text, ws -> viewModel.analyseBulletin(text, ws) },
                                    onResetBulletin = { viewModel.resetBulletinState() },
                                    onApproveExtractedTasks = { viewModel.addExtractedTasks(it) },
                                    onSaveReplyAsNote = { title, content, ws, cat ->
                                        viewModel.saveNote(0L, title, content, ws, cat, "ai", false)
                                    },
                                    onMessage = { viewModel.notify(it) }
                                )
                            }
                            composable("notes") {
                                NotesScreen(
                                    notes = notes,
                                    noteAnalysisState = noteAnalysisState,
                                    onSaveNote = { id, t, c, ws, cat, tags, pin ->
                                        viewModel.saveNote(id, t, c, ws, cat, tags, pin)
                                    },
                                    onTogglePin = { viewModel.togglePinNote(it) },
                                    onDeleteNote = { viewModel.deleteNote(it) },
                                    onAnalyseNote = { t, c -> viewModel.analyseNote(t, c) },
                                    onResetNoteAnalysis = { viewModel.resetNoteAnalysisState() },
                                    onAddExtractedTasks = { viewModel.addExtractedTasks(it) }
                                )
                            }
                            composable("tasks") {
                                TasksCalendarScreen(
                                    tasks = tasks,
                                    bulletinState = bulletinState,
                                    onSaveTask = { id, t, d, ws, cat, prio, done, due, time ->
                                        viewModel.saveTask(id, t, d, ws, cat, prio, done, due, time)
                                    },
                                    onToggleTask = { viewModel.toggleTaskComplete(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onAnalyseBulletin = { text, ws -> viewModel.analyseBulletin(text, ws) },
                                    onResetBulletin = { viewModel.resetBulletinState() },
                                    onApproveExtractedTasks = { viewModel.addExtractedTasks(it) }
                                )
                            }
                            composable("hub") {
                                HubScreen(
                                    workCount = allOpsItems.count { it.workspace == Workspace.WORK.name && !it.isDone },
                                    personalCount = allOpsItems.count { it.workspace == Workspace.PERSONAL.name && !it.isDone },
                                    projectCount = projects.size,
                                    fileCount = files.size,
                                    clipboardCount = clipboardItems.size,
                                    vaultCount = vaultEntries.size,
                                    onNavigate = navigateToRoute
                                )
                            }
                            composable("work_brain") {
                                WorkspaceOpsScreen(
                                    workspace = Workspace.WORK,
                                    items = allOpsItems,
                                    bulletinState = bulletinState,
                                    onBack = { navController.popBackStack() },
                                    onSaveItem = { viewModel.saveOpsItem(it) },
                                    onToggleDone = { viewModel.toggleOpsItemDone(it) },
                                    onDeleteItem = { viewModel.deleteOpsItem(it) },
                                    onAnalyseBulletin = { text, ws -> viewModel.analyseBulletin(text, ws) },
                                    onResetBulletin = { viewModel.resetBulletinState() },
                                    onApproveExtractedTasks = { viewModel.addExtractedTasks(it) }
                                )
                            }
                            composable("personal_brain") {
                                WorkspaceOpsScreen(
                                    workspace = Workspace.PERSONAL,
                                    items = allOpsItems,
                                    bulletinState = bulletinState,
                                    onBack = { navController.popBackStack() },
                                    onSaveItem = { viewModel.saveOpsItem(it) },
                                    onToggleDone = { viewModel.toggleOpsItemDone(it) },
                                    onDeleteItem = { viewModel.deleteOpsItem(it) },
                                    onAnalyseBulletin = { text, ws -> viewModel.analyseBulletin(text, ws) },
                                    onResetBulletin = { viewModel.resetBulletinState() },
                                    onApproveExtractedTasks = { viewModel.addExtractedTasks(it) }
                                )
                            }
                            composable("projects") {
                                ProjectsScreen(
                                    projects = projects,
                                    onBack = { navController.popBackStack() },
                                    onSaveProject = { viewModel.saveProject(it) },
                                    onDeleteProject = { viewModel.deleteProject(it) }
                                )
                            }
                            composable("files") {
                                FileHubScreen(
                                    files = files,
                                    onBack = { navController.popBackStack() },
                                    onAddFile = { viewModel.addFileItem(it) },
                                    onDeleteFile = { viewModel.deleteFileItem(it) },
                                    onMessage = { viewModel.notify(it) }
                                )
                            }
                            composable("clipboard") {
                                ClipboardScreen(
                                    items = clipboardItems,
                                    onBack = { navController.popBackStack() },
                                    onSaveItem = { viewModel.saveClipboardItem(it) },
                                    onTogglePin = { viewModel.togglePinClipboard(it) },
                                    onDeleteItem = { viewModel.deleteClipboardItem(it) },
                                    onMessage = { viewModel.notify(it) }
                                )
                            }
                            composable("vault") {
                                VaultScreen(
                                    hasPinConfigured = settings.vaultPinHash != null,
                                    isUnlocked = isVaultUnlocked,
                                    vaultError = vaultError,
                                    entries = vaultEntries,
                                    onBack = {
                                        viewModel.lockVault()
                                        navController.popBackStack()
                                    },
                                    onSetupPin = { viewModel.setupVaultPin(it) },
                                    onUnlock = { viewModel.unlockVault(it) },
                                    onLock = { viewModel.lockVault() },
                                    onClearError = { viewModel.clearVaultError() },
                                    onSaveEntry = { id, t, c, h, s -> viewModel.saveVaultEntry(id, t, c, h, s) },
                                    onDecrypt = { viewModel.decryptVaultEntry(it) },
                                    onDeleteEntry = { viewModel.deleteVaultEntry(it) },
                                    onMessage = { viewModel.notify(it) }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onUserNameChange = { viewModel.setUserName(it) },
                                    onThemeChange = { viewModel.setThemeMode(it) },
                                    onLanguageChange = { viewModel.setAiLanguage(it) },
                                    onShareContextChange = { viewModel.setShareContextWithAi(it) },
                                    onRemindersChange = { viewModel.setRemindersEnabled(it) },
                                    onExportBackup = { cb -> viewModel.exportBackupJson(cb) },
                                    onImportBackup = { viewModel.importBackupJson(it) },
                                    onClearChat = { viewModel.clearChatHistory() }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showQuickCapture) {
            QuickCaptureBottomSheet(
                initialText = quickCaptureInitialText,
                language = settings.aiLanguage,
                aiState = quickCaptureState,
                onDismiss = {
                    viewModel.resetQuickCaptureState()
                    showQuickCapture = false
                },
                onAskAiSort = { viewModel.classifyAndSaveQuickCapture(it) },
                onSaveTask = { t, d, ws, cat, prio, due ->
                    viewModel.saveTask(0L, t, d, ws, cat, prio, false, due, null)
                },
                onSaveNote = { t, c, ws, cat ->
                    viewModel.saveNote(0L, t, c, ws, cat, "quick-capture", false)
                },
                onSaveClipboard = { viewModel.saveClipboardItem(it) },
                onMessage = { viewModel.notify(it) }
            )
        }
    }
}
