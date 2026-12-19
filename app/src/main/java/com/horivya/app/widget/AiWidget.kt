package com.horivya.app.widget

import android.content.Context
import android.os.Build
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
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.horivya.app.R
import com.horivya.app.ui.common.localizedContext

/**
 * Horivya AI on the home screen: ask, "Organise it for me" or dictate. Every button only opens the AI chat —
 * the organise request lands in the draft for the user to review and send, and voice fills the draft too;
 * nothing is ever sent from the widget. No data to load, so the theme is the only thing that redraws it.
 */
class AiWidget : HorivyaWidget<Unit>(ExtraWidgetKind.AI) {
    override suspend fun load(context: Context, appWidgetId: Int) = Unit

    @Composable
    override fun Content(data: Unit, appWidgetId: Int) = AiContent()
}

class AiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AiWidget()
}

@Composable
private fun AiContent() {
    val context = localizedContext(LocalContext.current)
    val colors = GlanceTheme.colors
    val size = LocalSize.current
    val regular = size.height >= 150.dp && size.width >= 200.dp

    val ask = actionStartActivity(WidgetIntents.ai(context))
    val organize = actionStartActivity(
        WidgetIntents.ai(context, prefill = context.getString(R.string.today_ai_organize_prompt)),
    )
    val voice = actionStartActivity(WidgetIntents.ai(context, voice = true))

    // The AI is the protagonist: a primary-container surface, like its medallion in the bottom bar.
    val base = GlanceModifier.fillMaxSize().appWidgetBackground()
    val root = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.background(colors.primaryContainer).cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        base.shapeBackground(R.drawable.widget_shape_root, colors.primaryContainer)
    }
    Column(modifier = root.padding(if (regular) 14.dp else 10.dp)) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Medallion(icon = R.drawable.widget_ic_sparkles, size = if (regular) 44.dp else 36.dp, background = colors.primary, tint = colors.onPrimary)
            Spacer(GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    context.getString(R.string.nav_ai),
                    style = TextStyle(color = colors.onPrimaryContainer, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (regular) {
                    Text(
                        context.getString(R.string.today_ai_subtitle),
                        style = TextStyle(color = colors.onPrimaryContainer, fontSize = 12.sp),
                        maxLines = 2,
                    )
                }
            }
            Spacer(GlanceModifier.width(8.dp))
            Medallion(
                icon = R.drawable.widget_ic_mic,
                size = if (regular) 48.dp else 44.dp,
                background = colors.surface,
                tint = colors.primary,
                action = voice,
                description = context.getString(R.string.widget_ai_voice_description),
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AiButton(
                text = context.getString(R.string.today_ai_ask),
                description = context.getString(R.string.widget_ai_ask_description),
                action = ask,
                background = colors.primary,
                content = colors.onPrimary,
                modifier = GlanceModifier.defaultWeight(),
                height = if (regular) 48.dp else 44.dp,
            )
            Spacer(GlanceModifier.width(8.dp))
            AiButton(
                text = context.getString(R.string.today_ai_organize),
                description = context.getString(R.string.widget_ai_organize_description),
                action = organize,
                background = colors.surface,
                content = colors.onSurface,
                modifier = GlanceModifier.defaultWeight(),
                height = if (regular) 48.dp else 44.dp,
            )
        }
    }
}

/** Round icon medallion; tappable with an accessible label when [action] is given (the microphone). */
@Composable
private fun Medallion(
    icon: Int,
    size: androidx.compose.ui.unit.Dp,
    background: ColorProvider,
    tint: ColorProvider,
    action: Action? = null,
    description: String? = null,
) {
    var modifier = GlanceModifier.size(size).shapeBackground(R.drawable.widget_shape_circle, background)
    if (action != null) modifier = modifier.clickable(action)
    if (description != null) modifier = modifier.semantics { contentDescription = description }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            modifier = GlanceModifier.size(size * 0.52f),
            colorFilter = ColorFilter.tint(tint),
        )
    }
}

@Composable
private fun AiButton(
    text: String,
    description: String,
    action: Action,
    background: ColorProvider,
    content: ColorProvider,
    modifier: GlanceModifier,
    height: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = modifier.height(height)
            .shapeBackground(R.drawable.widget_shape_pill, background)
            .padding(horizontal = 10.dp)
            .clickable(action)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = TextStyle(color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            maxLines = 1,
        )
    }
}
