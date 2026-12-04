package com.fuwanime

import com.fuwanime.data.dedupeByMediaTitle
import com.fuwanime.data.normalizeMediaTitle
import com.fuwanime.data.sameMediaTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleMatcherTest {
    @Test
    fun normalizeStripsTagsAndDiacritics() {
        assertEquals("isekai doraku ni akitara", normalizeMediaTitle("Isekai Dōraku ni Akitara [LN] (Sub Indo)"))
        assertEquals("tensei shitara slime datta ken", normalizeMediaTitle("Tensei Shitara Slime Datta Ken (Bahasa Indonesia)"))
    }

    @Test
    fun preservesDistinctSeasonNumbers() {
        assertFalse(sameMediaTitle("Jujutsu Kaisen Season 1", "Jujutsu Kaisen Season 2"))
        assertTrue(sameMediaTitle("Jujutsu Kaisen Season 2 [Sub Indo]", "Jujutsu Kaisen Season 2"))
    }

    @Test
    fun matchesAltTitlesAndContainment() {
        assertTrue(
            sameMediaTitle(
                "Solo Leveling",
                "Ore dake Level Up na Ken",
                listOf("Solo Leveling"),
            ),
        )
        assertTrue(sameMediaTitle("Kurasu de Nibanme ni Kawaii Onna no Ko", "Kurasu de Nibanme ni Kawaii Onna no Ko to Tomodachi ni Natta"))
    }

    @Test
    fun dedupeKeepsFirstPrioritySource() {
        data class Item(val id: String, val title: String, val alts: List<String> = emptyList())
        val items = listOf(
            Item("main:1", "Frieren: Beyond Journey's End [Sub Indo]"),
            Item("ak:1", "Frieren Beyond Journeys End"),
            Item("kr:2", "Solo Leveling Season 2"),
            Item("ak:2", "Solo Leveling Season 1"),
        )
        val deduped = dedupeByMediaTitle(items, { it.title }, { it.alts })
        assertEquals(listOf("main:1", "kr:2", "ak:2"), deduped.map { it.id })
    }

    @Test
    fun dedupe300ItemsWithAltsIsFast() {
        data class Item(val id: String, val title: String, val alts: List<String>)
        val items = (1..300).map { i ->
            val mod = (i % 220).toString().padStart(3, '0')
            Item(
                id = "src:$i",
                title = "Anime Example Title Number $mod [Sub Indo] (TV)",
                alts = (1..5).map { j -> "Alternative Title $mod Variant $j" },
            )
        }
        val startMs = System.nanoTime()
        val deduped = dedupeByMediaTitle(items, { it.title }, { it.alts })
        val elapsedMs = (System.nanoTime() - startMs) / 1_000_000L
        assertEquals(220, deduped.size)
        assertTrue("Expected dedupe of 300 items x 5 alts < 200ms, took ${elapsedMs}ms", elapsedMs < 200L)
    }
}
