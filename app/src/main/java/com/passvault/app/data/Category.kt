package com.passvault.app.data

/**
 * The folders PassVault files a login into. Nothing here is chosen by the user:
 * [Categorizer] picks one from the title, the site and the notes.
 */
enum class Category(val label: String) {
    Social("Social"),
    Finance("Finance"),
    Work("Work"),
    Shopping("Shopping"),
    Email("Email"),
    Entertainment("Entertainment"),
    Gaming("Gaming"),
    Developer("Developer"),
    Education("Education"),
    Travel("Travel"),
    Health("Health"),
    Government("Government"),
    Other("Other"),
    ;

    companion object {
        /** The category with this name, or [Other] for anything a stored vault names. */
        fun fromName(name: String?): Category = entries.firstOrNull { it.name == name } ?: Other
    }
}
