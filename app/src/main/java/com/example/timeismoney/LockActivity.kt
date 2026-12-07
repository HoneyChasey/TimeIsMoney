package com.example.timeismoney

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Bundle
import android.os.CancellationSignal
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import androidx.activity.addCallback
import com.example.timeismoney.databinding.ActivityLockBinding

/** Le même écran sert à déverrouiller et à créer, changer ou retirer le code. */
class LockActivity : BaseActivity() {

    enum class Mode { UNLOCK, CREATE, CHANGE, REMOVE }

    private enum class Step(val title: Int) {
        ENTER(R.string.enter_code),
        CURRENT(R.string.current_code),
        NEW(R.string.new_code),
        CONFIRM(R.string.confirm_code),
    }

    private lateinit var binding: ActivityLockBinding
    private lateinit var step: Step
    private var entered = ""
    private val digitKeys = mutableListOf<Button>()
    private var firstCode = ""
    private var prompted = false
    private val mode by lazy { Mode.valueOf(intent.getStringExtra(MODE) ?: Mode.UNLOCK.name) }
    private val fingerprint get() = mode == Mode.UNLOCK && lock.biometric && lock.biometricAvailable
    private val check = Runnable { submit() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Retour quitte l'app au lieu de passer le verrou ; ailleurs, il annule.
        onBackPressedDispatcher.addCallback(this) {
            if (mode == Mode.UNLOCK) moveTaskToBack(true) else finish()
        }
        buildKeypad()
        show(
            when (mode) {
                Mode.UNLOCK -> Step.ENTER
                Mode.CREATE -> Step.NEW
                else -> Step.CURRENT
            }
        )
    }

    override fun onResume() {
        super.onResume()
        binding.keypad.findViewWithTag<View>(FINGERPRINT).visibility =
            if (fingerprint) View.VISIBLE else View.INVISIBLE
        if (fingerprint && !prompted) {
            prompted = true
            askFingerprint()
        }
    }

    override fun onRestart() {
        super.onRestart()
        shuffleKeys()
    }

    override fun onStop() {
        super.onStop()
        prompted = false
        // Quitter l'app annule la saisie : personne ne doit reprendre un changement de code commencé.
        if (mode != Mode.UNLOCK && !isChangingConfigurations) finish()
    }

    private fun buildKeypad() {
        val density = resources.displayMetrics.density
        val size = (72 * density).toInt()
        val gap = (10 * density).toInt()
        for (key in listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", FINGERPRINT, "0", ERASE)) {
            val button = Button(this, null, android.R.attr.borderlessButtonStyle).apply {
                tag = key
                text = key
                textSize = 28f
                setTextColor(getColor(R.color.label))
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                if (key != FINGERPRINT && key != ERASE) {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(getColor(R.color.card))
                    }
                }
                layoutParams = GridLayout.LayoutParams().apply {
                    width = size
                    height = size
                    setMargins(gap, gap / 2, gap, gap / 2)
                }
            }
            when (key) {
                FINGERPRINT -> {
                    button.contentDescription = getString(R.string.use_fingerprint)
                    button.setOnClickListener { askFingerprint() }
                }
                ERASE -> {
                    button.contentDescription = getString(R.string.delete)
                    button.setOnClickListener { type(entered.dropLast(1)) }
                }
                else -> {
                    // Le chiffre affiché change à chaque mélange : on lit le texte au moment du clic.
                    button.setOnClickListener { type(entered + button.text) }
                    digitKeys += button
                }
            }
            binding.keypad.addView(button)
        }
    }

    private fun shuffleKeys() {
        digitKeys.zip(shuffledDigits()).forEach { (button, digit) -> button.text = digit }
    }

    private fun type(code: String) {
        // Quatre chiffres saisis : on attend le résultat avant d'accepter autre chose.
        if (entered.length == 4) return
        entered = code
        showDots()
        // Court délai pour voir le dernier cercle se remplir.
        if (entered.length == 4) binding.root.postDelayed(check, 150)
    }

    private fun showDots() {
        for (i in 0 until binding.dots.childCount) {
            binding.dots.getChildAt(i).setBackgroundResource(
                if (i < entered.length) R.drawable.dot_filled else R.drawable.dot_empty
            )
        }
        binding.dots.contentDescription = getString(R.string.digits_entered, entered.length)
    }

    private fun show(next: Step, error: String? = null) {
        step = next
        entered = ""
        showDots()
        shuffleKeys()
        binding.title.setText(next.title)
        binding.message.text = error ?: if (next == Step.NEW) getString(R.string.forgot_warning) else ""
        binding.message.setTextColor(getColor(if (error == null) R.color.secondary else R.color.danger))
    }

    private fun submit() {
        val code = entered
        if (!isValidPin(code)) return
        when (step) {
            Step.ENTER, Step.CURRENT -> if (lock.check(code)) accepted() else show(step, refusal())
            Step.NEW -> {
                firstCode = code
                show(Step.CONFIRM)
            }
            Step.CONFIRM -> if (code == firstCode) {
                lock.setPin(code)
                unlocked = true
                finish()
            } else {
                show(Step.NEW, getString(R.string.codes_differ))
            }
        }
    }

    private fun refusal(): String {
        val wait = lock.waitMillis()
        return if (wait > 0) getString(R.string.wait, (wait + 999) / 1000) else getString(R.string.wrong_code)
    }

    private fun accepted() {
        when (mode) {
            Mode.CHANGE -> show(Step.NEW)
            Mode.REMOVE -> {
                lock.remove()
                finish()
            }
            else -> {
                unlocked = true
                finish()
            }
        }
    }

    private fun askFingerprint() {
        BiometricPrompt.Builder(this)
            .setTitle(getString(R.string.unlock_title))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButton(getString(R.string.use_code), mainExecutor) { _, _ -> }
            .build()
            .authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    lock.resetFailures()
                    unlocked = true
                    finish()
                }
            })
    }

    override fun onDestroy() {
        binding.root.removeCallbacks(check)
        super.onDestroy()
    }

    companion object {
        private const val MODE = "mode"
        private const val FINGERPRINT = "👆"
        private const val ERASE = "⌫"

        fun intent(context: Context, mode: Mode): Intent =
            Intent(context, LockActivity::class.java).putExtra(MODE, mode.name)
    }
}
