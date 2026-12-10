package com.passvault.app.data

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Keeps the last crash on disk so the app can show what went wrong instead of
 * dying quietly. Only the stack trace is written: nothing from the vault.
 */
class CrashLog(context: Context) {

    private val file = File(context.filesDir, "last-crash.txt")

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, thrown ->
            runCatching { record(thread, thrown) }
            previous?.uncaughtException(thread, thrown)
        }
    }

    fun read(): String? {
        if (!file.exists()) return null
        return runCatching { file.readText().trim().ifEmpty { null } }.getOrNull()
    }

    fun clear() {
        runCatching { file.delete() }
    }

    private fun record(thread: Thread, thrown: Throwable) {
        val text = StringWriter()
        PrintWriter(text).use { writer ->
            writer.println("When: ${System.currentTimeMillis()}")
            writer.println("Thread: ${thread.name}")
            thrown.printStackTrace(writer)
        }
        file.writeText(text.toString())
    }
}
