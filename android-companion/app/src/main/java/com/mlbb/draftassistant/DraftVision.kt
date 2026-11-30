package com.mlbb.draftassistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sqrt

data class HeroSlotMatch(
    val hero: String,
    val side: String,
    val slot: String,
    val index: Int,
    val distance: Int
) {
    val confidence: String
        get() = when {
            distance <= 10 -> "tinggi"
            distance <= 14 -> "sedang"
            else -> "rendah"
        }
}

data class DraftVisionSnapshot(
    val bansOwn: List<HeroSlotMatch>,
    val bansEnemy: List<HeroSlotMatch>,
    val picksOwn: List<HeroSlotMatch>,
    val picksEnemy: List<HeroSlotMatch>
) {
    fun allEnemyHeroes(): List<String> = (bansEnemy + picksEnemy)
        .sortedBy { it.distance }.map { it.hero }.distinct()

    fun summary(): String = buildString {
        appendLine("HASIL VISION (TEMPLATE BETA)")
        appendLine("Ban tim sendiri: " + labels(bansOwn))
        appendLine("Ban lawan: " + labels(bansEnemy))
        appendLine("Pick tim sendiri: " + labels(picksOwn))
        appendLine("Pick lawan: " + labels(picksEnemy))
        append("Catatan: hanya kandidat dengan jarak visual <= 18 yang ditampilkan.")
    }

    private fun labels(matches: List<HeroSlotMatch>): String =
        if (matches.isEmpty()) "belum teridentifikasi" else matches.joinToString {
            "${it.hero} [${it.confidence}, d=${it.distance}]"
        }
}

/**
 * Lightweight on-device perceptual-hash matcher.
 *
 * The first reference pack is calibrated from the user's supplied Original Server
 * screenshots. It is intentionally conservative: unknown portraits remain unknown
 * instead of being guessed as a hero.
 */
object DraftVision {
    private data class Template(val name: String, val hashes: List<Long>)
    private data class Region(
        val side: String, val slot: String, val index: Int,
        val x: Float, val y: Float, val width: Float, val height: Float
    )

    private val heroNameCatalog = listOf(
        "Aamon", "Akai", "Aldous", "Alice", "Alpha", "Alucard", "Angela", "Argus", "Arlott", "Atlas",
        "Aulus", "Aurora", "Badang", "Balmond", "Bane", "Barats", "Baxia", "Beatrix", "Belerick", "Benedetta",
        "Brody", "Bruno", "Carmilla", "Cecilion", "Chang'e", "Chip", "Chou", "Cici", "Claude", "Clint",
        "Cyclops", "Diggie", "Dyrroth", "Edith", "Esmeralda", "Estes", "Eudora", "Fanny", "Faramis", "Floryn",
        "Franco", "Fredrinn", "Freya", "Gatotkaca", "Gloo", "Gord", "Granger", "Grock", "Guinevere", "Gusion",
        "Hanabi", "Hanzo", "Harith", "Harley", "Hayabusa", "Helcurt", "Hilda", "Hirara", "Hylos", "Irithel",
        "Ixia", "Jawhead", "Johnson", "Joy", "Julian", "Kadita", "Kagura", "Kaja", "Kalea", "Karina",
        "Karrie", "Khaleed", "Khufra", "Kimmy", "Lancelot", "Lapu-Lapu", "Layla", "Leomord", "Lesley", "Ling",
        "Lolita", "Lukas", "Lunox", "Luo Yi", "Lylia", "Marcel", "Martis", "Masha", "Mathilda", "Melissa",
        "Minotaur", "Minsitthar", "Miya", "Moskov", "Nana", "Natalia", "Natan", "Nolan", "Novaria", "Obsidia",
        "Odette", "Paquito", "Pharsa", "Phoveus", "Popol and Kupa", "Rafaela", "Roger", "Ruby", "Saber", "Selena",
        "Silvanna", "Sora", "Sun", "Suyou", "Terizla", "Thamuz", "Tigreal", "Uranus", "Vale", "Valentina",
        "Valir", "Vexana", "Wanwan", "X.Borg", "Xavier", "Yi Sun-shin", "Yin", "Yu Zhong", "Yve", "Zetian",
        "Zhask", "Zhuxin", "Zilong"
    )

