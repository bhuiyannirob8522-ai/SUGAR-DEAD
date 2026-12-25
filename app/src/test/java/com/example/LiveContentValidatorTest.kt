package com.example

import com.example.game.LevelCatalog
import com.example.update.LiveContentValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveContentValidatorTest {

    @Test
    fun validatesGithubReposProperly() {
        assertTrue(LiveContentValidator.isValidGithubRepo("nirob/sugar-pop"))
        assertTrue(LiveContentValidator.isValidGithubRepo("https://github.com/nirob/sugar-pop.git"))
        assertEquals("nirob/sugar-pop", LiveContentValidator.normalizeGithubRepo("https://github.com/nirob/sugar-pop/"))

        assertFalse(LiveContentValidator.isValidGithubRepo("nirob"))
        assertFalse(LiveContentValidator.isValidGithubRepo("../etc/passwd"))
        assertFalse(LiveContentValidator.isValidGithubRepo("https://evil.com/foo/bar/baz"))
    }

    @Test
    fun validatesSafeDownloadUrls() {
        assertTrue(LiveContentValidator.isSafeDownloadUrl("https://github.com/nirob/sugar-pop/releases/download/v1.1/app.apk"))
        assertTrue(LiveContentValidator.isSafeDownloadUrl("https://objects.githubusercontent.com/some/asset.apk"))
        assertFalse(LiveContentValidator.isSafeDownloadUrl("http://github.com/nirob/sugar-pop/app.apk"))
        assertFalse(LiveContentValidator.isSafeDownloadUrl("javascript:alert(1)"))
        assertFalse(LiveContentValidator.isSafeDownloadUrl("https://evil.example.com/app.apk"))
    }

    @Test
    fun comparesSemanticVersionsAccurately() {
        assertTrue(LiveContentValidator.compareVersions("v1.1", "1.0") > 0)
        assertTrue(LiveContentValidator.compareVersions("v1.0.2", "1.0.1") > 0)
        assertTrue(LiveContentValidator.compareVersions("v2.0", "1.9.9") > 0)
        assertEquals(0, LiveContentValidator.compareVersions("v1.0.0", "1.0"))
        assertTrue(LiveContentValidator.compareVersions("1.0", "1.2") < 0)
    }

    @Test
    fun parsesValidLiveLevelsJsonAndMergesIntoCatalog() {
        val sample = """
            {
              "version": "1.2",
              "announcement": "New Weekend Event!",
              "levels": [
                {
                  "number": 21,
                  "title": "Bonus Berry Hill",
                  "size": 8,
                  "moves": 25,
                  "colors": 5,
                  "starScores": [4000, 6500, 9000],
                  "jelly": [
                    "........",
                    "..1111..",
                    "........",
                    "........",
                    "........",
                    "........",
                    "........",
                    "........"
                  ],
                  "goals": [{ "type": "JELLY" }]
                }
              ]
            }
        """.trimIndent()

        val parsed = LiveContentValidator.parseLiveLevelsJson(sample)
        assertNotNull(parsed)
        assertEquals("1.2", parsed!!.version)
        assertEquals("New Weekend Event!", parsed.announcement)
        assertEquals(1, parsed.levels.size)
        assertEquals(21, parsed.levels.first().number)

        LevelCatalog.applyLiveLevels(parsed.levels)
        assertEquals(21, LevelCatalog.allLevels.size)
        LevelCatalog.resetToBuiltIn()
        assertEquals(20, LevelCatalog.allLevels.size)
    }

    @Test
    fun rejectsMalformedLiveLevelsJson() {
        assertNull(LiveContentValidator.parseLiveLevelsJson("{bad json"))
        assertNull(LiveContentValidator.parseLiveLevelsJson("""{"version":"1.0","levels":[]}"""))
    }
}
