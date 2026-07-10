package com.anandgaur.geminiapidemo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * The ViewModel holds the screen's state and the logic that changes it.
 *
 * It survives configuration changes (like rotating the phone) and exposes a
 * single [StateFlow] of [UiState] that the UI observes. The UI never calls the
 * network directly — it just calls [onAskClicked] and renders whatever state
 * comes back.
 */
class MainViewModel : ViewModel() {

    // The API key is baked in at build time from local.properties (see
    // app/build.gradle.kts). We read it here from the generated BuildConfig.
    private val apiKey: String = BuildConfig.GEMINI_API_KEY

    // Only build the repository if we actually have a key. If it's blank we keep
    // this null and show a friendly setup message instead of crashing.
    private val repository: GeminiRepository? =
        if (apiKey.isNotBlank()) GeminiRepository(apiKey) else null

    // Private mutable state that only the ViewModel can change...
    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    // ...and a public read-only view of it for the UI to collect.
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // Handle to the current streaming coroutine. We keep it so that a NEW ask
    // can cancel the previous one — this is what lets the user ask again and
    // again without the input ever getting stuck.
    private var streamJob: Job? = null

    /**
     * Called when the user taps "Ask Gemini".
     *
     * @param prompt the text typed by the user.
     */
    fun onAskClicked(prompt: String) {
        // 1) Empty prompt → do nothing (the button is also disabled in this case).
        if (prompt.isBlank()) return

        // 2) Missing API key → show a clear setup message and stop.
        val repo = repository
        if (repo == null) {
            _uiState.value =
                UiState.Error("Add your GEMINI_API_KEY to local.properties")
            return
        }

        // 3) Cancel any answer that is still streaming, then show the spinner.
        //    Without this cancel, a previous request could keep updating the
        //    screen after we start a new one.
        streamJob?.cancel()
        _uiState.value = UiState.Loading

        // 4) Launch a coroutine tied to the ViewModel's lifecycle. It is
        //    automatically cancelled if the ViewModel is cleared.
        streamJob = viewModelScope.launch {
            repo.generateStream(prompt)
                // Any network/API error is turned into a friendly Error state.
                // (We never show the raw exception — see friendlyError below.)
                .catch { e ->
                    _uiState.value = UiState.Error(friendlyError(e))
                }
                // Each emission is the full answer-so-far → update Streaming state,
                // which redraws the response area token-by-token.
                .collect { partialAnswer ->
                    _uiState.value = UiState.Streaming(partialAnswer)
                }
        }
    }

    /**
     * Turns a raw exception into a short, human-readable message.
     *
     * The deprecated SDK sometimes surfaces server errors as confusing
     * serialization exceptions, so we translate the common cases into plain
     * language instead of dumping a stack trace on screen.
     */
    private fun friendlyError(e: Throwable): String {
        val text = e.message.orEmpty().lowercase()
        return when {
            "api key" in text || "api_key" in text || "permission" in text ->
                "Invalid API key. Check GEMINI_API_KEY in local.properties."

            "quota" in text || "rate" in text || "resource_exhausted" in text ->
                "Rate limit reached. Wait a moment and try again."

            "503" in text || "unavailable" in text || "high demand" in text ||
                "overloaded" in text || "missingfield" in text || "serial name" in text ->
                "Gemini is busy right now. Please try again in a moment."

            "unable to resolve host" in text || "network" in text || "timeout" in text ->
                "Network error. Check your connection and try again."

            else -> "Something went wrong. Please try again."
        }
    }
}
