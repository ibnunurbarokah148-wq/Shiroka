package com.fuwanime.data

import java.text.Normalizer

private val BRACKET_TAG_REGEX = Regex("""(\[[^\]]*]|\([^)]*\)|【[^】]*】)""")
private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val NOISE_WORDS_REGEX = Regex(
    """\b(sub\s*indo|subtitle\s*indonesia|bahasa\s*indonesia|indo|english|raw|uncensored|bd|bluray|batch|tv|ova|ona)\b""",
    RegexOption.IGNORE_CASE,
)
private val SEASON_SUFFIX_REGEX = Regex("""\b(?:season|part|cour|s)\s*(\d+)\b|\b(2nd|3rd|4th|5th)\s+season\b""", RegexOption.IGNORE_CASE)

private data class NormCandidate(val norm: String, val season: String?) {
    fun exactKey(): String = "${if (season == "1") "" else season.orEmpty()}|$norm"
}

/**
 * Normalizes an anime, manga, or light-novel title across scrapers so duplicate entries
 * (e.g. `"Tensei Shitara Slime [Sub Indo]"` vs `"Tensei shitara Slime Datta Ken (LN)"`)
 * can be collapsed into one unified card with a source picker.
 */
fun normalizeMediaTitle(raw: String): String {
    if (raw.isBlank()) return ""
    var s = if (raw.any { it.code > 127 }) {
        Normalizer.normalize(raw, Normalizer.Form.NFKD)
            .replace(COMBINING_MARKS_REGEX, "")
            .replace('ō', 'o').replace('ū', 'u').replace('ā', 'a').replace('ī', 'i').replace('ē', 'e')
            .replace('Ō', 'o').replace('Ū', 'u').replace('Ā', 'a').replace('Ī', 'i').replace('Ē', 'e')
    } else {
        raw
    }
    if (s.indexOf('[') >= 0 || s.indexOf('(') >= 0 || s.indexOf('【') >= 0) {
        s = s.replace(BRACKET_TAG_REGEX, " ")
    }
    s = s.replace(NOISE_WORDS_REGEX, " ")
    val sb = StringBuilder(s.length)
    var needSpace = false
    for (i in 0 until s.length) {
        val ch = s[i]
        if (ch == '\'' || ch == '’') continue
        when {
            ch in 'a'..'z' || ch in '0'..'9' -> {
                if (needSpace && sb.isNotEmpty()) sb.append(' ')
                needSpace = false
                sb.append(ch)
            }
            ch in 'A'..'Z' -> {
                if (needSpace && sb.isNotEmpty()) sb.append(' ')
                needSpace = false
                sb.append((ch.code + 32).toChar())
            }
            else -> if (sb.isNotEmpty()) needSpace = true
        }
    }
    return sb.toString()
}

/** Extracts explicit season numbers if present so Season 1 and Season 2 are never merged together. */
private fun extractSeasonNumber(raw: String): String? {
    val m = SEASON_SUFFIX_REGEX.find(raw) ?: return null
    val num = m.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: return null
    return num.filter { it.isDigit() }.ifBlank { null }
}

private fun toCandidate(raw: String): NormCandidate =
    NormCandidate(normalizeMediaTitle(raw), extractSeasonNumber(raw))

private fun pairMatches(a: NormCandidate, b: NormCandidate): Boolean {
    val na = a.norm
    val nb = b.norm
    if (na.isEmpty() || nb.isEmpty()) return false
    val seasonA = a.season
    val seasonB = b.season
    if (seasonA != null && seasonB != null && seasonA != seasonB) return false
    if ((seasonA == null) != (seasonB == null) && ((seasonA != null && seasonA != "1") || (seasonB != null && seasonB != "1"))) {
        return false
    }
    if (na == nb) return true
    val shorter = minOf(na.length, nb.length)
    if (shorter < 8) return false
    val longer = maxOf(na.length, nb.length)
    val ratio = shorter.toDouble() / longer.toDouble()
    if (ratio < 0.60) return false
    return (shorter >= 14 && (na.contains(nb) || nb.contains(na))) ||
        (ratio >= 0.78 && (na.contains(nb) || nb.contains(na)))
}

/** True when [a] and [b] (or any of [bAlts]) refer to the same work across scrapers. */
fun sameMediaTitle(a: String, b: String, bAlts: List<String> = emptyList()): Boolean {
    val ca = toCandidate(a)
    if (ca.norm.isEmpty()) return false
    if (pairMatches(ca, toCandidate(b))) return true
    for (alt in bAlts) {
        if (pairMatches(ca, toCandidate(alt))) return true
    }
    return false
}

private class IndexedMediaItem(
    val primary: NormCandidate,
    val alts: List<NormCandidate>,
)

/** Collapses duplicate entries from multiple scrapers, preserving the first (highest-priority) item. */
fun <T> dedupeByMediaTitle(
    items: List<T>,
    titleOf: (T) -> String,
    altsOf: (T) -> List<String> = { emptyList() },
): List<T> {
    if (items.size <= 1) return items
    val kept = ArrayList<T>(items.size)
    val keptIndexed = ArrayList<IndexedMediaItem>(items.size)
    val seenPrimary = HashSet<String>(items.size * 2)
    val seenAll = HashSet<String>(items.size * 2)

    for (item in items) {
        val primary = toCandidate(titleOf(item))
        if (primary.norm.isEmpty()) {
            kept += item
            continue
        }
        val pKey = primary.exactKey()
        if (pKey in seenAll) continue

        val rawAlts = altsOf(item)
        val alts = if (rawAlts.isEmpty()) emptyList() else rawAlts.mapNotNull {
            toCandidate(it).takeIf { c -> c.norm.isNotEmpty() }
        }
        if (alts.any { it.exactKey() in seenPrimary }) continue

        var isDup = false
        for (k in keptIndexed) {
            if (pairMatches(k.primary, primary) ||
                alts.any { pairMatches(k.primary, it) } ||
                k.alts.any { pairMatches(primary, it) }
            ) {
                isDup = true
                break
            }
        }
        if (!isDup) {
            kept += item
            keptIndexed += IndexedMediaItem(primary, alts)
            seenPrimary += pKey
            seenAll += pKey
            for (alt in alts) {
                if (alt.norm.length >= 5) seenAll += alt.exactKey()
            }
        }
    }
    return kept
}
