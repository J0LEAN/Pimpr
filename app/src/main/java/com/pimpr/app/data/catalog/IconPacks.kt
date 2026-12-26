package com.pimpr.app.data.catalog

import com.pimpr.app.model.IconPack

object IconPacks {

    /** Le pack assorti de chaque thème, puis sa version illustrée. */
    val all: List<IconPack> by lazy { ImageThemes.packs + ImageThemes.photoPacks }

    private val byId by lazy { all.associateBy { it.id } }

    /** Une icône déjà posée peut venir d'un pack retiré du catalogue : elle prend alors le premier pack. */
    fun get(id: String): IconPack = byId[id] ?: all.first()

    /** Icônes montrées dans les aperçus de pack : des applis connues d'abord, puis les outils du téléphone. */
    val showcase = listOf(
        "b_instagram", "b_tiktok", "b_whatsapp", "b_youtube", "b_spotify", "b_netflix", "b_pinterest", "b_snapchat",
        "call", "chat_bubble", "photo_camera", "b_googlemaps", "b_gmail", "b_discord", "b_x", "b_twitch",
        "photo_library", "music_note", "calendar_month", "settings", "partly_cloudy_day", "schedule", "calculate", "sticky_note_2",
        "b_telegram", "b_duolingo", "b_roblox", "b_steam", "b_googlechrome", "b_facebook", "b_messenger", "b_reddit",
    )
}
