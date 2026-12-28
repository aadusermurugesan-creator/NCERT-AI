package com.ncertpathshala.ai.domain.audio

/**
 * Words that are spoken, not shown. They follow the language of the audio, which
 * can differ from the language of the screen, so they are not string resources.
 */
class SpokenPhrases private constructor(
    val question: String,
    val answer: String,
    val option: String,
    val correct: String,
    val incorrect: String,
    val timeUp: String,
    val correctAnswerIs: String,
    val sampleNotice: String,
    private val categories: Map<AudioCategory, String>,
) {
    fun category(category: AudioCategory) = categories.getValue(category)

    companion object {
        private val english = SpokenPhrases(
            question = "Question",
            answer = "Answer",
            option = "Option",
            correct = "Correct.",
            incorrect = "That is not correct.",
            timeUp = "Time is up.",
            correctAnswerIs = "The correct answer is option",
            sampleNotice = "This is sample content, not NCERT material.",
            categories = mapOf(
                AudioCategory.CHAPTER to "Complete chapter",
                AudioCategory.TOPICS to "Topic explanations",
                AudioCategory.NOTES to "Short notes",
                AudioCategory.FACTS to "Important facts",
                AudioCategory.QA to "Questions and answers",
                AudioCategory.FORMULAS to "Formulas",
                AudioCategory.REVISION to "Daily revision",
            ),
        )
        private val tamil = SpokenPhrases(
            question = "வினா",
            answer = "விடை",
            option = "தெரிவு",
            correct = "சரியான விடை.",
            incorrect = "அது தவறான விடை.",
            timeUp = "நேரம் முடிந்தது.",
            correctAnswerIs = "சரியான விடை தெரிவு",
            sampleNotice = "இது மாதிரி உள்ளடக்கம்; NCERT பாடப்பொருள் அல்ல.",
            categories = mapOf(
                AudioCategory.CHAPTER to "முழு அத்தியாயம்",
                AudioCategory.TOPICS to "தலைப்பு விளக்கங்கள்",
                AudioCategory.NOTES to "சுருக்கக் குறிப்புகள்",
                AudioCategory.FACTS to "முக்கியத் தகவல்கள்",
                AudioCategory.QA to "வினா விடைகள்",
                AudioCategory.FORMULAS to "சூத்திரங்கள்",
                AudioCategory.REVISION to "தினசரி மீள்பார்வை",
            ),
        )

        fun of(language: String): SpokenPhrases = if (language == "ta") tamil else english
    }
}
