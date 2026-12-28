package com.ncertpathshala.ai.domain.audio

/**
 * Rewrites symbols, units and formulas as words, so a speech engine reads them
 * correctly. Only notation is replaced; the wording of approved text is not touched.
 */
object FormulaSpeech {

    private data class Words(val en: String, val ta: String) {
        fun of(language: String) = if (language == "ta") ta else en
    }

    /** Symbols that mean the same wherever they appear. */
    private val symbols = listOf(
        "°C" to Words("degrees Celsius", "டிகிரி செல்சியஸ்"),
        "°F" to Words("degrees Fahrenheit", "டிகிரி பாரன்ஹீட்"),
        "°" to Words("degrees", "டிகிரி"),
        "÷" to Words("divided by", "வகுத்தல்"),
        "×" to Words("multiplied by", "பெருக்கல்"),
        "≠" to Words("is not equal to", "சமமல்ல"),
        "≤" to Words("is less than or equal to", "குறைவு அல்லது சமம்"),
        "≥" to Words("is greater than or equal to", "அதிகம் அல்லது சமம்"),
        "≈" to Words("is approximately equal to", "ஏறத்தாழச் சமம்"),
        "=" to Words("equals", "சமம்"),
        "<" to Words("is less than", "விடக் குறைவு"),
        ">" to Words("is greater than", "விட அதிகம்"),
        "±" to Words("plus or minus", "கூட்டல் அல்லது கழித்தல்"),
        "+" to Words("plus", "கூட்டல்"),
        "−" to Words("minus", "கழித்தல்"),
        "√" to Words("square root of", "வர்க்கமூலம்"),
        "²" to Words("squared", "வர்க்கம்"),
        "³" to Words("cubed", "கனம்"),
        "%" to Words("percent", "சதவீதம்"),
        "π" to Words("pi", "பை"),
        "Δ" to Words("delta", "டெல்டா"),
        "θ" to Words("theta", "தீட்டா"),
        "λ" to Words("lambda", "லாம்டா"),
        "Ω" to Words("ohm", "ஓம்"),
        "→" to Words("gives", "தருகிறது"),
    )

    private class Unit(val symbol: String, val en: String, val enPlural: String, val ta: String)

    /** Longest first, so that "m/s" is not read as "m". Used only after a figure. */
    private val units = listOf(
        Unit("m/s²", "metre per second squared", "metres per second squared", "மீட்டர் பிரதி வினாடி வர்க்கம்"),
        Unit("km/h", "kilometre per hour", "kilometres per hour", "கிலோமீட்டர் பிரதி மணி"),
        Unit("kg/m³", "kilogram per cubic metre", "kilograms per cubic metre", "கிலோகிராம் பிரதி கன மீட்டர்"),
        Unit("m/s", "metre per second", "metres per second", "மீட்டர் பிரதி வினாடி"),
        Unit("km", "kilometre", "kilometres", "கிலோமீட்டர்"),
        Unit("cm", "centimetre", "centimetres", "சென்டிமீட்டர்"),
        Unit("mm", "millimetre", "millimetres", "மில்லிமீட்டர்"),
        Unit("kg", "kilogram", "kilograms", "கிலோகிராம்"),
        Unit("ml", "millilitre", "millilitres", "மில்லிலிட்டர்"),
        Unit("Hz", "hertz", "hertz", "ஹெர்ட்ஸ்"),
        Unit("m", "metre", "metres", "மீட்டர்"),
        Unit("s", "second", "seconds", "வினாடி"),
        Unit("g", "gram", "grams", "கிராம்"),
        Unit("கி.மீ.", "kilometre", "kilometres", "கிலோமீட்டர்"),
        Unit("மீ/வி", "metre per second", "metres per second", "மீட்டர் பிரதி வினாடி"),
        Unit("செ.மீ.", "centimetre", "centimetres", "சென்டிமீட்டர்"),
        Unit("கி.கி.", "kilogram", "kilograms", "கிலோகிராம்"),
        Unit("மீ", "metre", "metres", "மீட்டர்"),
    )

    private val unitPattern = Regex(
        "(\\d+(?:\\.\\d+)?)\\s?(" + units.joinToString("|") { Regex.escape(it.symbol) } +
            // Not followed by a letter or Tamil sign, so "5 students" stays as it is.
            ")(?![\\p{L}\\p{M}\\d²³/])",
    )

    /** Units that are written without a figure, as in "the unit is m/s". */
    private val bareUnits = units.filter { '/' in it.symbol }

    /** A formula such as H2O or CO2: element letters with at least one count. */
    private val chemical = Regex("(?<![\\p{L}\\d])(?=[A-Za-z]*\\d)(?:[A-Z][a-z]?\\d*){2,}(?![\\p{L}\\d])")
    private val subscripts = "₀₁₂₃₄₅₆₇₈₉"
    private val power = Regex("\\^\\s?(\\d+)")
    private val fraction = Regex("(?<![\\d/])(\\d+)/(\\d+)(?![\\d/])")
    private val negative = Regex("(^|[\\s(=])-(\\d)")
    private val spacedMinus = Regex("(?<=[\\d)])\\s-\\s(?=[\\d(])")
    private val abbreviationSi = Regex("\\bSI\\b")

    fun spoken(text: String, language: String): String {
        var result = text.map { c -> subscripts.indexOf(c).let { if (it >= 0) '0' + it else c } }
            .joinToString("")
        result = chemical.replace(result) { match ->
            match.value.replace(Regex("(?<=.)(?=[A-Z])|(?<=[A-Za-z])(?=\\d)"), " ")
        }
        result = unitPattern.replace(result) { match ->
            val figure = match.groupValues[1]
            val unit = units.first { it.symbol == match.groupValues[2] }
            val name = when {
                language == "ta" -> unit.ta
                figure == "1" -> unit.en
                else -> unit.enPlural
            }
            "$figure $name"
        }
        bareUnits.forEach { unit ->
            result = result.replace(
                Regex("(?<![\\p{L}\\p{M}])" + Regex.escape(unit.symbol) + "(?![\\p{L}\\p{M}²³])"),
                if (language == "ta") unit.ta else unit.en,
            )
        }
        // A spaced hyphen between figures is a minus only in an equation, not in "1990 - 2000".
        if ('=' in result) result = spacedMinus.replace(result, " − ")
        result = negative.replace(result, "$1 − $2")
        result = power.replace(result) {
            if (language == "ta") " அடுக்கு ${it.groupValues[1]}" else " to the power ${it.groupValues[1]}"
        }
        result = fraction.replace(result) {
            val (top, bottom) = it.destructured
            if (language == "ta") "$top வகுத்தல் $bottom" else "$top by $bottom"
        }
        symbols.forEach { (symbol, words) -> result = result.replace(symbol, " ${words.of(language)} ") }
        result = abbreviationSi.replace(result, "S I")
        return result.replace(Regex("[ \\t]+"), " ").replace(Regex(" (?=[.,;:?!)])"), "").trim()
    }
}
