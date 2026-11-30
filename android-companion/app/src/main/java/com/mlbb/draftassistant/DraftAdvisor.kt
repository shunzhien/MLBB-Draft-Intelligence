package com.mlbb.draftassistant

data class DraftAdvice(
    val phase: String,
    val ownBans: List<String>,
    val enemyBans: List<String>,
    val ownPicks: List<String>,
    val enemyPicks: List<String>,
    val recommendedBans: List<String>,
    val counterPicks: List<String>,
    val nextPicks: List<String>,
    val itemSuggestions: List<String>,
    val status: String,
    val firstPickSide: String? = null
)

object DraftAdvisor {
    private data class Hero(val name: String, val lane: String, val tags: Set<String>)
    private val heroes = listOf(
        Hero("Hirara", "Mid", setOf("magic", "burst", "control")),
        Hero("Belerick", "Roam", setOf("tank", "taunt", "anti-basic")),
        Hero("Obsidia", "Gold", setOf("marksman", "range", "late")),
        Hero("Sun", "EXP", setOf("fighter", "clone", "push")),
        Hero("Estes", "Roam", setOf("healer", "sustain")),
        Hero("Masha", "EXP", setOf("fighter", "dive", "anti-tank")),
        Hero("Argus", "EXP", setOf("fighter", "sustain", "dive")),
        Hero("Marcel", "Roam", setOf("tank", "control")),
        Hero("Diggie", "Roam", setOf("support", "anti-cc")),
        Hero("Khufra", "Roam", setOf("tank", "anti-dash", "engage")),
        Hero("Floryn", "Roam", setOf("healer", "support")),
        Hero("Minotaur", "Roam", setOf("tank", "heal", "engage")),
        Hero("Rafaela", "Roam", setOf("healer", "speed")),
        Hero("Valir", "Mid", setOf("mage", "anti-dive", "poke")),
        Hero("Bruno", "Gold", setOf("marksman", "burst", "crit")),
        Hero("Aldous", "EXP", setOf("fighter", "burst", "late")),
        Hero("Lolita", "Roam", setOf("tank", "anti-projectile")),
        Hero("Edith", "EXP", setOf("tank", "control", "hybrid")),
        Hero("Irithel", "Gold", setOf("marksman", "aoe", "mobility")),
        Hero("Hanabi", "Gold", setOf("marksman", "bounce", "shield")),
        Hero("Aulus", "Jungle", setOf("fighter", "late", "basic")),
        Hero("Carmilla", "Roam", setOf("tank", "teamfight", "control")),
        Hero("Zhask", "Mid", setOf("mage", "push", "zone")),
        Hero("Minsitthar", "EXP", setOf("fighter", "anti-dash", "control")),
        Hero("Xavier", "Mid", setOf("mage", "range", "poke")),
        Hero("Ling", "Jungle", setOf("assassin", "mobility", "burst")),
        Hero("Gord", "Mid", setOf("mage", "true-damage", "poke")),
        Hero("Benedetta", "EXP", setOf("fighter", "mobility", "dive")),
        Hero("Lunox", "Mid", setOf("mage", "anti-tank", "burst")),
        Hero("Cyclops", "Mid", setOf("mage", "sustain", "lock")),
        Hero("Fredrinn", "Jungle", setOf("tank", "sustain", "control")),
        Hero("Saber", "Jungle", setOf("assassin", "lock", "burst")),
        Hero("Silvanna", "EXP", setOf("fighter", "magic", "lock")),
        Hero("Barats", "Jungle", setOf("tank", "sustain", "control")),
        Hero("Gloo", "EXP", setOf("tank", "sustain", "split")),
        Hero("Hilda", "Roam", setOf("fighter", "early", "invade")),
        Hero("Kalea", "Roam", setOf("fighter", "heal", "engage")),
        Hero("Lukas", "EXP", setOf("fighter", "sustain", "burst")),
        Hero("Nolan", "Jungle", setOf("assassin", "burst", "mobility")),
        Hero("Guinevere", "EXP", setOf("fighter", "magic", "knockup")),
        Hero("Claude", "Gold", setOf("marksman", "mobility", "attack-speed")),
        Hero("Fanny", "Jungle", setOf("assassin", "mobility", "burst")),
        Hero("Aurora", "Mid", setOf("mage", "freeze", "burst")),
        Hero("Kaja", "Roam", setOf("support", "suppress", "pickoff")),
        Hero("Franco", "Roam", setOf("tank", "suppress", "pickoff")),
        Hero("Dyrroth", "EXP", setOf("fighter", "anti-tank", "burst")),
        Hero("Karrie", "Gold", setOf("marksman", "anti-tank", "true-damage")),
        Hero("Eudora", "Mid", setOf("mage", "burst", "lock")),
        Hero("Ixia", "Gold", setOf("marksman", "aoe", "range")),
        Hero("Beatrix", "Gold", setOf("marksman", "burst", "range")),
        Hero("Sora", "EXP", setOf("fighter", "mobility", "control")),
        Hero("Lesley", "Gold", setOf("marksman", "true-damage", "range")),
        Hero("Natalia", "Roam", setOf("assassin", "stealth", "pickoff")),
        Hero("X.Borg", "EXP", setOf("fighter", "true-damage", "sustain")),
        Hero("Natan", "Gold", setOf("marksman", "magic", "late")),
        Hero("Joy", "Jungle", setOf("assassin", "mobility", "magic")),
        Hero("Ruby", "EXP", setOf("fighter", "lifesteal", "control")),
        Hero("Baxia", "Jungle", setOf("tank", "anti-heal", "anti-sustain")),
        Hero("Faramis", "Mid", setOf("support", "teamfight", "revive")),
        Hero("Alice", "EXP", setOf("mage", "sustain", "late")),
        Hero("Phoveus", "EXP", setOf("fighter", "anti-dash", "control")),
        Hero("Esmeralda", "EXP", setOf("mage", "shield", "sustain")),
        Hero("Alpha", "EXP", setOf("fighter", "true-damage", "sustain")),
        Hero("Yve", "Mid", setOf("mage", "zone", "poke")),
        Hero("Layla", "Gold", setOf("marksman", "range", "late")),
        Hero("Leomord", "Jungle", setOf("fighter", "mobility", "dive")),
        Hero("Aamon", "Jungle", setOf("assassin", "stealth", "burst")),
        Hero("Atlas", "Roam", setOf("tank", "engage", "control"))
    )

