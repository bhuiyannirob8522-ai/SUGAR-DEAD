package com.example.update

import com.example.game.CandyColor
import com.example.game.GoalSpec
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import org.json.JSONArray
import org.json.JSONObject

data class LiveLevelsPayload(
    val version: String,
    val announcement: String?,
    val levels: List<LevelDefinition>,
)

object LiveContentValidator {
    private val GITHUB_REPO_REGEX = Regex("^[A-Za-z0-9_.-]{1,64}/[A-Za-z0-9_.-]{1,100}$")
    private val VERSION_PART_REGEX = Regex("\\d+")

    fun normalizeGithubRepo(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return trimmed
    }

    fun isValidGithubRepo(raw: String): Boolean {
        val normalized = normalizeGithubRepo(raw)
        if (!GITHUB_REPO_REGEX.matches(normalized)) return false
        val parts = normalized.split('/')
        if (parts.size != 2) return false
        return parts.none { it == "." || it == ".." || it.contains("..") }
    }

    fun isSafeDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val withoutScheme = trimmed.substringAfter("://")
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore(':').lowercase()
        return host == "github.com" ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    /**
     * Returns > 0 if [remote] is newer than [local], 0 if equal, < 0 if older.
     */
    fun compareVersions(remote: String, local: String): Int {
        val rParts = VERSION_PART_REGEX.findAll(remote).mapNotNull { it.value.toIntOrNull() }.toList()
        val lParts = VERSION_PART_REGEX.findAll(local).mapNotNull { it.value.toIntOrNull() }.toList()
        if (rParts.isEmpty() || lParts.isEmpty()) return 0
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    fun parseLiveLevelsJson(rawJson: String): LiveLevelsPayload? {
        if (rawJson.isBlank() || rawJson.length > 262_144) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val version = root.optString("version", "1.0").trim().take(32)
            val announcementRaw = root.optString("announcement", "").trim().take(120)
            val announcement = announcementRaw.ifBlank { null }

            val levelsArr = root.optJSONArray("levels") ?: JSONArray()
            val parsed = mutableListOf<LevelDefinition>()

            for (i in 0 until minOf(levelsArr.length(), 100)) {
                val obj = levelsArr.optJSONObject(i) ?: continue
                val level = parseSingleLevel(obj) ?: continue
                parsed.add(level)
            }
            if (parsed.isEmpty() && announcement == null) return null
            LiveLevelsPayload(
                version = version.ifBlank { "1.0" },
                announcement = announcement,
                levels = parsed,
            )
        }.getOrNull()
    }

    private fun parseSingleLevel(obj: JSONObject): LevelDefinition? {
        val number = obj.optInt("number", -1)
        if (number !in 1..200) return null

        val title = obj.optString("title", "Level $number").trim().take(32).ifBlank { "Level $number" }
        val size = obj.optInt("size", 8)
        if (size !in 6..9) return null

        val moves = obj.optInt("moves", 20)
        if (moves !in 5..99) return null

        val colorCount = obj.optInt("colors", 5)
        if (colorCount !in 3..CandyColor.entries.size) return null

        val starsArr = obj.optJSONArray("starScores")
        val s1 = starsArr?.optInt(0, 1500)?.coerceIn(200, 100_000) ?: 1500
        val s2 = starsArr?.optInt(1, 3000)?.coerceIn(s1 + 100, 150_000) ?: (s1 * 2)
        val s3 = starsArr?.optInt(2, 4500)?.coerceIn(s2 + 100, 200_000) ?: (s1 * 3)

        val jellyMap = mutableMapOf<GridPos, Int>()
        val jellyRows = obj.optJSONArray("jelly")
        if (jellyRows != null) {
            for (r in 0 until minOf(jellyRows.length(), size)) {
                val line = jellyRows.optString(r, "")
                for (c in 0 until minOf(line.length, size)) {
                    val depth = when (line[c]) {
                        '1' -> 1
                        '2' -> 2
                        else -> 0
                    }
                    if (depth > 0) jellyMap[GridPos(r, c)] = depth
                }
            }
        }

        val goals = mutableListOf<GoalSpec>()
        val goalsArr = obj.optJSONArray("goals")
        if (goalsArr != null) {
            for (j in 0 until minOf(goalsArr.length(), 4)) {
                val g = goalsArr.optJSONObject(j) ?: continue
                when (g.optString("type").uppercase()) {
                    "SCORE" -> {
                        val target = g.optInt("target", s1).coerceIn(100, 200_000)
                        goals.add(GoalSpec.Score(target))
                    }
                    "COLLECT" -> {
                        val colorName = g.optString("color").uppercase()
                        val color = CandyColor.entries.firstOrNull { it.name == colorName } ?: continue
                        val target = g.optInt("target", 12).coerceIn(3, 120)
                        goals.add(GoalSpec.CollectCandy(color, target))
                    }
                    "JELLY" -> {
                        val totalJelly = jellyMap.values.sum()
                        if (totalJelly > 0) goals.add(GoalSpec.ClearJelly(totalJelly))
                    }
                }
            }
        }
        if (goals.isEmpty()) {
            val totalJelly = jellyMap.values.sum()
            if (totalJelly > 0) {
                goals.add(GoalSpec.ClearJelly(totalJelly))
            } else {
                goals.add(GoalSpec.Score(s1))
            }
        }

        val hasChest = obj.optBoolean("chest", number in LevelCatalog.milestoneLevels)
        return LevelDefinition(
            number = number,
            title = title,
            size = size,
            moves = moves,
            starScores = Triple(s1, s2, s3),
            colorCount = colorCount,
            jellyMap = jellyMap,
            goals = goals,
            hasMilestoneChest = hasChest,
        )
    }
}
