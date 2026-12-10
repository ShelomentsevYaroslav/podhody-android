package com.artem.podhody.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCatalogTest {

    @Test
    fun `history names are prioritized first and deduplicated`() {
        val history = listOf("Моё особое упражнение", "жим штанги лёжа")
        val suggestions = ExerciseCatalog.suggestExercises(
            query = "",
            userHistoryNames = history,
            limit = 10
        )

        assertEquals("Моё особое упражнение", suggestions[0])
        assertEquals("жим штанги лёжа", suggestions[1])
        val benchCount = suggestions.count { it.equals("Жим штанги лёжа", ignoreCase = true) }
        assertEquals(1, benchCount)
    }

    @Test
    fun `query filters case-insensitively and prioritizes prefix matches`() {
        val suggestions = ExerciseCatalog.suggestExercises(
            query = "жим",
            userHistoryNames = emptyList(),
            limit = 6
        )

        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.first().lowercase().startsWith("жим"))
        assertTrue(suggestions.all { it.lowercase().contains("жим") })
    }
}
