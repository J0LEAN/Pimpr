package com.pimpr.app.data.catalog

import com.pimpr.app.model.Theme
import com.pimpr.app.model.ThemeCategory

/**
 * Le catalogue de thèmes. Chaque thème réunit un fond d'écran d'accueil, un fond de
 * verrouillage, un pack d'icônes et quelques widgets déjà réglés pour aller ensemble.
 */
object Themes {

    val all: List<Theme> get() = ImageThemes.themes

    private val byId by lazy { all.associateBy { it.id } }
    fun get(id: String): Theme? = byId[id]

    val featured: Theme get() = all.firstOrNull { it.featured } ?: all.first()

    fun byCategory(category: ThemeCategory): List<Theme> = all.filter { it.category == category }

    private fun fold(text: String): String =
        java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    /** Ce dans quoi on cherche : nom, accroche, catégorie et mots-clés, sans accents ni majuscules. */
    private val haystack by lazy { all.associate { it.id to fold("${it.name} ${it.tagline} ${it.category.label} ${it.tags.joinToString(" ")}") } }

    /** Tous les mots de la recherche doivent se retrouver dans le thème (début de mot). */
    fun search(query: String): List<Theme> {
        val words = fold(query).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return all
        return all.filter { t ->
            val hay = haystack.getValue(t.id)
            words.all { w -> hay.startsWith(w) || hay.contains(" $w") || hay.contains("'$w") }
        }
    }

    /** Mots-clés les plus fréquents, pour proposer des recherches. */
    val popularTags: List<String> by lazy {
        all.flatMap { it.tags }.groupingBy { it }.eachCount().entries.filter { it.value >= 2 }.sortedByDescending { it.value }.map { it.key }.take(24)
    }
}
