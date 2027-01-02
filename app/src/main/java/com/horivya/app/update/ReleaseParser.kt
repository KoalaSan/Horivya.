package com.horivya.app.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/** A published, stable Horivya release as offered to the user. */
data class ReleaseInfo(
    /**
     * The name shown to the user, e.g. "1.0.0". Taken from the release title when it is
     * exactly "Horivya X.Y.Z" (docs/RELEASING.md: since 1.0.0 the tag encodes the
     * versionCode, v1.0.100-alpha, while the title carries the display version);
     * otherwise the tag without its leading "v", as before.
     */
    val versionName: String,
    /** The tag's last number, which is the APK's versionCode (docs/RELEASING.md). */
    val versionCode: Int,
    /** Short plain-text release notes, possibly empty. */
    val notes: String,
    /** What "Download" opens: the APK file when the release has one, otherwise the release page. */
    val downloadUrl: String,
    /** The release page on GitHub. */
    val pageUrl: String,
    /** Optional HTTPS link to the released APK's SHA-256 checksum. */
    val checksumUrl: String? = null,
    val sizeBytes: Long? = null,
)

/** What the "latest release" response contains, before comparing it with the installed version. */
sealed interface ParsedRelease {
    data class Stable(val info: ReleaseInfo) : ParsedRelease

    /** A draft or pre-release: never offered. */
    data object NotStable : ParsedRelease

    /** The response or its tag is not something Horivya understands. */
    data class Malformed(val reason: String) : ParsedRelease
}

/**
 * Reads GitHub's "get the latest release" JSON (https://docs.github.com/rest/releases/releases#get-the-latest-release).
 * Pure and lenient: unknown fields are ignored, wrong types count as missing, and nothing here throws.
 */
object ReleaseParser {
    /** Keep complete notes within the already bounded response, rather than truncating the panel. */
    const val NOTES_MAX_CHARS = UpdateChecker.MAX_RESPONSE_BYTES

    /** Android's practical versionCode ceiling, as in app/build.gradle.kts. */
    private const val MAX_VERSION_CODE = 2_100_000_000L

    /** Release tags: v + MAJOR.MINOR.versionCode, e.g. v1.0.42 or v1.0.100-alpha. */
    private val TAG = Regex("""v?(\d{1,9})\.(\d{1,9})\.(\d{1,10})""")

    /** Release titles carrying the display version: "Horivya 1.0.0" (an "-alpha" tail is dropped). */
    private val TITLE = Regex("""Horivya (\d{1,9}\.\d{1,9}\.\d{1,9})(?:-alpha)?""")

    private val json = Json { ignoreUnknownKeys = true }

    /** The versionCode encoded in [tag], or null when the tag does not look like v1.0.42. */
    fun versionCodeOf(tag: String, allowAlpha: Boolean = false): Int? {
        val normalized = tag.trim().let { if (allowAlpha && it.endsWith("-alpha")) it.removeSuffix("-alpha") else it }
        val match = TAG.matchEntire(normalized) ?: return null
        return match.groupValues[3].toLongOrNull()?.takeIf { it in 1..MAX_VERSION_CODE }?.toInt()
    }

    fun parse(body: String, allowAlpha: Boolean = false): ParsedRelease {
        val root = runCatching { json.parseToJsonElement(body) }.getOrNull() as? JsonObject
            ?: return ParsedRelease.Malformed("response is not a JSON object")
        if (root.flag("draft") || (root.flag("prerelease") && !allowAlpha)) return ParsedRelease.NotStable
        val tag = root.text("tag_name")?.trim() ?: return ParsedRelease.Malformed("release has no tag")
        if (root.flag("prerelease") && !tag.endsWith("-alpha")) return ParsedRelease.NotStable
        val code = versionCodeOf(tag, allowAlpha) ?: return ParsedRelease.Malformed("unrecognised tag '${tag.take(40)}'")
        val page = root.text("html_url")?.takeIf { it == "https://github.com/KoalaSan/Horivya./releases/tag/$tag" }
        val assets = (root["assets"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val apkAsset = assets.firstOrNull { asset ->
            asset.text("name")?.endsWith(".apk", ignoreCase = true) == true &&
                asset.text("browser_download_url")?.let { trustedAsset(it, tag, asset.text("name")) } == true
        }
        val apk = apkAsset?.text("browser_download_url")
        val checksum = assets.firstOrNull { asset ->
            apk != null && asset.text("browser_download_url") == "$apk.sha256" &&
                trustedAsset("$apk.sha256", tag, asset.text("name"))
        }?.text("browser_download_url")
        val size = (apkAsset?.get("size") as? JsonPrimitive)?.longOrNull?.takeIf { it > 0L }
        val download = apk ?: page ?: return ParsedRelease.Malformed("release has no download link")
        return ParsedRelease.Stable(
            ReleaseInfo(
                versionName = displayName(root.text("name")) ?: tag.removePrefix("v"),
                versionCode = code,
                notes = plainNotes(root.text("body")),
                downloadUrl = download,
                pageUrl = page ?: download,
                checksumUrl = checksum,
                sizeBytes = size,
            ),
        )
    }

    /** "1.0.0" from a release title of exactly "Horivya 1.0.0", or null to fall back to the tag. */
    fun displayName(releaseName: String?): String? =
        releaseName?.trim()?.let { TITLE.matchEntire(it)?.groupValues?.get(1) }

    /**
     * Turns Markdown release notes into short plain text: headings, emphasis, code marks, links and HTML tags are
     * reduced to their text, list items get a bullet, and the result is cut at a word boundary near [max] characters.
     */
    fun plainNotes(markdown: String?, max: Int = NOTES_MAX_CHARS): String {
        if (markdown.isNullOrBlank()) return ""
        val text = markdown.replace("\r\n", "\n").replace('\r', '\n')
            .lineSequence()
            .map { line ->
                line.trimEnd()
                    .replace(Regex("""^\s{0,3}#{1,6}\s*"""), "")
                    .replace(Regex("""^(\s*)[-*+]\s+"""), "$1• ")
                    .replace(Regex("""!?\[([^\]]*)]\([^)]*\)"""), "$1")
                    .replace(Regex("""<[^>]+>"""), "")
                    .replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
            }
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        if (text.length <= max) return text
        val cut = text.take(max)
        val boundary = cut.lastIndexOfAny(charArrayOf(' ', '\n'))
        return (if (boundary > max / 2) cut.take(boundary) else cut).trimEnd() + "…"
    }

    private fun trustedAsset(url: String, tag: String, name: String?): Boolean =
        name != null && Regex("[A-Za-z0-9._-]+\\.apk(?:\\.sha256)?").matches(name) &&
            url == "https://github.com/KoalaSan/Horivya./releases/download/$tag/$name"

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject.flag(key: String): Boolean = (this[key] as? JsonPrimitive)?.booleanOrNull == true
}
