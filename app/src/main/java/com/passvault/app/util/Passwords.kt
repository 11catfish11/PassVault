package com.passvault.app.util

import java.security.SecureRandom
import kotlin.math.log2

/** Suggestions for the password field, and an honest read on what was typed. */
object Passwords {

    enum class Strength(val label: String, val filled: Int, val hint: String) {
        Empty("", 0, ""),
        Weak("Weak", 1, "Easy to guess — make it longer"),
        Fair("Fair", 2, "Workable, but a few more characters help"),
        Good("Good", 3, "Solid for everyday accounts"),
        Strong("Strong", 4, "Long and varied, hard to guess"),
    }

    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#%^&*()-_=+[]{};:,.?"

    private val random = SecureRandom()

    /**
     * A random password of [length] characters, guaranteed to use every selected
     * pool at least once. Ambiguous characters (l, I, 1, O, 0) are left out so a
     * password can be read off a screen and typed somewhere else.
     */
    fun generate(
        length: Int,
        upper: Boolean = true,
        digits: Boolean = true,
        symbols: Boolean = true,
    ): String {
        val pools = ArrayList<String>(4)
        pools += LOWER
        if (upper) pools += UPPER
        if (digits) pools += DIGITS
        if (symbols) pools += SYMBOLS
        val all = pools.joinToString("")

        val size = length.coerceAtLeast(pools.size)
        val chars = CharArray(size)
        for (index in pools.indices) {
            val pool = pools[index]
            chars[index] = pool[random.nextInt(pool.length)]
        }
        for (index in pools.size until size) {
            chars[index] = all[random.nextInt(all.length)]
        }
        for (index in chars.indices.reversed()) {
            val swap = random.nextInt(index + 1)
            val held = chars[index]
            chars[index] = chars[swap]
            chars[swap] = held
        }
        return String(chars)
    }

    /**
     * An entropy estimate in bits, discounted for repeated characters so that
     * "aaaaaaaaaa" does not read as strong. Enough to be a useful warning sign,
     * not a promise about any particular attacker.
     */
    fun strengthOf(password: String): Strength {
        if (password.isEmpty()) return Strength.Empty

        var pool = 0
        if (password.any { it.isLowerCase() }) pool += LOWER.length
        if (password.any { it.isUpperCase() }) pool += UPPER.length
        if (password.any { it.isDigit() }) pool += DIGITS.length
        if (password.any { !it.isLetterOrDigit() }) pool += SYMBOLS.length
        if (pool <= 1) return Strength.Weak

        val unique = password.toSet().size
        val effective = minOf(password.length.toDouble(), unique * 1.5)
        val bits = effective * log2(pool.toDouble())

        return when {
            bits >= 75 -> Strength.Strong
            bits >= 55 -> Strength.Good
            bits >= 35 -> Strength.Fair
            else -> Strength.Weak
        }
    }

    fun suggestedLength(): Int = 16
}
