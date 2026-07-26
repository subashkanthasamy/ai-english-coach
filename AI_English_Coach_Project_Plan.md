# AI English Coach --- Complete Project Plan

## 1. Product Vision

Build an Android app that helps users improve spoken English through
daily AI-powered speaking practice.

### Core Learning Loop

``` text
Speak
  ↓
Convert Speech → Text
  ↓
AI Understands the Sentence
  ↓
Correct Grammar
  ↓
Suggest Natural English
  ↓
Explain the Mistake
  ↓
Listen to Correct Sentence
  ↓
Repeat
  ↓
Save Mistake
  ↓
Continue Conversation
```

The goal is to build an **AI English partner** that talks with the user,
identifies personal weaknesses, and gradually trains the user to speak
more naturally.

------------------------------------------------------------------------

## 2. Development Strategy

### Stage 1 --- Personal Version

No backend is required initially.

``` text
Android
   │
   ├── OpenAI API
   ├── Android Speech-to-Text
   ├── Android Text-to-Speech
   └── Room Database
```

This allows fast development and validation.

### Stage 2 --- Public Version

Before publishing to the Play Store:

``` text
Android
    │
    ▼
Backend
    │
    ├── Authentication
    ├── OpenAI
    ├── Usage Limits
    ├── Prompt Management
    └── Cloud Database
```

The Android architecture should be designed from the beginning so the
migration does not require rewriting the UI.

------------------------------------------------------------------------

## 3. MVP Feature Scope

  Feature                      v0.1
  ---------------------------- -------
  AI text conversation         Yes
  Voice input                  Yes
  Grammar correction           Yes
  Natural-English suggestion   Yes
  Explanation                  Yes
  Tamil explanation            Yes
  AI follow-up question        Yes
  Listen to AI response        Yes
  Retry sentence               Yes
  Mistake tracking             Yes
  Conversation history         Yes
  Session summary              Yes
  Daily progress               Yes
  Office English               Yes
  General English              Yes
  Interview mode               Later
  Pronunciation scoring        Later
  Real-time voice AI           Later
  Login                        Later
  Cloud sync                   Later
  Subscription                 Later

------------------------------------------------------------------------

## 4. Recommended Technology Stack

``` text
Language
└── Kotlin

UI
└── Jetpack Compose

Architecture
└── Clean Architecture / MVVM

Networking
├── Ktor Client
└── Kotlinx Serialization

Async
├── Coroutines
└── Flow

Local Database
└── Room

AI
└── OpenAI API

Voice Input
└── Android SpeechRecognizer

Voice Output
└── Android TextToSpeech

Dependency Injection
└── Hilt

Secrets
└── local.properties
```

For v0.1, Android-only development is recommended for faster validation.

------------------------------------------------------------------------

## 5. Suggested Android Architecture

``` text
app
│
├── presentation
│   ├── home
│   ├── conversation
│   ├── practice
│   ├── mistakes
│   ├── progress
│   ├── history
│   └── settings
│
├── domain
│   ├── model
│   ├── repository
│   └── usecase
│
├── data
│   ├── local
│   │   ├── database
│   │   ├── dao
│   │   └── entity
│   │
│   ├── remote
│   │   ├── openai
│   │   ├── dto
│   │   └── api
│   │
│   └── repository
│
├── speech
│   ├── SpeechRecognizerManager
│   └── TextToSpeechManager
│
└── di
```

### AI Service Abstraction

``` kotlin
interface EnglishCoachService {

    suspend fun sendMessage(
        message: String,
        context: ConversationContext
    ): CoachResponse
}
```

Current implementation:

``` text
EnglishCoachService
        ↓
OpenAIEnglishCoachService
        ↓
OpenAI
```

Future implementation:

``` text
EnglishCoachService
        ↓
BackendEnglishCoachService
        ↓
Our Backend
        ↓
OpenAI
```

------------------------------------------------------------------------

## 6. App Screens

### 6.1 Onboarding

Collect:

-   English level: Beginner / Intermediate / Advanced
-   Goals: Speaking / Grammar / Office English / Vocabulary
-   Explanation language: English / Tamil + English
-   Daily goal: 5 / 10 / 15 / 30 minutes

No account is required for the personal version.

### 6.2 Home

``` text
Good Morning

7 Day Streak

Today's Goal
██████░░░░
6 / 10 minutes

[ Start Conversation ]

Practice

- Daily Conversation
- Office English
- My Mistakes
- Vocabulary

Recent Progress

Grammar       72%
Vocabulary    68%
Speaking      74%
```

### 6.3 Practice Selection

``` text
What would you like to practise?

Daily Conversation

Office English
├── Daily Stand-up
├── Explain Your Work
├── Explain a Bug
├── Talk to Manager
├── Meeting
└── Project Update

Weak Areas
├── Past Tense
├── Articles
└── Prepositions
```

### 6.4 Conversation

Example:

