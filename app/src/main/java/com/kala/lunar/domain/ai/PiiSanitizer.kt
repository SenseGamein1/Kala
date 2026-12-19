package com.kala.lunar.domain.ai

import com.kala.lunar.domain.model.ContextProfile

data class SanitizedPayloadResult(
    val sanitizedText: String,
    val redactions: List<String>
)

/**
 * Local deterministic PII scrubber that strips personal identifiers (names, emails, phones,
 * URLs, pincodes) before prompts leave the device — while keeping cycle, phase, age,
 * symptom, and lifestyle personalization intact.
 */
object PiiSanitizer {

    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val phoneRegex = Regex("""(\+?\d{1,3}[\s-]?)?\(?\d{3,5}\)?[\s-]?\d{3,5}[\s-]?\d{3,5}""")
    private val urlRegex = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
    private val namedIntroRegex = Regex("""\b([Mm]y name is|[Hh]er name is|[Hh]is name is|[Ss]he is called|[Nn]amed)\s+([A-Z][a-z]+(?:\s+[A-Z][a-z]+)?)""")
    private val pinCodeRegex = Regex("""\b\d{6}\b""")

    fun sanitize(
        text: String,
        profile: ContextProfile? = null,
        customTermsCsv: String = ""
    ): SanitizedPayloadResult {
        var out = text
        val redactions = mutableListOf<String>()

        fun replaceAll(regex: Regex, placeholder: String, label: String) {
            val count = regex.findAll(out).count()
            if (count > 0) {
                out = out.replace(regex, placeholder)
                redactions += "$label (×$count)"
            }
        }

        replaceAll(emailRegex, "[EMAIL]", "email")
        replaceAll(urlRegex, "[LINK]", "URL")
        // Match phone numbers (at least 9 digits total to avoid stripping dates/cycle lengths)
        val phoneMatches = phoneRegex.findAll(out).filter { m ->
            m.value.count(Char::isDigit) in 9..15
        }.toList()
        if (phoneMatches.isNotEmpty()) {
            phoneMatches.sortedByDescending { it.range.first }.forEach { m ->
                out = out.replaceRange(m.range, "[PHONE]")
            }
            redactions += "phone (×${phoneMatches.size})"
        }
        replaceAll(pinCodeRegex, "[PIN]", "postal code")

        val introMatches = namedIntroRegex.findAll(out).toList()
        if (introMatches.isNotEmpty()) {
            introMatches.sortedByDescending { it.range.first }.forEach { m ->
                out = out.replaceRange(m.range, "${m.groupValues[1]} [NAME]")
            }
            redactions += "name phrase (×${introMatches.size})"
        }

        val terms = customTermsCsv.split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.length >= 2 }
        var customCount = 0
        terms.forEach { term ->
            val r = Regex("""\b${Regex.escape(term)}\b""", RegexOption.IGNORE_CASE)
            if (r.containsMatchIn(out)) {
                customCount += r.findAll(out).count()
                out = out.replace(r, "[REDACTED]")
            }
        }
        if (customCount > 0) {
            redactions += "custom term (×$customCount)"
        }

        // Preserve cycle personalization while ensuring exact street-like city notes aren't overly identifying
        if (profile != null && profile.cityName.contains(",")) {
            val shortRegion = profile.cityName.substringAfterLast(",").trim()
            if (shortRegion.isNotEmpty() && out.contains(profile.cityName)) {
                out = out.replace(profile.cityName, shortRegion)
                redactions += "precise location"
            }
        }

        return SanitizedPayloadResult(out, redactions)
    }
}
