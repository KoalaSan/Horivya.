package com.horivya.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.horivya.app.R
import com.horivya.app.ui.common.localizedContext

/**
 * Points and progress from the real local ledger: points today, the weekly goal with its bar, the current
 * streak of days with points and the all-time total. The whole widget opens Progress.
 */
class PointsWidget : HorivyaWidget<PointsModel>(ExtraWidgetKind.POINTS) {
    override suspend fun load(context: Context, appWidgetId: Int): PointsModel = WidgetData.points(context)

    @Composable
    override fun Content(data: PointsModel, appWidgetId: Int) = PointsContent(data)
}

class PointsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PointsWidget()
}

@Composable
private fun PointsContent(model: PointsModel) {
    val context = localizedContext(LocalContext.current)
    val colors = GlanceTheme.colors
    val size = LocalSize.current
    val regular = size.height >= 160.dp
    val open = actionStartActivity(WidgetIntents.progress(context))

    val todayLabel = context.resources.getQuantityString(R.plurals.widget_points_today, model.todayPoints)
    val weekLabel = context.getString(R.string.gamification_week_goal_progress, model.weekPoints, model.weeklyGoal)
    val streakLabel = if (model.streakDays > 0) {
        context.resources.getQuantityString(R.plurals.widget_points_streak, model.streakDays, model.streakDays)
    } else {
        context.getString(R.string.widget_points_no_streak)
    }
    val totalLabel = context.resources.getQuantityString(R.plurals.widget_points_total, model.totalPoints, model.totalPoints)
    val summary = context.getString(
        R.string.widget_points_open_description,
        "${model.todayPoints} $todayLabel",
        weekLabel,
        streakLabel,
    )

    WidgetRoot(
        modifier = GlanceModifier.clickable(open).semantics { contentDescription = summary },
        padding = if (regular) 14.dp else 12.dp,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = GlanceModifier.size(32.dp)
                    .shapeBackground(R.drawable.widget_shape_circle, colors.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.widget_ic_star),
                    contentDescription = null,
                    modifier = GlanceModifier.size(18.dp),
                    colorFilter = ColorFilter.tint(colors.onTertiaryContainer),
                )
            }
            Spacer(GlanceModifier.width(8.dp))
            Text(
                context.getString(R.string.widget_points_title),
                style = WidgetTextStyles.title(),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            // Streak pill: warm tertiary when there is a streak to keep, quiet otherwise.
            Box(
                modifier = GlanceModifier
                    .shapeBackground(
                        R.drawable.widget_shape_pill,
                        if (model.streakDays > 0) colors.tertiaryContainer else colors.surfaceVariant,
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    streakLabel,
                    style = TextStyle(
                        color = if (model.streakDays > 0) colors.onTertiaryContainer else colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.height(if (regular) 10.dp else 6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(model.todayPoints.toString(), style = WidgetTextStyles.bigNumber(), maxLines = 1)
            Spacer(GlanceModifier.width(8.dp))
            Column {
                Text(todayLabel, style = WidgetTextStyles.meta(), maxLines = 1)
                if (regular) Text(totalLabel, style = WidgetTextStyles.meta(), maxLines = 1)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                context.getString(R.string.widget_points_week_goal),
                style = WidgetTextStyles.label(),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(weekLabel, style = WidgetTextStyles.meta(), maxLines = 1)
        }
        Spacer(GlanceModifier.height(5.dp))
        ProgressBar(model.weekProgress, GlanceModifier.fillMaxWidth())
        when {
            model.isEmpty -> {
                Spacer(GlanceModifier.height(6.dp))
                Text(context.getString(R.string.widget_points_empty), style = WidgetTextStyles.meta(), maxLines = 2)
            }
            model.goalReached -> {
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    context.getString(R.string.widget_points_goal_done),
                    style = WidgetTextStyles.label(),
                    maxLines = 1,
                )
            }
            !regular -> {
                Spacer(GlanceModifier.height(6.dp))
                Text(totalLabel, style = WidgetTextStyles.meta(), maxLines = 1)
            }
        }
    }
}
