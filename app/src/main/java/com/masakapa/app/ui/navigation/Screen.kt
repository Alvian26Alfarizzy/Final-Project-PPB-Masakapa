package com.masakapa.app.ui.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Pantry : Screen("pantry")
    data object Saved : Screen("saved")
    data object Profile : Screen("profile")

    data object RecipeDetail : Screen("recipe_detail/{recipeId}") {
        fun createRoute(recipeId: Int): String = "recipe_detail/$recipeId"
    }

    data object CookingGuide : Screen("cooking_guide/{recipeId}") {
        fun createRoute(recipeId: Int): String = "cooking_guide/$recipeId"
    }

    data object RecipeForm : Screen("recipe_form?recipeId={recipeId}") {
        fun createRoute(recipeId: Int? = null): String {
            return if (recipeId == null) "recipe_form" else "recipe_form?recipeId=$recipeId"
        }
    }
}
