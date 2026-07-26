package com.bose.aienglishcoach.domain.model

/**
 * A failed coach turn is an expected state, not an exception: the key can be wrong, the
 * quota can run out, the train can go through a tunnel. The UI shows [userMessage] and
 * keeps the user's sentence so they can retry.
 */
data class CoachError(
    val kind: Kind,
    val detail: String? = null
) {
    enum class Kind { NETWORK, AUTH, RATE_LIMIT, MALFORMED_RESPONSE, UNKNOWN }

    val userMessage: String
        get() = when (kind) {
            Kind.NETWORK -> "Couldn't reach the coach. Check your connection and try again."
            Kind.AUTH -> "Your OpenAI key was rejected. Check OPENAI_API_KEY in local.properties."
            Kind.RATE_LIMIT -> "The coach is rate-limited right now. Wait a moment and retry."
            Kind.MALFORMED_RESPONSE -> "The coach replied in an unexpected format. Please retry."
            Kind.UNKNOWN -> "Something went wrong. Please try again."
        }
}

sealed interface CoachResult<out T> {
    data class Success<out T>(val data: T) : CoachResult<T>
    data class Failure(val error: CoachError) : CoachResult<Nothing>
}

inline fun <T> CoachResult<T>.onSuccess(action: (T) -> Unit): CoachResult<T> = apply {
    if (this is CoachResult.Success) action(data)
}

inline fun <T> CoachResult<T>.onFailure(action: (CoachError) -> Unit): CoachResult<T> = apply {
    if (this is CoachResult.Failure) action(error)
}
