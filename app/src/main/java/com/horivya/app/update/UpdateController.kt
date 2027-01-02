package com.horivya.app.update

import com.horivya.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs update checks and holds the release currently offered to the user, so the automatic check on app start and
 * "Check now" in Settings open the same popup. One instance per process (see AppContainer).
 */
class UpdateController(
    private val settings: SettingsRepository,
    private val checker: UpdateChecker,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _offer = MutableStateFlow<ReleaseInfo?>(null)

    /** The release the popup should show, or null. */
    val offer: StateFlow<ReleaseInfo?> = _offer.asStateFlow()

    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    private val _manualChecking = MutableStateFlow(false)
    val manualChecking: StateFlow<Boolean> = _manualChecking.asStateFlow()
    private val _manualResult = MutableStateFlow<UpdateResult?>(null)
    val manualResult: StateFlow<UpdateResult?> = _manualResult.asStateFlow()

    private val mutex = Mutex()

    /** Process-local cooldown avoids repeated checks during rotations or installer activity. */
    private var lastAutoCheckAt: Long? = null

    /**
     * Checks on opening/returning to the app (at most once per 15 minutes within a process), if the user turned automatic checks on.
     * Shows the popup only for a newer version the user has not skipped. Failures are silent.
     */
    fun checkAutomaticallyIfDue() {
        scope.launch {
            // The automatic check must never crash the app, whatever goes wrong inside it.
            try {
                val s = settings.current()
                val due = mutex.withLock {
                    val due = _offer.value == null && !_manualChecking.value && UpdatePolicy.isCheckDue(s.updateCheck) &&
                        (lastAutoCheckAt?.let { now() - it >= 15 * 60 * 1000L } ?: true)
                    if (due) lastAutoCheckAt = now()
                    due
                }
                if (!due) return@launch
                val result = run()
                UpdatePolicy.promptFor(result, settings.current().skippedUpdateCode)?.let { _offer.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Silent: the next app start tries again.
            }
        }
    }

    /** "Check now": always asks, and offers a newer version even if it was skipped before. */
    suspend fun checkNow(): UpdateResult {
        _manualResult.value = null
        _manualChecking.value = true
        try {
            val result = run()
            if (result is UpdateResult.Available) _offer.value = result.info
            else _manualResult.value = result
            return result
        } finally {
            _manualChecking.value = false
        }
    }

    fun dismissManualResult() { _manualResult.value = null }
    /** "Later": hide the popup; it may come back the next time the app opens. */
    fun dismiss() {
        _offer.value = null
    }

    /** "Skip this version": hide the popup and do not offer this version (or older ones) automatically again. */
    fun skip(info: ReleaseInfo) {
        _offer.value = null
        scope.launch { settings.setSkippedUpdateCode(info.versionCode) }
    }

    private suspend fun run(): UpdateResult = mutex.withLock {
        _checking.value = true
        try {
            checker.check().also { result ->
                // Remember when GitHub last answered. With no connection at all the next app start tries again.
                if (result !is UpdateResult.Failed || result.reachedServer) settings.setLastUpdateCheckAt(now())
            }
        } finally {
            _checking.value = false
        }
    }
}