``` text
AI Coach:

What did you work on yesterday?

User:

Yesterday I have fixed one issue.

Original:
Yesterday I have fixed one issue.

Correct:
Yesterday, I fixed an issue.

Natural:
Yesterday, I fixed an issue in the SDK.

Explanation:
Use simple past when talking about a completed action yesterday.

[ Tamil Explanation ]
[ Listen ]
[ Try Again ]

AI:
What are you working on today?
```

This is the most important screen in the application.

------------------------------------------------------------------------

## 7. AI Response Model

Require structured output instead of arbitrary text.

``` json
{
  "original": "Yesterday I have fixed one issue.",
  "hasMistake": true,
  "corrected": "Yesterday, I fixed an issue.",
  "natural": "Yesterday, I fixed an issue in the SDK.",
  "explanation": "Use simple past for a completed action yesterday.",
  "explanationTamil": "...",
  "mistakes": [
    {
      "category": "TENSE",
      "original": "have fixed",
      "correction": "fixed",
      "severity": "MEDIUM"
    }
  ],
  "newVocabulary": [],
  "nextQuestion": "What are you working on today?"
}
```

The Compose UI should render these structured fields.

------------------------------------------------------------------------

## 8. Prompt Architecture

Create a dedicated `PromptBuilder`.

``` text
PromptBuilder
│
├── BaseCoachPrompt
├── LevelPrompt
├── ModePrompt
├── MistakeContext
├── ConversationContext
└── ResponseFormat
```

Example prompt context:

``` text
You are an English-speaking coach.

USER
Level: Intermediate
Native language: Tamil
Goal: Improve spoken English
Mode: Office English

COMMON WEAKNESSES
- Past tense
- Articles
- Prepositions

BEHAVIOUR
- Have a natural conversation.
- Ask one question at a time.
- Correct important mistakes.
- Keep explanations short.
- Suggest natural spoken English.
- Do not interrupt for insignificant errors.
- Encourage the user to retry important corrections.

OUTPUT
Return structured JSON.
```

------------------------------------------------------------------------

## 9. Voice Architecture

For the MVP:

``` text
Android SpeechRecognizer
        ↓
      Text
        ↓
     OpenAI
        ↓
      Text
        ↓
Android TextToSpeech
        ↓
      Audio
```

Real-time voice AI can be considered later.

------------------------------------------------------------------------

## 10. Database Design

Room is sufficient for the personal version.

### Core Tables

``` text
UserProfile
ConversationSession
Message
Mistake
Vocabulary
DailyProgress
AIUsage
```

### Mistake Entity

``` text
MistakeEntity

id
sessionId
messageId
category
originalText
correctedText
explanation
occurrenceCount
createdAt
lastOccurredAt
isMastered
```

### Mistake Categories

``` text
TENSE
ARTICLE
PREPOSITION
WORD_ORDER
SUBJECT_VERB_AGREEMENT
VOCABULARY
PRONOUN
PLURAL
AUXILIARY
OTHER
```

------------------------------------------------------------------------

## 11. Personalised Learning Engine

The application should identify recurring weaknesses.

Example:

``` text
Past tense          37
Articles            28
Prepositions        19
Subject/verb        11
Word order           6
```

The app can then recommend targeted practice:

``` text
Your AI Coach recommends:

Past Tense Practice

You've made 12 past-tense mistakes
during your last 5 sessions.

5-minute practice

[ Start ]
```

Learning loop:

``` text
Conversation
     ↓
Mistakes
     ↓
Analyse Weaknesses
     ↓
Generate Personalised Practice
     ↓
Practice
     ↓
Re-evaluate
     ↓
Mastery
```

------------------------------------------------------------------------

## 12. Office English

Office English should be an important specialised mode.

### Daily Stand-up Example

AI:

> What did you work on yesterday?

After the user responds, AI corrects the answer and continues:

> What are you planning to work on today?

Then:

> Are there any blockers?

At the end:

``` text
Daily Stand-up Complete

Improved Version:

Yesterday, I worked on the crash issue and identified the root cause.
Today, I'm planning to implement and test the fix.
I don't have any blockers.

[ Listen ]
[ Practise Full Answer ]
```

Other Office English scenarios:

-   Explain a bug
-   Explain technical work
-   Talk to a manager
-   Ask a question
-   Give a project update
-   Participate in a meeting
-   Request leave
-   Client communication

------------------------------------------------------------------------

## 13. Token Management

Track AI usage from the beginning.

### AIUsage

``` text
requestId
sessionId
model
inputTokens
outputTokens
totalTokens
createdAt
```

Do not continuously send the complete conversation history.

Use:

``` text
System Prompt
      +
User Profile
      +
Weakness Summary
      +
Conversation Summary
      +
Last 4–8 Messages
      +
Current Message
```

When conversations become long:

``` text
Old Messages
     ↓
Summarise
     ↓
Store Summary
     ↓
Stop Sending Old Messages
```

------------------------------------------------------------------------

## 14. API Key Handling

For the personal debug build:

``` properties
OPENAI_API_KEY=your_key_here
```

Keep it in `local.properties` or another local-only configuration.

Never commit the API key to Git.

Before Play Store release:

``` text
Personal Version

Mobile → OpenAI

Public Version

Mobile → Backend → OpenAI
```

