package com.pimpr.app.launcher

import com.pimpr.app.model.WidgetDesign
import kotlinx.serialization.Serializable

/** Une case de l'écran d'accueil : une appli ([app] = clé de l'appli) ou un widget Pimpr ([design] = son design). */
@Serializable
data class HomeItem(val id: String, val app: String? = null, val design: String? = null)

/** Ce que l'utilisateur voit sur son accueil : une suite d'éléments rangés dans l'ordre, et la barre du bas. */
@Serializable
data class HomeLayout(val items: List<HomeItem> = emptyList(), val dock: List<String> = emptyList())

/** Un élément posé sur la grille d'une page. */
data class Placed(val item: HomeItem, val page: Int, val col: Int, val row: Int, val cols: Int, val rows: Int)

/** Règles de rangement, sans dépendance Android pour se tester sur la JVM. */
object HomeRules {
    const val DOCK_MAX = 5

    /**
     * Range les éléments dans l'ordre, chacun dans la première place libre : les applis viennent ainsi
     * combler l'espace à côté des petits widgets. Un widget trop grand pour la grille est réduit.
     */
    fun arrange(items: List<HomeItem>, cols: Int, rows: Int, sizeOf: (HomeItem) -> Pair<Int, Int>): List<Placed> {
        val pages = mutableListOf<Array<BooleanArray>>()
        return items.map { item ->
            val (w, h) = sizeOf(item).let { (w, h) -> w.coerceIn(1, cols) to h.coerceIn(1, rows) }
            val page = pages.indexOfFirst { freeSpot(it, w, h) != null }.takeIf { it >= 0 }
                ?: pages.size.also { pages += Array(rows) { BooleanArray(cols) } }
            val (row, col) = freeSpot(pages[page], w, h)!!
            for (y in row until row + h) for (x in col until col + w) pages[page][y][x] = true
            Placed(item, page, col, row, w, h)
        }
    }

    /** Première place libre de la page (ligne, colonne), ou null si elle est pleine. */
    private fun freeSpot(grid: Array<BooleanArray>, w: Int, h: Int): Pair<Int, Int>? {
        for (row in 0..grid.size - h) for (col in 0..grid[0].size - w) {
            if ((row until row + h).all { y -> (col until col + w).none { x -> grid[y][x] } }) return row to col
        }
        return null
    }

    /** Met [id] à la place de [target], ou à la fin si [target] est null. */
    fun move(items: List<HomeItem>, id: String, target: String?): List<HomeItem> {
        val from = items.indexOfFirst { it.id == id }
        if (from < 0 || id == target) return items
        val to = target?.let { t -> items.indexOfFirst { it.id == t } } ?: items.lastIndex
        if (to < 0) return items
        return items.toMutableList().apply { add(to, removeAt(from)) }
    }

    /**
     * Premier accueil : les widgets phares du thème, chacun suivi de quatre applis, puis d'autres applis connues.
     * [apps] est déjà dans l'ordre de préférence, sans celles de la barre du bas.
     */
    fun starter(widgets: List<WidgetDesign>, apps: List<LaunchApp>, dock: List<String>, max: Int = 24): HomeLayout {
        val queue = ArrayDeque(apps.take(max).map { HomeItem("a-${it.key}", app = it.key) })
        val items = buildList {
            widgets.forEach { d ->
                add(HomeItem("w-${d.id}", design = d.id))
                if (d.size.cols < 4) repeat(minOf(4, queue.size)) { add(queue.removeFirst()) }
            }
            addAll(queue)
        }
        return HomeLayout(items, dock)
    }
}
