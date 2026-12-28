package com.ncertpathshala.ai.domain.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class FormulaSpeechTest {
    private fun en(text: String) = FormulaSpeech.spoken(text, "en")
    private fun ta(text: String) = FormulaSpeech.spoken(text, "ta")

    @Test
    fun operatorsBecomeWords() {
        assertEquals(
            "average speed equals total distance divided by total time",
            en("average speed = total distance ÷ total time"),
        )
        assertEquals("சராசரி வேகம் சமம் மொத்தத் தொலைவு வகுத்தல் மொத்த நேரம்", ta("சராசரி வேகம் = மொத்தத் தொலைவு ÷ மொத்த நேரம்"))
        assertEquals("60 plus 40 equals 100 kilometres.", en("60 + 40 = 100 km."))
        assertEquals("a squared plus b squared equals c squared", en("a² + b² = c²"))
        assertEquals("10 minus 4 equals 6", en("10 - 4 = 6"))
        assertEquals("2 to the power 5", en("2^5"))
        assertEquals("minus 5 degrees Celsius", en("-5°C"))
        assertEquals("50 percent of 1 by 2", en("50% of 1/2"))
    }

    @Test
    fun unitsAreReadInFull() {
        assertEquals("a speed of 5 metres per second.", en("a speed of 5 m/s."))
        assertEquals("1 metre and 3 metres east", en("1 m and 3 m east"))
        assertEquals("Metre per second (metre per second).", en("Metre per second (m/s)."))
        assertEquals("3 மீட்டர் கிழக்கே", ta("3 மீ கிழக்கே"))
        assertEquals("60 கிலோமீட்டர் செல்கிறது", ta("60 கி.மீ. செல்கிறது"))
    }

    @Test
    fun scientificNotationIsSpelledOut() {
        assertEquals("H 2 O and C O 2", en("H2O and CO₂"))
        assertEquals("The S I unit", en("The SI unit"))
    }

    @Test
    fun ordinaryWordsAreNotChanged() {
        val text = "In 1990 - 2000 there were 5 students and 3 mangoes, a well-known fact on 12/05/1990."
        assertEquals(text, en(text))
        assertEquals("மீட்டர் ஒப்பந்தம்", ta("மீட்டர் ஒப்பந்தம்"))
    }
}
