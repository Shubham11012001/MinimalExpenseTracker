package com.minifinance.tracker.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.minifinance.tracker.MiniFinanceApp
import com.minifinance.tracker.R
import com.minifinance.tracker.data.model.QuickAddTab
import com.minifinance.tracker.ui.backup.BackupScreen
import com.minifinance.tracker.ui.backup.BackupViewModel
import com.minifinance.tracker.ui.components.QuickAddBottomSheet
import com.minifinance.tracker.ui.home.HomeScreen
import com.minifinance.tracker.ui.home.HomeViewModel
import com.minifinance.tracker.ui.people.PeopleFilter
import com.minifinance.tracker.ui.people.PeopleScreen
import com.minifinance.tracker.ui.people.PeopleViewModel
import com.minifinance.tracker.ui.reminders.RemindersScreen
import com.minifinance.tracker.ui.reminders.RemindersViewModel
import com.minifinance.tracker.ui.summary.SummaryScreen
import com.minifinance.tracker.ui.summary.SummaryViewModel
import com.minifinance.tracker.ui.theme.MiniFinanceTheme

private enum class AppRoute(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int?
) {
    HOME("home", "Home", R.drawable.ic_home),
    PEOPLE("people", "People", R.drawable.ic_people),
    SUMMARY("summary", "Summary", R.drawable.ic_summary),
    BACKUP("backup", "Backup", null),
    REMINDERS("reminders", "Reminders", null)
}

@Composable
fun MiniFinanceNavHost(
    app: MiniFinanceApp,
    initialTab: String? = null,
    onInitialTabConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app.repository))
    val peopleViewModel: PeopleViewModel = viewModel(factory = PeopleViewModel.Factory(app.repository))
    val summaryViewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory(app.repository))
    val backupViewModel: BackupViewModel = viewModel(
        factory = BackupViewModel.Factory(app.backupManager, app.preferences, app.repository)
    )
    val remindersViewModel: RemindersViewModel = viewModel(
        factory = RemindersViewModel.Factory(app.repository)
    )

    var showQuickAdd by remember { mutableStateOf(false) }

    val bottomTabs = remember { listOf(AppRoute.HOME, AppRoute.PEOPLE, AppRoute.SUMMARY) }
    val showChrome = currentRoute in bottomTabs.map { it.route }

    LaunchedEffect(initialTab) {
        if (initialTab == "summary") {
            navController.navigate(AppRoute.SUMMARY.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onInitialTabConsumed()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (showChrome) {
                FloatingActionButton(
                    onClick = { showQuickAdd = true },
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 4.dp
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = "Quick Add",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (showChrome) {
                Column {
                    HorizontalDivider(color = MiniFinanceTheme.colors.border, thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        painter = painterResource(tab.iconRes!!),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedIconColor = MiniFinanceTheme.colors.textTertiary,
                                    unselectedTextColor = MiniFinanceTheme.colors.textTertiary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.HOME.route
            ) {
                composable(AppRoute.HOME.route) {
                    val state by homeViewModel.uiState.collectAsState()
                    HomeScreen(
                        uiState = state,
                        onOpenReminders = { navController.navigate(AppRoute.REMINDERS.route) },
                        onOpenBackup = { navController.navigate(AppRoute.BACKUP.route) },
                        onOpenLent = {
                            peopleViewModel.selectFilter(PeopleFilter.LENT)
                            navigateToTab(AppRoute.PEOPLE.route)
                        },
                        onOpenBorrowed = {
                            peopleViewModel.selectFilter(PeopleFilter.BORROWED)
                            navigateToTab(AppRoute.PEOPLE.route)
                        },
                        onOpenSummary = { navigateToTab(AppRoute.SUMMARY.route) },
                        onDeleteExpense = { homeViewModel.deleteExpense(it) }
                    )
                }

                composable(AppRoute.PEOPLE.route) {
                    val state by peopleViewModel.uiState.collectAsState()
                    PeopleScreen(
                        uiState = state,
                        onSelectFilter = { peopleViewModel.selectFilter(it) },
                        onRecordRepayment = { loanId, amount, mode ->
                            peopleViewModel.recordRepayment(loanId, amount, mode)
                        },
                        onDeleteLoan = { peopleViewModel.deleteLoan(it) }
                    )
                }

                composable(AppRoute.SUMMARY.route) {
                    val state by summaryViewModel.uiState.collectAsState()
                    SummaryScreen(
                        uiState = state,
                        onPreviousMonth = { summaryViewModel.previousMonth() },
                        onNextMonth = { summaryViewModel.nextMonth() },
                        onSaveBudget = { summaryViewModel.saveBudget(it) },
                        onExportExcelUriSelected = { summaryViewModel.exportMonthlyExcel(it) },
                        onClearExportMessage = { summaryViewModel.clearExportMessage() }
                    )
                }

                composable(AppRoute.BACKUP.route) {
                    val state by backupViewModel.uiState.collectAsState()
                    BackupScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onExportUriSelected = { backupViewModel.exportBackup(it) },
                        onImportUriSelected = { backupViewModel.inspectBackupFile(it) },
                        onConfirmRestore = { backupViewModel.confirmRestore(it) },
                        onDismissPreview = { backupViewModel.dismissPreview() },
                        onClearStatus = { backupViewModel.clearStatus() }
                    )
                }

                composable(AppRoute.REMINDERS.route) {
                    val state by remindersViewModel.uiState.collectAsState()
                    RemindersScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onSaveReminder = { existing, title, message, day, hour, minute, recurring ->
                            remindersViewModel.saveReminder(
                                existing = existing,
                                title = title,
                                message = message,
                                dayOfMonth = day,
                                hour = hour,
                                minute = minute,
                                isRecurringMonthly = recurring
                            )
                        },
                        onToggleReminder = { reminder, enabled ->
                            remindersViewModel.toggleReminder(reminder, enabled)
                        },
                        onDeleteReminder = { reminder ->
                            remindersViewModel.deleteReminder(reminder)
                        }
                    )
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddBottomSheet(
            initialTab = QuickAddTab.EXPENSE,
            onDismiss = { showQuickAdd = false },
            onSaveExpense = { amount, category, mode, note ->
                homeViewModel.addExpense(amount, category, mode, note)
            },
            onSaveLoan = { type, personName, amount, mode, dueDate, note ->
                homeViewModel.addLoan(type, personName, amount, mode, dueDate, note)
            }
        )
    }
}