    val heroNames: List<String> get() = heroes.map { it.name }

    private val counters = listOf(
        "Estes" to listOf("Ixia", "Beatrix", "Sora"),
        "Belerick" to listOf("Lesley", "Natalia", "X.Borg"),
        "Sun" to listOf("Natan", "Joy", "Ruby"),
        "Obsidia" to listOf("Baxia", "Estes", "Belerick"),
        "Gloo" to listOf("Faramis", "Natan", "Alice"),
        "Hirara" to listOf("Phoveus", "Saber", "Bruno"),
        "Saber" to listOf("Fredrinn", "Leomord", "Baxia"),
        "Hilda" to listOf("Aamon", "Esmeralda", "Alpha"),
        "Floryn" to listOf("Lolita", "Silvanna", "Yin"),
        "Rafaela" to listOf("Ixia", "Layla", "Silvanna"),
        "Nolan" to listOf("Saber", "Natalia", "Hilda"),
        "Minotaur" to listOf("Ixia", "Beatrix", "Yve"),
        "Fanny" to listOf("Khufra", "Kaja", "Franco", "Minsitthar"),
        "Ling" to listOf("Khufra", "Kaja", "Minsitthar"),
        "Claude" to listOf("Kaja", "Khufra", "Saber"),
        "Sun" to listOf("Belerick", "Carmilla", "Xavier"),
        "Estes" to listOf("Carmilla", "Baxia", "Valir"),
        "Belerick" to listOf("Valir", "Xavier", "Lunox"),
        "Fredrinn" to listOf("Karrie", "Lunox", "Dyrroth"),
        "Masha" to listOf("Karrie", "Valir", "Dyrroth"),
        "Argus" to listOf("Kaja", "Franco", "Valir"),
        "Hanabi" to listOf("Lolita", "Saber", "Ling"),
        "Obsidia" to listOf("Saber", "Ling", "Khufra"),
        "Hirara" to listOf("Saber", "Lolita", "Khufra"),
        "Guinevere" to listOf("Diggie", "Valir", "Kaja"),
        "Nolan" to listOf("Khufra", "Minsitthar", "Kaja"),
        "Aldous" to listOf("Kaja", "Franco", "Khufra"),
        "Bruno" to listOf("Lolita", "Saber", "Khufra")
    ).groupBy({ it.first }, { it.second }).mapValues { (_, lists) -> lists.flatten().distinct() }

