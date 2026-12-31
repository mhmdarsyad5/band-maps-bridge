package com.bandmaps.bridge

data class ParsedNav(
    val arrow: String,
    val distance: String,
    val instruction: String,
    val formattedTitle: String,
    val formattedBody: String
)

object MapsNotificationParser {

    private val distanceRegex = Regex(
        """\b(\d+(?:[.,]\d+)?\s*(?:km|m|mi|ft|yd))\b""",
        RegexOption.IGNORE_CASE
    )

    private val nonNavKeywords = listOf(
        "offline", "rate ", "review", "ulasan", "nilai ", "download",
        "unduh", "update", "perbarui", "timeline", "linimasa", "promo",
        "explore", "jelajahi", "traffic nearby", "lalu lintas"
    )

    private val navKeywords = listOf(
        "belok", "turn", "lurus", "terus", "straight", "continue",
        "arah", "head", "keluar", "exit", "bundaran", "roundabout",
        "putar", "u-turn", "tetap", "keep", "ambil", "take",
        "gabung", "merge", "tiba", "arrived", "destination", "tujuan",
        "menuju", "toward", "onto", "ke jl", "di jl"
    )

    private val splitConnectors = listOf(" ke ", " menuju ", " onto ", " toward ")

    fun parse(
        title: String?,
        text: String?,
        bigText: String?,
        subText: String?
    ): ParsedNav? {
        val rawTitle = title?.trim().orEmpty()
        val rawText = (bigText ?: text)?.trim().orEmpty()
        val combined = "$rawTitle $rawText".trim()

        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        if (nonNavKeywords.any { lower.contains(it) }) return null

        val distanceMatch = distanceRegex.find(combined)
        val distance = distanceMatch?.groupValues?.get(1)?.trim().orEmpty()

        val hasNavKeyword = navKeywords.any { lower.contains(it) }
        if (!hasNavKeyword && distance.isEmpty()) return null

        val arrow = detectArrow(lower)
        val instruction = extractInstruction(rawTitle, rawText, distance)
        if (instruction.isBlank() && distance.isBlank()) return null

        val formattedTitle = if (distance.isNotEmpty()) "$arrow  $distance" else "$arrow Navigasi"
        val formattedBody = formatBodyForBand(instruction.ifBlank { combined }, subText)

        return ParsedNav(
            arrow = arrow,
            distance = distance,
            instruction = instruction,
            formattedTitle = formattedTitle,
            formattedBody = formattedBody
        )
    }

    private fun formatBodyForBand(instruction: String, subText: String?): String {
        val shortened = instruction
            .replace(Regex("""\bJalan\b""", RegexOption.IGNORE_CASE), "Jl.")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val mainLines = splitActionAndStreet(shortened)
        val eta = subText?.trim().orEmpty()

        return if (eta.isNotBlank() && !mainLines.contains(eta)) {
            "$mainLines\n$eta"
        } else {
            mainLines
        }.take(140)
    }

    private fun splitActionAndStreet(text: String): String {
        val lower = text.lowercase()
        for (connector in splitConnectors) {
            val idx = lower.indexOf(connector)
            if (idx > 0) {
                val action = text.substring(0, idx).trim()
                val street = text.substring(idx + connector.length).trim()
                if (action.isNotBlank() && street.isNotBlank()) {
                    return "$action\n$street"
                }
            }
        }
        return text
    }

    private fun detectArrow(lower: String): String {
        return when {
            lower.contains("tiba") || lower.contains("arrived") -> "★"
            lower.contains("putar balik") || lower.contains("u-turn") ||
                lower.contains("bundaran") || lower.contains("roundabout") -> "↺"
            lower.contains("tajam ke kanan") || lower.contains("sharp right") -> "↘"
            lower.contains("tajam ke kiri") || lower.contains("sharp left") -> "↙"
            lower.contains("sedikit ke kanan") || lower.contains("slight right") ||
                lower.contains("keep right") || lower.contains("tetap di kanan") -> "↗"
            lower.contains("sedikit ke kiri") || lower.contains("slight left") ||
                lower.contains("keep left") || lower.contains("tetap di kiri") -> "↖"
            lower.contains("kanan") || lower.contains("right") -> "→"
            lower.contains("kiri") || lower.contains("left") -> "←"
            else -> "↑"
        }
    }

    private fun extractInstruction(rawTitle: String, rawText: String, distance: String): String {
        val candidates = listOf(rawTitle, rawText)
            .map { part ->
                part.replace(distance, "")
                    .replace("•", " ")
                    .replace("·", " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim(' ', '-', '•', '·', ',')
            }
            .filter { it.isNotBlank() }

        return candidates.firstOrNull { cand ->
            navKeywords.any { cand.lowercase().contains(it) }
        } ?: candidates.firstOrNull().orEmpty()
    }
}
