package com.example.valheim_tutorial.domain

import com.example.valheim_tutorial.data.model.Note
import com.example.valheim_tutorial.data.remote.WikiApi
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkTextTest {

    @Test
    fun parse_replacesMarkupWithLabelsAndKeepsPositions() {
        val r = LinkText.parse("Живёт на [[biome_meadows|Лугах]], боится [[creature_wolf|волков]].")
        assertEquals("Живёт на Лугах, боится волков.", r.text)
        assertEquals(listOf("biome_meadows", "creature_wolf"), r.links.map { it.id })
        val first = r.links[0]
        assertEquals("Лугах", r.text.substring(first.start, first.end))
    }

    @Test
    fun parse_linkWithoutLabelShowsId() {
        val r = LinkText.parse("См. [[boss_elder]]")
        assertEquals("См. boss_elder", r.text)
        assertEquals("boss_elder", r.links.single().label)
    }

    @Test
    fun parse_plainTextUnchanged() {
        val r = LinkText.parse("Просто текст")
        assertEquals("Просто текст", r.text)
        assertEquals(0, r.links.size)
    }
}

class NoteFilterTest {
    private val a = Note(id = 1, userId = 1, title = "Медь", body = "Копать в Чёрном лесу", updatedAt = 100)
    private val b = Note(id = 2, userId = 1, title = "Босс", body = "Взять мёд", remindAt = 5_000, updatedAt = 300)
    private val c = Note(id = 3, userId = 1, title = "Вагон", body = "", remindAt = 2_000, updatedAt = 200)
    private val notes = listOf(a, b, c)

    @Test
    fun search_inTitleAndBody() {
        // "мед" is in the title "Медь" and in the body "мёд" (ё == е)
        assertEquals(listOf(2L, 1L), NoteFilter.apply(notes, "МЕД", NoteSort.UPDATED).map { it.id })
        assertEquals(listOf(a), NoteFilter.apply(notes, "лесу", NoteSort.UPDATED))
    }

    @Test
    fun sorts() {
        assertEquals(listOf(2L, 3L, 1L), NoteFilter.apply(notes, "", NoteSort.UPDATED).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), NoteFilter.apply(notes, "", NoteSort.TITLE).map { it.id })
        // soonest reminder first, notes without reminder last
        assertEquals(listOf(3L, 2L, 1L), NoteFilter.apply(notes, "", NoteSort.REMINDER).map { it.id })
    }
}

class WikiApiParseTest {

    @Test
    fun parseRecentChanges_keepsNewestEditPerPage() {
        val json = """
            {"query":{"recentchanges":[
              {"title":"Серебряная руда","revid":32655,"user":"Ermac","timestamp":"2026-12-13T18:01:38Z","comment":"правка"},
              {"title":"Серебряная руда","revid":32654,"user":"Bear","timestamp":"2026-12-13T08:26:02Z","comment":"/* Прочее */"},
              {"title":"Залежи меди","revid":32653,"user":"Bear","timestamp":"2026-12-12T17:23:20Z"}
            ]}}
        """.trimIndent()
        val list = WikiApi.parseRecentChanges(json)
        assertEquals(listOf("Серебряная руда", "Залежи меди"), list.map { it.title })
        assertEquals(32655L, list[0].revId)
        assertEquals("", list[1].comment)
    }
}
