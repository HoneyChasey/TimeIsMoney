package com.example.timeismoney

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

data class Entry(
    val cents: Long,
    val category: String,
    val income: Boolean,
    val time: Long,
    val note: String = "",
)

/** L'ordre suit le tableau `repeat_choices` de strings.xml. */
enum class Repeat { NEVER, WEEKLY, MONTHLY, YEARLY }

/** Opération prévue. `done` compte les échéances déjà passées dans l'historique. */
data class Plan(
    val cents: Long,
    val category: String,
    val income: Boolean,
    val start: LocalDate,
    val repeat: Repeat,
    val done: Int = 0,
    val note: String = "",
) {
    // Calculée depuis `start` : un loyer du 31 retombe sur le 31 après février.
    val next: LocalDate
        get() = when (repeat) {
            Repeat.NEVER -> start
            Repeat.WEEKLY -> start.plusWeeks(done.toLong())
            Repeat.MONTHLY -> start.plusMonths(done.toLong())
            Repeat.YEARLY -> start.plusYears(done.toLong())
        }
}

/** Transforme les échéances arrivées en lignes d'historique ; rend aussi les prévisions restantes. */
fun settle(plans: List<Plan>, today: LocalDate, zone: ZoneId): Pair<List<Entry>, List<Plan>> {
    val due = mutableListOf<Entry>()
    val remaining = plans.mapNotNull { plan ->
        var p = plan
        while (!p.next.isAfter(today)) {
            val time = p.next.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
            due.add(Entry(p.cents, p.category, p.income, time, p.note))
            if (p.repeat == Repeat.NEVER) return@mapNotNull null
            p = p.copy(done = p.done + 1)
        }
        p
    }
    return due to remaining
}

fun Entry.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()

fun inMonth(entries: List<Entry>, month: YearMonth, zone: ZoneId): List<Entry> =
    entries.filter { YearMonth.from(it.date(zone)) == month }.sortedByDescending { it.time }

/** `deleted` : plus proposée à la saisie, mais l'historique garde son emoji et sa couleur. */
data class Category(
    val name: String,
    val emoji: String,
    val color: Int,
    val income: Boolean,
    val deleted: Boolean = false,
) {
    val label get() = "$emoji $name"
}

private fun category(name: String, emoji: String, rgb: Long, income: Boolean = false) =
    Category(name, emoji, (0xFF000000 or rgb).toInt(), income)

val defaultCategories = listOf(
    category("Alimentation", "🍔", 0xF4A100),
    category("Logement", "🏠", 0x3F6FD9),
    category("Transport", "🚗", 0x00A6A6),
    category("Loisirs", "🎮", 0x9C4DCC),
    category("Santé", "💊", 0xE0434B),
    category("Shopping", "🛍️", 0xEC6EAD),
    category("Autres", "📦", 0x8A8F98),
    category("Salaire", "💼", 0x2E9E5B, income = true),
    category("Cadeau", "🎁", 0xE86A33, income = true),
    category("Autres revenus", "💰", 0xB5A000, income = true),
)

/** Catégorie telle qu'affichée : `names` suit l'ordre de `defaultCategories`. Le nom enregistré ne change pas. */
fun translated(category: Category, names: Array<String>): Category {
    val index = defaultCategories.indexOf(category.copy(deleted = false))
    return if (index < 0) category else category.copy(name = names[index])
}

/** Les lignes ne retiennent que le nom : il doit être unique parmi les revenus, ou parmi les dépenses. */
fun nameTaken(categories: List<Category>, name: String, income: Boolean): Boolean =
    categories.any { !it.deleted && it.income == income && it.name.equals(name.trim(), ignoreCase = true) }

/** Indice de la part qui couvre cet angle (0 à 360 degrés), null s'il n'y a rien. */
fun sliceAt(values: List<Long>, angle: Double): Int? {
    val total = values.sum()
    var end = 0L
    values.forEachIndexed { i, value ->
        end += value
        if (angle < end * 360.0 / total) return i
    }
    return null
}

/** "12", "12,5" ou "12.50" -> centimes. null si invalide ou nul. */
fun parseCents(text: String): Long? {
    val s = text.trim().replace(',', '.')
    if (!Regex("""\d{1,9}(\.\d{0,2})?""").matches(s)) return null
    return s.toBigDecimal().movePointRight(2).toLong().takeIf { it > 0 }
}

fun balance(entries: List<Entry>): Long = entries.sumOf { if (it.income) it.cents else -it.cents }

/** Dépenses par catégorie, de la plus grosse à la plus petite. */
fun expensesByCategory(entries: List<Entry>): List<Pair<String, Long>> =
    entries.filterNot { it.income }
        .groupBy { it.category }
        .map { (category, list) -> category to list.sumOf { it.cents } }
        .sortedByDescending { it.second }
