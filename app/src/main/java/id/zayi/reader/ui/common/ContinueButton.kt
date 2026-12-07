package id.zayi.reader.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * exact place left off, like Moon+. The root places it over
 * the screens and the bottom bar. This only draws it.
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
    val shape = if (eink) RoundedCornerShape(0.dp) else CircleShape
    val label = if (bookTitle.isNullOrBlank()) {
        "Continue reading"
    } else {
        "Continue reading $bookTitle"
    }
    Box(
        modifier
            .size(if (eink) 64.dp else 56.dp)
            .shadow(
                elevation = if (eink) 0.dp else 6.dp,
                shape = shape,
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary, shape)
            .border(
                width = if (eink) 2.dp else 1.dp,
                color = if (eink) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = shape,
            )
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                // No ripple wash on e-ink. It ghosts.
                indication = if (eink) null
                    else LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(if (eink) 30.dp else 26.dp),
        )
    }
}
