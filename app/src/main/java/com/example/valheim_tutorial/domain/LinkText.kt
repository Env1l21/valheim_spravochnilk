package com.example.valheim_tutorial.domain

/** A clickable fragment inside article text: [[id|label]]. */
data class LinkSpan(val id: String, val label: String, val start: Int, val end: Int)

/** Parsed article text: plain text to show plus the positions of the links in it. */
data class ParsedText(val text: String, val links: List<LinkSpan>)

/** Turns "[[entry_id|label]]" markup into display text and link ranges. */
object LinkText {
    private val pattern = Regex("""\[\[([^\]|]+)(\|([^\]]+))?]]""")

    fun parse(raw: String): ParsedText {
        val out = StringBuilder()
        val links = mutableListOf<LinkSpan>()
        var last = 0
        for (m in pattern.findAll(raw)) {
            out.append(raw, last, m.range.first)
            val id = m.groupValues[1].trim()
            val label = m.groupValues[3].ifBlank { id }
            val start = out.length
            out.append(label)
            links += LinkSpan(id, label, start, out.length)
            last = m.range.last + 1
        }
        out.append(raw.substring(last))
        return ParsedText(out.toString(), links)
    }
}
