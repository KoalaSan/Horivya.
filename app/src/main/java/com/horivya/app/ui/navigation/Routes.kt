package com.horivya.app.ui.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation destinations. */
sealed interface Route {
    @Serializable data object Today : Route
    @Serializable data object Ai : Route
    @Serializable data object More : Route
    @Serializable data object TasksHome : Route
    @Serializable data class TaskList(val view: String, val listId: Long = 0) : Route
    @Serializable data class TaskEditor(val taskId: Long) : Route
    @Serializable data object Search : Route
    @Serializable data object Calendar : Route
    @Serializable data object ShoppingHome : Route
    @Serializable data class ShoppingList(val listId: Long) : Route
    @Serializable data object Routines : Route
    @Serializable data class RoutineDetail(val routineId: Long) : Route
    @Serializable data class RoutineEditor(val routineId: Long = 0) : Route
    @Serializable data object Settings : Route
    @Serializable data object AiSettings : Route
    @Serializable data object Availability : Route
    @Serializable data object Planning : Route
    @Serializable data object Backup : Route
    @Serializable data object Templates : Route
    @Serializable data object Insights : Route
    @Serializable data object Reports : Route
    @Serializable data class Focus(val taskId: Long = 0) : Route
    @Serializable data object About : Route
    @Serializable data object OneStep : Route
    @Serializable data object NightReview : Route
    @Serializable data object Tutorial : Route
}

/** Names of the smart views a [Route.TaskList] can show. */
object SmartViewKey {
    const val LIST = "list"
    const val INBOX = "inbox"
    const val TODAY = "today"
    const val TOMORROW = "tomorrow"
    const val THIS_WEEK = "this_week"
    const val UPCOMING = "upcoming"
    const val OVERDUE = "overdue"
    const val IMPORTANT = "important"
    const val NO_DATE = "no_date"
    const val COMPLETED = "completed"
    const val RECENT = "recent"
    const val PLANS = "plans"
    const val ALL = "all"
    const val TRASH = "trash"
    const val ARCHIVED = "archived"
    const val TAG_PREFIX = "tag:"
}

/** Navigation actions available to every screen, so screens never touch the NavController directly. */
interface AppNavigator {
    fun back()
    fun openTask(taskId: Long)
    /** Opens Horivya AI, optionally with the draft prefilled and/or voice input ready. */
    fun openAi(prefill: String? = null, voice: Boolean = false)
    fun openTaskList(view: String, listId: Long = 0)
    fun openSearch()
    fun openCalendar()
    fun openShoppingList(listId: Long)
    fun openShopping()
    fun openRoutine(routineId: Long)
    fun openRoutines()
    fun editRoutine(routineId: Long = 0)
    fun openSettings()
    fun openAiSettings()
    fun openAvailability()
    fun openPlanning()
    fun openBackup()
    fun openTemplates()
    fun openInsights()
    fun openReports()
    fun openFocus(taskId: Long = 0)
    fun openAbout()
    fun openOneStep()
    fun openNightReview()
    fun openTutorial()
    fun openToday()
    /** Opens the Quick Add sheet with optional defaults. */
    fun quickAdd(listId: Long? = null, dueToday: Boolean = false, dueDate: java.time.LocalDate? = null)
}
