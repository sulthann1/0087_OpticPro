package com.opticpro.app.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.opticpro.app.ui.common.PlaceholderScreen
import com.opticpro.app.ui.common.ProfileScreen
import com.opticpro.app.ui.frame.catalogGraph
import com.opticpro.app.ui.navigation.UserSession
import com.opticpro.app.ui.resep.resepGraph
import com.opticpro.app.ui.pesanan.pesananGraph
import com.opticpro.app.ui.pdf.FilesScreen
import com.opticpro.app.ui.jadwal.jadwalGraph

data class TabItem(val route: String, val label: String, val icon: ImageVector)

private const val PROFILE = "profile"

private fun NavGraphBuilder.placeholder(route: String, title: String, note: String) {
    composable(route) { PlaceholderScreen(title, note) }
}

@Composable
private fun RoleScaffold(
    tabs: List<TabItem>,
    user: UserSession,
    onLogout: () -> Unit,
    graph: NavGraphBuilder.(NavHostController) -> Unit,
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.route || current?.startsWith("${tab.route}/") == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = tabs.first().route, modifier = Modifier.padding(padding)) {
            graph(nav)
            composable(PROFILE) {
                ProfileScreen(
                    user, onLogout,
                    onOpenFiles = { nav.navigate("file_tersimpan") },
                    onOpenJadwal = if (user.isAdmin) ({ nav.navigate("jadwal") }) else null,
                )
            }
            composable("file_tersimpan") { FilesScreen() }
        }
    }
}

@Composable
fun CustomerHome(user: UserSession, onLogout: () -> Unit) = RoleScaffold(
    tabs = listOf(
        TabItem("katalog", "Katalog", Icons.Default.Search),
        TabItem("resep", "Resep", Icons.Default.Info),
        TabItem("pesanan", "Pesanan", Icons.AutoMirrored.Filled.List),
        TabItem("jadwal", "Jadwal", Icons.Default.DateRange),
        TabItem(PROFILE, "Profil", Icons.Default.Person),
    ),
    user = user,
    onLogout = onLogout,
) { nav ->
    catalogGraph(nav, isAdmin = false)
    resepGraph(nav, isAdmin = false)
    pesananGraph(nav, isAdmin = false)
    jadwalGraph(nav, isAdmin = false)
}

@Composable
fun AdminHome(user: UserSession, onLogout: () -> Unit) = RoleScaffold(
    tabs = listOf(
        TabItem("dashboard", "Dashboard", Icons.Default.Home),
        TabItem("katalog", "Katalog", Icons.Default.Search),
        TabItem("resep", "Resep", Icons.Default.Info),
        TabItem("pesanan", "Pesanan", Icons.AutoMirrored.Filled.List),
        TabItem(PROFILE, "Lainnya", Icons.Default.Menu),
    ),
    user = user,
    onLogout = onLogout,
) { nav ->
    placeholder("dashboard", "Dashboard", "Dikerjakan pada Minggu 5")
    catalogGraph(nav, isAdmin = true)
    resepGraph(nav, isAdmin = true)
    pesananGraph(nav, isAdmin = true)
    jadwalGraph(nav, isAdmin = true)
}