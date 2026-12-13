package com.qyub.mgr2.presentation.screens.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.presentation.screens.tasks.components.ColorPickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.DatePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.MonthDatePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.SaveOptionDialog
import com.qyub.mgr2.presentation.screens.tasks.components.TimePickerDialog
import com.qyub.mgr2.presentation.screens.tasks.components.WeekdaySelection
import com.qyub.mgr2.presentation.screens.tasks.components.YearDatePickerDialog
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditScreen(
    modifier: Modifier = Modifier,
    eventId: Int?,
    occurrenceDate: String? = null,
    isScheduled: Boolean = true,
    onBack: () -> Unit = {},
    viewModel: EventEditViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(eventId, occurrenceDate, isScheduled) {
        val targetDate = occurrenceDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (eventId != null) {
            viewModel.loadEvent(eventId, targetDate, isScheduled)
        } else {
            viewModel.resetState(targetDate, isScheduled)
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearPicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var occurrenceDropdownExpanded by remember { mutableStateOf(false) }
    var colorPickerOpen by remember { mutableStateOf(false) }
    var showSaveOptionDialog by remember { mutableStateOf(false) }

    val occurrenceTypes = listOf("Fixed Date", "Daily", "Weekly", "Monthly", "Yearly")
    val currentOccurrenceLabel = when (uiState.form.occurrence) {
        is Occurrence.FixedDate -> "Fixed Date"
        is Occurrence.Daily -> "Daily"
        is Occurrence.Weekly -> "Weekly"
        is Occurrence.Monthly -> "Monthly"
        is Occurrence.Yearly -> "Yearly"
    }

    val titleText = when {
        uiState.context.isEdit && uiState.context.isScheduled -> "Edit Event"
        uiState.context.isEdit && !uiState.context.isScheduled -> "Edit To-Do"
        !uiState.context.isEdit && uiState.context.isScheduled -> "New Event"
        else -> "New To-Do"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(titleText) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (eventId != null && uiState.context.isRepeatingSeries) {
                                showSaveOptionDialog = true
                            } else {
                                scope.launch {
                                    val success = if (eventId != null) {
                                        viewModel.submitEdit(saveIndividually = false)
                                    } else {
                                        viewModel.submitCreate()
                                    }
                                    if (success) {
                                        onBack()
                                    }
                                }
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title & Notes Card / Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.form.title,
                        onValueChange = { viewModel.setTitle(it) },
                        label = { Text("Title") },
                        isError = uiState.errors.titleError != null,
                        supportingText = uiState.errors.titleError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.form.notes ?: "",
                        onValueChange = { viewModel.setNotes(it.ifEmpty { null }) },
                        label = { Text("Notes (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { colorPickerOpen = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Color & Appearance", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(uiState.form.color)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                    }
                }
            }

            // Scheduled Event Specific Settings
            if (uiState.context.isScheduled) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Schedule & Recurrence", style = MaterialTheme.typography.titleMedium)

                        // Occurrence Type Selector Dropdown
                        ExposedDropdownMenuBox(
                            expanded = occurrenceDropdownExpanded,
                            onExpandedChange = { occurrenceDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = currentOccurrenceLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Occurrence Type") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = occurrenceDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = occurrenceDropdownExpanded,
                                onDismissRequest = { occurrenceDropdownExpanded = false }
                            ) {
                                occurrenceTypes.forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type) },
                                        onClick = {
                                            occurrenceDropdownExpanded = false
                                            val newOccurrence = when (type) {
                                                "Fixed Date" -> Occurrence.FixedDate(uiState.form.date)
                                                "Daily" -> Occurrence.Daily
                                                "Weekly" -> Occurrence.Weekly(setOf(DayOfWeek.MONDAY))
                                                "Monthly" -> Occurrence.Monthly(1)
                                                "Yearly" -> Occurrence.Yearly(MonthDay.of(1, 1))
                                                else -> Occurrence.FixedDate(uiState.form.date)
                                            }
                                            viewModel.setOccurrence(newOccurrence)
                                        }
                                    )
                                }
                            }
                        }

                        // Dynamic occurrence fields
                        when (val occ = uiState.form.occurrence) {
                            is Occurrence.FixedDate -> {
                                OutlinedTextField(
                                    value = occ.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
                                    onValueChange = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDatePicker = true },
                                    enabled = false,
                                    label = { Text("Date") },
                                    trailingIcon = {
                                        Icon(Icons.Default.DateRange, contentDescription = "Pick date")
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            is Occurrence.Daily -> {
                                Text(
                                    text = "This event repeats every day.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is Occurrence.Weekly -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Select days of the week:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    WeekdaySelection(
                                        selected = occ.weekDays,
                                        onSelectionChange = { days ->
                                            viewModel.setOccurrence(Occurrence.Weekly(days))
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            is Occurrence.Monthly -> {
                                OutlinedTextField(
                                    value = "Day ${occ.monthDate} of every month",
                                    onValueChange = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showMonthPicker = true },
                                    enabled = false,
                                    label = { Text("Monthly Day") },
                                    trailingIcon = {
                                        Icon(Icons.Default.DateRange, contentDescription = "Pick day of month")
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            is Occurrence.Yearly -> {
                                OutlinedTextField(
                                    value = "${occ.yearDate.month.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }} ${occ.yearDate.dayOfMonth} every year",
                                    onValueChange = {},
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showYearPicker = true },
                                    enabled = false,
                                    label = { Text("Yearly Date") },
                                    trailingIcon = {
                                        Icon(Icons.Default.DateRange, contentDescription = "Pick date of year")
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        // All Day Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "All Day Event",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Switch(
                                checked = uiState.form.isAllDay,
                                onCheckedChange = { viewModel.setAllDay(it) }
                            )
                        }

                        // Start Time & End Time (only if not All Day)
                        if (!uiState.form.isAllDay) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.form.startTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    onValueChange = {},
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showStartTimePicker = true },
                                    enabled = false,
                                    label = { Text("Start Time") },
                                    trailingIcon = {
                                        Icon(Icons.Default.Schedule, contentDescription = "Pick start time")
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )

                                OutlinedTextField(
                                    value = uiState.form.endTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    onValueChange = {},
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showEndTimePicker = true },
                                    enabled = false,
                                    label = { Text("End Time") },
                                    trailingIcon = {
                                        Icon(Icons.Default.Schedule, contentDescription = "Pick end time")
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }

                            if (uiState.errors.timeError != null) {
                                Text(
                                    text = uiState.errors.timeError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                val minutes = Duration.between(uiState.form.startTime, uiState.form.endTime).toMinutes()
                                Text(
                                    text = "Duration: ${minutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Optional Duration section for To-Dos and All-Day Events
            if (!uiState.context.isScheduled || uiState.form.isAllDay) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Optional Duration",
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = uiState.form.duration?.toMinutes()?.toString() ?: "",
                            onValueChange = { text ->
                                viewModel.setDurationMinutes(text.toLongOrNull())
                            },
                            label = { Text("Duration (minutes)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("e.g. 30") }
                        )
                    }
                }
            }
        }

        if (colorPickerOpen) {
            ColorPickerDialog(
                selected = uiState.form.color,
                onSelect = { selected ->
                    viewModel.setColor(selected)
                    colorPickerOpen = false
                },
                onDismissRequest = { colorPickerOpen = false }
            )
        }

        if (showDatePicker) {
            val currentDate = (uiState.form.occurrence as? Occurrence.FixedDate)?.date ?: uiState.form.date
            DatePickerDialog(
                initialDate = currentDate,
                onDismiss = { showDatePicker = false },
                onConfirm = { date ->
                    viewModel.setDate(date)
                    showDatePicker = false
                }
            )
        }

        if (showMonthPicker) {
            val currentDay = (uiState.form.occurrence as? Occurrence.Monthly)?.monthDate ?: 1
            MonthDatePickerDialog(
                initialDay = currentDay,
                onDismiss = { showMonthPicker = false },
                onConfirm = { day ->
                    viewModel.setOccurrence(Occurrence.Monthly(day))
                    showMonthPicker = false
                }
            )
        }

        if (showYearPicker) {
            val yearDate = (uiState.form.occurrence as? Occurrence.Yearly)?.yearDate ?: MonthDay.of(1, 1)
            YearDatePickerDialog(
                initialDay = yearDate.dayOfMonth,
                initialMonth = yearDate.monthValue,
                onDismiss = { showYearPicker = false },
                onConfirm = { month, day ->
                    viewModel.setOccurrence(Occurrence.Yearly(MonthDay.of(month, day)))
                    showYearPicker = false
                }
            )
        }

        if (showStartTimePicker) {
            TimePickerDialog(
                initialTime = uiState.form.startTime,
                onDismiss = { showStartTimePicker = false },
                onConfirm = {
                    viewModel.setStartTime(it)
                    showStartTimePicker = false
                }
            )
        }

        if (showEndTimePicker) {
            TimePickerDialog(
                initialTime = uiState.form.endTime,
                onDismiss = { showEndTimePicker = false },
                onConfirm = {
                    viewModel.setEndTime(it)
                    showEndTimePicker = false
                }
            )
        }

        if (showSaveOptionDialog) {
            SaveOptionDialog(
                onConfirm = { saveIndividually ->
                    showSaveOptionDialog = false
                    scope.launch {
                        val success = viewModel.submitEdit(saveIndividually = saveIndividually)
                        if (success) onBack()
                    }
                },
                onDismiss = {
                    showSaveOptionDialog = false
                }
            )
        }
    }
}
