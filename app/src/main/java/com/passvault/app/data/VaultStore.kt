package com.passvault.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The whole vault is one AES/GCM blob on disk, sealed with a key that never leaves
 * the Android keystore. Nothing readable is written anywhere: no plaintext fields,
 * no index, no backup (the manifest turns that off too).
 */
class VaultStore(context: Context) {

    private val file = File(context.filesDir, VAULT_FILE)

    /** The saved logins, or null when the file exists but cannot be opened. */
    fun load(): List<VaultItem>? {
        if (!file.exists()) return emptyList()
        return try {
            val plain = VaultCrypto.decrypt(file.readBytes()).toString(Charsets.UTF_8)
            decode(JSONArray(plain))
        } catch (t: Throwable) {
            null
        }
    }

    fun save(items: List<VaultItem>): Boolean {
        return try {
            val plain = encode(items).toString().toByteArray(Charsets.UTF_8)
            val sealed = VaultCrypto.encrypt(plain)
            val temp = File(file.parentFile, "$VAULT_FILE.tmp")
            temp.writeBytes(sealed)
            if (!temp.renameTo(file)) {
                file.delete()
                temp.renameTo(file)
            }
            true
        } catch (t: Throwable) {
            false
        }
    }

    private fun encode(items: List<VaultItem>): JSONArray {
        val array = JSONArray()
        for (item in items) {
            val entry = JSONObject()
            entry.put("id", item.id)
            entry.put("title", item.title)
            entry.put("username", item.username)
            entry.put("password", item.password)
            entry.put("url", item.url)
            entry.put("notes", item.notes)
            entry.put("category", item.category.name)
            entry.put("automatic", item.automatic)
            entry.put("createdAt", item.createdAt)
            entry.put("updatedAt", item.updatedAt)
            array.put(entry)
        }
        return array
    }

    private fun decode(array: JSONArray): List<VaultItem> {
        val items = ArrayList<VaultItem>(array.length())
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            val id = entry.optString("id")
            if (id.isBlank()) continue
            items += VaultItem(
                id = id,
                title = entry.optString("title"),
                username = entry.optString("username"),
                password = entry.optString("password"),
                url = entry.optString("url"),
                notes = entry.optString("notes"),
                category = Category.fromName(entry.optString("category")),
                automatic = entry.optBoolean("automatic", true),
                createdAt = entry.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = entry.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
        return items
    }

    private companion object {
        const val VAULT_FILE = "vault.bin"
    }
}

private object VaultCrypto {

    private const val KEY_ALIAS = "passvault_master_key"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val IV_BYTES = 12

    fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        return iv + cipher.doFinal(plain)
    }

    fun decrypt(sealed: ByteArray): ByteArray {
        require(sealed.size > IV_BYTES) { "Vault file is truncated" }
        val iv = sealed.copyOfRange(0, IV_BYTES)
        val body = sealed.copyOfRange(IV_BYTES, sealed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(body)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE)
        keyStore.load(null, null)
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
