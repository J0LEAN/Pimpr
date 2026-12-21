package com.pimpr.app.widget

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.view.WindowManager
import com.pimpr.app.services
import com.pimpr.app.ui.library.WallpaperTarget

/** Pose les fonds d'écran, que la demande vienne de l'appli ou d'un changement automatique. */
object Wallpapers {
    private fun screenSize(context: Context): Pair<Int, Int> {
        val (w, h) = if (Build.VERSION.SDK_INT >= 30) {
            val b = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
        return minOf(w, h) to maxOf(w, h)
    }

    /** `render` reçoit true pour l'écran de verrouillage. Lève une erreur si le téléphone refuse le fond. */
    @Synchronized
    fun set(context: Context, target: WallpaperTarget, render: (lock: Boolean, w: Int, h: Int) -> Bitmap) {
        val manager = WallpaperManager.getInstance(context)
        val (w, h) = screenSize(context)
        // setBitmap renvoie 0, sans erreur, quand le téléphone refuse le fond.
        fun put(lock: Boolean, flag: Int) = check(manager.setBitmap(render(lock, w, h), null, true, flag) != 0) { "fond refusé" }
        if (target != WallpaperTarget.LOCK) put(false, WallpaperManager.FLAG_SYSTEM)
        // Le fond vient d'être posé sur le téléphone : le lanceur le montre au lieu du sien.
        if (target != WallpaperTarget.LOCK) context.services.launcher.setPhoneWallpaper(true)
        if (target != WallpaperTarget.HOME) put(true, WallpaperManager.FLAG_LOCK)
    }
}
