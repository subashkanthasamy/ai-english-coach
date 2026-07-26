package com.bose.aienglishcoach.data.remote.dto

import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.Severity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachResponseDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
    }

    /** The exact payload documented in plan section 7. */
    private val planPayload = """
        {
          "original": "Yesterday I have fixed one issue.",
          "hasMistake": true,
          "corrected": "Yesterday, I fixed an issue.",
          "natural": "Yesterday, I fixed an issue in the SDK.",
          "explanation": "Use simple past for a completed action yesterday.",
          "explanationTamil": "நேற்று முடிந்த செயலுக்கு simple past பயன்படுத்துங்கள்.",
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
    """.trimIndent()

    @Test
    fun `parses the documented payload into the domain model`() {
        val response = json.decodeFromString<CoachResponseDto>(planPayload)
            .toDomain(userMessage = "Yesterday I have fixed one issue.")

        assertEquals("Yesterday I have fixed one issue.", response.original)
        assertTrue(response.hasMistake)
        assertEquals("Yesterday, I fixed an issue.", response.corrected)
        assertEquals("Yesterday, I fixed an issue in the SDK.", response.natural)
        assertEquals("What are you working on today?", response.nextQuestion)
        assertEquals(1, response.mistakes.size)
        assertEquals(MistakeCategory.TENSE, response.mistakes.first().category)
        assertEquals(Severity.MEDIUM, response.mistakes.first().severity)
        assertTrue(response.newVocabulary.isEmpty())
    }

    @Test
    fun `tolerates unknown fields and missing fields`() {
        val payload = """
            {
              "original": "I go office yesterday.",
              "corrected": "I went to the office yesterday.",
              "somethingNew": {"nested": true},
              "confidence": 0.91
            }
        """.trimIndent()

        val response = json.decodeFromString<CoachResponseDto>(payload)
            .toDomain(userMessage = "I go office yesterday.")

        assertEquals("I went to the office yesterday.", response.corrected)
        // natural falls back to corrected rather than being blank in the UI.
        assertEquals("I went to the office yesterday.", response.natural)
        assertTrue(response.mistakes.isEmpty())
        assertNull(response.explanationTamil)
    }

    @Test
    fun `infers hasMistake when the model rewrote the sentence but left the flag false`() {
        val payload = """
            {
              "original": "He don't know.",
              "hasMistake": false,
              "corrected": "He doesn't know.",
              "natural": "He doesn't know.",
              "explanation": "Use doesn't with he.",
              "mistakes": [],
              "newVocabulary": [],
              "nextQuestion": "What else?"
            }
        """.trimIndent()

        val response = json.decodeFromString<CoachResponseDto>(payload)
            .toDomain(userMessage = "He don't know.")

        assertTrue("a rewritten sentence must count as a mistake", response.hasMistake)
    }

    @Test
    fun `unknown mistake category degrades to OTHER instead of failing`() {
        val payload = """
            {
              "original": "This is a test.",
              "hasMistake": true,
              "corrected": "This is a test.",
              "natural": "This is a test.",
              "explanation": "x",
              "mistakes": [
                {"category": "SPACE_TIME_CONTINUUM", "original": "a", "correction": "b", "severity": "WHENEVER"}
              ],
              "newVocabulary": [],
              "nextQuestion": "y"
            }
        """.trimIndent()

        val mistake = json.decodeFromString<CoachResponseDto>(payload)
            .toDomain(userMessage = "This is a test.")
            .mistakes
            .single()

        assertEquals(MistakeCategory.OTHER, mistake.category)
        assertEquals(Severity.MEDIUM, mistake.severity)
    }

    @Test
    fun `blank fields fall back to the users own sentence`() {
        val response = json.decodeFromString<CoachResponseDto>("{}")
            .toDomain(userMessage = "I am going to office.")

        assertEquals("I am going to office.", response.original)
        assertEquals("I am going to office.", response.corrected)
        assertEquals("I am going to office.", response.natural)
    }
}
