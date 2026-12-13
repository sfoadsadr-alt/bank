package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ManualSmsImportSheet
import com.example.ui.components.TransactionDetailSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

object WalletRoutes {
  const val ROUTE_DASHBOARD = "dashboard"
  const val ROUTE_TRANSACTIONS = "transactions"
  const val ROUTE_ANALYTICS = "analytics"
  const val ROUTE_SETTINGS = "settings"
}

private data class BottomNavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val bottomNavItems =
  listOf(
    BottomNavDestination(
      route = WalletRoutes.ROUTE_DASHBOARD,
      label = "داشبورد",
      selectedIcon = Icons.Filled.AccountBalanceWallet,
      unselectedIcon = Icons.Outlined.AccountBalanceWallet,
      testTag = "nav_dashboard",
    ),
    BottomNavDestination(
      route = WalletRoutes.ROUTE_TRANSACTIONS,
      label = "تراکنش‌ها",
      selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
      unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
      testTag = "nav_transactions",
    ),
    BottomNavDestination(
      route = WalletRoutes.ROUTE_ANALYTICS,
      label = "نمودارها",
      selectedIcon = Icons.Filled.Analytics,
      unselectedIcon = Icons.Outlined.Analytics,
      testTag = "nav_analytics",
    ),
    BottomNavDestination(
      route = WalletRoutes.ROUTE_SETTINGS,
      label = "تنظیمات",
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_settings",
    ),
  )

@Composable
fun PasargadWalletAppScreen(
  viewModel: WalletViewModel,
  onRequestSmsPermission: () -> Unit,
  onOpenAppSettings: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: WalletRoutes.ROUTE_DASHBOARD
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.feedbackMessage) {
    val msg = uiState.feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.dismissFeedbackMessage()
    }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(MidnightObsidian, DeepNavy, MidnightObsidian)
          )
        )
  ) {
    Scaffold(
      containerColor = androidx.compose.ui.graphics.Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (currentRoute == WalletRoutes.ROUTE_DASHBOARD ||
          currentRoute == WalletRoutes.ROUTE_TRANSACTIONS
        ) {
          FloatingActionButton(
            onClick = { viewModel.openImportSheet() },
            containerColor = RoyalBlue,
            contentColor = TextPrimary,
            modifier = Modifier.testTag("fab_import_sms"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "ورود دستی پیامک",
            )
          }
        }
      },
      bottomBar = {
        NavigationBar(
          containerColor = DeepNavy.copy(alpha = 0.96f),
          modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        ) {
          bottomNavItems.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
              selected = selected,
              onClick = {
                navController.navigate(dest.route) {
                  popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                  }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                  contentDescription = dest.label,
                )
              },
              label = { Text(text = dest.label, maxLines = 1) },
              colors =
                NavigationBarItemDefaults.colors(
                  selectedIconColor = ElectricCyan,
                  selectedTextColor = ElectricCyan,
                  indicatorColor = ElevatedNavy,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
              modifier = Modifier.testTag(dest.testTag),
            )
          }
        }
      },
    ) { innerPadding ->
      NavHost(
        navController = navController,
        startDestination = WalletRoutes.ROUTE_DASHBOARD,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        composable(WalletRoutes.ROUTE_DASHBOARD) {
          DashboardScreen(
            uiState = uiState,
            onSyncInbox = { viewModel.syncInbox() },
            onRequestSmsPermission = onRequestSmsPermission,
            onOpenManualImport = { viewModel.openImportSheet() },
            onTogglePrivacy = { viewModel.toggleHideBalance() },
            onToggleCurrency = { viewModel.toggleCurrencyUnit() },
            onViewAllTransactions = {
              navController.navigate(WalletRoutes.ROUTE_TRANSACTIONS) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
            onSelectTransaction = { viewModel.selectTransaction(it) },
          )
        }

        composable(WalletRoutes.ROUTE_TRANSACTIONS) {
          TransactionsScreen(
            uiState = uiState,
            onSearchQueryChange = { viewModel.setSearchQuery(it) },
            onFilterChange = { viewModel.setFilter(it) },
            onSelectTransaction = { viewModel.selectTransaction(it) },
          )
        }

        composable(WalletRoutes.ROUTE_ANALYTICS) {
          AnalyticsScreen(uiState = uiState)
        }

        composable(WalletRoutes.ROUTE_SETTINGS) {
          SettingsScreen(
            uiState = uiState,
            onRequestSmsPermission = onRequestSmsPermission,
            onOpenAppSettings = onOpenAppSettings,
            onSyncInbox = { viewModel.syncInbox() },
            onOpenManualImport = { viewModel.openImportSheet() },
            onCurrencyChange = { viewModel.setCurrencyUnit(it) },
            onAutoSyncChange = { viewModel.setAutoSyncEnabled(it) },
            onHideBalanceChange = { viewModel.setHideBalance(it) },
            onWidgetExpenseChange = { viewModel.setWidgetShowTodayExpense(it) },
            onClearAllData = { viewModel.clearAllLocalData() },
          )
        }
      }
    }

    if (uiState.isImportSheetOpen) {
      ManualSmsImportSheet(
        onDismiss = { viewModel.closeImportSheet() },
        onImport = { viewModel.importManualSms(it) },
      )
    }

    uiState.selectedTransaction?.let { selectedTx ->
      TransactionDetailSheet(
        transaction = selectedTx,
        currencyUnit = uiState.preferences.currencyUnit,
        onDismiss = { viewModel.dismissTransactionDetail() },
        onDelete = { viewModel.deleteTransaction(it) },
      )
    }
  }
}
