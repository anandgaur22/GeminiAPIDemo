package com.anandgaur.geminiapidemo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/**
 * A tiny Markdown renderer for the Gemini answer.
 *
 * Gemini replies in Markdown (e.g. **bold**, headings, bullet points). If we
 * show that text as-is, the raw symbols like `**` appear on screen. This
 * Composable turns the common Markdown pieces into real formatting so the
 * answer looks clean — with NO extra library, to keep the demo simple.
 *
 * Supported (the parts Gemini uses most):
 *   • # / ## / ###  headings
 *   • - or *        bullet lists
 *   • 1.            numbered lists
 *   • **bold**, *italic*, `code`  inline styles
 */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        // Work line-by-line: block styling (headings, bullets) is decided per
        // line, and inline styling (**bold** etc.) is applied inside each line.
        markdown.split("\n").forEach { rawLine ->
            val line = rawLine.trim()
            when {
                // Blank line → a little vertical breathing room between paragraphs.
                line.isEmpty() ->
                    Spacer(Modifier.height(8.dp))

                // Headings: # Title / ## Title / ### Title
                line.startsWith("### ") -> Text(
                    text = parseInline(line.removePrefix("### ")),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                line.startsWith("## ") -> Text(
                    text = parseInline(line.removePrefix("## ")),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                line.startsWith("# ") -> Text(
                    text = parseInline(line.removePrefix("# ")),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                // Bullet points: "- item" or "* item"
                line.startsWith("- ") || line.startsWith("* ") ->
                    BulletRow(bullet = "•", content = line.drop(2))

                // Numbered points: "1. item", "2. item", ...
                NUMBERED.containsMatchIn(line) -> {
                    val number = NUMBERED.find(line)!!.value        // e.g. "1. "
                    BulletRow(bullet = number.trim(), content = line.removePrefix(number))
                }

                // Anything else is a normal paragraph line.
                else -> Text(
                    text = parseInline(line),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** One list row: a marker on the left, the (inline-styled) text on the right. */
@Composable
private fun BulletRow(bullet: String, content: String) {
    Row {
        Text(
            text = "$bullet  ",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = parseInline(content),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

// Matches a list number at the start of a line, e.g. "1. " or "12. ".
private val NUMBERED = Regex("^\\d+\\.\\s")

/**
 * Converts the inline Markdown in one line into a styled [AnnotatedString].
 * Scans left to right and applies bold (`**`), italic (`*`), and code (`` ` ``).
 */
private fun parseInline(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            // **bold** — check the two-char marker before the single "*".
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end == -1) {                // no closing marker: print the rest as-is
                    append(text.substring(i)); i = text.length
                } else {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                }
            }

            // `code`
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end == -1) {
                    append(text.substring(i)); i = text.length
                } else {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                }
            }

            // *italic*
            text[i] == '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end == -1) {
                    append(text.substring(i)); i = text.length
                } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                }
            }

            // Plain character.
            else -> {
                append(text[i]); i++
            }
        }
    }
}
