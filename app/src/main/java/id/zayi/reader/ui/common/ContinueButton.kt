package id.zayi.reader.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.zayi.reader.ui.LocalEink

/**
 * When the floating continue button shows: the setting is on,
 * the reader is signed in, a book was read before, and the
 * reader itself is not open. It hides in the reader, where
 * it would only cover the page.
 */
fun continueButtonVisible(
    enabled: Boolean,
    loggedIn: Boolean,
    inReader: Boolean,
    hasLatestBook: Boolean,
): Boolean = enabled && loggedIn && !inReader && hasLatestBook

/**
 * The floating continue button, bottom right on every screen
 * but the reader. One tap reopens the book read last at the
 * exact place left off, like Moon+. A labelled pill, not an
 * icon-only FAB: the word says what it does, and it no longer
 * reads as a generic Material button covering book titles.
 * The root places it over the screens and the bottom bar.
 * This only draws it.
 *
 * E-ink safe: square, black on white with a hard border, no
 * shadow, no ripple, no animation. A larger target too.
 */
@Composable
fun ContinueFloatingButton(
    bookTitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eink = LocalEink.current
    val shape = if (eink) RoundedCornerShape(0.dp)
        else RoundedCornerShape(28.dp)
    val label = if (bookTitle.isNullOrBlank()) {
        "Continue reading"
    } else {
        "Continue reading $bookTitle"
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !eink && !rememberReducedMotion()) {
            0.97f
        } else 1f,
        animationSpec = tween(120), label = "continueScale",
    )
    Row(
        modifier
            .scale(scale)
            .heightIn(min = if (eink) 60.dp else 56.dp)
            .shadow(
                elevation = if (eink || pressed) 0.dp else 8.dp,
                shape = shape,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary, shape)
            .border(
                width = if (eink) 2.dp else 1.dp,
                color = if (eink) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.primary
                },
                shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = if (eink) null
                    else ripple(
                        color = MaterialTheme.colorScheme.onPrimary),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(if (eink) 26.dp else 22.dp),
        )
        Text(
            "Continue",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
    }
}
