package com.qyub.mgr2.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.domain.model.Task
import com.qyub.mgr2.presentation.screens.tasks.components.DatePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.DeleteOptionDialog
import com.qyub.mgr2.presentation.screens.tasks.components.MonthDatePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.TimePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.WeekdaySelection
import com.qyub.mgr2.presentation.screens.tasks.components.YearDatePickerDialog
import com.qyub.mgr2.presentation.screens.timeline.EventUIState
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheet(
    task: Task,
    eventUIState: EventUIState? = null,
    onDismiss: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDeleteOccurrence: () -> Unit = onDelete,
    onDeleteSeries: () -> Unit = onDelete,
    onConvertTask: (Task.Scheduled) -> Unit = {}
) {
    val modalBottomSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    var showDeleteOptionDialog by remember { mutableStateOf(false) }
    var showScheduleModalDialog by remember { mutableStateOf(false) }

    val isScheduled = task is Task.Scheduled
    val scheduledTask = task as? Task.Scheduled
    val unscheduledTask = task as? Task.Unscheduled

    val isRepeating = scheduledTask?.let {
        it.occurrence !is Occurrence.FixedDate || it.exceptionInfo != null
    } ?: false

    ModalBottomSheet(
        sheetState = modalBottomSheetState,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .heightIn(min = 350.dp, max = 650.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Action Bar (Close, Title/Type, Edit, Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }

                    IconButton(
                        onClick = {
                            if (isRepeating) {
                                showDeleteOptionDialog = true
                            } else {
                                onDeleteOccurrence()
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Task Header (Title, Type Tag, Color Pill)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(task.color))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )

                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Task Badge (Scheduled vs Unscheduled)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isScheduled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isScheduled) Icons.Default.Event else Icons.Default.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (isScheduled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (isScheduled) "Scheduled Event" else "To-Do / Unscheduled Task",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isScheduled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Schedule & Time Info Section (if scheduled)
            if (scheduledTask != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = formatOccurrenceText(scheduledTask.occurrence),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Time display
                        val startTimeText = eventUIState?.startTime?.format(DateTimeFormatter.ofPattern("HH:mm"))
                            ?: scheduledTask.startTime?.format(DateTimeFormatter.ofPattern("HH:mm"))

                        val endTimeText = eventUIState?.endTime?.format(DateTimeFormatter.ofPattern("HH:mm"))
                            ?: if (scheduledTask.startTime != null && scheduledTask.duration != null) {
                                scheduledTask.startTime.plus(scheduledTask.duration).format(DateTimeFormatter.ofPattern("HH:mm"))
                            } else null

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (startTimeText != null && endTimeText != null) {
                                    "$startTimeText - $endTimeText"
                                } else if (startTimeText != null) {
                                    startTimeText
                                } else {
                                    "All Day"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Duration Info (if duration is present)
            if (task.duration != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Duration: ${formatDurationText(task.duration!!)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Notes Section (if notes are present)
            if (!task.notes.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Notes,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Notes",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = task.notes!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Action for Unscheduled Task -> Convert to Scheduled Task
            if (unscheduledTask != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showScheduleModalDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Schedule Task",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showDeleteOptionDialog) {
        DeleteOptionDialog(
            onConfirm = { deleteIndividually ->
                showDeleteOptionDialog = false
                if (deleteIndividually) {
                    onDeleteOccurrence()
                } else {
                    onDeleteSeries()
                }
                onDismiss()
            },
            onDismiss = {
                showDeleteOptionDialog = false
            }
        )
    }

    if (showScheduleModalDialog && unscheduledTask != null) {
        ScheduleTaskModalDialog(
            task = unscheduledTask,
            onDismiss = { showScheduleModalDialog = false },
            onConfirm = { scheduledResult ->
                showScheduleModalDialog = false
                onConvertTask(scheduledResult)
                onDismiss()
            }
        )
    }
}

@Composable
fun TaskSheet(
    event: EventUIState,
    onDismiss: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDeleteOccurrence: () -> Unit = {},
    onDeleteSeries: () -> Unit = {}
) {
    TaskSheet(
        task = event.taskRef,
        eventUIState = event,
        onDismiss = onDismiss,
        onEdit = onEdit,
        onDeleteOccurrence = onDeleteOccurrence,
        onDeleteSeries = onDeleteSeries
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleTaskModalDialog(
    task: Task.Unscheduled,
    onDismiss: () -> Unit,
    onConfirm: (Task.Scheduled) -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var isAllDay by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf(LocalTime.of(minOf(LocalTime.now().hour + 1, 23), 0)) }
    var endTime by remember { mutableStateOf(startTime.plusHours(1)) }
    var occurrence by remember { mutableStateOf<Occurrence>(Occurrence.FixedDate(selectedDate)) }
    var occurrenceTypeLabel by remember { mutableStateOf("Fixed Date") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearPicker by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = AlertDialogDefaults.TonalElevation
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Schedule Task",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Date Picker field
                OutlinedTextField(
                    value = selectedDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                    onValueChange = {},
                    enabled = false,
                    readOnly = true,
                    label = { Text("Date") },
                    trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = "Pick date") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // Occurrence type dropdown
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = occurrenceTypeLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Occurrence") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        listOf("Fixed Date", "Daily", "Weekly", "Monthly", "Yearly").forEach { label ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    occurrenceTypeLabel = label
                                    dropdownExpanded = false
                                    occurrence = when (label) {
                                        "Fixed Date" -> Occurrence.FixedDate(selectedDate)
                                        "Daily" -> Occurrence.Daily
                                        "Weekly" -> Occurrence.Weekly(setOf(DayOfWeek.MONDAY))
                                        "Monthly" -> Occurrence.Monthly(selectedDate.dayOfMonth)
                                        "Yearly" -> Occurrence.Yearly(MonthDay.of(selectedDate.month, selectedDate.dayOfMonth))
                                        else -> Occurrence.FixedDate(selectedDate)
                                    }
                                }
                            )
                        }
                    }
                }

                // Dynamic occurrence options
                when (val occ = occurrence) {
                    is Occurrence.Weekly -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Select Days:", style = MaterialTheme.typography.labelMedium)
                            WeekdaySelection(
                                selected = occ.weekDays,
                                onSelectionChange = { days ->
                                    occurrence = Occurrence.Weekly(days)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    is Occurrence.Monthly -> {
                        OutlinedTextField(
                            value = "Day ${occ.monthDate} of month",
                            onValueChange = {},
                            enabled = false,
                            readOnly = true,
                            label = { Text("Monthly Day") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMonthPicker = true },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    is Occurrence.Yearly -> {
                        OutlinedTextField(
                            value = "${occ.yearDate.month.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }} ${occ.yearDate.dayOfMonth}",
                            onValueChange = {},
                            enabled = false,
                            readOnly = true,
                            label = { Text("Yearly Date") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showYearPicker = true },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    else -> {}
                }

                // All Day toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("All Day Event", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = isAllDay,
                        onCheckedChange = { isAllDay = it }
                    )
                }

                // Start / End time if not all day
                if (!isAllDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                            onValueChange = {},
                            enabled = false,
                            readOnly = true,
                            label = { Text("Start Time") },
                            trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "Start time") },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showStartTimePicker = true },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        OutlinedTextField(
                            value = endTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                            onValueChange = {},
                            enabled = false,
                            readOnly = true,
                            label = { Text("End Time") },
                            trailingIcon = { Icon(Icons.Default.Schedule, contentDescription = "End time") },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showEndTimePicker = true },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val resolvedOccurrence = when (occurrence) {
                                is Occurrence.FixedDate -> Occurrence.FixedDate(selectedDate)
                                else -> occurrence
                            }
                            val duration = if (isAllDay) {
                                task.duration
                            } else {
                                if (endTime.isAfter(startTime)) Duration.between(startTime, endTime) else Duration.ofHours(1)
                            }
                            val scheduledTask = Task.Scheduled(
                                id = task.id,
                                title = task.title,
                                notes = task.notes,
                                color = task.color,
                                duration = duration,
                                occurrence = resolvedOccurrence,
                                rangeStart = selectedDate,
                                rangeEnd = selectedDate,
                                startTime = if (isAllDay) null else startTime,
                                exceptionInfo = null
                            )
                            onConfirm(scheduledTask)
                        }
                    ) {
                        Text("Confirm")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            initialDate = selectedDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                selectedDate = date
                if (occurrence is Occurrence.FixedDate) {
                    occurrence = Occurrence.FixedDate(date)
                }
                showDatePicker = false
            }
        )
    }

    if (showStartTimePicker) {
        TimePickerDialog(
            initialTime = startTime,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { time ->
                startTime = time
                if (!endTime.isAfter(time)) {
                    endTime = time.plusHours(1)
                }
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        TimePickerDialog(
            initialTime = endTime,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { time ->
                endTime = time
                showEndTimePicker = false
            }
        )
    }

    if (showMonthPicker) {
        MonthDatePickerDialog(
            initialDay = (occurrence as? Occurrence.Monthly)?.monthDate ?: selectedDate.dayOfMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { day ->
                occurrence = Occurrence.Monthly(day)
                showMonthPicker = false
            }
        )
    }

    if (showYearPicker) {
        YearDatePickerDialog(
            initialDay = (occurrence as? Occurrence.Yearly)?.yearDate?.dayOfMonth
                ?: selectedDate.dayOfMonth,
            initialMonth = (occurrence as? Occurrence.Yearly)?.yearDate?.monthValue
                ?: selectedDate.monthValue,
            onDismiss = { showYearPicker = false },
            onConfirm = { month, day ->
                occurrence = Occurrence.Yearly(MonthDay.of(month, day))
                showYearPicker = false
            }
        )
    }
}

private fun formatOccurrenceText(occurrence: Occurrence): String = when (occurrence) {
    is Occurrence.FixedDate -> "Fixed Date: ${occurrence.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}"
    is Occurrence.Daily -> "Repeats Daily"
    is Occurrence.Weekly -> "Repeats Weekly (${occurrence.weekDays.joinToString { it.name.lowercase(Locale.ROOT).take(3).replaceFirstChar { char -> char.uppercase() } }})"
    is Occurrence.Monthly -> "Repeats Monthly (Day ${occurrence.monthDate})"
    is Occurrence.Yearly -> "Repeats Yearly (${occurrence.yearDate.month.name.lowercase(Locale.ROOT).take(3).replaceFirstChar { char -> char.uppercase() }} ${occurrence.yearDate.dayOfMonth})"
}

private fun formatDurationText(duration: Duration): String {
    val totalMinutes = duration.toMinutes()
    return if (totalMinutes >= 60) {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        if (mins > 0) "${hours}h ${mins}m" else "${hours}h"
    } else {
        "$totalMinutes min"
    }
}
