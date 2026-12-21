package com.pimpr.app.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Telephony
import android.telecom.TelecomManager
import com.pimpr.app.data.AppGlyphs
import com.pimpr.app.data.catalog.IconPacks
import java.text.Normalizer

/** Une appli que l'on peut lancer. [user] distingue le profil personnel du profil professionnel ou d'un double. */
data class LaunchApp(
    val key: String,
    val pkg: String,
    val label: String,
    val glyph: String?,
    val component: ComponentName? = null,
    val user: UserHandle? = null,
    /** Change à chaque mise à jour de l'appli, pour ne pas garder une ancienne icône. */
    val version: Long = 0L,
) {
    /** Répartit les couleurs du pack : stable quelle que soit la place de l'appli. */
    val tint: Int get() = pkg.hashCode()
}

/** Lit, lance et gère les applis du téléphone. */
class LaunchApps(private val context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)

    fun load(): List<LaunchApp> = launcher.profiles.flatMap { user ->
        val serial = users.getSerialNumberForUser(user)
        // Un profil verrouillé ou en pause peut refuser de répondre : on montre alors les autres.
        runCatching { launcher.getActivityList(null, user) }.getOrDefault(emptyList()).map { info ->
            val pkg = info.componentName.packageName
            val label = info.label?.toString()?.ifBlank { null } ?: pkg
            val system = info.applicationInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            LaunchApp(
                key = key(info.componentName, serial),
                pkg = pkg, label = label, glyph = AppGlyphs.launcherGlyph(pkg, label, system),
                component = info.componentName, user = user,
                version = runCatching { context.packageManager.getPackageInfo(pkg, 0).lastUpdateTime }.getOrDefault(0L),
            )
        }
    }.sortedBy { fold(it.label) }

    /** L'icône d'origine, utile seulement quand le thème n'a ni dessin ni logo pour cette appli. */
    fun originalIcon(app: LaunchApp): Drawable? = runCatching {
        launcher.getActivityList(app.pkg, app.user ?: Process.myUserHandle()).firstOrNull { it.componentName == app.component }?.getIcon(0)
    }.getOrNull()

    fun start(app: LaunchApp, options: Bundle?): Boolean =
        runCatching { launcher.startMainActivity(app.component, app.user ?: Process.myUserHandle(), null, options) }.isSuccess

    fun showInfo(app: LaunchApp): Boolean =
        runCatching { launcher.startAppDetailsActivity(app.component, app.user ?: Process.myUserHandle(), null, null) }.isSuccess

    fun uninstall(app: LaunchApp): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.pkg, null))
                .putExtra(Intent.EXTRA_USER, app.user).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.isSuccess

    fun isRemovable(app: LaunchApp): Boolean =
        runCatching { context.packageManager.getApplicationInfo(app.pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM == 0 }.getOrDefault(false)

    fun watch(onChange: () -> Unit): LauncherApps.Callback {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = onChange()
        }
        launcher.registerCallback(callback)
        return callback
    }

    fun unwatch(callback: LauncherApps.Callback) = launcher.unregisterCallback(callback)

    /** Téléphone, messages, navigateur et appareil photo : l'appli par défaut, sinon la première qui en a l'air. */
    fun defaultDock(apps: List<LaunchApp>): List<String> {
        val pm = context.packageManager
        fun handler(intent: Intent) = runCatching { pm.resolveActivity(intent, 0)?.activityInfo?.packageName }.getOrNull()
        val wanted = listOf(
            runCatching { context.getSystemService(TelecomManager::class.java).defaultDialerPackage }.getOrNull() to listOf("call"),
            runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull() to listOf("chat_bubble", "b_googlemessages", "b_whatsapp"),
            handler(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com")).addCategory(Intent.CATEGORY_BROWSABLE)) to listOf("public", "b_googlechrome", "b_firefoxbrowser"),
            handler(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) to listOf("photo_camera"),
        )
        return wanted.mapNotNull { (pkg, glyphs) ->
            val same = apps.filter { it.pkg == pkg }
            same.firstOrNull { it.glyph in glyphs } ?: same.firstOrNull() ?: apps.firstOrNull { it.glyph in glyphs }
        }.map { it.key }.distinct()
    }

    companion object {
        private fun key(component: ComponentName, serial: Long) = "${component.flattenToShortString()}@$serial"

        /** La clé d'une appli du profil courant. */
        fun keyOf(context: Context, component: ComponentName): String =
            key(component, context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle()))

        fun fold(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

        fun search(apps: List<LaunchApp>, query: String): List<LaunchApp> {
            val q = fold(query).trim()
            if (q.isEmpty()) return apps
            // D'abord celles dont un mot commence par la recherche, puis celles qui la contiennent.
            val (starts, others) = apps.partition { a -> fold(a.label).split(' ', '-', '\'').any { it.startsWith(q) } || fold(a.label).startsWith(q) }
            return starts + others.filter { fold(it.label).contains(q) }
        }

        /** Les applis connues d'abord, dans l'ordre de la vitrine du catalogue, puis les autres. */
        fun byInterest(apps: List<LaunchApp>): List<LaunchApp> {
            val order = IconPacks.showcase.withIndex().associate { it.value to it.index }
            return apps.sortedBy { app -> if (app.glyph == null) 1000 else order[app.glyph] ?: 500 }
        }
    }
}
