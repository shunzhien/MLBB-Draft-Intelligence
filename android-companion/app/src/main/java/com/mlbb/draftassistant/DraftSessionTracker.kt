package com.mlbb.draftassistant

import android.graphics.Rect
import java.util.Locale

data class DraftRosterSnapshot(
    val bansOwn: List<String>,
    val bansEnemy: List<String>,
    val picksOwn: List<String>,
    val picksEnemy: List<String>,
    val firstPickSide: String? = null
) {
    fun unavailable(): Set<String> = (bansOwn + bansEnemy + picksOwn + picksEnemy).toSet()
    fun fingerprint(): String = listOf(bansOwn, bansEnemy, picksOwn, picksEnemy).joinToString("|") { it.joinToString(",") } +
        "|first=" + (firstPickSide ?: "?")
}

object DraftSessionTracker {
    private data class PendingMatch(val hero: String, val hits: Int)

    private val bansOwn = linkedMapOf<Int, String>()
    private val bansEnemy = linkedMapOf<Int, String>()
    private val picksOwn = linkedMapOf<Int, String>()
    private val picksEnemy = linkedMapOf<Int, String>()
    private val pendingMatches = mutableMapOf<String, PendingMatch>()
    private var firstPickSide: String? = null

    @Synchronized
    fun update(
        rawText: String,
        phase: String,
        vision: DraftVisionSnapshot,
        textLines: List<Pair<String, Rect>>,
        screenWidth: Int,
        screenHeight: Int,
        heroNames: List<String>
    ): DraftRosterSnapshot {
        val lower = rawText.lowercase(Locale.ROOT)
        if (lower.contains("victory") || lower.contains("defeat") ||
            (phase == "LAYAR MLBB TERBACA" && lower.contains("mulai game"))) {
            reset()
        }

        captureFirstPickSide(rawText, textLines, screenWidth)

        // Do not commit a hero from one noisy frame. Require the same match
        // in the same slot on two consecutive analysed frames.
        mergeVision(vision.bansOwn, bansOwn, "ban-own", 23)
        mergeVision(vision.bansEnemy, bansEnemy, "ban-enemy", 23)
        mergeVision(vision.picksOwn, picksOwn, "pick-own", 20)
        mergeVision(vision.picksEnemy, picksEnemy, "pick-enemy", 20)

        if (phase == "FASE BAN") {
            captureOwnBanAnnouncements(rawText, heroNames)
        }

        // Central hero-preview text is intentionally not used as a roster source:
        // it can be a hover/preview and OCR phase errors can assign it to the wrong side.
        return snapshot()
    }

    @Synchronized
    fun snapshot(): DraftRosterSnapshot = DraftRosterSnapshot(
        bansOwn.toSortedMap().values.toList(),
        bansEnemy.toSortedMap().values.toList(),
        picksOwn.toSortedMap().values.toList(),
        picksEnemy.toSortedMap().values.toList(),
        firstPickSide
    )

    @Synchronized
    fun reset() {
        bansOwn.clear()
        bansEnemy.clear()
        picksOwn.clear()
        picksEnemy.clear()
        pendingMatches.clear()
        firstPickSide = null
    }

    private fun captureFirstPickSide(
        rawText: String,
        textLines: List<Pair<String, Rect>>,
        screenWidth: Int
    ) {
        val normalized = rawText.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        when {
            normalized.contains("tim kamu memilih pertama") ||
                normalized.contains("tim kamu pick pertama") ||
                normalized.contains("your team picks first") -> {
                firstPickSide = "TIM"
                return
            }
            normalized.contains("tim lawan memilih pertama") ||
                normalized.contains("tim lawan pick pertama") ||
                normalized.contains("opponent picks first") -> {
                firstPickSide = "LAWAN"
                return
            }
        }

        val marker = textLines.firstOrNull { (text, _) ->
            val token = text.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")
            token == "1st" || token == "first"
        }
        if (marker != null) {
            firstPickSide = if (marker.second.exactCenterX() < screenWidth / 2f) "TIM" else "LAWAN"
        }
    }

    private fun mergeVision(
        matches: List<HeroSlotMatch>,
        target: LinkedHashMap<Int, String>,
        keyPrefix: String,
        maxDistance: Int
    ) {
        val prefix = "$keyPrefix-"
        val seenSlots = matches.filter { it.index in 1..5 && it.distance <= maxDistance && it.margin >= 5 }
            .map { it.index }.toSet()
        pendingMatches.keys.filter { key ->
            val slot = key.removePrefix(prefix).toIntOrNull()
            key.startsWith(prefix) && (slot == null || slot !in seenSlots)
        }.forEach { pendingMatches.remove(it) }

        matches.sortedBy { it.distance }.forEach { match ->
            if (match.index !in 1..5 || match.hero.isBlank()) return@forEach
            if (match.distance > maxDistance || match.margin < 5) return@forEach
            if (target.containsKey(match.index)) {
                pendingMatches.remove("$keyPrefix-${match.index}")
                return@forEach
            }

            val alreadyUsed = bansOwn.values + bansEnemy.values + picksOwn.values + picksEnemy.values
            if (match.hero in alreadyUsed) {
                pendingMatches.remove("$keyPrefix-${match.index}")
                return@forEach
            }

            val key = "$keyPrefix-${match.index}"
            val previous = pendingMatches[key]
            val hits = if (previous?.hero == match.hero) previous.hits + 1 else 1
            pendingMatches[key] = PendingMatch(match.hero, hits)

            if (hits >= 2) {
                target[match.index] = match.hero
                pendingMatches.remove(key)
            }
        }
    }

    private fun captureOwnBanAnnouncements(rawText: String, heroNames: List<String>) {
        val sortedNames = heroNames.sortedByDescending { it.length }
        for (line in rawText.lineSequence()) {
            val match = Regex("\\bban\\s*(?:hero\\s*)?[:\\-]?\\s*(.+)", RegexOption.IGNORE_CASE)
                .find(line) ?: continue
            val tail = match.groupValues[1].trim()
            val hero = sortedNames.firstOrNull { tail.startsWith(it, ignoreCase = true) } ?: continue
            if (hero !in bansOwn.values && hero !in bansEnemy.values &&
                hero !in picksOwn.values && hero !in picksEnemy.values) {
                val slot = (1..5).firstOrNull { it !in bansOwn } ?: continue
                bansOwn[slot] = hero
            }
        }
    }
}
