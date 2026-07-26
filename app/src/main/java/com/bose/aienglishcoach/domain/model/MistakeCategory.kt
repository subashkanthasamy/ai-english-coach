package com.bose.aienglishcoach.domain.model

/**
 * Mistake taxonomy from the project plan (section 10). Persisted by name, so do not rename.
 *
 * [displayName] labels a heading or chart row; [proseName] is the singular form used inside
 * a sentence, because "you made 2 Articles (a / an / the) mistakes" does not read as English.
 */
enum class MistakeCategory(
    val displayName: String,
    val proseName: String,
    val practiceHint: String
) {
    TENSE("Past & present tense", "tense", "Talking about finished and ongoing actions"),
    ARTICLE("Articles (a / an / the)", "article", "Choosing the right article, or none at all"),
    PREPOSITION("Prepositions", "preposition", "in / on / at / to / for and friends"),
    WORD_ORDER("Word order", "word order", "Putting words in natural English order"),
    SUBJECT_VERB_AGREEMENT(
        "Subject-verb agreement",
        "subject-verb agreement",
        "Matching the verb to the subject"
    ),
    VOCABULARY("Word choice", "word choice", "Picking the word a native speaker would use"),
    PRONOUN("Pronouns", "pronoun", "he / she / it / they and possessives"),
    PLURAL("Plurals", "plural", "Countable and uncountable nouns"),
    AUXILIARY("Helping verbs", "helping verb", "do / does / did / have / will"),
    OTHER("Other", "fluency", "General fluency and clarity");

    companion object {
        /**
         * The model occasionally answers with a category outside the taxonomy (or a
         * lower-case variant). Anything unrecognised becomes [OTHER] rather than
         * throwing away an otherwise valid correction.
         */
        fun fromWireValue(value: String?): MistakeCategory =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: OTHER
    }
}
