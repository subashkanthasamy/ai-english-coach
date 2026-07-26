package com.bose.aienglishcoach.data.remote.openai

import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.Severity
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * OpenAI strict structured-output schema for [com.bose.aienglishcoach.data.remote.dto.CoachResponseDto].
 *
 * This — not prompt wording — is what guarantees the app always receives every field it
 * renders. Strict mode has two hard rules: every property must be listed in `required`,
 * and `additionalProperties` must be false at every level. An optional field is expressed
 * as a nullable type, which is why `explanationTamil` is `["string", "null"]`.
 */
object CoachResponseSchema {

    const val NAME = "coach_response"

    val schema: JsonObject = buildJsonObject {
        put("type", "object")
        put("additionalProperties", false)
        putJsonArray("required") {
            add("original")
            add("hasMistake")
            add("corrected")
            add("natural")
            add("explanation")
            add("explanationTamil")
            add("mistakes")
            add("newVocabulary")
            add("nextQuestion")
        }
        putJsonObject("properties") {
            putJsonObject("original") { put("type", "string") }
            putJsonObject("hasMistake") { put("type", "boolean") }
            putJsonObject("corrected") { put("type", "string") }
            putJsonObject("natural") { put("type", "string") }
            putJsonObject("explanation") { put("type", "string") }
            putJsonObject("explanationTamil") {
                putJsonArray("type") {
                    add("string")
                    add("null")
                }
            }
            putJsonObject("mistakes") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    put("additionalProperties", false)
                    putJsonArray("required") {
                        add("category")
                        add("original")
                        add("correction")
                        add("severity")
                        add("explanation")
                    }
                    putJsonObject("properties") {
                        putJsonObject("category") {
                            put("type", "string")
                            putJsonArray("enum") {
                                MistakeCategory.entries.forEach { add(it.name) }
                            }
                        }
                        putJsonObject("original") { put("type", "string") }
                        putJsonObject("correction") { put("type", "string") }
                        putJsonObject("severity") {
                            put("type", "string")
                            putJsonArray("enum") {
                                Severity.entries.forEach { add(it.name) }
                            }
                        }
                        putJsonObject("explanation") { put("type", "string") }
                    }
                }
            }
            putJsonObject("newVocabulary") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    put("additionalProperties", false)
                    putJsonArray("required") {
                        add("word")
                        add("meaning")
                        add("exampleSentence")
                    }
                    putJsonObject("properties") {
                        putJsonObject("word") { put("type", "string") }
                        putJsonObject("meaning") { put("type", "string") }
                        putJsonObject("exampleSentence") { put("type", "string") }
                    }
                }
            }
            putJsonObject("nextQuestion") { put("type", "string") }
        }
    }
}