    private val templateHex = mapOf(
        "Aamon" to listOf("a04e0dc85f5af2bc"),
        "Alice" to listOf("84a30f8d5e76783c"),
        "Alpha" to listOf("fc235b5e4e7920a4"),
        "Alucard" to listOf("c038c7e03d775867"),
        "Argus" to listOf("83785e3f6b6860a5"),
        "Badang" to listOf("9d6964985366eaac", "9373718f6831e585"),
        "Balmond" to listOf("911e373d6ee2c125"),
        "Bane" to listOf("8a756a8e3c59d2a6"),
        "Belerick" to listOf("df082473306e91ef"),
        "Benedetta" to listOf("96f07a8b2d27c1e4", "96f07a092d27c177"),
        "Carmilla" to listOf("f03e429c0c7303ff"),
        "Chou" to listOf("8f443f81d7132d6a"),
        "Dyrroth" to listOf("d12b0d5e3fe8e0a1"),
        "Fanny" to listOf("c8b741c68dfc19c3"),
        "Fredrinn" to listOf("b5416db501dd7a2a"),
        "Guinevere" to listOf("8647c683c3737b68"),
        "Gusion" to listOf("837a7ce3742660d9"),
        "Hayabusa" to listOf("a55a716d54b5954a"),
        "Hirara" to listOf("95656ca7f49c524a"),
        "Julian" to listOf("956d53946d82657a", "916b569568d66972"),
        "Kaja" to listOf("c5843d9f0af4d34a"),
        "Khaleed" to listOf("83542aecd11b6b6d"),
        "Lancelot" to listOf("de6e00909b332777"),
        "Lapu-Lapu" to listOf("af548fad02656a6a"),
        "Leomord" to listOf("96355ba6496a6d25", "96317a8d4b6a6b25"),
        "Ling" to listOf("86f044a6739a959f"),
        "Martis" to listOf("96f375c547241c9a", "94e649cd0d2d9dd2"),
        "Miya" to listOf("d56253d30e0d4cf3"),
        "Nolan" to listOf("8ec614f742474ba7"),
        "Silvanna" to listOf("950f40b3913f4d6e", "911c43b7977c4f60"),
        "Sun" to listOf("922e409d59b387be", "907849f853e6acf8"),
        "Yi Sun-shin" to listOf("8c76748dda2871b6"),
        "Yin" to listOf("ad5aa9bcd558416a"),
        "Yu Zhong" to listOf("d11c63307f80f6a7"),
        "Zilong" to listOf("875952c77a2cad46")
    )

    @Volatile private var assetTemplatesCache: List<Template>? = null

    private val templates: List<Template> by lazy {
        templateHex.flatMap { (name, hashes) ->
            hashes.map { Template(name, listOf(java.lang.Long.parseUnsignedLong(it, 16))) }
        }
    }

    private const val MAX_DISTANCE = 24
    private const val REF_WIDTH = 1536f
    private const val REF_HEIGHT = 716f

