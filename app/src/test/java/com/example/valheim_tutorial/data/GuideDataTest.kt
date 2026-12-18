package com.example.valheim_tutorial.data

import com.example.valheim_tutorial.domain.LinkText
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/**
 * Integrity checks of the bundled guide data (assets/data/valheim.json):
 * every link, image and biome reference must point to something that exists.
 */
class GuideDataTest {

    companion object {
        private lateinit var entries: List<Entry>
        private lateinit var ids: Set<String>
        private val assets = File("src/main/assets")

        @BeforeClass
        @JvmStatic
        fun load() {
            val json = File(assets, "data/valheim.json").readText()
            entries = Gson().fromJson(json, GuideData::class.java).entries
            ids = entries.map { it.id }.toSet()
        }
    }

    @Test
    fun idsAreUnique() {
        assertEquals(entries.size, ids.size)
    }

    @Test
    fun everyEntryHasNameTypeAndSummary() {
        val types = setOf(EntryType.BIOME, EntryType.ITEM, EntryType.CREATURE, EntryType.BOSS, EntryType.POI)
        for (e in entries) {
            assertTrue("bad type ${e.id}", e.type in types)
            assertTrue("no name ${e.id}", e.name.isNotBlank())
            assertTrue("no summary ${e.id}", e.summary.isNotBlank())
        }
    }

    @Test
    fun textLinksPointToExistingEntries() {
        for (e in entries) {
            val texts = listOf(e.description) + e.sections.map { it.text }
            for (t in texts) for (link in LinkText.parse(t).links) {
                assertTrue("${e.id} links to missing ${link.id}", link.id in ids)
            }
        }
    }

    @Test
    fun referencesPointToExistingEntries() {
        for (e in entries) {
            (e.links + e.biomeIds + (e.drops + e.craft).map { it.id }.filter { it.isNotBlank() }).forEach {
                assertTrue("${e.id} refers to missing $it", it in ids)
            }
        }
    }

    @Test
    fun everyImageFileExists() {
        val files = File(assets, "images").list()!!.toSet()
        for (e in entries) assertTrue("${e.id}: missing image ${e.imageKey}", e.imageKey in files)
    }

    @Test
    fun allNineBiomesHaveAnOrder() {
        val biomes = entries.filter { it.type == EntryType.BIOME }
        assertEquals(9, biomes.size)
        assertEquals((1..9).map { it.toString() }.toSet(), biomes.map { it.stats["Порядок"] }.toSet())
    }
}
