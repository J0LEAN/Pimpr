package com.pimpr.app.launcher

import android.content.Context
import android.os.Build
import com.pimpr.app.BuildConfig
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Garde une trace des plantages sur le téléphone, sans rien envoyer. Sert aussi de garde-fou : un écran
 * d'accueil qui plante en boucle rendrait le téléphone difficile à utiliser.
 */
class CrashLog(private val dir: File) {
    constructor(context: Context) : this(context.filesDir)

    private val log get() = File(dir, "crashes.txt")
    private val times get() = File(dir, "crash-times.txt")

    fun install() {
        val next = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { record(error, System.currentTimeMillis()) }
            next?.uncaughtException(thread, error)
        }
    }

    fun record(error: Throwable, now: Long) {
        times.writeText((recent() + now).takeLast(KEEP).joinToString("\n"))
        val date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
        val entry = "$date · Pimpr ${BuildConfig.VERSION_NAME} · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}\n${error.stackTraceToString().take(6_000)}\n\n"
        log.writeText((entry + read()).take(60_000))
    }

    private fun recent(): List<Long> = runCatching { times.readLines().mapNotNull { it.toLongOrNull() } }.getOrDefault(emptyList())

    /** Plusieurs plantages d'affilée : mieux vaut un écran de secours qu'une boucle. */
    fun isLooping(now: Long): Boolean = recent().count { now - it in 0..WINDOW_MS } >= KEEP

    fun forgive() { times.delete() }

    fun read(): String = runCatching { log.readText() }.getOrDefault("")

    fun clear() { log.delete(); times.delete() }

    private companion object {
        const val KEEP = 3
        const val WINDOW_MS = 60_000L
    }
}