    fun analyze(context: Context, bitmap: Bitmap, ocrText: String, textLines: List<Pair<String, Rect>> = emptyList()): DraftVisionSnapshot {
        val lower = ocrText.lowercase()
        val isDraft = lower.contains("fase ban") ||
            lower.contains("tim lawan memilih") ||
            lower.contains("timmu memilih") ||
            lower.contains("memilih hero")
        if (!isDraft) return DraftVisionSnapshot(emptyList(), emptyList(), emptyList(), emptyList())

        val banLeftX = listOf(110f, 182f, 254f, 326f, 398f)
        val banRightX = listOf(1135f, 1207f, 1279f, 1351f, 1423f)
        val banLeft = banLeftX.mapIndexed { i, x ->
            Region("TIM", "BAN", i + 1, x, 30f, 58f, 58f)
        }
        val banRight = banRightX.mapIndexed { i, x ->
            Region("LAWAN", "BAN", i + 1, x, 30f, 58f, 58f)
        }

        // The selected-hero portraits are in the far-left team roster and far-right
        // opponent roster. The old x=190/x=1400 crops missed the avatar centers.
        val ownPickY = listOf(111f, 218f, 324f, 430f, 536f)
        val enemyPickY = listOf(145f, 250f, 355f, 460f, 565f)
        val pickLeft = ownPickY.mapIndexed { i, y ->
            Region("TIM", "PICK", i + 1, 132f, y, 78f, 78f)
        }
        val pickRight = enemyPickY.mapIndexed { i, y ->
            Region("LAWAN", "PICK", i + 1, 1465f, y, 118f, 108f)
        }

        val scanPicks = lower.contains("tim lawan memilih") || lower.contains("timmu memilih") ||
            lower.contains("memilih hero")
        // OCR labels below the central hero gallery let us build temporary portrait
        // templates for the heroes actually visible in this draft, not just the seed pack.
        val activeTemplates = loadAssetTemplates(context) + templates + buildGalleryTemplates(bitmap, textLines)
        return DraftVisionSnapshot(
            scanRegions(bitmap, banLeft, activeTemplates, 24),
            scanRegions(bitmap, banRight, activeTemplates, 24),
            if (scanPicks) scanRegions(bitmap, pickLeft, activeTemplates, 23) else emptyList(),
            if (scanPicks) scanRegions(bitmap, pickRight, activeTemplates, 23) else emptyList()
        )
    }

    private fun loadAssetTemplates(context: Context): List<Template> {
        assetTemplatesCache?.let { return it }
        synchronized(this) {
            assetTemplatesCache?.let { return it }
            val loaded = DraftAdvisor.heroNames.mapNotNull { hero ->
                val id = HeroIconAssets.heroDrawable(context, hero)
                if (id == 0) return@mapNotNull null
                val icon = BitmapFactory.decodeResource(context.resources, id) ?: return@mapNotNull null
                try {
                    Template(hero, perceptualHashes(icon))
                } finally {
                    icon.recycle()
                }
            }
            assetTemplatesCache = loaded
            return loaded
        }
    }

    private fun buildGalleryTemplates(bitmap: Bitmap, textLines: List<Pair<String, Rect>>): List<Template> {
        val sx = bitmap.width / REF_WIDTH
        val sy = bitmap.height / REF_HEIGHT
        val result = mutableListOf<Template>()
        for ((rawLabel, bounds) in textLines) {
            val label = rawLabel.trim().replace(Regex("^[^A-Za-z]+"), "").replace(Regex("[^A-Za-z0-9 .'-]"), "").trim()
            val heroName = heroNameCatalog.firstOrNull {
                label.equals(it, ignoreCase = true) || label.endsWith(it, ignoreCase = true)
            } ?: continue
            val centerX = bounds.exactCenterX() / sx
            val centerY = (bounds.top.toFloat() - 53f * sy) / sy
            val region = Region("GALLERY", "TEMPLATE", result.size + 1, centerX, centerY, 72f, 72f)
            val crop = cropRegion(bitmap, region) ?: continue
            try {
                result.add(Template(heroName, perceptualHashes(crop)))
            } finally {
                crop.recycle()
            }
        }
        return result.distinctBy { it.name }
    }

