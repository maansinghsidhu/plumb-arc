package io.appfactory.plumbarc.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.appfactory.plumbarc.AppContainer
import io.appfactory.plumbarc.MainActivity
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.ui.PlumbArcDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jetpack Glance Home Screen Widget ('Saved Surface Angles & Pitch Reference').
 */
class PlumbArcGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val latest =
            withContext(Dispatchers.IO) {
                runCatching { AppContainer.getInstance(context).surfaceLogDao.getLatest() }.getOrNull()
            }

        val angleText =
            if (latest != null) {
                val unit = runCatching { SlopeUnit.valueOf(latest.unitName) }.getOrDefault(SlopeUnit.DEGREES)
                SlopeMathEngine.formatReading(latest.activeAngleDeg, unit)
            } else {
                "0.0°"
            }
        val pitchRef =
            if (latest != null) {
                SlopeMathEngine.formatReading(latest.activeAngleDeg, SlopeUnit.ROOF_PITCH)
            } else {
                "4:12 = 18.4°"
            }
        val labelText = latest?.title ?: context.getString(R.string.widget_no_logs)
        val headerText = context.getString(R.string.widget_header)
        val openLevelText = context.getString(R.string.widget_btn_open_level)
        val miterCalcText = context.getString(R.string.shortcut_miter_short)

        val levelIntent =
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_ROUTE, PlumbArcDestination.LEVEL.route)
            }
        val miterIntent =
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_ROUTE, PlumbArcDestination.CARPENTRY.route)
            }

        provideContent {
            GlanceWidgetBody(
                headerText = headerText,
                angleText = angleText,
                pitchRef = pitchRef,
                labelText = labelText,
                openLevelText = openLevelText,
                miterCalcText = miterCalcText,
                levelIntent = levelIntent,
                miterIntent = miterIntent,
            )
        }
    }
}

@Composable
private fun GlanceWidgetBody(
    headerText: String,
    angleText: String,
    pitchRef: String,
    labelText: String,
    openLevelText: String,
    miterCalcText: String,
    levelIntent: Intent,
    miterIntent: Intent,
) {
    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF101316))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = headerText,
            style =
            TextStyle(
                color = ColorProvider(Color(0xFF84CC16)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = "$angleText  ($pitchRef)",
            style =
            TextStyle(
                color = ColorProvider(Color(0xFFE8EDF2)),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text(
            text = labelText,
            style = TextStyle(color = ColorProvider(Color(0xFFA6B3C0)), fontSize = 12.sp),
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                GlanceModifier
                    .height(48.dp)
                    .background(Color(0xFF84CC16))
                    .padding(horizontal = 14.dp)
                    .clickable(actionStartActivity(levelIntent)),
            ) {
                Text(
                    text = openLevelText,
                    style =
                    TextStyle(
                        color = ColorProvider(Color(0xFF132200)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                GlanceModifier
                    .height(48.dp)
                    .background(Color(0xFF063B47))
                    .padding(horizontal = 14.dp)
                    .clickable(actionStartActivity(miterIntent)),
            ) {
                Text(
                    text = miterCalcText,
                    style =
                    TextStyle(
                        color = ColorProvider(Color(0xFFA5F3FC)),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

class PlumbArcGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlumbArcGlanceWidget()
}
