package com.example.timeismoney

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class BudgetTest {
    @Test
    fun parseCents_acceptsCommaAndRejectsGarbage() {
        assertEquals(1250L, parseCents("12,5"))
        assertEquals(1999L, parseCents("19.99"))
        for (bad in listOf("", "0", "-3", "1,234", "1.2.3", "abc")) assertEquals(bad, null, parseCents(bad))
    }

    @Test
    fun categoryNames_areUniquePerKind() {
        assertEquals(true, nameTaken(defaultCategories, " transport ", income = false))
        assertEquals(false, nameTaken(defaultCategories, "Transport", income = true))
        assertEquals(false, nameTaken(defaultCategories, "Animaux", income = false))
    }

    @Test
    fun monthlyPlan_keepsDayOfMonth_andSettlesOnlyOnce() {
        val rent = Plan(500, "Logement", false, LocalDate.of(2027, 1, 31), Repeat.MONTHLY)
        val (due, remaining) = settle(listOf(rent), LocalDate.of(2027, 3, 31), ZoneOffset.UTC)
        assertEquals(
            listOf("2027-01-31", "2027-02-28", "2027-03-31"),
            due.map { it.date(ZoneOffset.UTC).toString() },
        )
        assertEquals(LocalDate.of(2027, 4, 30), remaining.single().next)
        assertEquals(0, settle(remaining, LocalDate.of(2027, 3, 31), ZoneOffset.UTC).first.size)
        assertEquals(1, inMonth(due, YearMonth.of(2027, 2), ZoneOffset.UTC).size)
    }

    @Test
    fun oneOffPlan_waitsForItsDate_thenDisappears() {
        val plan = Plan(100, "Autres", false, LocalDate.of(2027, 5, 10), Repeat.NEVER, note = "Cadeau Léa")
        assertEquals(listOf(plan), settle(listOf(plan), LocalDate.of(2027, 5, 9), ZoneOffset.UTC).second)
        val (due, remaining) = settle(listOf(plan), LocalDate.of(2027, 5, 10), ZoneOffset.UTC)
        assertEquals("Cadeau Léa", due.single().note)
        assertEquals(emptyList<Plan>(), remaining)
    }

    @Test
    fun sliceAt_findsTheTouchedSlice() {
        val values = listOf(50L, 25L, 25L)
        assertEquals(0, sliceAt(values, 0.0))
        assertEquals(1, sliceAt(values, 180.0))
        assertEquals(2, sliceAt(values, 359.9))
        assertEquals(null, sliceAt(emptyList(), 10.0))
    }

    @Test
    fun totals() {
        val entries = listOf(
            Entry(100_000, "Salaire", true, 0),
            Entry(2_000, "Transport", false, 0),
            Entry(3_000, "Loisirs", false, 0),
            Entry(1_500, "Transport", false, 0),
        )
        assertEquals(93_500L, balance(entries))
        assertEquals(listOf("Transport" to 3_500L, "Loisirs" to 3_000L), expensesByCategory(entries))
    }
}
