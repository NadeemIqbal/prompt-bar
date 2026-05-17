package io.github.nadeemiqbal.promptbar.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.promptbar.AttachmentPreview
import io.github.nadeemiqbal.promptbar.Mention
import io.github.nadeemiqbal.promptbar.MentionProvider
import io.github.nadeemiqbal.promptbar.ModelOption
import io.github.nadeemiqbal.promptbar.PromptAttachment
import io.github.nadeemiqbal.promptbar.PromptBar
import io.github.nadeemiqbal.promptbar.PromptBarDefaults
import io.github.nadeemiqbal.promptbar.PromptTemplate
import io.github.nadeemiqbal.promptbar.SlashCommand
import io.github.nadeemiqbal.promptbar.rememberPromptBarState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Sample app that demos PromptBar talking to a fake assistant — slash, mentions, attachments. */
@Composable
fun SampleApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ChatScreen()
        }
    }
}

private data class FakeMessage(val id: Int, val role: String, val text: String)

@Composable
private fun ChatScreen() {
    val state = rememberPromptBarState()
    val scope = rememberCoroutineScope()
    val messages = remember {
        mutableStateListOf(
            FakeMessage(1, "assistant", "Hi! I'm a fake AI. Try `/`, `@`, or paste a few emails to see attachment chips."),
        )
    }
    var nextId by remember { mutableStateOf(2) }
    val listState = rememberLazyListState()

    val slashCommands = remember {
        listOf(
            SlashCommand("clear", "Clear the conversation") { messages.clear(); messages.add(FakeMessage(0, "assistant", "Cleared.")) },
            SlashCommand("help", "Show available commands"),
            SlashCommand("imagine", "Generate an image", hotkey = "Cmd+I"),
            SlashCommand("code", "Switch to coding mode", hotkey = "Cmd+K"),
        )
    }

    val mentionProvider = remember {
        MentionProvider.fromList(
            listOf(
                Mention("file-readme", "README.md", subtitle = "Project root", category = "File"),
                Mention("file-main", "Main.kt", subtitle = "src/main/kotlin", category = "File"),
                Mention("person-nadeem", "Nadeem Iqbal", subtitle = "owner@example.com", category = "Person"),
                Mention("person-sara", "Sara", subtitle = "sara@example.com", category = "Person"),
            ),
        )
    }

    val templates = remember {
        listOf(
            PromptTemplate("Summarize", "Please summarize the conversation so far."),
            PromptTemplate("Explain code", "Explain what the following code does:\n\n```kotlin\n\n```"),
            PromptTemplate("Fix bug", "I have a bug in the following code — can you spot it?\n\n"),
        )
    }

    val models = remember {
        listOf(
            ModelOption("haiku", "Haiku 4.5", "Fast, cheap"),
            ModelOption("sonnet", "Sonnet 4.6", "Balanced"),
            ModelOption("opus", "Opus 4.7", "Smartest, slowest"),
        )
    }
    if (state.selectedModel == null) {
        LaunchedEffect(Unit) { state.selectModel(models.first()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("PromptBar — Compose Multiplatform", style = MaterialTheme.typography.titleMedium)
            Text(
                "AI chat composer with slash, mentions, attachments, send/stop",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(msg)
            }
        }

        Box(modifier = Modifier.padding(12.dp)) {
            PromptBar(
                state = state,
                onSend = {
                    if (state.text.isNotBlank() || state.attachments.isNotEmpty()) {
                        val id = nextId++
                        val userText = buildString {
                            append(state.text.trim())
                            if (state.attachments.isNotEmpty()) {
                                append("\n[${state.attachments.size} attachment(s): ")
                                append(state.attachments.joinToString(", ") { it.displayName })
                                append("]")
                            }
                        }
                        messages.add(FakeMessage(id, "user", userText))
                        state.reset()
                        scope.launch { listState.animateScrollToItem(messages.size - 1) }

                        // Fake assistant reply with the streaming state machine.
                        scope.launch {
                            state.markStreaming()
                            delay(800)
                            val reply = "Got it. (This is a fake reply; in a real app you'd wire PromptBar to your LLM SDK.)"
                            val rid = nextId++
                            messages.add(FakeMessage(rid, "assistant", reply))
                            listState.animateScrollToItem(messages.size - 1)
                            delay(400)
                            state.markReady()
                        }
                    }
                },
                onStop = {
                    // Simulate stopping a streaming response — flip back to ready immediately.
                    state.markReady()
                    messages.add(FakeMessage(nextId++, "assistant", "(stopped)"))
                },
                onVoiceTap = {
                    // Pretend a mic recording started — drop a placeholder attachment chip.
                    state.addAttachment(
                        PromptAttachment(
                            id = "voice-${nextId++}",
                            displayName = "Voice note",
                            preview = AttachmentPreview.File("wav"),
                            sizeLabel = "12s",
                        ),
                    )
                },
                slashCommands = slashCommands,
                mentionProvider = mentionProvider,
                templates = templates,
                modelSelector = {
                    TextButton(onClick = {
                        // Cycle through models on tap.
                        val cur = state.selectedModel ?: models.first()
                        val idx = models.indexOfFirst { it.id == cur.id }
                        state.selectModel(models[(idx + 1) % models.size])
                    }) {
                        Text(
                            state.selectedModel?.name ?: "Pick a model",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                },
            )
        }

        Text(
            "Try: type `/cl` for slash commands · `@al` for mentions · paste a comma-separated list · tap the mic to add an attachment chip.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ChatBubble(msg: FakeMessage) {
    val isAssistant = msg.role == "assistant"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isAssistant) Arrangement.Start else Arrangement.End,
    ) {
        Surface(
            modifier = Modifier
                .clip(if (isAssistant) RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp) else RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp)),
            color = if (isAssistant) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
            shape = PromptBarDefaults.chipShape,
        ) {
            Text(
                msg.text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isAssistant) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
