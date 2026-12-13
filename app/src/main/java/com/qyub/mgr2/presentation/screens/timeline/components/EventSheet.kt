package com.qyub.mgr2.presentation.screens.timeline.components

import androidx.compose.runtime.Composable
import com.qyub.mgr2.presentation.components.TaskSheet
import com.qyub.mgr2.presentation.screens.timeline.EventUIState

@Deprecated("Use TaskSheet instead", ReplaceWith("TaskSheet(event, onDismiss, onEdit, onDeleteOccurrence, onDeleteSeries)"))
@Composable
fun EventSheet(
    event: EventUIState,
    onDismiss: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDeleteOccurrence: () -> Unit = {},
    onDeleteSeries: () -> Unit = {},
) {
    TaskSheet(
        event = event,
        onDismiss = onDismiss,
        onEdit = onEdit,
        onDeleteOccurrence = onDeleteOccurrence,
        onDeleteSeries = onDeleteSeries
    )
}
