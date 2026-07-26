package com.bose.aienglishcoach.domain.model

enum class EnglishLevel(val displayName: String, val promptDescription: String) {
    BEGINNER(
        "Beginner",
        "Uses short sentences and needs simple vocabulary and very plain explanations."
    ),
    INTERMEDIATE(
        "Intermediate",
        "Can hold a conversation but makes recurring grammar slips and sounds textbook-formal."
    ),
    ADVANCED(
        "Advanced",
        "Fluent; wants nuance, idiom and native-sounding phrasing rather than basic grammar drills."
    )
}

enum class LearningGoal(val displayName: String) {
    SPEAKING("Speaking fluency"),
    GRAMMAR("Grammar accuracy"),
    OFFICE_ENGLISH("Office English"),
    VOCABULARY("Vocabulary")
}

enum class ExplanationLanguage(val displayName: String) {
    ENGLISH("English only"),
    ENGLISH_AND_TAMIL("English + Tamil");

    val includesTamil: Boolean get() = this == ENGLISH_AND_TAMIL
}

data class UserProfile(
    val level: EnglishLevel = EnglishLevel.INTERMEDIATE,
    val goals: Set<LearningGoal> = setOf(LearningGoal.SPEAKING),
    val explanationLanguage: ExplanationLanguage = ExplanationLanguage.ENGLISH,
    val dailyGoalMinutes: Int = 10,
    val nativeLanguage: String = "Tamil"
) {
    companion object {
        val DAILY_GOAL_OPTIONS = listOf(5, 10, 15, 30)
    }
}