    // Mythic-only ranked snapshot, patch 2.2.23, 29 Nov 2026.
    private val banMeta = listOf(
        "Estes — 68.9%",
        "Belerick — 62.4%",
        "Obsidia — 50.1%",
        "Gloo — 47.1%",
        "Sun — 46.8%"
    )

    private val coreBuilds = mapOf(
        "Estes" to listOf("Flask of the Oasis", "Enchanted Talisman", "Fleeting Time"),
        "Belerick" to listOf("Thunder Belt", "Dominance Ice", "Guardian Helmet"),
        "Sun" to listOf("Corrosion Scythe", "Golden Staff", "Demon Hunter Sword"),
        "Obsidia" to listOf("Windtalker", "Haas's Claws", "Sky Piercer"),
        "Gloo" to listOf("Cursed Helmet", "Glowing Wand", "Oracle"),
        "Hirara" to listOf("Hunter Strike", "Sky Piercer", "War Axe"),
        "Lukas" to listOf("Tough Boots", "War Axe", "Queen's Wings", "Hunter Strike", "Blade of Despair", "Immortality"),
        "Freya" to listOf("Swift Boots", "Corrosion Scythe", "Golden Staff", "Demon Hunter Sword", "Malefic Roar", "Wind of Nature"),
        "Aurora" to listOf("Arcane Boots", "Genius Wand", "Lightning Truncheon", "Holy Crystal", "Divine Glaive", "Winter Crown"),
        "Kaja" to listOf("Tough Boots", "Fleeting Time", "Dominance Ice", "Glowing Wand", "Immortality", "Athena's Shield"),
        "Fanny" to listOf("Tough Boots", "Blade of the Heptaseas", "Hunter Strike", "Malefic Roar", "Blade of Despair", "Immortality"),
        "Marcel" to listOf("Tough Boots", "Dominance Ice", "Thunder Belt", "Oracle", "Athena's Shield", "Immortality"),
        "Barats" to listOf("Tough Boots", "Thunder Belt", "Cursed Helmet", "Guardian Helmet", "Dominance Ice", "Immortality"),
        "Zetian" to listOf("Arcane Boots", "Genius Wand", "Lightning Truncheon", "Holy Crystal", "Divine Glaive", "Winter Crown")
    )

    fun detectPhase(raw: String): String {
        val text = raw.lowercase()
        return when {
            text.contains("fase ban") || text.contains("ban phase") -> "FASE BAN"
            text.contains("tim lawan memilih") || text.contains("opponent is picking") -> "LAWAN SEDANG PICK"
            text.contains("timmu memilih") || text.contains("tim kamu memilih") || text.contains("your team is picking") -> "TIM KAMU SEDANG PICK"
            text.contains("memilih hero") || text.contains("pick hero") -> "FASE PICK"
            text.contains("lane saat ini") -> "PERSIAPAN DRAFT"
            text.contains("defeat") || text.contains("victory") -> "HASIL PERTANDINGAN"
            text.contains("equipment") || text.contains("build") -> "MENU ITEM / BUILD"
            text.contains("boots") || text.contains("physical attack") || text.contains("magic power") -> "DALAM PERTANDINGAN"
            else -> "LAYAR MLBB TERBACA"
        }
    }

