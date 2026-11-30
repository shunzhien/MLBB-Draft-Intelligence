package com.mlbb.draftassistant

import android.graphics.Rect
import java.util.Locale

data class DraftRosterSnapshot(
    val bansOwn: List<String>,
    val bansEnemy: List<String>,
    val picksOwn: List<String>,
    val picksEnemy: List<String>
) {
    fun unavailable(): Set<String> = (bansOwn + bansEnemy + picksOwn + picksEnemy).toSet()
    fun fingerprint(): String = listOf(bansOwn, bansEnemy, picksOwn, picksEnemy).joinToString("|") { it.joinToString(",") }
}

object DraftSessionTracker {
    private val bansOwn = linkedMapOf<Int, String>()
    private val bansEnemy = linkedMapOf<Int, String>()
    private val picksOwn = linkedMapOf<Int, String>()
    private val picksEnemy = linkedMapOf<Int, String>()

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

        mergeVision(vision.bansOwn, bansOwn)
        mergeVision(vision.bansEnemy, bansEnemy)
        mergeVision(vision.picksOwn, picksOwn)
        mergeVision(vision.picksEnemy, picksEnemy)

        if (phase == "FASE BAN") {
            captureOwnBanAnnouncements(rawText, heroNames)
        }

        if (phase == "LAWAN SEDANG PICK" || phase == "TIM KAMU SEDANG PICK") {
            captureSelectedHeroText(
                textLines,
                if (phase == "LAWAN SEDANG PICK") picksEnemy else picksOwn,
                screenWidth,
                screenHeight,
                heroNames
            )
        }

        return snapshot()
    }

    @Synchronized
    fun snapshot(): DraftRosterSnapshot = DraftRosterSnapshot(
        bansOwn.toSortedMap().values.toList(),
        bansEnemy.toSortedMap().values.toList(),
        picksOwn.toSortedMap().values.toList(),
        picksEnemy.toSortedMap().values.toList()
    )

    @Synchronized
    fun reset() {
        bansOwn.clear()
        bansEnemy.clear()
        picksOwn.clear()
        picksEnemy.clear()
    }

    private fun mergeVision(matches: List<HeroSlotMatch>, target: LinkedHashMap<Int, String>) {
        matches.sortedBy { it.distance }.forEach { match ->
            if (match.index in 1..5 && match.hero.isNotBlank() && match.distance <= 24) {
                target.putIfAbsent(match.index, match.hero)
            }
        }
    }

    private fun captureOwnBanAnnouncements(rawText: String, heroNames: List<String>) {
        val sortedNames = heroNames.sortedByDescending { it.length }
        for (line in rawText.lineSequence()) {
            val lower = line.lowercase(Locale.ROOT)
            val marker = lower.indexOf("ban ")
            if (marker < 0) continue
            val tail = line.substring(marker + 4).trim()
            val hero = sortedNames.firstOrNull { tail.startsWith(it, ignoreCase = true) } ?: continue
            if (hero !in bansOwn.values && hero !in bansEnemy.values) {
                val slot = (1..5).firstOrNull { it !in bansOwn } ?: continue
                bansOwn[slot] = hero
            }
        }
    }

    private fun captureSelectedHeroText(
        textLines: List<Pair<String, Rect>>,
        target: LinkedHashMap<Int, String>,
        screenWidth: Int,
        screenHeight: Int,
        heroNames: List<String>
    ) {
        val sortedNames = heroNames.sortedByDescending { it.length }
        for ((rawLine, bounds) in textLines) {
            val x = bounds.exactCenterX()
            val y = bounds.exactCenterY()
            // The selected hero name is rendered over the central hero preview.
            // Ignore player names, lane labels, the hero gallery, and the overlay edges.
            if (x < screenWidth * 0.30f || x > screenWidth * 0.72f) continue
            if (y < screenHeight * 0.40f || y > screenHeight * 0.82f) continue
            if (bounds.height() < screenHeight * 0.025f) continue
            val normalized = rawLine.lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9 ]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            val hero = sortedNames.firstOrNull { normalized == it.lowercase(Locale.ROOT) } ?: continue
            if (hero in target.values || hero in bansOwn.values || hero in bansEnemy.values) continue
            val slot = (1..5).firstOrNull { it !in target } ?: continue
            target[slot] = hero
        }
    }
}
