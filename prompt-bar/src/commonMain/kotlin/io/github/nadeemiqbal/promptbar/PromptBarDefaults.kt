package io.github.nadeemiqbal.promptbar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Default visual tuning for [PromptBar] and its sub-components. */
object PromptBarDefaults {

    /** Default surface shape for the composer card. */
    val shape: Shape get() = RoundedCornerShape(24.dp)

    /** Default chip shape for slash/mention/template chips and attachment chips. */
    val chipShape: Shape get() = RoundedCornerShape(16.dp)

    /** Default horizontal/vertical padding inside the composer card. */
    val contentPadding: Dp = 12.dp

    /** Default min-height of the textfield row (auto-grows up to a few lines). */
    val minRowHeight: Dp = 48.dp

    /** Default max rows the textfield grows to before scrolling. */
    const val DefaultMaxRows: Int = 6

    /** Default placeholder text. */
    const val DefaultPlaceholder: String = "Send a message…"

    @Composable
    @ReadOnlyComposable
    fun container(): Color = MaterialTheme.colorScheme.surface

    @Composable
    @ReadOnlyComposable
    fun outline(): Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
}
