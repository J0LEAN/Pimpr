package com.pimpr.app.model

/** Scènes procédurales, dessinées par le code. PLAIN est un simple aplat (ou dégradé vertical). */
enum class Scene { CLOUDS, AURORA, COSMOS, MARBLE, DUNES, RETRO, SHAPES, FLOWERS, CHECKER, PLAIN }

data class WallpaperSpec(
    val scene: Scene,
    val colors: List<Int>,
    val seed: Int = 1,
    val variant: Int = 0,
    /** Image embarquée (nom de ressource raw) : si elle est là, elle remplace la scène. */
    val image: String? = null,
    /** Version de nuit : l'image est assombrie et réchauffée (0 = plein jour, 1 = nuit). */
    val night: Float = 0f,
)

/** Un des fonds d'un thème, de jour et de nuit. */
data class ThemeWall(val name: String, val lock: WallpaperSpec, val home: WallpaperSpec, val lockNight: WallpaperSpec, val homeNight: WallpaperSpec) {
    fun spec(lockScreen: Boolean, night: Boolean): WallpaperSpec =
        if (lockScreen) { if (night) lockNight else lock } else { if (night) homeNight else home }
}

enum class ThemeCategory(val label: String) {
    AESTHETIC("Esthétique"),
    NATURE("Nature et fleurs"),
    LANDSCAPE("Paysages"),
    ANIMALS("Animaux"),
    CUTE("Mignon"),
    JAPAN("Anime et Japon"),
    GAMING("Gaming"),
    COSMOS("Cosmos"),
    ART("Art"),
    PASTEL("Pastel"),
    MINIMAL("Minimal"),
    NEON("Néon et rétro"),
}

data class Theme(
    val id: String,
    val name: String,
    val tagline: String,
    val category: ThemeCategory,
    val home: WallpaperSpec,
    val lock: WallpaperSpec,
    val iconPack: String,
    val widgets: List<WidgetDesign>,
    /** Texte clair (true) ou foncé (false) par-dessus le fond d'écran. */
    val lightText: Boolean = true,
    val clockFont: String = "unbounded",
    val featured: Boolean = false,
    /** Mots-clés pour la recherche. */
    val tags: List<String> = emptyList(),
    /** Texte clair ou foncé sur l'écran de verrouillage (par défaut : comme l'accueil). */
    val lockLightText: Boolean = lightText,
    /** Couleur du texte foncé posé sur le fond d'écran. */
    val ink: Int = 0xFF27306F.toInt(),
    /** Phrase affichée sous le thème : d'où viennent ses images. */
    val credit: String = "",
    /** Tous les fonds du thème ; le premier est celui de [lock] et [home]. */
    val walls: List<ThemeWall> = listOf(ThemeWall(name, lock, home, lock.copy(night = 1f), home.copy(night = 1f))),
    /** Le thème a sa sonnerie, sa notification et son réveil. */
    val sounds: Boolean = false,
    /** Polices, couleurs et matières du thème, pour habiller d'autres widgets. */
    val style: ThemeStyle? = null,
)

enum class TileShape { SQUIRCLE, CIRCLE, ROUNDED, FLOWER, NONE }

/** Couleurs d'une icône : dégradé de la tuile, dégradé du pictogramme, contour éventuel. */
data class Swatch(val tile: List<Int>, val glyph: List<Int>, val border: Int = 0)

data class IconPack(
    val id: String,
    val name: String,
    val tagline: String,
    val tile: TileShape,
    /** Les icônes piochent tour à tour dans ces jeux de couleurs. */
    val swatches: List<Swatch>,
    val filled: Boolean = true,
    val glyphScale: Float = 0.54f,
    val glow: Boolean = false,
    val sparkle: Boolean = false,
    val gloss: Boolean = false,
    /** Fond sur lequel présenter le pack dans l'app. */
    val backdrop: WallpaperSpec,
    /** Images dans lesquelles tailler les tuiles (vide = tuiles unies). */
    val textures: List<String> = emptyList(),
    /** Tuiles déjà dessinées, montrées telles quelles, dans le même ordre que [swatches] (vide = aucune). */
    val tiles: List<String> = emptyList(),
    /** Icônes entièrement dessinées : nom de pictogramme vers image. Elles remplacent tuile et pictogramme. */
    val art: Map<String, String> = emptyMap(),
) {
    /** Vrai si le pack a une icône entièrement dessinée pour ce pictogramme. */
    fun hasDrawn(glyph: String?): Boolean = glyph != null && glyph in art

    /** Un pictogramme par icône dessinée, pour les aperçus. */
    val drawn: List<String> get() = art.entries.distinctBy { it.value }.map { it.key }
}
