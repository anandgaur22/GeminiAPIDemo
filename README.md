# Gemini API Demo

A minimal, single-screen Android app that calls the **Gemini API** and streams
the answer to the screen token-by-token. Built for a demo:
Kotlin, Jetpack Compose (Material 3), and a small MVVM structure that is easy to
walk through while presenting.

<p align="center"><em>Type a prompt → tap "Ask Gemini" → watch the answer type itself.</em></p>

---

## 1. Get a free API key

1. Go to **https://aistudio.google.com/app/apikey**
2. Sign in with a Google account.
3. Click **Create API key** and copy it.

The free tier is more than enough for a demo.

## 2. Paste the key into `local.properties`

Open `local.properties` in the project root and set:

```properties
GEMINI_API_KEY=YOUR_KEY_HERE
```

`local.properties` is listed in `.gitignore`, so your key never gets committed.
The key is read at build time and exposed to the app through `BuildConfig` — it
is **never hardcoded in Kotlin**.

> If you skip this step the app still runs and shows:
> *"Add your GEMINI_API_KEY to local.properties"* instead of crashing.

## 3. Run the app

1. Open the project in **Android Studio** (latest stable).
1. Open the project in **Android Studio** (latest stable).
2. Let Gradle sync (it downloads the Gemini SDK and Compose libraries).
3. Pick an emulator or a device (Android 7.0 / API 24 or newer).
4. Press **Run ▶**.

Type a prompt, tap **Ask Gemini**, and the response streams in live.

---

## How it works (the demo talking points)

The app is deliberately tiny — four Kotlin files plus the build config.

| File | Role |
|------|------|
| `MainActivity.kt` | The Compose UI: a title bar with two tabs — **Ask** and **Quiz**. |
| `MainViewModel.kt` | Ask-tab state (`StateFlow`), decides what to do on button tap. |
| `GeminiRepository.kt` | The only class that talks to the Gemini SDK (chat **and** quiz). |
| `UiState.kt` | Ask-tab state: `Idle` / `Loading` / `Streaming(text)` / `Error(message)`. |
| `MarkdownText.kt` | Renders Gemini's Markdown (bold, headings, bullets) as real formatting. |
| `QuizModels.kt` / `QuizViewModel.kt` / `QuizScreen.kt` | The Quiz feature (see below). |

### The two tabs

**Ask** — free-form chat with a streaming answer. You can ask again at any time;
each new question cancels the previous stream, so the input never gets stuck.

**Quiz — "it's not just a chatbot"** — type any topic and Gemini returns a
5-question multiple-choice quiz as **structured JSON** (via
`responseMimeType = "application/json"`), which the app parses into real objects
and shows as an interactive, scorable quiz. This is the part that shows students
the API can power app *features*, not only chat. Answer all questions, tap
**Submit**, and correct/incorrect answers are highlighted with your score.

**Where the prompt goes** — it's typed into the `OutlinedTextField` in
`MainActivity` and passed to `viewModel.onAskClicked(prompt)`.

**How the API key is read** — `app/build.gradle.kts` reads `GEMINI_API_KEY`
from `local.properties` and writes it into `BuildConfig.GEMINI_API_KEY`. The
`MainViewModel` reads it from there.

**How the model is called** — `GeminiRepository` creates a
`GenerativeModel("gemini-3.5-flash", apiKey)` and calls
`generateContentStream(prompt)`.

**How streaming updates the UI** — the repository accumulates each streamed
chunk and emits the full answer-so-far. The ViewModel wraps each emission in
`UiState.Streaming(text)`; Compose observes the `StateFlow` and redraws the
response text every time it grows — so the answer appears to type itself.

**State handling** — an empty prompt does nothing (the button is also disabled),
network/API errors become `UiState.Error` with a readable message, and a missing
key shows the setup reminder.

---

## A note on production

This demo ships the API key inside the app for simplicity. **Don't do that in a
real product**  anyone can extract a key bundled in an APK. For production, call
Gemini through a secure proxy such as **Firebase AI Logic**, which keeps the key
on the server side and never exposes it to the client.

---

## Tech stack

- Kotlin + Jetpack Compose (Material 3)
- MVVM: `ViewModel` + `StateFlow` + `GeminiRepository`
- Kotlin Coroutines (for the streaming `Flow`)
- Google AI Gemini SDK: `com.google.ai.client.generativeai:generativeai`
- Model: `gemini-3.5-flash`
- `minSdk 24`, `compileSdk`/`targetSdk` latest stable
