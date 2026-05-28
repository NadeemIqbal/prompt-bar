package io.github.nadeemiqbal.promptbar.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.nadeemiqbal.promptbar.AttachmentPreview
import io.github.nadeemiqbal.promptbar.MentionProvider
import io.github.nadeemiqbal.promptbar.PromptAttachment
import io.github.nadeemiqbal.promptbar.PromptBar
import io.github.nadeemiqbal.promptbar.PromptBarDefaults
import io.github.nadeemiqbal.promptbar.PromptBarState
import io.github.nadeemiqbal.promptbar.PromptTemplate
import io.github.nadeemiqbal.promptbar.SlashCommand
import io.github.nadeemiqbal.voicemessage.VoiceRecorderInput
import io.github.nadeemiqbal.voicemessage.audio.VoiceAudio
import io.github.nadeemiqbal.voicemessage.audio.rememberAudioBoundVoiceRecorderState
import kotlin.random.Random

/**
 * Drop-in replacement for [PromptBar] that wires the platform mic (via `voice-message-audio`)
 * into a hold-to-record voice button. Completed recordings appear as `AttachmentPreview.Voice`
 * attachment chips on the prompt-bar above the text field; the raw [VoiceAudio] bytes are
 * accessible by attachment id via [voiceStore].
 *
 * Layout: a vertical stack with the original [PromptBar] on top and a [VoiceRecorderInput]
 * strip below. The voice strip stays visible at all times so users always know voice input is
 * available. Long-press the mic to record, slide up to lock, slide left to cancel.
 *
 * Send flow: the consumer's [onSend] callback iterates `state.attachments`, picks the ones
 * whose preview is [AttachmentPreview.Voice], and calls [VoiceAttachmentStore.take] to get the
 * audio bytes ready for upload. The voice store is composition-scoped: it survives recomposition
 * and is cleared when the composition leaves.
 *
 * Parameters mirror [PromptBar] one-for-one, minus `onVoiceTap` (replaced by the always-visible
 * voice strip). Anything not enumerated here is forwarded through unchanged.
 *
 * @param onVoiceCaptured optional hook fired after the recording is added to [state] and the
 *   bytes are placed in [voiceStore]. Use it to plumb side effects like analytics or playback
 *   priming.
 */
@Composable
fun PromptBarWithVoice(
    state: PromptBarState,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    voiceStore: VoiceAttachmentStore = rememberVoiceAttachmentStore(),
    onStop: (() -> Unit)? = null,
    onVoiceCaptured: ((PromptAttachment, VoiceAudio) -> Unit)? = null,
    placeholder: String = PromptBarDefaults.DefaultPlaceholder,
    slashCommands: List<SlashCommand> = emptyList(),
    mentionProvider: MentionProvider = MentionProvider.Empty,
    templates: List<PromptTemplate> = emptyList(),
    showCounter: Boolean = true,
    modelSelector: (@Composable () -> Unit)? = null,
    customAttachmentPreview: ((PromptAttachment) -> (@Composable () -> Unit)?)? = null,
) {
    // Monotonic id source for voice attachments. A simple counter plus a random suffix keeps
    // ids unique across the composition without dragging in kotlinx.uuid.
    var counter by remember { mutableStateOf(0) }

    val recorderState = rememberAudioBoundVoiceRecorderState(
        onSend = { audio, samples ->
            counter += 1
            val id = "voice-$counter-${Random.nextInt(1_000_000)}"
            val attachment = PromptAttachment(
                id = id,
                displayName = formatVoiceDisplayName(audio.duration.inWholeSeconds),
                preview = AttachmentPreview.Voice(
                    durationSeconds = audio.duration.inWholeSeconds.toInt(),
                    samples = samples,
                ),
                sizeLabel = formatBytesLabel(audio.bytes.size),
            )
            // The store holds bytes; the PromptBarState holds chip metadata. Add to both before
            // firing the consumer callback so observers see a consistent state.
            voiceStore.put(id, audio)
            state.addAttachment(attachment)
            onVoiceCaptured?.invoke(attachment, audio)
        },
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PromptBar(
            state = state,
            onSend = onSend,
            onStop = onStop,
            placeholder = placeholder,
            slashCommands = slashCommands,
            mentionProvider = mentionProvider,
            templates = templates,
            showCounter = showCounter,
            modelSelector = modelSelector,
            customAttachmentPreview = customAttachmentPreview,
            // onVoiceTap intentionally null: the VoiceRecorderInput below is the voice control.
        )
        VoiceRecorderInput(state = recorderState)
    }
}

private fun formatVoiceDisplayName(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    val minutes = seconds / 60
    val secs = (seconds % 60).toString().padStart(2, '0')
    return "Voice $minutes:$secs"
}

private fun formatBytesLabel(bytes: Int): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> "${bytes / (1024 * 1024)} MB"
}
