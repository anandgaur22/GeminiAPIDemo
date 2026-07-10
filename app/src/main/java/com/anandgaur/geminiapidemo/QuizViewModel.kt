package com.anandgaur.geminiapidemo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives the Quiz screen: ask Gemini for a quiz, track the user's answers, and
 * reveal the score. Same MVVM idea as [MainViewModel] but for a different task —
 * which is exactly the point of the demo: one API, many kinds of features.
 */
class QuizViewModel : ViewModel() {

    private val apiKey: String = BuildConfig.GEMINI_API_KEY

    private val repository: GeminiRepository? =
        if (apiKey.isNotBlank()) GeminiRepository(apiKey) else null

    private val _uiState = MutableStateFlow<QuizUiState>(QuizUiState.Idle)
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    /** Called when the user taps "Generate Quiz". */
    fun onGenerateClicked(topic: String) {
        if (topic.isBlank()) return

        val repo = repository
        if (repo == null) {
            _uiState.value =
                QuizUiState.Error("Add your GEMINI_API_KEY to local.properties")
            return
        }

        _uiState.value = QuizUiState.Loading
        viewModelScope.launch {
            try {
                val questions = repo.generateQuiz(topic)
                if (questions.isEmpty()) {
                    _uiState.value = QuizUiState.Error("Couldn't build a quiz. Try another topic.")
                } else {
                    _uiState.value = QuizUiState.Ready(questions)
                }
            } catch (e: Exception) {
                _uiState.value =
                    QuizUiState.Error("Couldn't build the quiz. Please try again.")
            }
        }
    }

    /** Records the user's choice for one question (ignored after submit). */
    fun onOptionSelected(questionIndex: Int, optionIndex: Int) {
        val current = _uiState.value
        if (current is QuizUiState.Ready && !current.submitted) {
            _uiState.value = current.copy(
                selected = current.selected + (questionIndex to optionIndex),
            )
        }
    }

    /** Locks the answers and reveals the score + correct answers. */
    fun onSubmitClicked() {
        val current = _uiState.value
        if (current is QuizUiState.Ready && current.allAnswered) {
            _uiState.value = current.copy(submitted = true)
        }
    }

    /** Back to the topic input to make another quiz. */
    fun reset() {
        _uiState.value = QuizUiState.Idle
    }
}
