package com.pamn.foco.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.pamn.foco.data.settings.SettingsRepository
import com.pamn.foco.di.appContainer
import com.pamn.foco.ui.screens.campus.CampusScreen
import com.pamn.foco.ui.screens.focus.ActiveFocusBanner
import com.pamn.foco.ui.screens.focus.FocusScreen
import com.pamn.foco.ui.screens.login.LoginScreen
import com.pamn.foco.ui.screens.login.RegisterScreen
import com.pamn.foco.ui.screens.settings.SettingsScreen
import com.pamn.foco.ui.screens.taskdetail.TaskDetailScreen
import com.pamn.foco.ui.screens.taskedit.TaskEditScreen
import com.pamn.foco.ui.screens.tasklist.TaskListScreen

// Todas las pantallas de la app.
// Este NavHost también vigila la sesión: si alguien entra va a la lista y si sale vuelve al login,
// vaciando la pila para que "Atrás" no lleve a donde no toca. Por eso Login y Ajustes no navegan solos.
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
        // ---------- Sin sesión ----------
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
        composable(Routes.TASKS) {
            AskNotificationPermissionOnce(container.settingsRepository)
            TaskListScreen(
                onNewTask = { navController.navigate(Routes.taskEdit()) },
                onOpenTask = { id -> navController.navigate(Routes.taskDetail(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenCampus = { navController.navigate(Routes.CAMPUS) },
                banner = { ActiveFocusBanner(onContinue = { id -> navController.navigate(Routes.focus(id)) }) },
            )
        }

        // También se llega desde la notificación de recordatorio (deep link).
        // Navigation crea la pila Lista -> Detalle, así que "Atrás" vuelve a la lista.
        composable(
            route = Routes.TASK_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = Routes.TASK_DETAIL_DEEP_LINK }),
        ) {
            TaskDetailScreen(
                onEdit = { id -> navController.navigate(Routes.taskEdit(id)) },
                onBack = { navController.popBackStack() },
                onStartFocus = { id -> navController.navigate(Routes.focus(id)) },
            )
        }

        composable(
            route = Routes.TASK_EDIT,
            arguments = listOf(
                navArgument(Routes.ARG_TASK_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            TaskEditScreen(
                onDone = { navController.popBackStack() },
            )
        }

        // Modo foco a pantalla completa. También se abre desde los avisos "Retoma: …"
        composable(
            route = Routes.FOCUS,
            arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = Routes.FOCUS_DEEP_LINK }),
        ) {
            val context = LocalContext.current
            FocusScreen(
                onClose = { message ->
                    message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                    navController.popBackStack()
                },
                onOpenFocus = { route ->
                    navController.navigate(route) { popUpTo(Routes.FOCUS) { inclusive = true } }
                },
            )
        }

        // Importar entregas del Campus Virtual (automatización con n8n)
        composable(Routes.CAMPUS) {
            CampusScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}

// La primera vez que se entra a la lista en Android 13+ pedimos el permiso de notificaciones.
// Si lo deniega apagamos el ajuste; luego puede volver a activarlo desde Ajustes.
@Composable
private fun AskNotificationPermissionOnce(settings: SettingsRepository) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) settings.setNotificationsEnabled(false)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted && settings.notificationsEnabled.value && !settings.notificationPromptShown) {
            settings.markNotificationPromptShown()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