    private fun scanRegions(
        bitmap: Bitmap,
        regions: List<Region>,
        candidateTemplates: List<Template>,
        maxDistance: Int
    ): List<HeroSlotMatch> {
        val found = mutableListOf<HeroSlotMatch>()
        for (region in regions) {
            val crop = cropRegion(bitmap, region) ?: continue
            try {
                val sourceHashes = perceptualHashes(crop)
                val ranked = candidateTemplates.groupBy { it.name }
                    .map { (name, refs) ->
                        val distance = sourceHashes.minOf { sourceHash ->
                            refs.minOf { template ->
                                template.hashes.minOf { java.lang.Long.bitCount(sourceHash xor it) }
                            }
                        }
                        name to distance
                    }
                    .sortedBy { it.second }
                val best = ranked.firstOrNull()
                val runnerUp = ranked.getOrNull(1)
                if (best != null && best.second <= maxDistance) {
                    val margin = runnerUp?.let { it.second - best.second } ?: 64
                    // Skip visually ambiguous matches rather than inventing a hero identity.
                    if (margin >= 3) {
                        found.add(HeroSlotMatch(best.first, region.side, region.slot, region.index, best.second))
                    }
                }
            } finally {
                crop.recycle()
            }
        }
        return found.distinctBy { "${it.side}-${it.slot}-${it.hero}" }
    }

    private fun cropRegion(bitmap: Bitmap, region: Region): Bitmap? {
        val sx = bitmap.width / REF_WIDTH
        val sy = bitmap.height / REF_HEIGHT
        val left = (region.x * sx - region.width * sx / 2f).toInt().coerceAtLeast(0)
        val top = (region.y * sy - region.height * sy / 2f).toInt().coerceAtLeast(0)
        val width = (region.width * sx).toInt().coerceAtLeast(1)
        val height = (region.height * sy).toInt().coerceAtLeast(1)
        if (left + width > bitmap.width || top + height > bitmap.height) return null
        return Bitmap.createBitmap(bitmap, left, top, width, height)
    }

    private fun perceptualHashes(source: Bitmap): List<Long> {
        val hashes = mutableListOf(perceptualHash(source))
        val side = minOf(source.width, source.height)
        val innerSide = (side * 0.82f).toInt().coerceAtLeast(8)
        val left = (source.width - innerSide) / 2
        val top = (source.height - innerSide) / 2
        val center = Bitmap.createBitmap(source, left, top, innerSide, innerSide)
        try {
            hashes.add(perceptualHash(center))
        } finally {
            center.recycle()
        }
        return hashes
    }

    private fun perceptualHash(source: Bitmap): Long {
        val scaled = Bitmap.createScaledBitmap(source, 32, 32, true)
        val pixels = IntArray(32 * 32)
        scaled.getPixels(pixels, 0, 32, 0, 0, 32, 32)
        if (scaled !== source) scaled.recycle()

        val gray = DoubleArray(32 * 32) { i ->
            val c = pixels[i]
            val r = (c shr 16) and 0xff
            val g = (c shr 8) and 0xff
            val b = c and 0xff
            0.299 * r + 0.587 * g + 0.114 * b
        }
        val cosTable = Array(8) { u ->
            DoubleArray(32) { x -> cos(((2 * x + 1) * u * PI) / 64.0) }
        }
        val coeffs = DoubleArray(64)
        for (u in 0 until 8) {
            for (v in 0 until 8) {
                var sum = 0.0
                for (y in 0 until 32) {
                    val row = y * 32
                    for (x in 0 until 32) {
                        sum += gray[row + x] * cosTable[u][y] * cosTable[v][x]
                    }
                }
                val alphaU = if (u == 0) sqrt(1.0 / 32.0) else sqrt(2.0 / 32.0)
                val alphaV = if (v == 0) sqrt(1.0 / 32.0) else sqrt(2.0 / 32.0)
                coeffs[u * 8 + v] = sum * alphaU * alphaV
            }
        }
        val median = coeffs.drop(1).sorted()[31]
        var hash = 0L
        for (i in coeffs.indices) {
            hash = hash shl 1
            if (coeffs[i] > median) hash = hash or 1L
        }
        return hash
    }
}
