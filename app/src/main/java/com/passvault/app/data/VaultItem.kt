package com.passvault.app.data

/**
 * One saved login.
 *
 * [automatic] stays true while [category] is the classifier's guess. It turns false
 * the moment someone files the login by hand, so a later edit never moves it back.
 */
data class VaultItem(
    val id: String,
    val title: String,
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val notes: String = "",
    val category: Category = Category.Other,
    val automatic: Boolean = true,
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    /** What the row shows under the title: who you sign in as, else where. */
    val subtitle: String
        get() = when {
            username.isNotBlank() -> username
            url.isNotBlank() -> Categorizer.hostOf(url).ifBlank { url }
            else -> "No username or site yet"
        }

    companion object {
        fun draft(id: String): VaultItem = VaultItem(id = id, title = "")
    }
}
