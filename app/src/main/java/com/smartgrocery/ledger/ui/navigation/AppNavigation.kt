package com.smartgrocery.ledger.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartgrocery.ledger.MainActivity
import com.smartgrocery.ledger.ui.screens.CustomerDetailScreen
import com.smartgrocery.ledger.ui.screens.CustomersListScreen
import com.smartgrocery.ledger.ui.screens.DashboardScreen
import com.smartgrocery.ledger.ui.screens.SettingsBackupScreen
import com.smartgrocery.ledger.ui.screens.SupplierDetailScreen
import com.smartgrocery.ledger.ui.screens.SuppliersListScreen
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : BottomNavItem("dashboard", "الرئيسية", Icons.Default.Dashboard)
    data object Customers : BottomNavItem("customers", "الزبائن", Icons.Default.People)
    data object Suppliers : BottomNavItem("suppliers", "الموردين", Icons.Default.LocalShipping)
    data object Settings : BottomNavItem("settings", "النسخ والإعدادات", Icons.Default.SettingsBackupRestore)
}

@Composable
fun AppNavigation(viewModel: LedgerViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val bottomItems = listOf(
        BottomNavItem.Dashboard,
        BottomNavItem.Customers,
        BottomNavItem.Suppliers,
        BottomNavItem.Settings
    )

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomItems.any { it.route == currentDestination?.route }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavItem.Dashboard.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToCustomerDetail = { id ->
                        navController.navigate("customer_detail/$id")
                    },
                    onNavigateToSupplierDetail = { id ->
                        navController.navigate("supplier_detail/$id")
                    }
                )
            }

            composable(BottomNavItem.Customers.route) {
                CustomersListScreen(
                    viewModel = viewModel,
                    onCustomerClick = { id ->
                        navController.navigate("customer_detail/$id")
                    }
                )
            }

            composable(BottomNavItem.Suppliers.route) {
                SuppliersListScreen(
                    viewModel = viewModel,
                    onSupplierClick = { id ->
                        navController.navigate("supplier_detail/$id")
                    }
                )
            }

            composable(BottomNavItem.Settings.route) {
                SettingsBackupScreen(
                    viewModel = viewModel,
                    onDatabaseRestored = {
                        // إعادة تشغيل النشاط الرئيسي لتحديث اتصال Room Database بالملف المستعاد فوراً
                        val restartIntent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        context.startActivity(restartIntent)
                    }
                )
            }

            composable(
                route = "customer_detail/{customerId}",
                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
            ) { backStackEntry ->
                val customerId = backStackEntry.arguments?.getLong("customerId") ?: 0L
                CustomerDetailScreen(
                    customerId = customerId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "supplier_detail/{supplierId}",
                arguments = listOf(navArgument("supplierId") { type = NavType.LongType })
            ) { backStackEntry ->
                val supplierId = backStackEntry.arguments?.getLong("supplierId") ?: 0L
                SupplierDetailScreen(
                    supplierId = supplierId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
```
