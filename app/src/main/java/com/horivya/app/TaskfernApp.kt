package com.horivya.app

import android.app.Application
import android.content.Context
import com.horivya.app.reminders.Notifications
import com.horivya.app.domain.LogicalDay
import com.horivya.app.ui.common.localizedContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class HorivyaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(localizedContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        com.horivya.app.report.CrashLog.install(this)
        container = AppContainer(this)
        Notifications.createChannels(this)
        // Read the day start before anything computes "today" (receivers and widgets may start the process).
        runBlocking { LogicalDay.startMinutes = container.settings.current().dayStartMinutes }
        container.followDayStart()
        // Startup housekeeping off the main thread: built-in templates once, alarms re-armed (cheap, and it repairs
        // anything lost to a force-stop), and the daily jobs enqueued.
        container.appScope.launch {
            val settings = container.settings.current()
            if (!settings.templatesSeeded) {
                container.templates.seedBuiltins()
                container.settings.setTemplatesSeeded(true)
            }
            container.reminders.rescheduleAll(catchUp = false)
            container.scheduleDailyWork()
            // Widgets redraw with the current day and theme; also starts the updater that follows theme changes.
            container.widgets.refreshAll()
        }
    }
}
