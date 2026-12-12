package com.masakapa.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.masakapa.app.MasakApaApplication
import com.masakapa.app.ui.screens.CookingGuideScreen
import com.masakapa.app.ui.screens.HomeScreen
import com.masakapa.app.ui.screens.LoginScreen
import com.masakapa.app.ui.screens.PantryScreen
import com.masakapa.app.ui.screens.ProfileScreen
import com.masakapa.app.ui.screens.RecipeDetailScreen
import com.masakapa.app.ui.screens.RecipeFormScreen
import com.masakapa.app.ui.screens.RegisterScreen
import com.masakapa.app.ui.screens.SavedRecipesScreen
import com.masakapa.app.ui.viewmodel.AuthViewModel
import com.masakapa.app.ui.viewmodel.HomeViewModel
import com.masakapa.app.ui.viewmodel.MasakApaViewModelFactory
import com.masakapa.app.ui.viewmodel.PantryViewModel
import com.masakapa.app.ui.viewmodel.ProfileViewModel
import com.masakapa.app.ui.viewmodel.RecipeDetailViewModel
import com.masakapa.app.ui.viewmodel.RecipeFormViewModel
import com.masakapa.app.ui.viewmodel.SavedViewModel

@Composable
fun MasakApaNavHost(
    app: MasakApaApplication,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    pendingRecipeDeepLink: String? = null,
    onConsumeRecipeDeepLink: () -> Unit = {}
) {
    val navController = rememberNavController()
    val session by app.sessionManager.sessionFlow.collectAsStateWithLifecycle()
    val startDestination = if (app.sessionManager.isLoggedIn()) {
        Screen.Home.route
    } else {
        Screen.Login.route
    }

    LaunchedEffect(pendingRecipeDeepLink, session) {
        if (!pendingRecipeDeepLink.isNullOrBlank() && session != null) {
            val resolvedId = app.recipeRepository.resolveLocalIdForDeepLink(pendingRecipeDeepLink)
            if (resolvedId != null && resolvedId > 0) {
                navController.navigate(Screen.RecipeDetail.createRoute(resolvedId)) {
                    launchSingleTop = true
                }
            }
            onConsumeRecipeDeepLink()
        }
    }

    val authViewModel: AuthViewModel = viewModel(factory = MasakApaViewModelFactory(app))
    val homeViewModel: HomeViewModel = viewModel(factory = MasakApaViewModelFactory(app))
    val pantryViewModel: PantryViewModel = viewModel(factory = MasakApaViewModelFactory(app))
    val savedViewModel: SavedViewModel = viewModel(factory = MasakApaViewModelFactory(app))
    val profileViewModel: ProfileViewModel = viewModel(factory = MasakApaViewModelFactory(app))

    val navigateBottomTab: (String) -> Unit = { targetRoute ->
        navController.navigate(targetRoute) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openProfile: () -> Unit = {
        navController.navigate(Screen.Profile.route) {
            launchSingleTop = true
        }
    }

    val handleLogout: () -> Unit = {
        authViewModel.logout()
        navController.navigate(Screen.Login.route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateTab = navigateBottomTab,
                onOpenProfile = openProfile,
                onOpenRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onOpenCookingGuide = { recipeId ->
                    navController.navigate(Screen.CookingGuide.createRoute(recipeId))
                },
                onOpenAddRecipe = {
                    navController.navigate(Screen.RecipeForm.createRoute())
                }
            )
        }

        composable(Screen.Pantry.route) {
            PantryScreen(
                viewModel = pantryViewModel,
                onNavigateTab = navigateBottomTab,
                onOpenProfile = openProfile
            )
        }

        composable(Screen.Saved.route) {
            SavedRecipesScreen(
                viewModel = savedViewModel,
                onNavigateTab = navigateBottomTab,
                onOpenProfile = openProfile,
                onOpenRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onOpenCookingGuide = { recipeId ->
                    navController.navigate(Screen.CookingGuide.createRoute(recipeId))
                },
                onOpenAddRecipe = {
                    navController.navigate(Screen.RecipeForm.createRoute())
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                viewModel = profileViewModel,
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onBack = { navController.popBackStack() },
                onNavigateTab = navigateBottomTab,
                onOpenRecipeDetail = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onOpenAddRecipe = {
                    navController.navigate(Screen.RecipeForm.createRoute())
                },
                onLogout = handleLogout
            )
        }

        composable(
            route = Screen.RecipeDetail.route,
            arguments = listOf(navArgument("recipeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getInt("recipeId") ?: 0
            val detailViewModel: RecipeDetailViewModel = viewModel(
                key = "detail_$recipeId",
                factory = MasakApaViewModelFactory(app, recipeId = recipeId)
            )
            RecipeDetailScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onStartCooking = { id ->
                    navController.navigate(Screen.CookingGuide.createRoute(id))
                },
                onEditRecipe = { id ->
                    navController.navigate(Screen.RecipeForm.createRoute(id))
                },
                onRecipeDeleted = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.CookingGuide.route,
            arguments = listOf(navArgument("recipeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getInt("recipeId") ?: 0
            val detailViewModel: RecipeDetailViewModel = viewModel(
                key = "guide_$recipeId",
                factory = MasakApaViewModelFactory(app, recipeId = recipeId)
            )
            CookingGuideScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onFinishToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.RecipeForm.route,
            arguments = listOf(
                navArgument("recipeId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getInt("recipeId") ?: -1
            val recipeId = if (rawId > 0) rawId else null
            val formViewModel: RecipeFormViewModel = viewModel(
                key = "form_${recipeId ?: "new"}",
                factory = MasakApaViewModelFactory(app, recipeId = recipeId)
            )
            RecipeFormScreen(
                viewModel = formViewModel,
                onBack = { navController.popBackStack() },
                onSaved = { savedId ->
                    navController.popBackStack()
                    if (recipeId == null && savedId > 0) {
                        navController.navigate(Screen.RecipeDetail.createRoute(savedId))
                    }
                }
            )
        }
    }
}
