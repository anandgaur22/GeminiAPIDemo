package com.anandgaur.geminiapidemo

/**
 * The single source of truth for what the screen should show.
 *
 * A sealed interface means the UI only ever has to handle these four cases —
 * the compiler will warn us if we forget one. This is the "State" that the
 * ViewModel exposes and the Composable observes.
 */
sealed interface UiState {

    /** Nothing has happened yet — show the empty response area. */
    data object Idle : UiState

    /** Request sent, but no tokens have arrived yet — show the spinner. */
    data object Loading : UiState

    /**
     * Tokens are arriving. [text] grows as each new chunk streams in, so the
     * answer appears to "type itself" on screen.
     */
    data class Streaming(val text: String) : UiState

    /** Something went wrong — show [message] to the user. */
    data class Error(val message: String) : UiState
}
