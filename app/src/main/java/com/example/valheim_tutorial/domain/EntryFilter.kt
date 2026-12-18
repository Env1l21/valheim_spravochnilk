package com.example.valheim_tutorial.domain

import com.example.valheim_tutorial.data.Entry

/** Sort modes offered in entry lists. */
enum class SortMode(val label: String) {
    NAME_ASC("По названию (А–Я)"),
    NAME_DESC("По названию (Я–А)"),
    BY_BIOME("По биому (от Лугов к Северу)"),
    BY_TYPE("По типу");
}

/**
 * Pure search / filter / sort logic for guide entries.
 * Kept free of Android classes so it can be covered by plain JUnit tests.
 */
object EntryFilter {

    /** Biome ids in game progression order. */
    val BIOME_ORDER = listOf(
        "biome_meadows", "biome_blackforest", "biome_swamp", "biome_mountains", "biome_plains",
        "biome_mistlands", "biome_ashlands", "biome_deepnorth", "biome_ocean"
    )

    private val TYPE_ORDER = listOf("BIOME", "BOSS", "CREATURE", "ITEM", "POI")

    /** Lowercase and treat "ё" as "е" so "Мёд" is found by "мед". */
    fun normalize(text: String): String = text.trim().lowercase().replace('ё', 'е')

    /** Entries whose name or summary contains the query; name matches come first. */
    fun search(entries: List<Entry>, query: String): List<Entry> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        val byName = entries.filter { normalize(it.name).contains(q) }
        val bySummary = entries.filter { it !in byName && normalize(it.summary).contains(q) }
        return byName.sortedBy { if (normalize(it.name).startsWith(q)) 0 else 1 } + bySummary
    }

    /** Keeps entries of [type] (all types when null) that occur in [biomeId] (any biome when null). */
    fun filter(entries: List<Entry>, type: String? = null, biomeId: String? = null): List<Entry> =
        entries.filter { (type == null || it.type == type) && (biomeId == null || biomeId in it.biomeIds) }

    fun sort(entries: List<Entry>, mode: SortMode): List<Entry> = when (mode) {
        SortMode.NAME_ASC -> entries.sortedBy { normalize(it.name) }
        SortMode.NAME_DESC -> entries.sortedByDescending { normalize(it.name) }
        SortMode.BY_BIOME -> entries.sortedWith(compareBy<Entry> { biomeRank(it) }.thenBy { normalize(it.name) })
        SortMode.BY_TYPE -> entries.sortedWith(compareBy<Entry> { TYPE_ORDER.indexOf(it.type) }.thenBy { normalize(it.name) })
    }

    /** Position of the earliest biome an entry belongs to; biomes rank by their own id. */
    fun biomeRank(entry: Entry): Int {
        val ids = if (entry.type == "BIOME") listOf(entry.id) else entry.biomeIds
        return ids.map { BIOME_ORDER.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: BIOME_ORDER.size
    }
}
