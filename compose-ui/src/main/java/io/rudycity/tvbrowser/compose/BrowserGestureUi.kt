package io.rudycity.tvbrowser.compose

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.rudycity.tvbrowser.BrowserGesturePolicy

/** Horizontal drag reveals an action. It never commits Close/Delete. */
@Composable
internal fun GestureActionRow(
    itemKey: Any,
    actionLabel: String,
    message: String,
    onConfirm: () -> Unit,
    content: @Composable (() -> Unit) -> Unit
) {
    var revealed by remember(itemKey) { mutableStateOf(false) }
    var confirming by remember(itemKey) { mutableStateOf(false) }
    val requestConfirm: () -> Unit = { confirming = true }
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().browserOwnedSwipe(BrowserGesturePolicy.Mode.REVEAL, itemKey) {
                revealed = true
            }
        ) { content(requestConfirm) }
        if (revealed) {
            TextButton(
                onClick = requestConfirm,
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
            ) { Text(actionLabel, color = RudyTheme.palette.danger) }
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(actionLabel) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    if (confirming) {
                        confirming = false
                        revealed = false
                        onConfirm()
                    }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(actionLabel) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.rui_gesture_cancel))
                }
            }
        )
    }
}

/** Header-only downward drag; no global dialog pointer interception. */
@Composable
internal fun Modifier.dismissOnHeaderSwipe(enabled: Boolean, onDismiss: () -> Unit): Modifier {
    return if (enabled) browserOwnedSwipe(BrowserGesturePolicy.Mode.DISMISS, Unit, onDismiss)
    else this
}

/** Direction locks only after touch slop. A competing gesture or second pointer cancels. */
@Composable
private fun Modifier.browserOwnedSwipe(
    mode: BrowserGesturePolicy.Mode,
    itemKey: Any,
    onCommit: () -> Unit
): Modifier {
    val currentCommit by rememberUpdatedState(onCommit)
    return pointerInput(mode, itemKey) {
        val threshold = BrowserGesturePolicy.THRESHOLD_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Touch) return@awaitEachGesture
            var claimed = false
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } > 1) return@awaitEachGesture
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (change.isConsumed) return@awaitEachGesture
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!change.pressed) {
                    if (claimed) {
                        change.consume()
                        if (BrowserGesturePolicy.matches(mode, dx, dy, threshold)) currentCommit()
                    }
                    return@awaitEachGesture
                }
                if (!claimed && maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) >= viewConfiguration.touchSlop) {
                    if (!BrowserGesturePolicy.matches(mode, dx, dy, viewConfiguration.touchSlop))
                        return@awaitEachGesture
                    claimed = true
                }
                if (claimed) change.consume()
            }
        }
    }
}
