package com.pimpr.app.model

/** Une carte de widget du thème : sa matière, la couleur du texte et celle des détails. */
data class StyleCard(val background: Background, val text: Int, val accent: Int)

/** Ce qu'il faut pour habiller n'importe quel widget aux couleurs d'un thème. */
data class ThemeStyle(
    val font: String,
    val quoteFont: String,
    val noteFont: String,
    val corner: Float,
    val main: StyleCard,
    /** Carte secondaire, pour alterner. */
    val second: StyleCard,
)

/** Police, couleur du texte et couleur des détails d'un contenu. Une photo ou une vidéo n'a que la police de sa légende. */
private data class Ink(val font: String, val text: Int, val accent: Int)

private val WidgetContent.ink: Ink
    get() = when (this) {
        is ClockContent -> Ink(font, color, accent)
        is WeatherContent -> Ink(font, color, accent)
        is CalendarContent -> Ink(font, color, accent)
        is QuoteContent -> Ink(font, color, accent)
        is BatteryContent -> Ink(font, color, accent)
        is CountdownContent -> Ink(font, color, accent)
        is NoteContent -> Ink(font, color, accent)
        is PanelContent -> Ink(font, color, accent)
        is MoonContent -> Ink(font, color, accent)
        is MusicContent -> Ink(font, color, accent)
        is PhotoContent -> Ink(caption.font, caption.color, caption.color)
        is VideoContent -> Ink(caption.font, caption.color, caption.color)
    }

private fun WidgetContent.inked(ink: Ink): WidgetContent = when (this) {
    is ClockContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is WeatherContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is CalendarContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is QuoteContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is BatteryContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is CountdownContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is NoteContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is PanelContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is MoonContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is MusicContent -> copy(font = ink.font, color = ink.text, accent = ink.accent)
    is PhotoContent -> copy(caption = caption.copy(font = ink.font))
    is VideoContent -> copy(caption = caption.copy(font = ink.font))
}

/**
 * Le même widget, aux polices, couleurs et matières du thème. Son contenu, sa forme et ses photos ne
 * changent pas ; sur une photo choisie par l'utilisateur ou sans fond, seules les polices changent.
 */
fun WidgetDesign.dressed(style: ThemeStyle, second: Boolean = false): WidgetDesign {
    val card = if (second) style.second else style.main
    val font = when (content) {
        is NoteContent -> style.noteFont
        is QuoteContent, is PhotoContent, is VideoContent -> style.quoteFont
        else -> style.font
    }
    val ownPhoto = background.kind == BackgroundKind.IMAGE && background.image?.startsWith("res:") != true
    if (ownPhoto || background.kind == BackgroundKind.NONE) return copy(content = content.inked(content.ink.copy(font = font)), corner = style.corner)
    return copy(content = content.inked(Ink(font, card.text, card.accent)), corner = style.corner, background = card.background, borderColor = card.accent)
}

/** Reprend le style de [old] (polices, couleurs, fond) en gardant le contenu actuel, modifié depuis ou non. */
fun WidgetDesign.withStyleOf(old: WidgetDesign): WidgetDesign =
    if (content.type != old.content.type) this
    else copy(content = content.inked(old.content.ink), corner = old.corner, background = old.background, borderColor = old.borderColor)
