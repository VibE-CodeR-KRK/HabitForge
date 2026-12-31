package com.example.habitforge.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.habitforge.AppContainer
import com.example.habitforge.ui.screens.HomeScreen
import com.example.habitforge.ui.screens.ProgressScreen
import com.example.habitforge.ui.screens.SettingsScreen
import com.example.habitforge.ui.theme.HabitforgeTheme
import com.example.habitforge.viewmodel.HomeViewModel
import com.example.habitforge.viewmodel.ProgressViewModel
import com.example.habitforge.viewmodel.SettingsViewModel

private enum class HabitforgeTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    PROGRESS("progress", R.string.nav_progress, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun HabitforgeApp(appContainer: AppContainer) {
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(appContainer.habitRepository)
    )
    val progressViewModel: ProgressViewModel = viewModel(
        factory = ProgressViewModel.Factory(appContainer.habitRepository)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(appContainer.habitRepository)
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val progressState by progressViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(HabitforgeTab.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Prompt once on Android 13+ for POST_NOTIFICATIONS when user adds a habit with reminders
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully in HabitReminderWorker & Settings */ }

    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(homeState.toastMessage) {
        val msg = homeState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        homeViewModel.clearToast()
    }

    LaunchedEffect(settingsState.statusMessage) {
        val msg = settingsState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        settingsViewModel.clearStatusMessage()
    }

    BackHandler(enabled = currentTab != HabitforgeTab.TODAY) {
        currentTab = HabitforgeTab.TODAY
    }

    HabitforgeTheme(themeMode = settingsState.themeMode) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    HabitforgeTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_${tab.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    HabitforgeTab.TODAY -> HomeScreen(
                        uiState = homeState,
                        onToggleHabitToday = homeViewModel::toggleHabitToday,
                        onAddTemplate = { template, h, m ->
                            homeViewModel.addFromTemplate(template, h, m)
                            ensureNotificationPermission()
                        },
                        onAddCustom = { name, emoji, type, h, m ->
                            homeViewModel.addCustomHabit(name, emoji, type, h, m)
                            ensureNotificationPermission()
                        },
                        onLogRelapse = homeViewModel::logRelapse,
                        onUpdateReminder = homeViewModel::updateReminder,
                        onDeleteHabit = homeViewModel::deleteHabit,
                        onTogglePrivacyLock = homeViewModel::togglePrivacyLock,
                        onDismissLevelUp = homeViewModel::dismissLevelUpBanner,
                        onDismissResetBanner = homeViewModel::dismissResetBanner
                    )

                    HabitforgeTab.PROGRESS -> ProgressScreen(uiState = progressState)

                    HabitforgeTab.SETTINGS -> SettingsScreen(
                        uiState = settingsState,
                        onSelectPersonality = settingsViewModel::setPersonality,
                        onSelectTheme = settingsViewModel::setThemeMode,
                        onTogglePrivacyLock = settingsViewModel::setPrivacyLockEnabled,
                        onExportJson = { uri -> settingsViewModel.exportBackup(context, uri) },
                        onImportJson = { uri -> settingsViewModel.importBackup(context, uri) }
                    )
                }
            }
        }
    }
}
