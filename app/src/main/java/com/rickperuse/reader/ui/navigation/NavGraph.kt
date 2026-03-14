package com.rickperuse.reader.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rickperuse.reader.ui.screens.HomeScreen
import com.rickperuse.reader.ui.screens.ReaderScreen
import com.rickperuse.reader.viewmodel.ReaderViewModel
import com.rickperuse.reader.viewmodel.ThemeViewModel
import com.rickperuse.reader.viewmodel.TtsViewModel

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val readerVm: ReaderViewModel = viewModel()
    val themeVm: ThemeViewModel = viewModel()
    val ttsVm: TtsViewModel = viewModel()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                readerVm = readerVm,
                onOpenReader = { navController.navigate("reader") }
            )
        }
        composable("reader") {
            ReaderScreen(
                readerVm = readerVm,
                themeVm = themeVm,
                ttsVm = ttsVm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
