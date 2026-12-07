package com.example.timeismoney

import java.security.SecureRandom
import java.util.Collections
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

fun isValidPin(pin: String) = pin.length == 4 && pin.all { it in '0'..'9' }

/** Le code n'est jamais enregistré, seulement cette empreinte salée. */
fun hashPin(pin: String, salt: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pin.toCharArray(), salt, 100_000, 256))
        .encoded

/** Attente imposée après `failures` échecs : rien avant 5, puis 30 s qui doublent, 1 h au plus. */
fun lockoutMillis(failures: Int): Long =
    if (failures < 5) 0 else (30_000L shl (failures - 5).coerceAtMost(7)).coerceAtMost(3_600_000L)

/** Les dix chiffres dans un ordre imprévisible : la position des doigts ne révèle pas le code. */
fun shuffledDigits(random: java.util.Random = SecureRandom()): List<String> =
    MutableList(10) { it.toString() }.also { Collections.shuffle(it, random) }
