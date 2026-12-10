package com.pamn.foco.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pamn.foco.di.appContainer
import com.pamn.foco.ui.screens.login.LoginScreen
import com.pamn.foco.ui.screens.login.RegisterScreen

// Todas las pantallas de la app.
// Este NavHost también vigila la sesión: si alguien entra va a la lista y si sale vuelve al login,
// vaciando la pila para que "Atrás" no lleve a donde no toca. Por eso Login y Ajustes no navegan solos.
// Lo que aún no está hecho son placeholders (PlaceholderScreens.kt).
@Composable
fun FocoNavHost(
    navController: NavHostController = rememberNavController(),
) {
    val container = LocalContext.current.appContainer
    val authRepository = container.authRepository
    val user by authRepository.authState.collectAsStateWithLifecycle(
        initialValue = authRepository.currentUser,
    )
    val isLoggedIn = user != null

    val startDestination = remember { if (authRepository.currentUser != null) Routes.TASKS else Routes.LOGIN }

    LaunchedEffect(isLoggedIn) {
        val route = navController.currentDestination?.route ?: return@LaunchedEffect
        val onAuthScreen = route in Routes.authRoutes
        val target = when {
            isLoggedIn && onAuthScreen -> Routes.TASKS
            !isLoggedIn && !onAuthScreen -> Routes.LOGIN
            else -> null
        }
        if (target != null) {
            navController.navigate(target) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(220)) },
    ) {
        // ---------- Sin sesión (#14, Alvaro) ----------
        composable(Routes.LOGIN) {
            LoginScreen(
                onGoToRegister = { navController.navigate(Routes.REGISTER) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
            )
        }

        // ---------- Con sesión ----------
        // Lista (#11, compañero)
        composable(Routes.TASKS) {
            TaskListPlaceholder(
                onNewTask = { navController.navigate(Routes.taskEdit()) },
                onOpenTask = { id -> navController.navigate(Routes.taskDetail(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        // Detalle (#13, compañero)
        composable(
            route = Routes.TASK_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType }),
        ) { entry ->
            val taskId = entry.arguments?.getString(Routes.ARG_TASK_ID).orEmpty()
            TaskDetailPlaceholder(
                taskId = taskId,
                onEdit = { navController.navigate(Routes.taskEdit(taskId)) },
                onBack = { navController.popBackStack() },
            )
        }

        // Crear / Editar (#12, compañero)
        composable(
            route = Routes.TASK_EDIT,
            arguments = listOf(
                navArgument(Routes.ARG_TASK_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            TaskEditPlaceholder(
                taskId = entry.arguments?.getString(Routes.ARG_TASK_ID),
                onDone = { navController.popBackStack() },
            )
        }

        // Ajustes (#14, Alvaro)
        composable(Routes.SETTINGS) {
            SettingsPlaceholder(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
