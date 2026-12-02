package com.opticpro.app.ui.resep

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

fun NavGraphBuilder.resepGraph(nav: NavHostController, isAdmin: Boolean) {
    composable("resep") {
        ResepListScreen(isAdmin, onOpen = { nav.navigate("resep/$it") }, onAdd = { nav.navigate("resep_form") })
    }
    composable("resep/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        ResepDetailScreen(isAdmin, onEdit = { nav.navigate("resep_form/$it") }, onBack = { nav.popBackStack() })
    }
    composable("resep_form") { ResepFormScreen(onDone = { nav.popBackStack() }) }
    composable("resep_form/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        ResepFormScreen(onDone = { nav.popBackStack() })
    }
}