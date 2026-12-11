package ai.dronaaim.mobile.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ai.dronaaim.mobile.ui.insurer.InsurerPickerScreen
import ai.dronaaim.mobile.ui.login.LoginScreen
import ai.dronaaim.mobile.ui.main.MainScreen
import ai.dronaaim.mobile.ui.start.StartDestination
import ai.dronaaim.mobile.ui.start.StartViewModel
import ai.dronaaim.mobile.ui.theme.Drona

private object Routes {
    const val LOGIN = "login"
    const val PICK_INSURER = "pick-insurer"
    const val MAIN = "main"
}

/** Login → insurer picker (after every login) → main. A warm session with a saved insurer opens main directly. */
@Composable
fun AppNavHost(start: StartViewModel = hiltViewModel()) {
    val destination by start.destination.collectAsStateWithLifecycle()
    if (destination == StartDestination.Checking) {
        Box(Modifier.fillMaxSize().background(Drona.Navy))
        return
    }
    val nav = rememberNavController()
    val startRoute = when (destination) {
        StartDestination.Login, StartDestination.Checking -> Routes.LOGIN
        StartDestination.PickInsurer -> Routes.PICK_INSURER
        StartDestination.Main -> Routes.MAIN
    }

    NavHost(navController = nav, startDestination = startRoute) {
        composable(Routes.LOGIN) {
            LoginScreen(onSignedIn = { nav.replaceAll(Routes.PICK_INSURER) })
        }
        composable(Routes.PICK_INSURER) {
            InsurerPickerScreen(
                onPicked = { nav.replaceAll(Routes.MAIN) },
                onSignedOut = { nav.replaceAll(Routes.LOGIN) },
            )
        }
        composable(Routes.MAIN) {
            MainScreen(onSignedOut = { nav.replaceAll(Routes.LOGIN) })
        }
    }
}

/** Go to [route] and clear the back stack, so Back doesn't return to login or the picker. */
private fun NavHostController.replaceAll(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
