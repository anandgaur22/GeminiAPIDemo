package com.anandgaur.geminiapidemo

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import org.json.JSONArray

/**
 * The Repository is the ONLY place that talks to the Gemini SDK.
 *
 * Keeping this separate from the ViewModel (the "Repository" in MVVM) means the
 * rest of the app never needs to know how the network call works — it just asks
 * for text. This makes the code easy to test and easy to explain.
 */
class GeminiRepository(apiKey: String) {

    // The model is created once and reused for every request.
    // "gemini-3.5-flash" is a fast, low-cost model — great for a live demo.
    // (The older "gemini-2.5-flash" is being retired and is no longer available
    //  to new API keys, so we use the current Flash model here.)
    private val model = GenerativeModel(
        modelName = "gemini-3.5-flash",
        apiKey = apiKey,
    )

    // A SECOND model configured for the Quiz feature. Setting
    // responseMimeType = "application/json" tells Gemini to reply with pure
    // JSON (no chatty text, no ``` fences) — this is how we get *structured*
    // output we can parse into real quiz objects, instead of a chat message.
    private val quizModel = GenerativeModel(
        modelName = "gemini-3.5-flash",
        apiKey = apiKey,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
        },
    )

    /**
     * Sends [prompt] to Gemini and returns a **stream** of partial answers.
     *
     * `generateContentStream` gives us a Flow that emits chunks as the model
     * generates them. We accumulate those chunks into a growing string so the
     * caller always receives the full answer-so-far. Emitting the running total
     * (instead of just the latest chunk) is what makes the text appear to type
     * itself on screen.
     */
    fun generateStream(prompt: String): Flow<String> {
        val builder = StringBuilder()
        return model.generateContentStream(prompt)
            .map { chunk ->
                // chunk.text is the newest piece of the answer (may be null).
                builder.append(chunk.text.orEmpty())
                builder.toString()   // emit the full answer accumulated so far
            }
            // Gemini can return a transient "503 / high demand" error. Instead of
            // failing the whole request, retry a few times with a short, growing
            // delay (simple backoff). This keeps a live demo from breaking on a
            // momentary server hiccup.
            .retryWhen { cause, attempt ->
                val shouldRetry = attempt < MAX_RETRIES && cause.isTransient()
                if (shouldRetry) {
                    builder.clear()                       // restart the answer
                    delay(BASE_RETRY_DELAY_MS * (attempt + 1))
                }
                shouldRetry
            }
    }

    /**
     * Asks Gemini to create a multiple-choice quiz about [topic] and returns it
     * as a list of [QuizQuestion] objects the UI can render interactively.
     *
     * This is the "not just a chatbot" part: instead of free text, we request a
     * strict JSON shape and parse it into typed objects. `generateContent` (no
     * "stream") is used because we want the whole quiz at once.
     */
    suspend fun generateQuiz(topic: String): List<QuizQuestion> {
        val prompt = """
            Create a $QUIZ_SIZE-question multiple-choice quiz about "$topic".
            Rules:
            - Each question has exactly 4 options.
            - Exactly one option is correct.
            - "correctIndex" is the 0-based index of the correct option.
            Return ONLY a JSON array in this exact shape:
            [
              {"question":"...","options":["A","B","C","D"],"correctIndex":0}
            ]
        """.trimIndent()

        val response = quizModel.generateContent(prompt)
        val json = response.text.orEmpty()
        return parseQuiz(json)
    }

    /** Turns the model's JSON text into a list of [QuizQuestion]. */
    private fun parseQuiz(json: String): List<QuizQuestion> {
        val array = JSONArray(json)
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            val optionsJson = obj.getJSONArray("options")
            val options = (0 until optionsJson.length()).map { optionsJson.getString(it) }
            QuizQuestion(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.getInt("correctIndex"),
            )
        }
    }

    private companion object {
        const val MAX_RETRIES = 3L
        const val BASE_RETRY_DELAY_MS = 800L
        const val QUIZ_SIZE = 5
    }
}

/**
 * True if [this] error looks temporary and worth retrying.
 *
 * The deprecated SDK can't fully parse Google's error responses, so a real 503
 * often reaches us as a serialization error ("MissingField"/"serial name")
 * rather than a clean status. We match on both so transient overload is caught.
 */
private fun Throwable.isTransient(): Boolean {
    val text = (message.orEmpty() + " " + (cause?.message ?: "")).lowercase()
    return listOf(
        "503", "500", "unavailable", "high demand", "overloaded",
        "internal error", "missingfield", "serial name", "timeout",
    ).any { it in text }
}
