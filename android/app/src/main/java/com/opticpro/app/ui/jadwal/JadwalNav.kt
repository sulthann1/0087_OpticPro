package com.opticpro.app.ui.jadwal

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

fun NavGraphBuilder.jadwalGraph(nav: NavHostController, isAdmin: Boolean) {
    composable("jadwal") {
        JadwalListScreen(isAdmin, onOpen = { nav.navigate("jadwal/$it") }, onAdd = { nav.navigate("jadwal_baru") })
    }
    composable("jadwal/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        JadwalDetailScreen(isAdmin, onEdit = { nav.navigate("jadwal_edit/$it") }, onBack = { nav.popBackStack() })
    }
    composable("jadwal_baru") { JadwalFormScreen(onDone = { nav.popBackStack() }) }
    composable("jadwal_edit/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        JadwalFormScreen(onDone = { nav.popBackStack() })
    }
}