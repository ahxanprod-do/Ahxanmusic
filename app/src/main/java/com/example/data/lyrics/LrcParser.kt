package com.example.data.lyrics

import com.example.data.model.LyricsLine

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(rawLrc: String): List<LyricsLine> {
        if (rawLrc.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricsLine>()
        rawLrc.lineSequence().forEach { line ->
            val matches = lineRegex.findAll(line).toList()
            if (matches.isEmpty()) return@forEach
            val text = line.replace(lineRegex, "").trim()
            if (text.isEmpty()) return@forEach
            val roman = transliterateToLatin(text)
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = min * 60_000L + sec * 1000L + ms
                parsed.add(LyricsLine(totalMs, text, roman))
            }
        }
        return parsed.sortedBy { it.timeMs }
    }

    fun activeLineIndex(lines: List<LyricsLine>, positionMs: Long, offsetMs: Long): Int {
        if (lines.isEmpty()) return -1
        val adjusted = (positionMs + offsetMs).coerceAtLeast(0L)
        var lo = 0
        var hi = lines.lastIndex
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].timeMs <= adjusted) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /**
     * Deterministic Devanagari & Gurmukhi transliteration so Hindi/Punjabi lyrics
     * display cleanly in Latin script when Lyrics Romanization is enabled.
     */
    fun transliterateToLatin(input: String): String {
        val hasIndic = input.any { it in '\u0900'..'\u0A7F' }
        if (!hasIndic) return input
        var normalized = input
        for ((seq, repl) in multiCodepointMap) {
            normalized = normalized.replace(seq, repl)
        }
        val sb = StringBuilder(normalized.length * 2)
        for (ch in normalized) {
            sb.append(indicMap[ch] ?: ch.toString())
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private val multiCodepointMap: List<Pair<String, String>> = listOf(
        "क़" to "q",
        "ख़" to "kh",
        "ग़" to "gh",
        "ज़" to "z",
        "फ़" to "f",
        "ड़" to "r",
        "ढ़" to "rh",
        "ਸ਼" to "sh",
        "ਜ਼" to "z",
        "ਫ਼" to "f"
    )

    private val indicMap: Map<Char, String> = mapOf(
        // Devanagari vowels & matras
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
        'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au", 'ं' to "n", 'ँ' to "n", '्' to "",
        // Devanagari consonants
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
        '।' to ".",
        // Gurmukhi vowels & consonants (Punjabi)
        'ਅ' to "a", 'ਆ' to "aa", 'ਇ' to "i", 'ਈ' to "ee", 'ਉ' to "u", 'ਊ' to "oo",
        'ਏ' to "e", 'ਐ' to "ai", 'ਓ' to "o", 'ਔ' to "au",
        'ਾ' to "aa", 'ਿ' to "i", 'ੀ' to "ee", 'ੁ' to "u", 'ੂ' to "oo",
        'ੇ' to "e", 'ੈ' to "ai", 'ੋ' to "o", 'ੌ' to "au", 'ਂ' to "n", 'ੰ' to "n",
        'ਕ' to "k", 'ਖ' to "kh", 'ਗ' to "g", 'ਘ' to "gh",
        'ਚ' to "ch", 'ਛ' to "chh", 'ਜ' to "j", 'ਝ' to "jh",
        'ਟ' to "t", 'ਠ' to "th", 'ਡ' to "d", 'ਢ' to "dh", 'ਣ' to "n",
        'ਤ' to "t", 'ਥ' to "th", 'ਦ' to "d", 'ਧ' to "dh", 'ਨ' to "n",
        'ਪ' to "p", 'ਫ' to "ph", 'ਬ' to "b", 'ਭ' to "bh", 'ਮ' to "m",
        'ਯ' to "y", 'ਰ' to "r", 'ਲ' to "l", 'ਵ' to "v", 'ਸ' to "s", 'ਹ' to "h"
    )
}