    fun buildAdvice(phase: String, roster: DraftRosterSnapshot): DraftAdvice {
        val unavailable = roster.unavailable()
        val recommendedBans = banMeta.map { it.substringBefore(" —") }
            .filterNot { it in unavailable }
            .take(3)

        val counterPicks = roster.picksEnemy
            .flatMap { counters[it].orEmpty() }
            .distinct()
            .filterNot { it in unavailable }
            .take(4)

        val flexPicks = listOf("Sora", "Hirara", "Belerick", "Obsidia", "Nolan", "Khufra", "Kalea")
            .filterNot { it in unavailable }
        val nextPicks = (counterPicks + flexPicks)
            .distinct()
            .filterNot { it in unavailable }
            .take(4)

        val items = linkedSetOf<String>()
        val ownCoreHero = roster.picksOwn.firstOrNull { coreBuilds.containsKey(it) }
        if (ownCoreHero != null) {
            coreBuilds[ownCoreHero].orEmpty().forEach { items.add(it) }
        }
        val enemy = roster.picksEnemy.toSet()
        if (enemy.any { it in setOf("Estes", "Floryn", "Rafaela", "Minotaur", "Masha", "Fredrinn", "Uranus", "Alice") }) {
            items.add("Dominance Ice")
            items.add("Sea Halberd")
        }
        if (enemy.any { it in setOf("Claude", "Bruno", "Hanabi", "Irithel", "Obsidia", "Moskov", "Miya") }) {
            items.add("Blade Armor")
            items.add("Antique Cuirass")
        }
        if (enemy.any { it in setOf("Hirara", "Aurora", "Valir", "Xavier", "Lunox", "Zhask", "Eudora", "Gusion") }) {
            items.add("Athena's Shield")
            items.add("Radiant Armor")
        }
        if (enemy.any { it in setOf("Fredrinn", "Belerick", "Gloo", "Barats", "Edith", "Hylos", "Uranus") }) {
            items.add("Malefic Roar")
            items.add("Divine Glaive")
        }
        val itemSuggestions = items.take(4)

        val status = when {
            phase == "FASE BAN" && (roster.bansOwn.isNotEmpty() || roster.bansEnemy.isNotEmpty()) -> "Ban tersimpan otomatis"
            phase == "FASE BAN" -> "Menunggu ban terbaca"
            phase == "LAWAN SEDANG PICK" && roster.picksEnemy.isEmpty() -> "Menunggu hero lawan terdeteksi"
            phase == "TIM KAMU SEDANG PICK" && roster.picksEnemy.isNotEmpty() -> "Counter diperbarui dari pick lawan"
            phase == "TIM KAMU SEDANG PICK" -> "Saran pick fleksibel"
            phase == "DALAM PERTANDINGAN" || phase == "MENU ITEM / BUILD" -> "Build menyesuaikan komposisi lawan"
            else -> "Roster draft disimpan selama sesi"
        }

        return DraftAdvice(
            phase = phase,
            ownBans = roster.bansOwn,
            enemyBans = roster.bansEnemy,
            ownPicks = roster.picksOwn,
            enemyPicks = roster.picksEnemy,
            recommendedBans = recommendedBans,
            counterPicks = counterPicks,
            nextPicks = nextPicks,
            itemSuggestions = itemSuggestions,
            status = status,
            firstPickSide = roster.firstPickSide
        )
    }

    fun analyze(raw: String, vision: DraftVisionSnapshot): String {
        val phase = detectPhase(raw)
        val roster = DraftSessionTracker.update(raw, phase, vision, emptyList(), 1536, 716, heroNames)
        val advice = buildAdvice(phase, roster)
        return buildString {
            append("ORIGINAL SERVER • PATCH 2.2.23\\n")
            append(advice.phase).append(" • ").append(advice.status).append("\\n")
            append("BAN TIM: ").append(advice.ownBans.joinToString().ifBlank { "—" }).append("\\n")
            append("BAN LAWAN: ").append(advice.enemyBans.joinToString().ifBlank { "—" }).append("\\n")
            append("PICK TIM: ").append(advice.ownPicks.joinToString().ifBlank { "—" }).append("\\n")
            append("PICK LAWAN: ").append(advice.enemyPicks.joinToString().ifBlank { "—" }).append("\\n")
            append("COUNTER: ").append(advice.counterPicks.joinToString().ifBlank { "menunggu pick lawan" }).append("\\n")
            append("SARAN PICK: ").append(advice.nextPicks.joinToString()).append("\\n")
            append("BAN: ").append(advice.recommendedBans.joinToString()).append("\\n")
            append("ITEM: ").append(advice.itemSuggestions.joinToString())
        }
    }
}
