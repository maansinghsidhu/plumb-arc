package io.appfactory.plumbarc.platform

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import io.appfactory.plumbarc.MainActivity
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.ui.PlumbArcDestination

/**
 * Quick Settings Tile ('Instant Bubble Level') for 1-tap instant leveling from anywhere.
 */
class InstantLevelTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = getString(R.string.tile_instant_level)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = getString(R.string.app_name)
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_ROUTE, PlumbArcDestination.LEVEL.route)
            }
        val wrapper =
            PendingIntentActivityWrapper(
                this,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT,
                false,
            )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }
}
