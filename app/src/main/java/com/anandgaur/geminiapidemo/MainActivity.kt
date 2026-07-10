package com.anandgaur.geminiapidemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anandgaur.geminiapidemo.ui.theme.GeminiAPIDemoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeminiAPIDemoTheme {
                AppRoot()
            }
        }
    }
}

/**
 * Top-level scaffold: a title bar plus two tabs.
 *   • "Ask"  — free-form chat with streaming (shows Gemini as a chatbot).
 *   • "Quiz" — generates an interactive quiz (shows Gemini doing *structured*
 *              work, not just chatting).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    // Which tab is selected. This is plain UI state, kept with remember.
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Ask", "Quiz")

    Scaffold(
        topBar = { TopAppBar(title = { Text("Gemini Demo") }) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                    )
                }
            }

            when (selectedTab) {
                0 -> AskScreen()
                else -> QuizScreen()
            }
        }
    }
}

/**
 * The "Ask" tab: type a prompt, stream the answer.
 *
 * Note the button/field are NOT disabled while an answer streams — you can ask
 * again at any time. Each new ask cancels the previous stream in the ViewModel,
 * so the input never gets stuck after the first prompt.
 */
@Composable
fun AskScreen(viewModel: MainViewModel = viewModel()) {

    val uiState by viewModel.uiState.collectAsState()

    // "Where the prompt goes": typed here → passed to the ViewModel below.
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Your prompt") },
            placeholder = { Text("Ask Gemini anything…") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        )

        // Enabled purely based on the prompt — never permanently disabled.
        Button(
            onClick = { viewModel.onAskClicked(prompt) },
            enabled = prompt.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Ask Gemini")
        }

        ResponseArea(
            uiState = uiState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

/**
 * The response area for the Ask tab. Renders the current [UiState]; the growing
 * answer is shown as formatted Markdown so **bold**, headings and bullets look
 * clean instead of showing raw symbols.
 */
@Composable
private fun ResponseArea(uiState: UiState, modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()

    Box(modifier = modifier) {
        when (uiState) {
            UiState.Idle -> Text(
                text = "The answer will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            UiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
            )

            is UiState.Streaming -> Column(modifier = Modifier.verticalScroll(scrollState)) {
                MarkdownText(markdown = uiState.text)
            }

            is UiState.Error -> Text(
                text = uiState.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.verticalScroll(scrollState),
            )
        }
    }
}
