package io.appfactory.plumbarc

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.platform.AppLocaleManager
import io.appfactory.plumbarc.ui.AppRoot
import io.appfactory.plumbarc.ui.PlumbArcDestination

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ROUTE = "io.appfactory.plumbarc.EXTRA_ROUTE"
        const val EXTRA_UNIT = "io.appfactory.plumbarc.EXTRA_UNIT"
        private const val KEY_LAUNCH_ROUTE = "state_launch_route"
        private const val KEY_LAUNCH_UNIT = "state_launch_unit"
        private const val KEY_NAV_EVENT_TOKEN = "state_nav_event_token"
    }

    private var launchRoute by mutableStateOf(PlumbArcDestination.LEVEL.route)
    private var launchUnit by mutableStateOf<SlopeUnit?>(null)
    private var navEventToken by mutableLongStateOf(0L)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            parseIntent(intent)
        } else {
            launchRoute = savedInstanceState.getString(KEY_LAUNCH_ROUTE) ?: PlumbArcDestination.LEVEL.route
            launchUnit =
                savedInstanceState.getString(KEY_LAUNCH_UNIT)?.let { unitName ->
                    runCatching { SlopeUnit.valueOf(unitName) }.getOrNull()
                }
            navEventToken = savedInstanceState.getLong(KEY_NAV_EVENT_TOKEN, 0L)
        }
        setContent {
            AppRoot(
                initialRoute = launchRoute,
                initialUnit = launchUnit,
                navEventToken = navEventToken,
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAUNCH_ROUTE, launchRoute)
        outState.putString(KEY_LAUNCH_UNIT, launchUnit?.name)
        outState.putLong(KEY_NAV_EVENT_TOKEN, navEventToken)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        val routeExtra = intent?.getStringExtra(EXTRA_ROUTE)
        val dataHost = intent?.data?.host
        val resolvedRoute =
            when (routeExtra ?: dataHost) {
                PlumbArcDestination.CARPENTRY.route -> PlumbArcDestination.CARPENTRY.route
                PlumbArcDestination.LOGBOOK.route -> PlumbArcDestination.LOGBOOK.route
                PlumbArcDestination.SETTINGS.route -> PlumbArcDestination.SETTINGS.route
                else -> PlumbArcDestination.LEVEL.route
            }
        launchRoute = resolvedRoute

        val unitParam = intent?.getStringExtra(EXTRA_UNIT) ?: intent?.data?.getQueryParameter("unit")
        launchUnit =
            when (unitParam?.lowercase()) {
                "pitch" -> SlopeUnit.ROOF_PITCH
                "percent" -> SlopeUnit.PERCENT_GRADE
                "mm" -> SlopeUnit.MM_PER_METER
                "degrees" -> SlopeUnit.DEGREES
                else -> null
            }
        navEventToken += 1L
    }
}
