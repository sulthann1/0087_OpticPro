package com.opticpro.app.ui.pesanan

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

fun NavGraphBuilder.pesananGraph(nav: NavHostController, isAdmin: Boolean) {
    composable("pesanan") {
        PesananListScreen(isAdmin, onOpen = { nav.navigate("pesanan/$it") }, onAdd = { nav.navigate("pesanan_baru") })
    }
    composable("pesanan/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        PesananDetailScreen(isAdmin, onEdit = { nav.navigate("pesanan_edit/$it") }, onBack = { nav.popBackStack() })
    }
    // frameId opsional: terisi bila pengguna menekan "Pesan frame ini" dari detail frame
    composable(
        "pesanan_baru?frameId={frameId}",
        arguments = listOf(navArgument("frameId") { type = NavType.IntType; defaultValue = -1 }),
    ) {
        PesananFormScreen(
            onSaved = {
                nav.navigate("pesanan") {
                    popUpTo("pesanan_baru?frameId={frameId}") { inclusive = true }
                    launchSingleTop = true
                }
            },
            onCancel = { nav.popBackStack() },
        )
    }
    composable("pesanan_edit/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
        PesananFormScreen(onSaved = { nav.popBackStack() }, onCancel = { nav.popBackStack() })
    }
}