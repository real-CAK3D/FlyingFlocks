package com.cak3d.biscuitmesh.ui.loaders

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Every bespoke design we signed off, keyed by its asset stem (the HTML file name without .html, as
 * resolved from the route in SectionLoader). If a route's stem is in [LOADER_ART_STEMS], SectionLoader
 * draws it via [drawLoaderArt] instead of a generic theme spinner.
 *
 * Hyphenated stems (crow-globe-splash, background-collect, hunts-current, navigate-compass,
 * targets-bullseye) map to underscore-named draw functions.
 */
val LOADER_ART_STEMS: Set<String> = setOf(
    // canonical
    "datacube", "signals", "wardrive", "flock", "crow-globe-splash",
    // B1
    "airquality", "alerts", "background-collect", "bluetooth", "caw", "chirps",
    // B2
    "drivestats", "feathersboard", "fingerprint", "games", "globalstats", "guide",
    // B3
    "holotimeline", "hunts-current", "labbench", "ledger", "lightmap", "livefeeds",
    // B4
    "misc", "navigate-compass", "orbit", "orbitglobe", "passport", "remote",
    // B5
    "rogueap", "sitesurvey", "skyar", "skyconditions", "spaceevents",
    // B6
    "squawk", "starlink", "store", "subghz", "targets-bullseye",
    // B7
    "terrain3d", "tirepressure", "trackercheck", "tripjournal", "visiblepasses",
    // B8
    "vision", "watchlist", "weather", "wifi",
)

/** Draw the bespoke native loader for [stem]. Called only when stem is in [LOADER_ART_STEMS]. */
fun DrawScope.drawLoaderArt(stem: String, accent: Color, t: Float, s: Float) {
    when (stem) {
        "datacube" -> drawLoader_datacube(accent, t, s)
        "signals" -> drawLoader_signals(accent, t, s)
        "wardrive" -> drawLoader_wardrive(accent, t, s)
        "flock" -> drawLoader_flock(accent, t, s)
        "crow-globe-splash" -> drawLoader_crow_globe_splash(accent, t, s)
        "airquality" -> drawLoader_airquality(accent, t, s)
        "alerts" -> drawLoader_alerts(accent, t, s)
        "background-collect" -> drawLoader_background_collect(accent, t, s)
        "bluetooth" -> drawLoader_bluetooth(accent, t, s)
        "caw" -> drawLoader_caw(accent, t, s)
        "chirps" -> drawLoader_chirps(accent, t, s)
        "drivestats" -> drawLoader_drivestats(accent, t, s)
        "feathersboard" -> drawLoader_feathersboard(accent, t, s)
        "fingerprint" -> drawLoader_fingerprint(accent, t, s)
        "games" -> drawLoader_games(accent, t, s)
        "globalstats" -> drawLoader_globalstats(accent, t, s)
        "guide" -> drawLoader_guide(accent, t, s)
        "holotimeline" -> drawLoader_holotimeline(accent, t, s)
        "hunts-current" -> drawLoader_hunts_current(accent, t, s)
        "labbench" -> drawLoader_labbench(accent, t, s)
        "ledger" -> drawLoader_ledger(accent, t, s)
        "lightmap" -> drawLoader_lightmap(accent, t, s)
        "livefeeds" -> drawLoader_livefeeds(accent, t, s)
        "misc" -> drawLoader_misc(accent, t, s)
        "navigate-compass" -> drawLoader_navigate_compass(accent, t, s)
        "orbit" -> drawLoader_orbit(accent, t, s)
        "orbitglobe" -> drawLoader_orbitglobe(accent, t, s)
        "passport" -> drawLoader_passport(accent, t, s)
        "remote" -> drawLoader_remote(accent, t, s)
        "rogueap" -> drawLoader_rogueap(accent, t, s)
        "sitesurvey" -> drawLoader_sitesurvey(accent, t, s)
        "skyar" -> drawLoader_skyar(accent, t, s)
        "skyconditions" -> drawLoader_skyconditions(accent, t, s)
        "spaceevents" -> drawLoader_spaceevents(accent, t, s)
        "squawk" -> drawLoader_squawk(accent, t, s)
        "starlink" -> drawLoader_starlink(accent, t, s)
        "store" -> drawLoader_store(accent, t, s)
        "subghz" -> drawLoader_subghz(accent, t, s)
        "targets-bullseye" -> drawLoader_targets_bullseye(accent, t, s)
        "terrain3d" -> drawLoader_terrain3d(accent, t, s)
        "tirepressure" -> drawLoader_tirepressure(accent, t, s)
        "trackercheck" -> drawLoader_trackercheck(accent, t, s)
        "tripjournal" -> drawLoader_tripjournal(accent, t, s)
        "visiblepasses" -> drawLoader_visiblepasses(accent, t, s)
        "vision" -> drawLoader_vision(accent, t, s)
        "watchlist" -> drawLoader_watchlist(accent, t, s)
        "weather" -> drawLoader_weather(accent, t, s)
        "wifi" -> drawLoader_wifi(accent, t, s)
    }
}
