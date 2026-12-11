package com.opticpro.app.ui.frame

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

fun NavGraphBuilder.catalogGraph(nav: NavHostController, isAdmin: Boolean) {
    composable("katalog") {
        FrameListScreen(isAdmin, onOpen = { nav.navigate("katalog/$it") }, onAdd = { nav.navigate("frame_form") })
    }
    composable("katalog/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        FrameDetailScreen(isAdmin, onEdit = { nav.navigate("frame_form/$it") }, onBack = { nav.popBackStack() },            onOrder = if (isAdmin) null else ({ id: Int -> nav.navigate("pesanan_baru?frameId=$id") }), )
    }
    composable("frame_form") { FrameFormScreen(onDone = { nav.popBackStack() }) }
    composable("frame_form/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        FrameFormScreen(onDone = { nav.popBackStack() })
    }
}