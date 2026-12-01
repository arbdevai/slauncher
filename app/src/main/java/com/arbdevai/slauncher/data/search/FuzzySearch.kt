package com.arbdevai.slauncher.data.search

import com.arbdevai.slauncher.data.model.AppInfo
import java.text.Collator

object FuzzySearch {

    private val labelCollator: Collator = Collator.getInstance()

    fun fuzzyScore(query: String, label: String): Int {
        val queryLower = query.lowercase()
        val labelLower = label.lowercase()
        if (queryLower.isEmpty()) return 0
        if (queryLower.length > labelLower.length) return 0

        var score = 0
        var labelIndex = 0
        var previousMatchIndex = -2
        var firstMatchIndex = -1
        var lastMatchIndex = -1

        for (queryChar in queryLower) {
            var foundIndex = -1
            while (labelIndex < labelLower.length) {
                if (labelLower[labelIndex] == queryChar) {
                    foundIndex = labelIndex
                    break
                }
                labelIndex++
            }
            if (foundIndex == -1) return 0

            if (firstMatchIndex == -1) firstMatchIndex = foundIndex
            lastMatchIndex = foundIndex

            score += 10
            if (foundIndex == 0) {
                score += 50
            } else if (isWordSeparator(labelLower[foundIndex - 1])) {
                score += 30
            }
            if (foundIndex == previousMatchIndex + 1) {
                score += 15
            }
            previousMatchIndex = foundIndex
            labelIndex = foundIndex + 1
        }

        val span = lastMatchIndex - firstMatchIndex + 1
        if (span > 0) {
            score += (queryLower.length * 20) / span
        }
        score += maxOf(0, 20 - labelLower.length)
        return score
    }

    fun rankApps(apps: List<AppInfo>, query: String): List<AppInfo> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return apps.sortedWith { first, second ->
                labelCollator.compare(first.label, second.label)
            }
        }
        return apps
            .mapNotNull { app ->
                val score = fuzzyScore(trimmed, app.label)
                if (score > 0) app to score else null
            }
            .sortedWith { first, second ->
                val byScore = second.second.compareTo(first.second)
                if (byScore != 0) byScore
                else labelCollator.compare(first.first.label, second.first.label)
            }
            .map { it.first }
    }

    private fun isWordSeparator(char: Char): Boolean {
        return char == ' ' || char == '-' || char == '_' || char == '.' || char == '/'
    }
}
