package app.clearsms.domain.parser

/**
 * Normalizes Persian/Arabic script text to the ASCII forms the parsers and
 * rule patterns expect.
 *
 * Iranian SMS bodies mix digit scripts freely - the same bank writes
 * "300,000,000" in one message and "۳۰۰٬۰۰۰٬۰۰۰" in the next - and the
 * amount grammar, OTP patterns and rule regexes are written against ASCII
 * digits. Rather than teaching every regex three digit systems, each text
 * is normalized ONCE on entry to the categorization pipeline:
 *
 *  - Persian digits ۰-۹ (U+06F0..F9) and Arabic-Indic ٠-٩ (U+0660..69)
 *    map to 0-9;
 *  - the Arabic thousands separator ٬ (U+066C) maps to `,` and the Arabic
 *    decimal mark ٫ (U+066B) to `.` - "۵۰٬۰۰۰٬۰۰۰" reads as 50000000;
 *  - Arabic yaa ي (U+064A) and kaf ك (U+0643) fold to their Persian forms
 *    ی / ک, so "بانك ملت" and "بانک ملت" are one word (Iranian banks mix
 *    the two keyboard layouts in production);
 *  - bidi control marks (LRM/RLM/overrides/isolates, BOM) are dropped -
 *    Maskan Bank wraps amounts and card numbers in U+202A/U+200E, which
 *    would otherwise glue themselves to captures.
 *
 * ZWNJ (U+200C) is deliberately PRESERVED: it is meaningful Persian
 * orthography ("صورتحساب" vs "صورت‌حساب" are distinct spellings rules match
 * on). Idempotent, and Latin-script text passes through byte-identical.
 */
object FaText {
    fun normalize(text: String): String {
        if (text.none { it >= '\u0600' && it <= '\u2069' }) return text
        val out = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '\u06F0'..'\u06F9' -> out.append('0' + (ch - '\u06F0'))
                in '\u0660'..'\u0669' -> out.append('0' + (ch - '\u0660'))
                '\u066C' -> out.append(',')
                '\u066B' -> out.append('.')
                '\u064A' -> out.append('ی')
                '\u0643' -> out.append('ک')
                '\u200E', '\u200F', '\uFEFF',
                '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
                '\u2066', '\u2067', '\u2068', '\u2069',
                -> Unit
                else -> out.append(ch)
            }
        }
        return out.toString()
    }
}
