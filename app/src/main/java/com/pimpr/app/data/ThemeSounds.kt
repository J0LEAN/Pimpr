package com.pimpr.app.data

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import com.pimpr.app.data.catalog.ImageThemes
import com.pimpr.app.model.Theme
import com.pimpr.app.services

enum class SoundKind(val part: String, val label: String, val icon: String, val type: Int) {
    RING("ring", "Sonnerie", "call", RingtoneManager.TYPE_RINGTONE),
    NOTIFICATION("notif", "Notification", "chat_bubble", RingtoneManager.TYPE_NOTIFICATION),
    ALARM("alarm", "Réveil", "alarm", RingtoneManager.TYPE_ALARM),
}

/**
 * Installe les sons d'un thème comme sons du téléphone. Le fichier est copié dans les sons partagés
 * (Android le lit même quand Pimpr est fermé), puis choisi comme son par défaut.
 */
object ThemeSounds {
    /** Copier un son sans demander l'accès au stockage n'est possible qu'à partir d'Android 10. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 29

    fun allowed(context: Context): Boolean = Settings.System.canWrite(context)

    fun permissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))

    @SuppressLint("DiscouragedApi")
    fun rawId(context: Context, theme: Theme, kind: SoundKind): Int =
        context.resources.getIdentifier(ImageThemes.res(theme.id, "s_${kind.part}"), "raw", context.packageName)

    private fun currentUri(context: Context, kind: SoundKind): Uri? =
        runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, kind.type) }.getOrNull()

    /** Un son refait dans une nouvelle version de l'appli change de taille : l'ancienne copie n'est alors plus reprise. */
    private fun key(context: Context, theme: Theme, kind: SoundKind): String {
        val size = runCatching { context.resources.openRawResourceFd(rawId(context, theme, kind)).use { it.length } }.getOrDefault(0L)
        return "${kind.name}_$size"
    }

    /** Les sons du téléphone que Pimpr a remplacés et que l'on peut remettre, quel que soit le thème. */
    fun replaced(context: Context): Set<SoundKind> = SoundKind.entries.filter { kind ->
        val prefs = context.services.prefs
        prefs.previousSound(kind.name) != null && currentUri(context, kind)?.let { prefs.isOurSound(plain(it)) } == true
    }.toSet()

    /** Les sons de ce thème qui sont en service sur le téléphone. */
    fun active(context: Context, theme: Theme): Set<SoundKind> = SoundKind.entries.filter { kind ->
        val ours = context.services.prefs.soundUri(theme.id, key(context, theme, kind)) ?: return@filter false
        currentUri(context, kind)?.let(::plain) == plain(Uri.parse(ours))
    }.toSet()

    /** Android ajoute parfois des paramètres à l'adresse du son : on compare sans eux. */
    private fun plain(uri: Uri): String = uri.buildUpon().clearQuery().build().toString()

    private fun folder(kind: SoundKind) = when (kind) {
        SoundKind.RING -> "Ringtones"; SoundKind.NOTIFICATION -> "Notifications"; SoundKind.ALARM -> "Alarms"
    }

    /** Le son dans les sons partagés du téléphone ; copié la première fois, retrouvé ensuite. */
    private fun shared(context: Context, theme: Theme, kind: SoundKind): Uri {
        check(Build.VERSION.SDK_INT >= 29)
        val resolver = context.contentResolver
        val prefs = context.services.prefs
        prefs.soundUri(theme.id, key(context, theme, kind))?.let(Uri::parse)?.let { known ->
            if (runCatching { resolver.openFileDescriptor(known, "r")?.use { true } }.getOrNull() == true) return known
        }
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "Pimpr ${theme.name} ${kind.label}.ogg")
            put(MediaStore.Audio.Media.TITLE, "${theme.name} (Pimpr)")
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/ogg")
            put(MediaStore.Audio.Media.RELATIVE_PATH, folder(kind) + "/Pimpr")
            put(MediaStore.Audio.Media.IS_RINGTONE, kind == SoundKind.RING)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, kind == SoundKind.NOTIFICATION)
            put(MediaStore.Audio.Media.IS_ALARM, kind == SoundKind.ALARM)
            put(MediaStore.Audio.Media.IS_MUSIC, false)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(collection, values)) { "son refusé" }
        try {
            checkNotNull(resolver.openOutputStream(uri)).use { out -> context.resources.openRawResource(rawId(context, theme, kind)).use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        val stable = ContentUris.withAppendedId(collection, ContentUris.parseId(uri))
        prefs.setSoundUri(theme.id, key(context, theme, kind), stable.toString())
        return stable
    }

    /** Met le son du thème en service. Le son d'avant est gardé en mémoire pour pouvoir le remettre. */
    fun install(context: Context, theme: Theme, kind: SoundKind): Boolean = runCatching {
        val prefs = context.services.prefs
        val uri = shared(context, theme, kind)
        val before = currentUri(context, kind)
        val pimpr = before != null && prefs.isOurSound(plain(before))
        RingtoneManager.setActualDefaultRingtoneUri(context, kind.type, uri)
        if (!pimpr) prefs.setPreviousSound(kind.name, before?.toString().orEmpty())
    }.isSuccess

    /** Remet le son que le téléphone avait avant Pimpr. */
    fun restore(context: Context, kind: SoundKind): Boolean = runCatching {
        val before = checkNotNull(context.services.prefs.previousSound(kind.name))
        RingtoneManager.setActualDefaultRingtoneUri(context, kind.type, before.takeIf { it.isNotEmpty() }?.let(Uri::parse))
    }.isSuccess
}
