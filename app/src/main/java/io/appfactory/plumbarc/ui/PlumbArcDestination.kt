package io.appfactory.plumbarc.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.plumbarc.R

enum class PlumbArcDestination(val route: String, val label: String, val icon: ImageVector, val navTag: String) {
    LEVEL("level", "Level", Icons.Default.Explore, "nav_level"),
    CARPENTRY("carpentry", "Carpentry", Icons.Default.Carpenter, "nav_carpentry"),
    LOGBOOK("logbook", "Logbook", Icons.Default.Book, "nav_logbook"),
    SETTINGS("settings", "Settings", Icons.Default.Settings, "nav_settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LEVEL -> R.string.nav_level
                CARPENTRY -> R.string.nav_carpentry
                LOGBOOK -> R.string.nav_logbook
                SETTINGS -> R.string.nav_settings
            }
}

object PlumbArcRoutes {
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
}
