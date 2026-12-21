package com.pimpr.app.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class AppEntry(val pkg: String, val label: String, val icon: Drawable?, val glyph: String?)

object InstalledApps {
    /** Les applis qui ont une icône dans le lanceur, triées par nom. */
    fun load(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map {
                val label = it.loadLabel(pm).toString()
                AppEntry(it.activityInfo.packageName, label, runCatching { it.loadIcon(pm) }.getOrNull(), AppGlyphs.glyphFor(it.activityInfo.packageName, label))
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}

/**
 * Associe une appli à un pictogramme : le logo de la marque quand on le connaît, sinon un
 * pictogramme générique d'après son identifiant ou son nom.
 */
object AppGlyphs {
    private val brands = mapOf(
        "com.whatsapp" to "whatsapp",
        "com.whatsapp.w4b" to "whatsapp",
        "com.instagram.android" to "instagram",
        "com.instagram.barcelona" to "threads",
        "com.facebook.katana" to "facebook",
        "com.facebook.lite" to "facebook",
        "com.facebook.orca" to "messenger",
        "com.twitter.android" to "x",
        "com.zhiliaoapp.musically" to "tiktok",
        "com.ss.android.ugc.trill" to "tiktok",
        "com.snapchat.android" to "snapchat",
        "org.telegram.messenger" to "telegram",
        "org.thoughtcrime.securesms" to "signal",
        "com.discord" to "discord",
        "com.pinterest" to "pinterest",
        "com.reddit.frontpage" to "reddit",
        "com.tumblr" to "tumblr",
        "com.bereal.ft" to "bereal",
        "org.joinmastodon.android" to "mastodon",
        "xyz.blueskyweb.app" to "bluesky",
        "com.google.android.youtube" to "youtube",
        "com.google.android.apps.youtube.music" to "youtubemusic",
        "com.google.android.apps.youtube.kids" to "youtubekids",
        "com.netflix.mediaclient" to "netflix",
        "com.spotify.music" to "spotify",
        "deezer.android.app" to "deezer",
        "com.soundcloud.android" to "soundcloud",
        "com.apple.android.music" to "applemusic",
        "com.shazam.android" to "shazam",
        "com.aspiro.tidal" to "tidal",
        "tv.twitch.android.app" to "twitch",
        "com.crunchyroll.crunchyroid" to "crunchyroll",
        "com.plexapp.android" to "plex",
        "org.videolan.vlc" to "vlcmediaplayer",
        "com.android.chrome" to "googlechrome",
        "org.mozilla.firefox" to "firefoxbrowser",
        "com.brave.browser" to "brave",
        "com.opera.browser" to "opera",
        "com.duckduckgo.mobile.android" to "duckduckgo",
        "com.google.android.gm" to "gmail",
        "com.google.android.apps.maps" to "googlemaps",
        "com.waze" to "waze",
        "com.google.android.apps.photos" to "googlephotos",
        "com.google.android.apps.docs" to "googledrive",
        "com.google.android.keep" to "googlekeep",
        "com.google.android.apps.translate" to "googletranslate",
        "com.google.android.googlequicksearchbox" to "google",
        "com.google.android.calendar" to "googlecalendar",
        "com.google.android.apps.meetings" to "googlemeet",
        "com.google.android.apps.tachyon" to "googlemeet",
        "com.google.android.apps.messaging" to "googlemessages",
        "com.android.vending" to "googleplay",
        "com.google.android.apps.walletnfcrel" to "googlepay",
        "com.google.android.apps.docs.editors.docs" to "googledocs",
        "com.google.android.apps.docs.editors.sheets" to "googlesheets",
        "com.google.android.apps.docs.editors.slides" to "googleslides",
        "com.google.android.apps.chromecast.app" to "googlehome",
        "com.google.android.apps.bard" to "googlegemini",
        "com.google.earth" to "googleearth",
        "com.google.android.apps.classroom" to "googleclassroom",
        "com.google.android.apps.authenticator2" to "googleauthenticator",
        "com.paypal.android.p2pmobile" to "paypal",
        "com.revolut.revolut" to "revolut",
        "de.number26.android" to "n26",
        "com.wise.android" to "wise",
        "com.ubercab" to "uber",
        "com.ubercab.eats" to "ubereats",
        "com.deliveroo.orderapp" to "deliveroo",
        "com.airbnb.android" to "airbnb",
        "com.booking" to "bookingdotcom",
        "com.tripadvisor.tripadvisor" to "tripadvisor",
        "com.vinted" to "vinted",
        "com.ebay.mobile" to "ebay",
        "com.etsy.android" to "etsy",
        "com.alibaba.aliexpresshd" to "aliexpress",
        "com.ikea.app" to "ikea",
        "com.zalando.android" to "zalando",
        "com.mcdonalds.app" to "mcdonalds",
        "com.starbucks.mobilecard" to "starbucks",
        "com.duolingo" to "duolingo",
        "us.zoom.videomeetings" to "zoom",
        "com.notion.id" to "notion",
        "com.todoist" to "todoist",
        "com.trello" to "trello",
        "com.dropbox.android" to "dropbox",
        "com.evernote" to "evernote",
        "com.github.android" to "github",
        "com.anthropic.claude" to "claude",
        "com.valvesoftware.android.steam.community" to "steam",
        "com.scee.psxandroid" to "playstation",
        "com.epicgames.portal" to "epicgames",
        "com.roblox.client" to "roblox",
        "com.supercell.clashofclans" to "supercell",
        "com.supercell.brawlstars" to "supercell",
        "com.supercell.clashroyale" to "supercell",
        "com.ea.gp.fifamobile" to "ea",
        "com.riotgames.league.wildrift" to "riotgames",
        "com.riotgames.league.teamfighttactics" to "riotgames",
        "com.activision.callofduty.shooter" to "activision",
        "com.ubisoft.connect" to "ubisoft",
        "com.blizzard.messenger" to "battledotnet",
        "com.strava" to "strava",
        "com.nike.plusgps" to "nike",
        "com.fitbit.FitbitMobile" to "fitbit",
        "com.tinder" to "tinder",
        "com.badoo.mobile" to "badoo",
        "com.quora.android" to "quora",
        "com.medium.reader" to "medium",
        "com.wattpad" to "wattpad",
        "com.goodreads" to "goodreads",
        "com.audible.application" to "audible",
        "com.imdb.mobile" to "imdb",
        "com.letterboxd.letterboxd" to "letterboxd",
        "com.myanimelist.android" to "myanimelist",
        "com.anilist.app" to "anilist",
        "com.webtoons" to "webtoon",
        "jp.pxv.android" to "pixiv",
        "com.viber.voip" to "viber",
        "jp.naver.line.android" to "line",
        "com.tencent.mm" to "wechat",
        "com.kakao.talk" to "kakaotalk",
        "com.protonmail.android" to "protonmail",
        "ch.protonvpn.android" to "protonvpn",
        "com.nordvpn.android" to "nordvpn",
        "com.bitwarden.x8bit" to "bitwarden",
        "com.x8bit.bitwarden" to "bitwarden",
        "com.coinbase.android" to "coinbase",
        "com.binance.dev" to "binance",
        "com.sncf.fusion" to "sncf",
        "net.easyjet.android" to "easyjet",
        "com.ryanair.cheapflights" to "ryanair",
        "com.tesla.tesla" to "tesla",
        "com.samsung.android.app.notes" to "samsung",
        "com.sec.android.app.shealth" to "samsung",
        "com.xiaomi.smarthome" to "xiaomi",
        "com.philips.lighting.hue2" to "philipshue",
        "com.sonos.acp" to "sonos",
        "com.wikipedia" to "wikipedia",
        "org.wikipedia" to "wikipedia",
        "com.picsart.studio" to "picsart",
        "com.vsco.cam" to "vsco",
        "com.behance.behance" to "behance",
        "com.dribbble" to "dribbble",
        "com.deviantart.android.damobile" to "deviantart",
        "com.artstation" to "artstation",
        "com.patreon.android" to "patreon",
        "tv.kick" to "kick",
        "com.bandcamp.android" to "bandcamp",
        "fm.last.android" to "lastdotfm",
        "com.genius.android" to "genius",
        "com.kickstarter.kickstarter" to "kickstarter",
        "com.shopify.mobile" to "shopify",
        "com.klarna" to "klarna",
        "com.lidl.eci.lidlplus" to "lidl",
        "com.carrefour.fid.android" to "carrefour",
        "com.fnac.android" to "fnac",
        "com.orange.orangeetmoi" to "orange",
        "com.hbo.hbonow" to "hbo",
        "com.wbd.stream" to "hbo",
        "com.speedtest" to "speedtest",
    )

    private val exact = mapOf(
        "com.whatsapp" to "call", "com.instagram.android" to "photo_camera", "com.facebook.katana" to "group",
        "com.facebook.orca" to "forum", "com.twitter.android" to "tag", "com.zhiliaoapp.musically" to "music_note",
        "com.snapchat.android" to "mood", "org.telegram.messenger" to "send", "com.discord" to "sports_esports",
        "com.pinterest" to "push_pin", "com.linkedin.android" to "work", "com.reddit.frontpage" to "forum",
        "com.google.android.youtube" to "smart_display", "com.netflix.mediaclient" to "movie",
        "com.spotify.music" to "graphic_eq", "deezer.android.app" to "graphic_eq", "com.amazon.mShop.android.shopping" to "shopping_cart",
        "com.android.vending" to "local_mall", "com.android.chrome" to "public", "org.mozilla.firefox" to "public",
        "com.google.android.gm" to "mail", "com.google.android.apps.maps" to "map", "com.waze" to "explore",
        "com.google.android.apps.photos" to "photo_library", "com.google.android.apps.docs" to "cloud",
        "com.google.android.keep" to "sticky_note_2", "com.google.android.apps.translate" to "translate",
        "com.google.android.googlequicksearchbox" to "search", "com.ubercab" to "local_taxi", "tv.twitch.android.app" to "live_tv",
        "com.google.android.apps.walletnfcrel" to "account_balance_wallet", "com.paypal.android.p2pmobile" to "account_balance_wallet",
        "com.google.android.apps.youtube.music" to "headphones", "com.shazam.android" to "graphic_eq",
        "com.disney.disneyplus" to "movie", "com.amazon.avod.thirdpartyclient" to "movie", "us.zoom.videomeetings" to "videocam",
        "com.microsoft.teams" to "group", "com.duolingo" to "translate", "com.vinted" to "storefront",
    )

    private val keywords = listOf(
        "camera" to "photo_camera", "gallery" to "photo_library", "photo" to "photo_library", "dialer" to "call",
        "phone" to "call", "contacts" to "person", "messag" to "chat_bubble", "mms" to "chat_bubble", "sms" to "chat_bubble",
        "chat" to "forum", "browser" to "public", "mail" to "mail", "music" to "music_note", "calendar" to "calendar_month",
        "agenda" to "calendar_month", "clock" to "schedule", "horloge" to "schedule", "alarm" to "alarm", "settings" to "settings",
        "maps" to "map", "plans" to "map", "navigation" to "explore", "store" to "local_mall", "market" to "local_mall",
        "notes" to "sticky_note_2", "memo" to "sticky_note_2", "calculat" to "calculate", "calcul" to "calculate",
        "weather" to "partly_cloudy_day", "meteo" to "partly_cloudy_day", "météo" to "partly_cloudy_day", "files" to "folder",
        "fichiers" to "folder", "filemanager" to "folder", "documents" to "description", "docs" to "description",
        "video" to "movie", "vidéo" to "movie", "player" to "play_arrow", "tv" to "live_tv", "radio" to "radio",
        "podcast" to "podcasts", "recorder" to "mic", "dictaphone" to "mic", "bank" to "account_balance", "banque" to "account_balance",
        "wallet" to "account_balance_wallet", "pay" to "credit_card", "health" to "monitor_heart", "santé" to "monitor_heart",
        "fitness" to "fitness_center", "sport" to "fitness_center", "game" to "sports_esports", "jeu" to "sports_esports",
        "translate" to "translate", "traduc" to "translate", "drive" to "cloud", "cloud" to "cloud", "shop" to "shopping_cart",
        "food" to "restaurant", "eats" to "restaurant", "livraison" to "restaurant", "flight" to "flight", "train" to "train",
        "sncf" to "train", "ratp" to "train", "taxi" to "local_taxi", "car" to "directions_car", "book" to "menu_book",
        "livre" to "menu_book", "news" to "newspaper", "actu" to "newspaper", "scan" to "qr_code_scanner", "password" to "key",
        "authenticator" to "key", "vpn" to "shield", "security" to "shield", "download" to "download", "search" to "search",
        "home" to "home", "print" to "print", "compass" to "explore", "boussole" to "explore", "torch" to "flashlight_on",
        "flashlight" to "flashlight_on", "lampe" to "flashlight_on", "meet" to "videocam", "theme" to "palette",
        "wallpaper" to "wallpaper", "draw" to "brush", "paint" to "brush", "code" to "terminal", "terminal" to "terminal",
        "ticket" to "confirmation_number", "school" to "school", "école" to "school", "pet" to "pets", "coffee" to "local_cafe",
        "bike" to "directions_bike", "vélo" to "directions_bike", "timer" to "timer",
    )

    /**
     * Pour le lanceur, qui habille toutes les applis d'un coup : deviner d'après le nom reste réservé aux
     * outils du téléphone. Ailleurs, une appli inconnue garde son propre logo plutôt qu'un dessin trompeur.
     */
    fun launcherGlyph(pkg: String, label: String, system: Boolean): String? =
        brands[pkg]?.let { "b_$it" } ?: exact[pkg] ?: if (system) glyphFor(pkg, label) else null

    fun glyphFor(pkg: String, label: String): String? {
        brands[pkg]?.let { return "b_$it" }
        exact[pkg]?.let { return it }
        val hay = "${pkg.lowercase()} ${label.lowercase()}"
        return keywords.firstOrNull { hay.contains(it.first) }?.second
    }
}
