package com.horivya.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.horivya.app.MainActivity
import com.horivya.app.ui.quickadd.QuickAddActivity

/** Explicit intents the widgets start. Each carries a distinct data URI so launchers never merge two of them. */
object WidgetIntents {
    private fun deepLink(context: Context, link: String): Intent =
        Intent(Intent.ACTION_VIEW, link.toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun today(context: Context) = deepLink(context, "horivya://today")
    fun calendar(context: Context) = deepLink(context, "horivya://calendar")
    fun task(context: Context, taskId: Long) = deepLink(context, "horivya://task/$taskId")
    fun shoppingHome(context: Context) = deepLink(context, "horivya://shopping")
    fun shoppingList(context: Context, listId: Long) = deepLink(context, "horivya://shopping/$listId")
    fun routines(context: Context) = deepLink(context, "horivya://routines")
    fun routine(context: Context, routineId: Long) = deepLink(context, "horivya://routine/$routineId")
    fun progress(context: Context) = deepLink(context, "horivya://progress")

    /**
     * Opens the Horivya AI chat. [prefill] only fills the draft for the user to review and send (the
     * "Organise it for me" request, already localised by the caller); [voice] opens the microphone, whose
     * result also lands in the draft. Nothing is sent from the widget.
     */
    fun ai(context: Context, prefill: String? = null, voice: Boolean = false): Intent {
        val uri = Uri.Builder().scheme("horivya").authority("ai").apply {
            if (!prefill.isNullOrBlank()) appendQueryParameter("prefill", prefill)
            if (voice) appendQueryParameter("voice", "1")
        }.build()
        return Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * Opens the Quick Add sheet. [source] makes the intent unique per widget instance, because PendingIntents that
     * differ only in extras would otherwise be shared between widgets with different defaults.
     */
    fun quickAdd(context: Context, listId: Long?, due: QuickAddDue, source: String): Intent =
        Intent(context, QuickAddActivity::class.java)
            .setAction(QuickAddActivity.ACTION_QUICK_ADD)
            .setData("horivya-widget://quickadd/$source/${listId ?: 0}/${due.key}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply {
                if (listId != null) putExtra(QuickAddActivity.EXTRA_LIST_ID, listId)
                due.extra?.let { putExtra(QuickAddActivity.EXTRA_DUE, it) }
            }

    /** Reopens a widget's configuration activity, e.g. after its list or routine was deleted. */
    fun configure(context: Context, activity: Class<*>, appWidgetId: Int): Intent =
        Intent(context, activity)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .setData("horivya-widget://configure/$appWidgetId".toUri())
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
