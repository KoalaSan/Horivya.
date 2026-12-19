package com.horivya.app.update

/** Outcome of one update check. */
sealed interface UpdateResult {
    /** The newest stable release is not newer than this app. */
    data object UpToDate : UpdateResult

    data class Available(val info: ReleaseInfo) : UpdateResult

    /** GitHub answered 404: the repository has no published release yet. */
    data object NoReleaseYet : UpdateResult

    /**
     * The check did not work. [reachedServer] is true when GitHub answered (an error status or an unusable response)
     * and false when there was no connection at all.
     */
    data class Failed(val reason: String, val reachedServer: Boolean) : UpdateResult
}

/** Pure decisions of the update check, kept apart from the network and storage so they are easy to test. */
object UpdatePolicy {
    /** Background checks run about this often, so a new version is announced even while the app is closed. */
    const val BACKGROUND_CHECK_HOURS = 6L

    fun isNewer(releaseCode: Int, installedCode: Int): Boolean = releaseCode > installedCode

    /** Compares a parsed "latest release" with the installed version. */
    fun evaluate(parsed: ParsedRelease, installedCode: Int): UpdateResult = when (parsed) {
        is ParsedRelease.Stable ->
            if (isNewer(parsed.info.versionCode, installedCode)) UpdateResult.Available(parsed.info) else UpdateResult.UpToDate
        ParsedRelease.NotStable -> UpdateResult.UpToDate
        is ParsedRelease.Malformed -> UpdateResult.Failed(parsed.reason, reachedServer = true)
    }

    /**
     * Whether an automatic check should run now: whenever the app opens and on the background schedule, as long as
     * the user turned automatic checks on ([enabled] is null until they answer the one-time question).
     */
    fun isCheckDue(enabled: Boolean?): Boolean = enabled == true

    /** The release to show in the automatic popup, or null when there is none or the user skipped this version. */
    fun promptFor(result: UpdateResult, skippedCode: Int): ReleaseInfo? =
        (result as? UpdateResult.Available)?.info?.takeIf { it.versionCode > skippedCode }

    /**
     * The release a background check should announce with a notification: a newer version the user has neither
     * skipped nor already been notified about, so each version is announced once.
     */
    fun notifyFor(result: UpdateResult, skippedCode: Int, notifiedCode: Int): ReleaseInfo? =
        promptFor(result, skippedCode)?.takeIf { it.versionCode > notifiedCode }
}
