package com.example.timeismoney

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.graphics.ColorUtils
import com.example.timeismoney.databinding.ActivityMainBinding
import com.example.timeismoney.databinding.DialogCategoryBinding
import com.example.timeismoney.databinding.DialogEntryBinding
import com.example.timeismoney.databinding.HeaderBinding
import com.example.timeismoney.databinding.ItemRowBinding
import com.google.android.material.tabs.TabLayout
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale

private class Row(
    val category: Category,
    val cents: Long,
    val subtitle: String,
    val delete: () -> Unit,
)

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var header: HeaderBinding
    private lateinit var adapter: ArrayAdapter<Row>
    private val prefs by lazy { getSharedPreferences("budget", MODE_PRIVATE) }
    private val store by lazy { Store(prefs) }
    private val locale: Locale get() = resources.configuration.locales[0]
    // En euros tant que rien n'est choisi : les montants déjà saisis l'étaient en euros.
    private val currency: Currency get() = Currency.getInstance(prefs.getString("currency", "EUR"))
    private val dayFormat get() = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    private val monthFormat get() = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    private val zone get() = ZoneId.systemDefault()

    // Décalage par rapport au mois en cours : 0 suit tout seul le changement de mois.
    private var monthOffset = 0L
    private var selectedCategory: String? = null
    private val upcoming get() = binding.tabs.selectedTabPosition == 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Anglais par défaut, quelle que soit la langue du téléphone.
        if (AppCompatDelegate.getApplicationLocales().isEmpty) setLanguage("en")
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        monthOffset = savedInstanceState?.getLong("month") ?: 0L

        header = HeaderBinding.inflate(layoutInflater, binding.list, false)
        header.addIncome.setOnClickListener { showAddDialog(income = true) }
        header.addExpense.setOnClickListener { showAddDialog(income = false) }
        header.planIncome.setOnClickListener { showAddDialog(income = true) }
        header.planExpense.setOnClickListener { showAddDialog(income = false) }
        header.previousMonth.setOnClickListener { monthOffset--; refresh() }
        header.nextMonth.setOnClickListener { monthOffset++; refresh() }
        header.pie.onSelect = ::selectCategory
        header.showAll.setOnClickListener { selectCategory(null) }
        binding.settings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        binding.list.addHeaderView(header.root, null, false)

        adapter = object : ArrayAdapter<Row>(this, 0) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView?.let { ItemRowBinding.bind(it) }
                    ?: ItemRowBinding.inflate(layoutInflater, parent, false)
                val item = getItem(position)!!
                val amount = "${if (item.category.income) "+" else "-"}${format(item.cents)}"
                val summary = getString(R.string.summary_line, item.category.label, amount)
                row.icon.text = item.category.emoji
                row.icon.background = circle(ColorUtils.setAlphaComponent(item.category.color, 50))
                row.title.text = item.category.name
                row.subtitle.text = item.subtitle
                row.amount.text = amount
                row.amount.setTextColor(getColor(if (item.category.income) R.color.income else R.color.label))
                row.delete.contentDescription = "${getString(R.string.delete)} $summary"
                row.delete.setOnClickListener { confirm(R.string.delete_title, summary, item.delete) }
                return row.root
            }
        }
        binding.list.adapter = adapter

        if (savedInstanceState?.getBoolean("upcoming") == true) binding.tabs.getTabAt(1)?.select()
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = refresh()
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        settlePlans()
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("month", monthOffset)
        outState.putBoolean("upcoming", upcoming)
    }

    private fun settlePlans() {
        val (due, remaining) = settle(store.plans, LocalDate.now(), zone)
        if (due.isEmpty()) return
        store.entries.addAll(0, due)
        store.plans.clear()
        store.plans.addAll(remaining)
        store.save()
    }

    private fun selectCategory(name: String?) {
        selectedCategory = name
        refresh()
    }

    private fun details(date: LocalDate, note: String, extra: String = "") =
        date.format(dayFormat) + extra + if (note.isEmpty()) "" else "\n$note"

    private fun format(cents: Long): String {
        val money = NumberFormat.getCurrencyInstance(locale)
        money.currency = currency
        // Toujours deux décimales, y compris en yens : on affiche ce qui a été saisi.
        money.minimumFractionDigits = 2
        money.maximumFractionDigits = 2
        return money.format(BigDecimal.valueOf(cents, 2))
    }

    private fun shown(category: Category) =
        translated(category, resources.getStringArray(R.array.default_category_names))

    // Le résultat porte le nom enregistré ; passer par shown() avant de l'afficher.
    private fun find(name: String, income: Boolean) =
        store.categories.lastOrNull { it.income == income && it.name == name }
            ?: Category(name, "❔", Color.GRAY, income)

    private fun circle(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    private fun confirm(title: Int, message: String, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.delete) { _, _ -> action() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showAddDialog(income: Boolean) {
        val form = DialogEntryBinding.inflate(layoutInflater)
        fun choices() = store.categories.filter { it.income == income && !it.deleted }
        fun showChoices() {
            form.category.adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, choices().map { shown(it).label })
        }
        showChoices()
        form.newCategory.setOnClickListener {
            showCategoryDialog(income) {
                showChoices()
                form.category.setSelection(choices().lastIndex)
            }
        }
        form.deleteCategory.setOnClickListener {
            val category = choices()[form.category.selectedItemPosition]
            if (choices().size == 1) {
                Toast.makeText(this, R.string.last_category, Toast.LENGTH_LONG).show()
            } else {
                confirm(R.string.delete_category_title, getString(R.string.delete_category_message, shown(category).label)) {
                    store.categories[store.categories.indexOf(category)] = category.copy(deleted = true)
                    store.save()
                    showChoices()
                }
            }
        }

        val today = LocalDate.now()
        var date = if (upcoming) today.plusDays(1) else today
        fun showDate() {
            form.date.text = getString(R.string.date_button, date.format(dayFormat))
        }
        showDate()
        form.date.setOnClickListener {
            val picker = DatePickerDialog(this, { _, year, month, day ->
                date = LocalDate.of(year, month + 1, day)
                showDate()
            }, date.year, date.monthValue - 1, date.dayOfMonth)
            // Un an en arrière au plus, pour qu'une répétition ne crée pas des milliers de lignes.
            picker.datePicker.minDate = today.minusYears(1).atStartOfDay(zone).toInstant().toEpochMilli()
            picker.show()
        }

        form.amount.hint = getString(R.string.amount, currency.getSymbol(locale))

        val dialog = AlertDialog.Builder(this)
            .setTitle(
                when {
                    upcoming -> if (income) R.string.plan_income else R.string.plan_expense
                    income -> R.string.add_income
                    else -> R.string.add_expense
                }
            )
            .setView(form.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .show()
        // Listener posé après show() pour que la fenêtre reste ouverte si le montant est invalide.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val cents = parseCents(form.amount.text.toString())
            if (cents == null) {
                form.amount.error = getString(R.string.invalid_amount)
                return@setOnClickListener
            }
            val category = choices()[form.category.selectedItemPosition].name
            val repeat = Repeat.entries[form.repeat.selectedItemPosition]
            store.plans.add(Plan(cents, category, income, date, repeat, note = form.note.text.toString().trim()))
            settlePlans()
            store.save()
            dialog.dismiss()
            selectedCategory = null
            // Montre l'endroit où la ligne vient d'arriver.
            val future = date.isAfter(LocalDate.now())
            if (!future) monthOffset = ChronoUnit.MONTHS.between(YearMonth.now(), YearMonth.from(date))
            binding.tabs.getTabAt(if (future) 1 else 0)?.select()
            refresh()
        }
    }

    private fun showCategoryDialog(income: Boolean, onCreated: () -> Unit) {
        val form = DialogCategoryBinding.inflate(layoutInflater)
        val names = resources.getStringArray(R.array.color_names)
        val colors = resources.getStringArray(R.array.color_values).map { Color.parseColor(it) }
        val size = (48 * resources.displayMetrics.density).toInt()
        var selected = 0
        val swatches = colors.mapIndexed { i, color ->
            TextView(this).apply {
                background = circle(color)
                gravity = Gravity.CENTER
                textSize = 22f
                setTextColor(Color.WHITE)
                contentDescription = names[i]
                layoutParams = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    setMargins(size / 12, size / 12, size / 12, size / 12)
                }
            }
        }
        fun showSelection() = swatches.forEachIndexed { i, swatch ->
            swatch.text = if (i == selected) "✓" else ""
            swatch.isSelected = i == selected
        }
        swatches.forEachIndexed { i, swatch ->
            swatch.setOnClickListener { selected = i; showSelection() }
            form.colors.addView(swatch)
        }
        showSelection()

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.new_category)
            .setView(form.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = form.name.text.toString().trim()
            val emoji = form.emoji.text.toString().trim()
            when {
                name.isEmpty() -> form.name.error = getString(R.string.required)
                nameTaken(store.categories, name, income) ||
                    nameTaken(store.categories.map(::shown), name, income) -> form.name.error = getString(R.string.name_taken)
                emoji.isEmpty() -> form.emoji.error = getString(R.string.required)
                else -> {
                    // Recréer une catégorie supprimée remplace l'ancienne.
                    store.categories.removeAll { it.income == income && it.name == name }
                    store.categories.add(Category(name, emoji, colors[selected], income))
                    store.save()
                    onCreated()
                    dialog.dismiss()
                }
            }
        }
    }

    private fun refresh() {
        header.monthPanel.visibility = if (upcoming) View.GONE else View.VISIBLE
        header.upcomingPanel.visibility = if (upcoming) View.VISIBLE else View.GONE
        val rows = if (upcoming) upcomingRows() else showMonth()
        adapter.clear()
        adapter.addAll(rows)
    }

    private fun upcomingRows(): List<Row> {
        header.noUpcoming.visibility = if (store.plans.isEmpty()) View.VISIBLE else View.GONE
        val repeats = resources.getStringArray(R.array.repeat_choices)
        return store.plans.sortedBy { it.next }.map { plan ->
            Row(
                shown(find(plan.category, plan.income)),
                plan.cents,
                details(plan.next, plan.note, " · ${repeats[plan.repeat.ordinal]}"),
            ) {
                store.plans.remove(plan)
                store.save()
                refresh()
            }
        }
    }

    private fun showMonth(): List<Row> {
        val month = YearMonth.now().plusMonths(monthOffset)
        val entries = inMonth(store.entries, month, zone)
        header.month.text = month.format(monthFormat).replaceFirstChar { it.uppercase() }
        header.balance.text = format(balance(entries))
        header.totals.text = getString(
            R.string.totals,
            format(entries.filter { it.income }.sumOf { it.cents }),
            format(entries.filterNot { it.income }.sumOf { it.cents }),
        )

        val byCategory = expensesByCategory(entries)
        val total = byCategory.sumOf { it.second }
        header.noExpense.visibility = if (total == 0L) View.VISIBLE else View.GONE
        header.pie.visibility = if (total == 0L) View.GONE else View.VISIBLE
        val slices = byCategory.map { (name, cents) -> Slice(name, shown(find(name, income = false)), cents) }
        // La sélection tombe si la catégorie n'a plus de dépense ce mois-ci.
        val chosen = slices.firstOrNull { it.key == selectedCategory }
        selectedCategory = chosen?.key
        header.pie.slices = slices
        header.pie.show(chosen)
        header.historyTitle.text =
            chosen?.let { getString(R.string.history_of, it.category.label) } ?: getString(R.string.history)
        header.showAll.visibility = if (chosen == null) View.GONE else View.VISIBLE
        header.legend.removeAllViews()
        val dot = (12 * resources.displayMetrics.density).toInt()
        for ((name, cents) in byCategory.filter { chosen == null || it.first == selectedCategory }) {
            val category = shown(find(name, income = false))
            val percent = ((cents * 100 + total / 2) / total).toInt()
            // Nom à gauche, montant à droite : les montants s'alignent en colonne.
            val label = TextView(this).apply {
                val share = NumberFormat.getPercentInstance(locale).format(percent / 100.0)
                text = SpannableString("${category.label}  $share").apply {
                    setSpan(ForegroundColorSpan(getColor(R.color.secondary)), length - share.length, length, 0)
                }
                textSize = 15f
                setTextColor(getColor(R.color.label))
                val bullet = circle(category.color).apply { setBounds(0, 0, dot, dot) }
                setCompoundDrawablesRelative(bullet, null, null, null)
                compoundDrawablePadding = dot
            }
            val amount = TextView(this).apply {
                text = format(cents)
                textSize = 15f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(getColor(R.color.label))
                setPadding(dot, 0, 0, 0)
            }
            header.legend.addView(LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dot * 4
                setPadding(0, dot / 4, 0, dot / 4)
                addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(amount)
                setOnClickListener { selectCategory(name) }
            })
        }

        val shown = entries.filter { chosen == null || (!it.income && it.category == selectedCategory) }
        return shown.map { entry ->
            Row(shown(find(entry.category, entry.income)), entry.cents, details(entry.date(zone), entry.note)) {
                store.entries.remove(entry)
                store.save()
                refresh()
            }
        }
    }
}
