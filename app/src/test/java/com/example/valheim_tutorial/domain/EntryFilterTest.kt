package com.example.valheim_tutorial.domain

import com.example.valheim_tutorial.data.Entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryFilterTest {

    private val boar = Entry(id = "creature_boar", type = "CREATURE", name = "Кабан", summary = "Живёт на лугах", biomeIds = listOf("biome_meadows"))
    private val troll = Entry(id = "creature_troll", type = "CREATURE", name = "Тролль", summary = "Огромный враг", biomeIds = listOf("biome_blackforest"))
    private val honey = Entry(id = "item_honey", type = "ITEM", name = "Мёд", summary = "Сладкий", biomeIds = listOf("biome_meadows"))
    private val elder = Entry(id = "boss_elder", type = "BOSS", name = "Древний", summary = "Второй босс", biomeIds = listOf("biome_blackforest"))
    private val swamp = Entry(id = "biome_swamp", type = "BIOME", name = "Болото")
    private val all = listOf(troll, honey, boar, elder, swamp)

    @Test
    fun search_matchesNameIgnoringCaseAndYo() {
        assertEquals(listOf(honey), EntryFilter.search(all, "МЕД"))
    }

    @Test
    fun search_namePrefixGoesFirst_thenSummaryMatches() {
        val items = listOf(
            Entry(id = "a", name = "Большой кабан"),
            Entry(id = "b", name = "Кабанина"),
            Entry(id = "c", name = "Олень", summary = "Пугливее, чем кабан")
        )
        assertEquals(listOf("b", "a", "c"), EntryFilter.search(items, "кабан").map { it.id })
    }

    @Test
    fun search_blankQueryReturnsNothing() {
        assertTrue(EntryFilter.search(all, "   ").isEmpty())
    }

    @Test
    fun filter_byTypeAndBiome() {
        assertEquals(listOf(boar), EntryFilter.filter(all, type = "CREATURE", biomeId = "biome_meadows"))
        assertEquals(listOf(troll, boar), EntryFilter.filter(all, type = "CREATURE"))
        assertEquals(listOf(troll, elder), EntryFilter.filter(all, biomeId = "biome_blackforest"))
    }

    @Test
    fun sort_byName_bothDirections() {
        assertEquals(listOf("Болото", "Древний", "Кабан", "Мёд", "Тролль"), EntryFilter.sort(all, SortMode.NAME_ASC).map { it.name })
        assertEquals(listOf("Тролль", "Мёд", "Кабан", "Древний", "Болото"), EntryFilter.sort(all, SortMode.NAME_DESC).map { it.name })
    }

    @Test
    fun sort_byBiome_followsGameProgression() {
        // meadows (boar, honey) -> black forest (elder, troll) -> swamp
        assertEquals(
            listOf("Кабан", "Мёд", "Древний", "Тролль", "Болото"),
            EntryFilter.sort(all, SortMode.BY_BIOME).map { it.name }
        )
    }

    @Test
    fun sort_byType_groupsBossesBeforeCreaturesAndItems() {
        assertEquals(listOf("BIOME", "BOSS", "CREATURE", "CREATURE", "ITEM"), EntryFilter.sort(all, SortMode.BY_TYPE).map { it.type })
    }

    @Test
    fun biomeRank_entryWithoutBiomeGoesLast() {
        assertEquals(EntryFilter.BIOME_ORDER.size, EntryFilter.biomeRank(Entry(id = "item_coins", type = "ITEM")))
    }
}
