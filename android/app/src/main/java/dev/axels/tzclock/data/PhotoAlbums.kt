package dev.axels.tzclock.data

/** Artwork supplied in both AI Studio ZIP exports, available offline. */
object PhotoAlbums {
    private const val PREFIX = "asset:photos/"
    private const val VALLEY = PREFIX + "album_yosemite_valley_1794534701161.jpg"
    private const val TOKYO = PREFIX + "album_tokyo_twilight_1794534701584.jpg"
    private const val AURORA = PREFIX + "album_aurora_night_1794534701859.jpg"
    private const val FJORDS = PREFIX + "album_misty_fjords_1794534701816.jpg"
    val bundled = listOf(
        "Landscapes" to listOf(VALLEY, FJORDS, AURORA, TOKYO),
        "City lights" to listOf(TOKYO, VALLEY),
        "Aurora and skies" to listOf(AURORA, FJORDS),
        "Minimalist and calm" to listOf(FJORDS, VALLEY)
    )
}
