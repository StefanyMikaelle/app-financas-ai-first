package com.fina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fina.app.ui.screens.CaptureScreen
import com.fina.app.ui.screens.ConfirmScreen
import com.fina.app.ui.screens.DashboardScreen
import com.fina.app.ui.screens.GoalsScreen
import com.fina.app.ui.screens.LoginScreen
import com.fina.app.ui.screens.ShoppingScreen
import com.fina.app.ui.screens.TransactionsScreen
import com.fina.app.ui.theme.FinaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FinaTheme { FinaApp(vm) } }
    }
}

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val tabs = listOf(
    Tab("inicio", "Início", Icons.Filled.Home),
    Tab("lancamentos", "Lançamentos", Icons.Filled.ReceiptLong),
    Tab("capturar", "Capturar", Icons.Filled.CameraAlt),
    Tab("metas", "Metas", Icons.Filled.Flag),
    Tab("compras", "Compras", Icons.Filled.ShoppingCart),
)

@Composable
fun FinaApp(vm: AppViewModel) {
    if (!vm.ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (vm.token == null) {
        LoginScreen(vm)
        return
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    Scaffold(
        bottomBar = {
            if (route != "confirmar") {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.goTab(tab.route) },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label, maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(padding)) {
            composable("inicio") { DashboardScreen(vm) }
            composable("lancamentos") { TransactionsScreen(vm) }
            composable("capturar") { CaptureScreen(vm) { nav.navigate("confirmar") } }
            composable("metas") { GoalsScreen(vm) }
            composable("compras") { ShoppingScreen(vm) }
            composable("confirmar") { ConfirmScreen(vm, onDone = { nav.goTab("lancamentos") }, onCancel = { nav.popBackStack() }) }
        }
    }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.startDestinationId) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
