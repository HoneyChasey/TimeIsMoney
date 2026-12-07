package com.example.timeismoney

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.core.content.edit
import com.example.timeismoney.databinding.ActivitySettingsBinding
import java.util.Currency

class SettingsActivity : BaseActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.back.setOnClickListener { finish() }
        showLanguages()
        showCurrencies()

        // Le clic a déjà basculé l'interrupteur : render() le remet sur l'état réel.
        binding.appLock.setOnClickListener {
            val mode = if (lock.enabled) LockActivity.Mode.REMOVE else LockActivity.Mode.CREATE
            render()
            startActivity(LockActivity.intent(this, mode))
        }
        binding.changeCode.setOnClickListener {
            startActivity(LockActivity.intent(this, LockActivity.Mode.CHANGE))
        }
        binding.fingerprint.setOnClickListener {
            lock.biometric = binding.fingerprint.isChecked
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        protectWindow()
        val available = lock.biometricAvailable
        binding.appLock.isChecked = lock.enabled
        binding.changeCode.visibility = if (lock.enabled) View.VISIBLE else View.GONE
        binding.fingerprint.isEnabled = lock.enabled && available
        binding.fingerprint.isChecked = lock.enabled && available && lock.biometric
        binding.fingerprintHelp.setText(
            if (available) R.string.fingerprint_help else R.string.fingerprint_unavailable
        )
    }

    private fun showLanguages() {
        val tags = resources.getStringArray(R.array.language_tags)
        val current = tags.indexOf(resources.configuration.locales[0].language).coerceAtLeast(0)
        val names = resources.getStringArray(R.array.language_names).toList()
        choose(binding.language, names, current) { setLanguage(tags[it]) }
    }

    private fun showCurrencies() {
        val locale = resources.configuration.locales[0]
        val codes = resources.getStringArray(R.array.currency_codes)
        val prefs = getSharedPreferences("budget", MODE_PRIVATE)
        val names = codes.map {
            val name = Currency.getInstance(it).getDisplayName(locale).replaceFirstChar { c -> c.uppercase() }
            "$it · $name"
        }
        val current = codes.indexOf(prefs.getString("currency", "EUR")).coerceAtLeast(0)
        choose(binding.currency, names, current) { prefs.edit { putString("currency", codes[it]) } }
    }

    private fun choose(spinner: Spinner, labels: List<String>, current: Int, onChange: (Int) -> Unit) {
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        spinner.setSelection(current, false)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            var selected = current
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position == selected) return
                selected = position
                onChange(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
    }
}
