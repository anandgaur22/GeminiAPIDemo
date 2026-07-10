package com.anandgaur.geminiapidemo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The "Quiz" tab.
 *
 * This is the "it's not just a chatbot" demo: the user types a topic, Gemini
 * returns a structured multiple-choice quiz (as JSON), and the app turns it into
 * a real, interactive, scorable quiz.
 */
@Composable
fun QuizScreen(viewModel: QuizViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        when (val state = uiState) {
            QuizUiState.Idle -> TopicInput(
                onGenerate = viewModel::onGenerateClicked,
            )

            QuizUiState.Loading -> Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator()
                Text("Building your quiz…", style = MaterialTheme.typography.bodyMedium)
            }

            is QuizUiState.Ready -> QuizContent(
                state = state,
                onSelect = viewModel::onOptionSelected,
                onSubmit = viewModel::onSubmitClicked,
                onReset = viewModel::reset,
            )

            is QuizUiState.Error -> ErrorContent(
                message = state.message,
                onRetry = viewModel::reset,
            )
        }
    }
}

/** Topic entry: pick a subject, then generate. */
@Composable
private fun TopicInput(onGenerate: (String) -> Unit) {
    var topic by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Generate a quiz on any topic",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "Gemini will write 5 multiple-choice questions. " +
                "Answer them, then submit to see your score.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Topic") },
            placeholder = { Text("e.g. Kotlin basics, Solar System, World capitals") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onGenerate(topic) },
            enabled = topic.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Generate Quiz")
        }
    }
}

/** The playable quiz: questions, options, submit, and (after submit) the score. */
@Composable
private fun QuizContent(
    state: QuizUiState.Ready,
    onSelect: (question: Int, option: Int) -> Unit,
    onSubmit: () -> Unit,
    onReset: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Score banner appears only after the user submits.
        if (state.submitted) {
            item {
                Text(
                    text = "Score: ${state.score} / ${state.questions.size}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        itemsIndexed(state.questions) { qIndex, question ->
            QuestionCard(
                number = qIndex + 1,
                question = question,
                selectedOption = state.selected[qIndex],
                submitted = state.submitted,
                onSelect = { optionIndex -> onSelect(qIndex, optionIndex) },
            )
        }

        item {
            if (state.submitted) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("New Quiz")
                }
            } else {
                Button(
                    onClick = onSubmit,
                    enabled = state.allAnswered,   // must answer all first
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.allAnswered) "Submit" else "Answer all questions to submit")
                }
            }
        }
    }
}

/** One question with its four selectable options. */
@Composable
private fun QuestionCard(
    number: Int,
    question: QuizQuestion,
    selectedOption: Int?,
    submitted: Boolean,
    onSelect: (Int) -> Unit,
) {
    Card(elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Q$number. ${question.question}",
                style = MaterialTheme.typography.titleMedium,
            )

            question.options.forEachIndexed { optionIndex, option ->
                OptionRow(
                    text = option,
                    selected = selectedOption == optionIndex,
                    // After submitting, highlight the correct answer (and a wrong pick).
                    isCorrect = submitted && optionIndex == question.correctIndex,
                    isWrongPick = submitted && selectedOption == optionIndex &&
                        optionIndex != question.correctIndex,
                    enabled = !submitted,
                    onClick = { onSelect(optionIndex) },
                )
            }
        }
    }
}

/** A single answer choice — a radio button plus its text, with result colors. */
@Composable
private fun OptionRow(
    text: String,
    selected: Boolean,
    isCorrect: Boolean,
    isWrongPick: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    // Colors only kick in after submit: green = correct, red = wrong choice.
    val color = when {
        isCorrect -> MaterialTheme.colorScheme.primary
        isWrongPick -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
        )
        Text(text = text, color = color)
    }
}

/** Shown if generating the quiz failed. */
@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
        Button(onClick = onRetry) { Text("Try Again") }
    }
}
