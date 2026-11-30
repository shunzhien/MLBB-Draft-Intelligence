package com.mlbb.draftassistant

import android.content.Context
import java.util.Locale

object HeroIconAssets {
    fun slug(name: String): String {
        return name.lowercase(Locale.ROOT)
            .replace("'", "")
            .replace(".", "")
            .replace("-", " ")
            .replace("&", " and ")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    fun heroDrawable(context: Context, hero: String): Int =
        context.resources.getIdentifier("hero_${slug(hero)}", "drawable", context.packageName)

    fun itemDrawable(context: Context, item: String): Int =
        context.resources.getIdentifier("item_${slug(item)}", "drawable", context.packageName)
}
