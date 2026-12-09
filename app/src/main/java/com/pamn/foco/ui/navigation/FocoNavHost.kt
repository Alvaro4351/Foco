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

/**
 * Raíz de la interfaz: el NavHost con todas las pantallas.
 *
 * Redirección por sesión: esta función escucha authState y
 *  - si el usuario inicia sesión o crea la cuenta, va a la lista de tareas;
 *  - si cierra sesión (o la sesión caduca), vuelve al login.
 * En los dos casos se vacía la pila, para que "Atrás" no lleve a una
 * pantalla que ya no corresponde. Por eso las pantallas de login y ajustes
 * NO tienen que navegar después de entrar o salir: basta con llamar a
 * SessionManager.
 *
 * Las pantallas que aún no existen están como PlaceholderScreen
 * (ver PlaceholderScreens.kt). Al hacer cada una, se sustituye su línea aquí.
 */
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

    // Se decide una sola vez al abrir la app.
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
            LoginPlaceholder(
                onGoToRegister = { navController.navigate(Routes.REGISTER) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterPlaceholder(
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
