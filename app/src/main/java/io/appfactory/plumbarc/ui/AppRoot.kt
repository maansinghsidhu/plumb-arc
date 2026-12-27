package io.appfactory.plumbarc.ui

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.plumbarc.AppContainer
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.data.export.SpecSheetExportResult
import io.appfactory.plumbarc.data.preferences.ThemeMode
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.ui.screens.AuthScreen
import io.appfactory.plumbarc.ui.screens.CarpentryScreen
import io.appfactory.plumbarc.ui.screens.LevelScreen
import io.appfactory.plumbarc.ui.screens.LogbookScreen
import io.appfactory.plumbarc.ui.screens.SettingsScreen
import io.appfactory.plumbarc.ui.screens.SubscriptionScreen
import io.appfactory.plumbarc.ui.theme.PlumbArcTheme
import android.graphics.Color as AndroidColor

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    initialRoute: String = PlumbArcDestination.LEVEL.route,
    initialUnit: SlopeUnit? = null,
    navEventToken: Long = 0L,
    viewModel: PlumbArcViewModel =
        viewModel(
            factory = PlumbArcViewModel.factory(AppContainer.getInstance(LocalContext.current)),
        ),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var handledNavToken by rememberSaveable { mutableLongStateOf(-1L) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val isGraphReady = backStackEntry != null
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.onAction(PlumbArcAction.SilentRefreshEntitlements)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val darkTheme =
        when (uiState.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    SyncSystemBarsWithTheme(context = context, darkTheme = darkTheme)

    PlumbArcTheme(
        darkTheme = darkTheme,
        dynamicColor = uiState.preferences.dynamicColorEnabled,
    ) {
        val currentRoute = backStackEntry?.destination?.route ?: PlumbArcDestination.LEVEL.route
        val showBottomBar =
            currentRoute != PlumbArcRoutes.AUTH && currentRoute != PlumbArcRoutes.SUBSCRIPTION

        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    PlumbArcBottomBar(currentRoute = currentRoute, navController = navController)
                }
            },
        ) { innerPadding ->
            PlumbArcNavHost(
                navController = navController,
                uiState = uiState,
                onAction = viewModel::onAction,
                modifier =
                if (showBottomBar) {
                    Modifier.fillMaxSize().padding(innerPadding)
                } else {
                    Modifier.fillMaxSize()
                },
            )
        }
    }

    AppRootEffects(
        context = context,
        initialRoute = initialRoute,
        initialUnit = initialUnit,
        navEventToken = navEventToken,
        handledNavToken = handledNavToken,
        isGraphReady = isGraphReady,
        onNavTokenHandled = { handledNavToken = it },
        uiState = uiState,
        navController = navController,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
    )
}

@Composable
private fun AppRootEffects(
    context: Context,
    initialRoute: String,
    initialUnit: SlopeUnit?,
    navEventToken: Long,
    handledNavToken: Long,
    isGraphReady: Boolean,
    onNavTokenHandled: (Long) -> Unit,
    uiState: PlumbArcUiState,
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    onAction: (PlumbArcAction) -> Unit,
) {
    LaunchedEffect(navEventToken, initialRoute, initialUnit, isGraphReady) {
        if (isGraphReady && navEventToken != handledNavToken) {
            onNavTokenHandled(navEventToken)
            if (initialUnit != null) {
                onAction(PlumbArcAction.SelectUnit(initialUnit))
            }
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != initialRoute) {
                navController.navigate(initialRoute) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
    LaunchedEffect(uiState.statusMessage, uiState.statusUiText, uiState.latestExportResult) {
        val message = uiState.statusUiText?.resolve(context) ?: uiState.statusMessage ?: return@LaunchedEffect
        val exportResult = uiState.latestExportResult
        val result =
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (exportResult != null) context.getString(R.string.action_share) else null,
                duration = SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed && exportResult != null) {
            shareExportedFile(context, exportResult)
        }
        onAction(PlumbArcAction.ClearStatusMessage)
        if (exportResult != null) {
            onAction(PlumbArcAction.ClearLatestExport)
        }
    }
}

@Composable
private fun SyncSystemBarsWithTheme(context: Context, darkTheme: Boolean) {
    DisposableEffect(context, darkTheme) {
        val activity = context as? ComponentActivity
        activity?.enableEdgeToEdge(
            statusBarStyle =
            SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ) { darkTheme },
            navigationBarStyle =
            SystemBarStyle.auto(
                AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF),
                AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b),
            ) { darkTheme },
        )
        onDispose {}
    }
}

private fun shareExportedFile(context: Context, exported: SpecSheetExportResult) {
    runCatching {
        val uri =
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                exported.file,
            )
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = exported.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(
            Intent.createChooser(
                shareIntent,
                context.getString(R.string.export_share_chooser_title, exported.file.name),
            ),
        )
    }
}

@Composable
private fun PlumbArcBottomBar(currentRoute: String, navController: NavHostController) {
    NavigationBar {
        PlumbArcDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = {
                    navController.navigate(dest.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(dest.icon, contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
            CarpentryScreen(
                uiState = uiState,
                onAction = onAction,
                onOpenPlans = { navController.navigate(PlumbArcRoutes.SUBSCRIPTION) { launchSingleTop = true } },
            )
        }
        composable(PlumbArcDestination.LOGBOOK.route) {
            LogbookScreen(
                uiState = uiState,
                onAction = onAction,
                onOpenPlans = { navController.navigate(PlumbArcRoutes.SUBSCRIPTION) { launchSingleTop = true } },
            )
        }
        composable(PlumbArcDestination.SETTINGS.route) {
            SettingsScreen(
                uiState = uiState,
                onAction = onAction,
                onNavigateToAuth = { navController.navigate(PlumbArcRoutes.AUTH) { launchSingleTop = true } },
                onNavigateToSubscription = {
                    navController.navigate(PlumbArcRoutes.SUBSCRIPTION) { launchSingleTop = true }
                },
            )
        }
        composable(PlumbArcRoutes.AUTH) {
            AuthScreen(
                uiState = uiState,
                onAction = onAction,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(PlumbArcRoutes.SUBSCRIPTION) {
            SubscriptionScreen(
                uiState = uiState,
                onAction = onAction,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