Do not ship a permanent OpenAI API key inside a public APK.

------------------------------------------------------------------------

## 15. Development Milestones

### Milestone 1 --- AI Foundation

Estimated: 3--4 days

-   Create Android project
-   Compose navigation
-   Networking layer
-   OpenAI integration
-   `EnglishCoachService`
-   Structured AI responses
-   Simple text conversation

**Target:** Type an incorrect English sentence and receive a useful
correction.

### Milestone 2 --- Voice

Estimated: 2--3 days

-   Microphone permission
-   SpeechRecognizer
-   Speech-to-text
-   TextToSpeech
-   Listen button
-   Retry feature

### Milestone 3 --- Conversation

Estimated: 3--4 days

-   Conversation sessions
-   AI follow-up questions
-   Recent-message context
-   Start/end session
-   Conversation history

### Milestone 4 --- Learning Engine

Estimated: 4--5 days

-   Room database
-   Mistake tracking
-   Mistake categories
-   Frequency counting
-   Weak-area detection
-   Personalised prompt context

### Milestone 5 --- Practice Modes

Estimated: 3--4 days

Implement:

-   General Conversation
-   Office English
-   Daily Stand-up
-   Explain a Bug
-   Manager Conversation
-   Weak-area practice

### Milestone 6 --- Progress

Estimated: 2--3 days

-   Daily practice time
-   Streak
-   Mistakes over time
-   Mastered mistakes
-   Session summaries
-   Progress UI

### MVP Estimate

Approximately **3--4 weeks** for a focused personal MVP.

------------------------------------------------------------------------

## 16. Version Roadmap

### v0.1

-   AI text conversation
-   Grammar correction
-   Natural sentence suggestion
-   Explanation

### v0.2

-   Speech-to-text
-   Text-to-speech
-   Retry

### v0.3

-   Room
-   Conversation history
-   Mistake tracking

### v0.4

-   Office English
-   Personalised practice

### v0.5

-   Progress
-   Streak
-   Vocabulary

### v0.6

-   Interview mode
-   Advanced practice

### v0.7

-   Backend
-   Authentication
-   Cloud sync

### v0.8

-   Production AI security
-   Usage limits
-   Analytics

### v0.9

-   Subscription/premium
-   Play Store preparation

### v1.0

-   Public release

------------------------------------------------------------------------

## 17. Features Not Required Initially

Do not start with:

-   Firebase authentication
-   Cloud sync
-   Backend
-   Subscription
-   Payment
-   Social login
-   Leaderboards
-   Friends
-   AI avatar
-   Real-time video
-   Complex gamification
-   Multiple AI providers
-   Admin dashboard

Validate the core learning experience first.

------------------------------------------------------------------------

## 18. Definition of MVP Success

After using the app for 30 days, evaluate:

### Usage

-   Is the app useful every day?
-   Can a 5--10 minute session be completed without friction?

### AI Quality

-   Are corrections accurate?
-   Are explanations easy to understand?
-   Are natural-English suggestions actually natural?

### Learning

-   Are repeated mistakes decreasing?
-   Is vocabulary improving?
-   Is speaking becoming more natural?

### Product

-   Which modes are used frequently?
-   Which features are ignored?
-   Which parts of the experience create friction?

Use this information to define the public v1.0 product.

------------------------------------------------------------------------

## 19. Future Production Architecture

``` text
                 ┌──────────────┐
                 │ Android App  │
                 └──────┬───────┘
                        │
                      HTTPS
                        │
                 ┌──────▼───────┐
                 │   Backend    │
                 │              │
                 │ Auth         │
                 │ AI Gateway   │
                 │ Rate Limits  │
                 │ Prompts      │
                 │ Usage        │
                 └──────┬───────┘
                        │
             ┌──────────┴──────────┐
             ▼                     ▼
         OpenAI API            PostgreSQL
```

Potential public plans:

``` text
Free User
    ↓
Limited Daily Practice

Premium User
    ↓
More Conversation
Advanced Role-play
Interview Practice
Detailed Progress
Pronunciation Features
```

Pricing should be decided only after measuring real AI usage.

------------------------------------------------------------------------

## 20. First Development Target

Start with one complete vertical slice:

``` text
Compose Screen
     ↓
Text Input
     ↓
OpenAI
     ↓
Structured JSON
     ↓
Correction UI
```

The first working screen should display:

``` text
You said:
"Yesterday I have fixed one issue."

Correct:
"Yesterday, I fixed an issue."

More natural:
"Yesterday, I fixed an issue in the SDK."

Why:
Use simple past for a completed action yesterday.

Next question:
"What are you working on today?"
```

Once this works reliably, add microphone input and text-to-speech.

------------------------------------------------------------------------

## Recommended MVP Stack

**Android + Kotlin + Jetpack Compose + Room + Android SpeechRecognizer +
Android TextToSpeech + OpenAI API**

For personal development:

``` text
Android → OpenAI
```

Before Play Store publication:

``` text
Android → Backend → OpenAI
```

The core objective is to first prove that a **10-minute daily AI English
conversation** is genuinely useful for improving spoken English.
