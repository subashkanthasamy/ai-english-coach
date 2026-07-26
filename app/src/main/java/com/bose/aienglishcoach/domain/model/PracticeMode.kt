package com.bose.aienglishcoach.domain.model

enum class PracticeGroup(val displayName: String) {
    GENERAL("Daily Conversation"),
    OFFICE("Office English"),
    WEAK_AREA("Weak Areas")
}

/**
 * A practice mode is the conversation's persona and agenda. [coachInstruction] is injected
 * into the system prompt by `PromptBuilder`, and [openingQuestion] lets a session start
 * instantly without spending a round-trip on "hello".
 */
enum class PracticeMode(
    val title: String,
    val subtitle: String,
    val group: PracticeGroup,
    val openingQuestion: String,
    val coachInstruction: String
) {
    DAILY_CONVERSATION(
        title = "Daily Conversation",
        subtitle = "Everyday small talk and free chat",
        group = PracticeGroup.GENERAL,
        openingQuestion = "Hi! Let's practise. How was your day so far?",
        coachInstruction = "Have a relaxed everyday conversation about the user's life, " +
            "routine, weekend, food, travel or hobbies. Keep it light and personal."
    ),
    OFFICE_STANDUP(
        title = "Daily Stand-up",
        subtitle = "Yesterday, today, blockers",
        group = PracticeGroup.OFFICE,
        openingQuestion = "Let's run your stand-up. What did you work on yesterday?",
        coachInstruction = "Run a software-team daily stand-up. Cover exactly three topics in " +
            "order: what the user did yesterday, what they plan to do today, and any blockers. " +
            "Stay on the stand-up script; do not drift into small talk."
    ),
    OFFICE_EXPLAIN_WORK(
        title = "Explain Your Work",
        subtitle = "Describe what you are building",
        group = PracticeGroup.OFFICE,
        openingQuestion = "Tell me about the feature you are working on right now.",
        coachInstruction = "Ask the user to explain their current technical work to a colleague. " +
            "Push for clarity: what, why, and how far along."
    ),
    OFFICE_EXPLAIN_BUG(
        title = "Explain a Bug",
        subtitle = "Report an issue clearly",
        group = PracticeGroup.OFFICE,
        openingQuestion = "Describe a bug you fixed recently. What was going wrong?",
        coachInstruction = "Ask the user to report a bug: symptom, root cause, fix, and how it " +
            "was verified. Coach them towards precise, factual engineering language."
    ),
    OFFICE_TALK_TO_MANAGER(
        title = "Talk to Manager",
        subtitle = "Updates, help, leave requests",
        group = PracticeGroup.OFFICE,
        openingQuestion = "I'm your manager. How is your current task going?",
        coachInstruction = "Role-play as the user's manager in a one-to-one. Cover progress, " +
            "asking for help, disagreeing politely and requesting leave. Stay professional " +
            "and warm."
    ),
    OFFICE_MEETING(
        title = "Meeting",
        subtitle = "Speak up in a team discussion",
        group = PracticeGroup.OFFICE,
        openingQuestion = "We're in a team meeting about the next release. What's your view?",
        coachInstruction = "Simulate a team meeting. Invite the user to give opinions, agree, " +
            "disagree politely, ask clarifying questions and summarise decisions."
    ),
    OFFICE_PROJECT_UPDATE(
        title = "Project Update",
        subtitle = "Status, risks, next steps",
        group = PracticeGroup.OFFICE,
        openingQuestion = "Give me a status update on your project.",
        coachInstruction = "Ask for a structured project update: progress, risks, timeline and " +
            "next steps. Coach concise, confident phrasing."
    ),
    WEAK_AREA_DRILL(
        title = "Weak Area Practice",
        subtitle = "Target your most frequent mistakes",
        group = PracticeGroup.WEAK_AREA,
        openingQuestion = "Let's drill your weak spot. Ready for the first sentence?",
        coachInstruction = "Run a focused drill on the user's target mistake category. Ask short " +
            "questions that force the user to produce that exact structure, one at a time, and " +
            "correct every slip in it — even small ones."
    );

    val isStandup: Boolean get() = this == OFFICE_STANDUP

    companion object {
        fun fromId(id: String?): PracticeMode =
            entries.firstOrNull { it.name == id } ?: DAILY_CONVERSATION

        fun inGroup(group: PracticeGroup): List<PracticeMode> = entries.filter { it.group == group }
    }
}

/** The three fixed beats of [PracticeMode.OFFICE_STANDUP] (plan section 12). */
enum class StandupStep(val prompt: String) {
    YESTERDAY("What did you work on yesterday?"),
    TODAY("What are you planning to work on today?"),
    BLOCKERS("Are there any blockers?"),
    COMPLETE("");

    fun next(): StandupStep = when (this) {
        YESTERDAY -> TODAY
        TODAY -> BLOCKERS
        BLOCKERS -> COMPLETE
        COMPLETE -> COMPLETE
    }
}
