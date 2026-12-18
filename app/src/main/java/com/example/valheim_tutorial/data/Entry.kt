package com.example.valheim_tutorial.data

data class GuideData(
    val entries: List<Entry> = emptyList()
)

data class Entry(
    val id: String = "",
    val type: String = "",
    val name: String = "",
    val imageKey: String = "",
    val biomeIds: List<String> = emptyList(),
    val summary: String = "",
    val description: String = "",
    val howTo: String = "",
    val sections: List<Section> = emptyList(),
    val stats: Map<String, String> = emptyMap(),
    val craft: List<CraftItem> = emptyList(),
    val drops: List<CraftItem> = emptyList(),
    val links: List<String> = emptyList()
)

/** One titled block of an article, shown as its own card. */
data class Section(
    val title: String = "",
    val text: String = ""
)

data class CraftItem(
    val id: String = "",
    val name: String = "",
    val amount: String = ""
)

object EntryType {
    const val BIOME = "BIOME"
    const val ITEM = "ITEM"
    const val CREATURE = "CREATURE"
    const val BOSS = "BOSS"
    const val POI = "POI"
}
