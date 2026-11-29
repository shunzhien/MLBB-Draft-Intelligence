package com.mlbb.draftassistant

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

    private val counters = mapOf(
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
    )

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
        "Obsidia" to listOf("Windtalker", "Haas' Claws", "Sky Piercer"),
        "Gloo" to listOf("Cursed Helmet", "Glowing Wand", "Oracle"),
        "Hirara" to listOf("Hunter Strike", "Sky Piercer", "War Axe")
    )

    fun analyze(raw: String): String = analyze(raw, DraftVisionSnapshot(emptyList(), emptyList(), emptyList(), emptyList()))

    fun analyze(raw: String, vision: DraftVisionSnapshot): String {
        val text = raw.lowercase()
        val phase = when {
            text.contains("fase ban") || text.contains("ban phase") -> "FASE BAN"
            text.contains("tim lawan memilih") || text.contains("opponent is picking") -> "LAWAN SEDANG PICK"
            text.contains("timmu memilih") || text.contains("your team is picking") -> "TIM KAMU SEDANG PICK"
            text.contains("memilih hero") || text.contains("pick hero") -> "FASE PICK"
            text.contains("lane saat ini") -> "PERSIAPAN DRAFT"
            text.contains("defeat") || text.contains("victory") -> "HASIL PERTANDINGAN"
            text.contains("equipment") || text.contains("build") -> "MENU ITEM / BUILD"
            text.contains("boots") || text.contains("physical attack") || text.contains("magic power") -> "DALAM PERTANDINGAN"
            else -> "LAYAR MLBB TERBACA"
        }
        val isDraftPhase = phase == "FASE BAN" || phase == "LAWAN SEDANG PICK" ||
            phase == "TIM KAMU SEDANG PICK" || phase == "FASE PICK"
        // Do not mistake names in the central hero gallery for selected picks.
        // Only visual slot candidates may drive draft counter recommendations.
        val detected = if (isDraftPhase) {
            vision.picksEnemy.sortedBy { it.distance }.map { it.hero }.distinct()
        } else {
            heroes.map { it.name }.distinct().filter { raw.contains(it, ignoreCase = true) }
        }
        val out = StringBuilder()
        out.append("ORIGINAL SERVER • PATCH 2.2.23\n")
        out.append("$phase\n")
        out.append("────────────────\n")
        if (isDraftPhase) {
            out.append(vision.summary()).append("\n\n")
        }
        if (detected.isNotEmpty()) {
            out.append("HERO YANG TERBACA: ${detected.take(5).joinToString(", ")}\n\n")
            val counterNames = detected.flatMap { counters[it].orEmpty() }.distinct().filter { it !in detected }.take(4)
            if (counterNames.isNotEmpty()) {
                out.append("OPSIONAL COUNTER PICK:\n")
                counterNames.forEachIndexed { i, name -> out.append("${i + 1}. $name\n") }
                out.append("\n")
            }
        } else if (isDraftPhase) {
            out.append("Pick lawan belum teridentifikasi dengan cukup yakin. Nama di galeri tengah tidak dianggap sebagai pick.\n\n")
        } else {
            out.append("Nama hero belum terbaca dari teks layar.\n\n")
        }
        val alreadyBanned = (vision.bansOwn + vision.bansEnemy).map { it.hero }.toSet()
        val suggestedBans = banMeta.filterNot { it.substringBefore(" —") in alreadyBanned }.take(3)
        out.append("PRIORITAS BAN DISARANKAN • SNAPSHOT MYTHIC 29 NOV 2026:\n")
        if (suggestedBans.isEmpty()) {
            out.append("Tidak ada kandidat tambahan dari snapshot ini.\n")
        } else {
            suggestedBans.forEachIndexed { i, item -> out.append("${i + 1}. $item\n") }
        }
        out.append("\nSARAN PICK PER LANE (REFERENSI):\n")
        out.append("EXP: Sun / Masha / Argus\n")
        out.append("Jungle: Hirara / Nolan / Saber\n")
        out.append("Mid: Eudora / Valir / Xavier\n")
        out.append("Gold: Obsidia / Hanabi / Bruno\n")
        out.append("Roam: Estes / Belerick / Minotaur\n")
        val buildHero = detected.firstOrNull { coreBuilds.containsKey(it) }
        if (buildHero != null) {
            out.append("\nCORE BUILD REFERENSI • $buildHero:\n")
            coreBuilds[buildHero].orEmpty().forEach { out.append("• $it\n") }
        }
        out.append("\nSARAN ITEM SITUASIONAL:\n")
        val items = mutableListOf<String>()
        if (detected.any { it in setOf("Estes", "Floryn", "Rafaela", "Minotaur", "Masha", "Fredrinn") }) {
            items.add("Dominance Ice / Sea Halberd / Necklace of Durance — pertimbangkan anti-heal")
        }
        if (detected.any { it in setOf("Claude", "Bruno", "Hanabi", "Irithel", "Obsidia") }) {
            items.add("Blade Armor / Antique Cuirass — pertimbangkan pertahanan terhadap basic attack/physical")
        }
        if (detected.any { it in setOf("Hirara", "Aurora", "Valir", "Xavier", "Lunox", "Zhask") }) {
            items.add("Athena's Shield atau Radiant Armor — sesuaikan burst vs magic damage berkelanjutan")
        }
        if (detected.any { it in setOf("Fredrinn", "Belerick", "Gloo", "Barats", "Edith") }) {
            items.add("Malefic Roar / Divine Glaive — pertimbangkan penetrasi saat menghadapi frontline tebal")
        }
        if (items.isEmpty()) {
            items.add("Tunggu komposisi musuh terbaca; pilih defense sesuai sumber damage dan efek lawan.")
        }
        items.take(3).forEach { out.append("• $it\n") }
        out.append("\nCatatan: pencocokan portrait masih beta dan hanya mencakup hero yang ada di paket template. Kandidat visual bukan identifikasi pasti. Statistik ban adalah snapshot repo, bukan data live. Verifikasi semua saran sebelum mengikuti.")
        return out.toString()
    }
}
