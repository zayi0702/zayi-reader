package id.zayi.reader.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.zayi.reader.data.PageColumns

/**
 * One adaptive rule set for phone, e-ink, and tablet.
 *
 * Compact is the phone layout Zen already uses. Nothing in
 * compact changes. Medium starts at 600dp: Y700 portrait,
 * Tab A11+ portrait, and wide e-ink. Expanded starts at
 * 840dp: tablet landscape.
 *
 * E-ink is a theme rule, not a width rule. E-ink keeps its
 * black and white colours, square boxes, 52-56dp targets,
 * no animation, and no momentum at every width. Width only
 * changes how much fits on screen.
 */
enum class WindowClass { COMPACT, MEDIUM, EXPANDED }

fun windowClass(widthDp: Int): WindowClass = when {
    widthDp >= 840 -> WindowClass.EXPANDED
    widthDp >= 600 -> WindowClass.MEDIUM
    else -> WindowClass.COMPACT
}

/** Side padding for page content. Phone keeps 16dp. */
fun pagePaddingDp(widthDp: Int): Int = when (windowClass(widthDp)) {
    WindowClass.COMPACT -> 16
    WindowClass.MEDIUM -> 24
    WindowClass.EXPANDED -> 32
}

/**
 * Home shelf card width. Phone keeps 132dp. Tablet covers
 * grow a little, so a shelf does not look like a phone row
 * lost on a big screen. E-ink keeps the phone card: bigger
 * covers mean more grey area and more ghosting.
 */
fun homeCardWidthDp(widthDp: Int, eink: Boolean): Int = when {
    eink -> 132
    widthDp >= 840 -> 164
    widthDp >= 600 -> 148
    else -> 132
}

/** Library download rows: one column, then two on tablet. */
fun libraryColumnCount(widthDp: Int): Int = when {
    widthDp >= 1180 -> 3
    widthDp >= 700 -> 2
    else -> 1
}

/** Detail cover width. Phone keeps 132dp. */
fun detailCoverWidthDp(widthDp: Int): Int = when (windowClass(widthDp)) {
    WindowClass.COMPACT -> 132
    WindowClass.MEDIUM -> 180
    WindowClass.EXPANDED -> 220
}

/**
 * Reading columns that will really show.
 *
 * AUTO means two pages only on a wide landscape screen.
 * Tablet portrait stays one page. ONE stays one page.
 * TWO needs 700dp; below that two pages would be too
 * narrow to read, so it falls back to one page.
 */
fun effectiveColumns(
    setting: PageColumns, widthDp: Int, heightDp: Int,
): Int = when (setting) {
    PageColumns.ONE -> 1
    PageColumns.TWO -> if (widthDp >= 700) 2 else 1
    PageColumns.AUTO ->
        if (widthDp >= 900 && widthDp > heightDp) 2 else 1
}

/**
 * Reader page width cap in dp. 0 means no cap.
 *
 * One column on a wide tablet makes lines too long to
 * track. Cap the page at 760dp and centre it. Two columns
 * use the full width. Phone and Bigme widths are under the
 * cap, so they do not change.
 */
fun readerPageMaxWidthDp(
    setting: PageColumns, widthDp: Int, heightDp: Int,
): Int =
    if (effectiveColumns(setting, widthDp, heightDp) == 2) 0
    else 760

/** Chapter drawer width. Phone keeps 320dp. */
fun chapterDrawerWidthDp(widthDp: Int): Int = when {
    widthDp >= 840 -> 400
    widthDp >= 600 -> 360
    else -> 320
}

/** Reader sheet width cap. Sheets stop stretching on tablet. */
fun readerSheetMaxWidthDp(widthDp: Int): Int = when {
    widthDp >= 840 -> 720
    widthDp >= 600 -> 640
    else -> 0
}

/**
 * Centre content at a max width. Compact screens pass
 * through at full width, so phone layout is unchanged.
 */
@Composable
fun CenteredContent(
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val cap = if (maxWidth.value <= 0f) this.maxWidth else maxWidth
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = cap).fillMaxWidth()) {
                content()
            }
        }
    }
}
