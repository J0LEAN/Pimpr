package com.pimpr.app.data.catalog

import com.pimpr.app.model.ShapeKind
import com.pimpr.app.model.ThemeCategory
import com.pimpr.app.model.TileShape

// Fichier généré par tools/build_themes.py à partir de tools/themes_spec.py : ne pas modifier à la main.

@Suppress("unused")
private val keepImports = listOf<Any>(ShapeKind.ROUNDED, TileShape.SQUIRCLE)

internal val ImageThemeRows: List<ImageThemeRow> = listOf(
    ImageThemeRow(
        "cerise", "Cerise", "Cerises brillantes, lin crème et ruban de satin", ThemeCategory.AESTHETIC,
        "rouge cerise fruit bordeaux crème vintage coquette amour",
        dark = false, lockLight = false,
        card = 0xA5272B, onCard = 0xFAF0F0, card2 = 0xF5ECE2, onCard2 = 0x62181B, accent = 0x7A1B1F,
        tiles = listOf(0x83231F, 0xB36862, 0x4E1514, 0xDDCEC6),
        font = "abril", quoteFont = "playfair", recipe = 1,
        quote = "Juteuse, sucrée, irrésistible.",
        credit = "Images créées avec Gemini, l'IA de Google.", ornament = "favorite", kit = true,
        walls = listOf(
            WallRow("Coupe", "lock", "home", "", "", dim = 1.0f),
            WallRow("Nœud", "lock2", "home", "", "", dim = 1.0f),
            WallRow("Satin", "lock3", "home3", "", "", dim = 0.35f),
        ), sounds = true, featured = true,
    ),
)
