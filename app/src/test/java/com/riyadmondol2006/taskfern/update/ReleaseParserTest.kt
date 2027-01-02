package com.horivya.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseParserTest {
    @Test fun alphaIsOfferedOnlyWhenExplicitlyEnabled() {
        val body = release(tag = "v0.0.14-alpha", prerelease = true)
        assertEquals(ParsedRelease.NotStable, ReleaseParser.parse(body))
        val parsed = ReleaseParser.parse(body, allowAlpha = true) as ParsedRelease.Stable
        assertEquals(14, parsed.info.versionCode)
        assertEquals("0.0.14-alpha", parsed.info.versionName)
        assertNull(ReleaseParser.versionCodeOf("v0.0.14-alpha"))
    }
    private fun release(
        tag: String = "v1.0.42",
        name: String? = null,
        draft: Boolean = false,
        prerelease: Boolean = false,
        body: String? = "## Changes since v1.0.41\n\n- Streaks for routines\n- **Faster** widgets",
        assets: String = """
            [
              {"name": "Horivya-v1.0.42-release.apk.sha256", "browser_download_url": "https://github.com/KoalaSan/Horivya./releases/download/v1.0.42/Horivya-v1.0.42-release.apk.sha256"},
              {"name": "Horivya-v1.0.42-release.apk", "browser_download_url": "https://github.com/KoalaSan/Horivya./releases/download/v1.0.42/Horivya-v1.0.42-release.apk"}
            ]
        """,
    ) = """
        {
          "url": "https://api.github.com/repos/KoalaSan/Horivya./releases/1",
          "html_url": "https://github.com/KoalaSan/Horivya./releases/tag/$tag",
          "tag_name": "$tag",
          "name": "${name ?: "Horivya $tag"}",
          "draft": $draft,
          "prerelease": $prerelease,
          "body": ${body?.let { "\"" + it.replace("\n", "\\n") + "\"" } ?: "null"},
          "assets": ${assets.replace("/download/v1.0.42/", "/download/$tag/")},
          "author": {"login": "o", "id": 1}
        }
    """.trimIndent()

    private fun stable(json: String): ReleaseInfo {
        val parsed = ReleaseParser.parse(json)
        assertTrue("expected a stable release, got $parsed", parsed is ParsedRelease.Stable)
        return (parsed as ParsedRelease.Stable).info
    }

    @Test
    fun readsVersionNotesAndPrefersTheApkAsset() {
        val info = stable(release())
        assertEquals("1.0.42", info.versionName)
        assertEquals(42, info.versionCode)
        assertEquals("https://github.com/KoalaSan/Horivya./releases/download/v1.0.42/Horivya-v1.0.42-release.apk", info.downloadUrl)
        assertEquals("https://github.com/KoalaSan/Horivya./releases/download/v1.0.42/Horivya-v1.0.42-release.apk.sha256", info.checksumUrl)
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", info.pageUrl)
        assertEquals("Changes since v1.0.41\n\n• Streaks for routines\n• Faster widgets", info.notes)
    }

    @Test
    fun displayVersionComesFromTheReleaseTitleWhenItMatches() {
        // 1.0.0 scheme: the tag encodes versionCode 100, the title shows 1.0.0.
        val body = release(tag = "v1.0.100-alpha", name = "Horivya 1.0.0", prerelease = true)
        val parsed = ReleaseParser.parse(body, allowAlpha = true) as ParsedRelease.Stable
        assertEquals(100, parsed.info.versionCode)
        assertEquals("1.0.0", parsed.info.versionName)
        // A later release keeps its own display version, whatever the tag's code is.
        val later = ReleaseParser.parse(
            release(tag = "v1.0.101-alpha", name = "Horivya 1.0.1", prerelease = true),
            allowAlpha = true
        ) as ParsedRelease.Stable
        assertEquals(101, later.info.versionCode)
        assertEquals("1.0.1", later.info.versionName)
        assertEquals("1.0.0", ReleaseParser.displayName("  Horivya 1.0.0  "))
        assertEquals("1.0.0", ReleaseParser.displayName("Horivya 1.0.0-alpha"))
    }

    @Test
    fun titlesThatDoNotMatchFallBackToTheTag() {
        // Old-style titles ("Horivya v0.0.52-alpha"), anything else, or no title at all:
        // the tag without its "v" is shown, exactly as before 1.0.0.
        listOf("Horivya v1.0.100-alpha", "Horivya nightly", "Horivya 1.0", "Other 2.0.0", "", "1.0.0")
            .forEach { name ->
                val parsed = ReleaseParser.parse(
                    release(tag = "v1.0.100-alpha", name = name, prerelease = true),
                    allowAlpha = true
                ) as ParsedRelease.Stable
                assertEquals("name '$name'", "1.0.100-alpha", parsed.info.versionName)
                assertEquals(100, parsed.info.versionCode)
            }
        assertNull(ReleaseParser.displayName(null))
    }

    @Test
    fun withoutAnApkAssetDownloadOpensTheReleasePage() {
        val noApk = release(assets = """[{"name": "notes.txt", "browser_download_url": "https://github.com/KoalaSan/Horivya./notes.txt"}]""")
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", stable(noApk).downloadUrl)
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", stable(release(assets = "[]")).downloadUrl)
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", stable(release(assets = "null")).downloadUrl)
    }

    @Test
    fun anApkLinkThatIsNotHttpsIsIgnored() {
        val plain = release(assets = """[{"name": "a.apk", "browser_download_url": "http://example.com/a.apk"}]""")
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", stable(plain).downloadUrl)
    }

    @Test fun foreignHttpsAssetIsNeverOffered() {
        val foreign = release(assets = """[{"name":"a.apk","browser_download_url":"https://github.com/other/project/releases/download/v1.0.42/a.apk"}]""")
        assertEquals("https://github.com/KoalaSan/Horivya./releases/tag/v1.0.42", stable(foreign).downloadUrl)
    }

    @Test
    fun draftsAndPrereleasesAreNeverOffered() {
        assertEquals(ParsedRelease.NotStable, ReleaseParser.parse(release(draft = true)))
        assertEquals(ParsedRelease.NotStable, ReleaseParser.parse(release(prerelease = true)))
    }

    @Test
    fun badTagsAreMalformed() {
        listOf("nightly", "v1.0", "v1.0.x", "v1.0.42-beta", "1.0.0.7", "v1.0.0", "v1.0.99999999999", "").forEach { tag ->
            val parsed = ReleaseParser.parse(release(tag = tag))
            assertTrue("tag '$tag' gave $parsed", parsed is ParsedRelease.Malformed)
        }
    }

    @Test
    fun tagsWithAndWithoutTheVPrefixAreRead() {
        assertEquals(42, ReleaseParser.versionCodeOf("v1.0.42"))
        assertEquals(7, ReleaseParser.versionCodeOf("2.3.7"))
        assertEquals(2_100_000_000, ReleaseParser.versionCodeOf("v1.0.2100000000"))
        assertNull(ReleaseParser.versionCodeOf("v1.0.2100000001"))
        assertNull(ReleaseParser.versionCodeOf("V1.0.42"))
    }

    @Test
    fun brokenResponsesAreMalformedNotCrashes() {
        listOf("", "not json", "[]", "null", "{}", """{"tag_name": 42}""", """{"tag_name": "v1.0.5"}""").forEach { body ->
            val parsed = ReleaseParser.parse(body)
            assertTrue("'$body' gave $parsed", parsed is ParsedRelease.Malformed)
        }
    }

    @Test
    fun missingBodyGivesEmptyNotes() {
        assertEquals("", stable(release(body = null)).notes)
    }

    @Test
    fun longNotesAreCutAtAWordNearTheLimit() {
        val notes = ReleaseParser.plainNotes("word ".repeat(400), max = 600)
        assertTrue(notes.length <= 601)
        assertTrue(notes.endsWith("word…"))
    }

    @Test fun panelKeepsFullNotesAndAssetSizeForExactAlpha() {
        val notes = "Line ".repeat(240) + "FINAL"
        val body = release(tag = "v1.1.117-alpha", name = "Horivya 1.1.7", prerelease = true, body = notes,
            assets = """[
                {"name":"Horivya-v1.1.7.apk","size":1234567,"browser_download_url":"https://github.com/KoalaSan/Horivya./releases/download/v1.1.117-alpha/Horivya-v1.1.7.apk"},
                {"name":"other.apk.sha256","browser_download_url":"https://github.com/KoalaSan/Horivya./releases/download/v1.1.117-alpha/other.apk.sha256"},
                {"name":"Horivya-v1.1.7.apk.sha256","browser_download_url":"https://github.com/KoalaSan/Horivya./releases/download/v1.1.117-alpha/Horivya-v1.1.7.apk.sha256"}
            ]""")
        val info = (ReleaseParser.parse(body, allowAlpha = true) as ParsedRelease.Stable).info
        assertEquals(117, info.versionCode)
        assertEquals("1.1.7", info.versionName)
        assertEquals(1234567L, info.sizeBytes)
        assertEquals(notes, info.notes)
        assertEquals(info.downloadUrl + ".sha256", info.checksumUrl)
    }

    @Test
    fun markdownBecomesPlainText() {
        val md = "# Title\r\n\r\n\r\n\r\n* one [link](https://x.y)\n+ `two` <b>bold</b>\n![img](https://x.y/i.png)\n__three__"
        assertEquals("Title\n\n• one link\n• two bold\nimg\nthree", ReleaseParser.plainNotes(md))
    }
}
