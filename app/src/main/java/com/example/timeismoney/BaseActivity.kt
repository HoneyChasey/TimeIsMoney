package com.example.timeismoney

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity

/** Demande le code au lancement et à chaque retour depuis l'arrière-plan. */
abstract class BaseActivity : AppCompatActivity() {

    protected val lock by lazy { AppLock(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        protectWindow()
    }

    override fun onStart() {
        super.onStart()
        startedScreens++
        if (this !is LockActivity && lock.enabled && !unlocked) {
            startActivity(Intent(this, LockActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        protectWindow()
        // Rien ne doit apparaître le temps que l'écran de code arrive.
        val hidden = this !is LockActivity && lock.enabled && !unlocked
        findViewById<View>(android.R.id.content).visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    override fun onStop() {
        super.onStop()
        startedScreens--
        // Une rotation ou un changement de langue recrée l'écran sans quitter l'app.
        if (startedScreens == 0 && !isChangingConfigurations) unlocked = false
    }

    /** Avec le verrou, ni captures d'écran ni aperçu dans les applications récentes. */
    protected fun protectWindow() {
        if (lock.enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    companion object {
        var unlocked = false
        private var startedScreens = 0
    }
}
