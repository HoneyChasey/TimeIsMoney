package com.example.timeismoney

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.os.SystemClock
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom

/** Réglages du verrou, dans leur propre fichier pour l'exclure des sauvegardes en ligne. */
class AppLock(private val context: Context) {
    private val prefs = context.getSharedPreferences("lock", Context.MODE_PRIVATE)

    val enabled get() = prefs.contains("hash")

    var biometric
        get() = prefs.getBoolean("biometric", false)
        set(value) = prefs.edit { putBoolean("biometric", value) }

    /** Android seul juge de l'empreinte : l'app ne reçoit qu'un oui ou un non. */
    val biometricAvailable
        get() = context.getSystemService(BiometricManager::class.java)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    fun setPin(pin: String) {
        require(isValidPin(pin))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit {
            putString("salt", encode(salt))
            putString("hash", encode(hashPin(pin, salt)))
            remove("failures")
        }
    }

    fun remove() = prefs.edit { clear() }

    /** Millisecondes à attendre avant le prochain essai. Horloge insensible aux changements d'heure. */
    fun waitMillis(): Long {
        val delay = lockoutMillis(prefs.getInt("failures", 0))
        if (delay == 0L) return 0
        val now = SystemClock.elapsedRealtime()
        var start = prefs.getLong("failedAt", now)
        if (now < start) {
            // Le téléphone a redémarré : l'attente repart de zéro.
            start = now
            prefs.edit { putLong("failedAt", now) }
        }
        return (start + delay - now).coerceAtLeast(0)
    }

    fun check(pin: String): Boolean {
        if (waitMillis() > 0) return false
        val salt = Base64.decode(prefs.getString("salt", ""), Base64.NO_WRAP)
        val expected = Base64.decode(prefs.getString("hash", ""), Base64.NO_WRAP)
        val ok = MessageDigest.isEqual(expected, hashPin(pin, salt))
        if (ok) {
            resetFailures()
        } else {
            // commit : tuer l'app juste après un essai ne doit pas l'effacer.
            prefs.edit(commit = true) {
                putInt("failures", prefs.getInt("failures", 0) + 1)
                putLong("failedAt", SystemClock.elapsedRealtime())
            }
        }
        return ok
    }

    fun resetFailures() = prefs.edit { remove("failures") }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
}
