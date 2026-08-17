package com.example.myradio.playback

/**
 * Most streams do not only announce tracks in their ICY title, but also station
 * identifications, show names and promos between the songs:
 *
 *   "Radio SRF 1 - Ein Angebot der SRG SSR - 0848 80 80 80 - srf1.ch - studio@srf1.ch"
 *   "ROCK ANTENNE - Soft Rock"
 *   "SWR3 MOVE   Die Feierabendshow"
 *
 * Those should not end up in the song history. The rules below are deliberately
 * conservative: when in doubt a title is kept, because losing a real track is
 * worse than an occasional promo slipping through.
 */
object StreamTitleFilter {

    /** URLs, e-mail addresses and bare domains — never part of a track title. */
    private val CONTACT = Regex(
        """https?://|www\.|\S+@\S+\.\S+|\b[a-z0-9][a-z0-9-]*\.(ch|de|at|fm|com|net|org|eu|tv|info|radio|co\.uk)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Hotline numbers such as "0848 80 80 80". Deliberately anchored on a leading
     * zero: classical titles are full of numbers ("op.18/1", "KV 550") and must
     * not be mistaken for a phone number.
     */
    private val HOTLINE = Regex("""\b0\d[\d\s/.-]{6,}""")

    private val TOKEN = Regex("""[\p{L}\p{N}]+""")

    /** Words that carry no identity on their own — nearly every station uses them. */
    private val NOISE = setOf(
        "radio", "fm", "am", "ukw", "stream", "live", "hits", "music", "musik",
        "der", "die", "das", "den", "dem", "des", "und", "the", "and", "mp3"
    )

    /**
     * @param title       the raw ICY stream title
     * @param stationName the station as configured in the app
     * @param genre       the station's genre as configured in the app
     * @param streamName  the stream's own name (ICY `icy-name` header), if known
     */
    fun isStationPromo(
        title: String,
        stationName: String,
        genre: String,
        streamName: String? = null
    ): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return true

        val identities = listOfNotNull(stationName, genre, streamName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // Plain station identification.
        if (identities.any { trimmed.equals(it, ignoreCase = true) }) return true

        // Contact details: website, mail address, hotline.
        if (CONTACT.containsMatchIn(trimmed)) return true

        if (HOTLINE.containsMatchIn(trimmed)) return true

        // The station announcing itself: every distinctive word of the station
        // (or stream) name appears in the title, e.g. station "Antenne Soft Rock"
        // vs. title "ROCK ANTENNE - Soft Rock".
        val titleTokens = tokenize(trimmed)
        return identities.any { identity ->
            val identityTokens = tokenize(identity).filterTo(mutableSetOf()) { it !in NOISE }
            isDistinctive(identityTokens) && titleTokens.containsAll(identityTokens)
        }
    }

    private fun tokenize(value: String): Set<String> =
        TOKEN.findAll(value.lowercase())
            .map { it.value }
            .filter { it.length >= 2 }
            .toSet()

    /**
     * A single everyday word ("Vintage", "Harmony", "Jazz") is not enough to call a
     * title a promo — it would swallow bands and songs. Either several words must
     * line up, or the single one has to be unmistakable: a call sign carrying a
     * digit ("SWR3") or a long compound name ("Deutschlandfunk").
     */
    private fun isDistinctive(tokens: Set<String>): Boolean = when (tokens.size) {
        0 -> false
        1 -> tokens.first().let { it.any(Char::isDigit) || it.length >= 12 }
        else -> true
    }
}
