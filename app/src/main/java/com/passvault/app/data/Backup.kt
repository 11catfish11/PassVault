package com.passvault.app.data

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * A backup file carries the logins itself: the passphrase derives the key, so a
 * backup still opens on a new phone where the keystore key is a different one.
 */
object Backup {

    private const val FORMAT = "PASSVAULT-BACKUP"
    private const val VERSION = 1
    private const val ITERATIONS = 150_000
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val SALT_BYTES = 16

    /** Writes the whole vault as one encrypted, passphrase-protected document. */
    fun seal(items: List<VaultItem>, passphrase: CharArray): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, derive(passphrase, salt, ITERATIONS))
        val plain = VaultStore.encodeEnvelope(items).toByteArray(Charsets.UTF_8)
        val sealed = cipher.doFinal(plain)

        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("iterations", ITERATIONS)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .put("data", Base64.encodeToString(sealed, Base64.NO_WRAP))
            .put("logins", items.size)
            .put("createdAt", System.currentTimeMillis())
            .toString(2)
    }

    /**
     * Reads a document [seal] wrote. A wrong passphrase surfaces as
     * [javax.crypto.AEADBadTagException], and a file that is not a backup
     * surfaces as [IllegalArgumentException].
     */
    fun unseal(text: String, passphrase: CharArray): List<VaultItem> {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "That file is not a PassVault backup" }

        val salt = Base64.decode(root.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(root.getString("iv"), Base64.NO_WRAP)
        val data = Base64.decode(root.getString("data"), Base64.NO_WRAP)
        val iterations = root.optInt("iterations", ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, derive(passphrase, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        val plain = cipher.doFinal(data).toString(Charsets.UTF_8)

        return VaultStore.decodeEnvelope(plain)
    }

    private fun derive(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val key = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(key, "AES")
    }
}
