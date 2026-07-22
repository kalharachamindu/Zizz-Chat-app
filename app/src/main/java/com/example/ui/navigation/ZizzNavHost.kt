package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.repository.ChatRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.chat.ChatDetailScreen
import com.example.ui.chat.ChatDetailViewModel
import com.example.ui.main.MainScreen
import com.example.ui.main.MainViewModel

@Composable
fun ZizzNavHost(
    windowWidthClass: WindowWidthClass = WindowWidthClass.COMPACT
) {
    val navController = rememberNavController()
    val repository = remember { ChatRepository.getInstance() }

    val startDestination = if (repository.currentUserId != null) "main" else "auth"

    NavHost(navController = navController, startDestination = startDestination) {
        composable("auth") {
            val authViewModel: AuthViewModel = viewModel()
            AuthScreen(
                viewModel = authViewModel,
                onAuthSuccess = {
                    navController.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        composable("main") {
            val mainViewModel: MainViewModel = viewModel()
            MainScreen(
                viewModel = mainViewModel,
                onOpenChat = { chatId ->
                    navController.navigate("chat_detail/$chatId")
                },
                onLogout = {
                    navController.navigate("auth") {
                        popUpTo("main") { inclusive = true }
                    }
                },
                windowWidthClass = windowWidthClass
            )
        }

        composable(
            route = "chat_detail/{chatId}",
            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            val chatDetailViewModel = remember(chatId) {
                ChatDetailViewModel(chatId = chatId, repository = repository)
            }

            ChatDetailScreen(
                viewModel = chatDetailViewModel,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
