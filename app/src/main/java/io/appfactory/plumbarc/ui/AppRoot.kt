package io.appfactory.plumbarc.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.plumbarc.AppContainer
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.ui.screens.CarpentryScreen
import io.appfactory.plumbarc.ui.screens.LevelScreen
import io.appfactory.plumbarc.ui.screens.LogbookScreen
import io.appfactory.plumbarc.ui.screens.SettingsScreen
import io.appfactory.plumbarc.ui.theme.PlumbArcTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    initialRoute: String = PlumbArcDestination.LEVEL.route,
    initialUnit: SlopeUnit? = null,
    viewModel: PlumbArcViewModel =
        viewModel(
            factory = PlumbArcViewModel.factory(AppContainer.getInstance(LocalContext.current)),
        ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialUnit) {
        if (initialUnit != null) {
            viewModel.onAction(PlumbArcAction.SelectUnit(initialUnit))
        }
    }
    LaunchedEffect(initialRoute) {
        if (initialRoute != PlumbArcDestination.LEVEL.route) {
            navController.navigate(initialRoute) { launchSingleTop = true }
        }
    }
    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.onAction(PlumbArcAction.ClearStatusMessage)
        }
    }

    val darkTheme =
        when (uiState.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    PlumbArcTheme(
        darkTheme = darkTheme,
        dynamicColor = uiState.preferences.dynamicColorEnabled,
    ) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: PlumbArcDestination.LEVEL.route

        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = { PlumbArcBottomBar(currentRoute = currentRoute, navController = navController) },
        ) { innerPadding ->
            PlumbArcNavHost(
                navController = navController,
                uiState = uiState,
                onAction = viewModel::onAction,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
            )
        }
    }
}

@Composable
private fun PlumbArcBottomBar(currentRoute: String, navController: NavHostController) {
    NavigationBar {
        PlumbArcDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = {
                    navController.navigate(dest.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(dest.navTag),
            )
        }
    }
}

@Composable
private fun PlumbArcNavHost(
    navController: NavHostController,
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = PlumbArcDestination.LEVEL.route,
        modifier = modifier,
    ) {
        composable(PlumbArcDestination.LEVEL.route) {
            LevelScreen(
                uiState = uiState,
                onAction = onAction,
                onNavigateToLogbook = {
                    navController.navigate(PlumbArcDestination.LOGBOOK.route) { launchSingleTop = true }
                },
            )
        }
        composable(PlumbArcDestination.CARPENTRY.route) {
            CarpentryScreen(uiState = uiState, onAction = onAction)
        }
        composable(PlumbArcDestination.LOGBOOK.route) {
            LogbookScreen(uiState = uiState, onAction = onAction)
        }
        composable(PlumbArcDestination.SETTINGS.route) {
            SettingsScreen(uiState = uiState, onAction = onAction)
        }
    }
}
