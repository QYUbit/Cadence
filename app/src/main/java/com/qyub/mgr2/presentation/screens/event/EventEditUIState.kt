package com.qyub.mgr2.presentation.screens.event

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.qyub.mgr2.domain.model.EventExceptionInfo
import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.domain.model.Task
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

fun defaultStartTime(): LocalTime = LocalTime.of(minOf(LocalTime.now().hour + 1, 23), 0)

data class EventEditFormData(
    val title: String = "",
    val notes: String? = null,
    val color: Color = Color.Gray,
    val isAllDay: Boolean = false,
    val date: LocalDate = LocalDate.now(),
    val occurrence: Occurrence = Occurrence.FixedDate(LocalDate.now()),
    val rangeStart: LocalDate? = null,
    val rangeEnd: LocalDate? = null,
    val startTime: LocalTime = defaultStartTime(),
    val endTime: LocalTime = defaultStartTime().plusHours(1),
    val duration: Duration? = null
)

data class EventEditValidationErrors(
    val titleError: String? = null,
    val timeError: String? = null
) {
    val hasErrors: Boolean
        get() = titleError != null || timeError != null
}

data class EventEditContext(
    val isEdit: Boolean = false,
    val taskId: Int? = null,
    val isScheduled: Boolean = true,
    val originalDate: LocalDate = LocalDate.now(),
    val isRepeatingSeries: Boolean = false,
    val exceptionInfo: EventExceptionInfo? = null
)

data class EventEditUIState(
    val form: EventEditFormData = EventEditFormData(),
    val errors: EventEditValidationErrors = EventEditValidationErrors(),
    val context: EventEditContext = EventEditContext()
)

fun Task.toEventEditUIState(targetDate: LocalDate? = null, isScheduledRoute: Boolean = true): EventEditUIState {
    val baseDate = targetDate ?: when (this) {
        is Task.Scheduled -> when (val occ = occurrence) {
            is Occurrence.FixedDate -> occ.date
            else -> rangeStart ?: LocalDate.now()
        }
        is Task.Unscheduled -> targetDate ?: LocalDate.now()
    }

    return when (this) {
        is Task.Unscheduled -> {
            EventEditUIState(
                form = EventEditFormData(
                    title = title,
                    notes = notes,
                    color = Color(color),
                    duration = duration
                ),
                context = EventEditContext(
                    isEdit = true,
                    taskId = id,
                    isScheduled = false,
                    originalDate = baseDate,
                    isRepeatingSeries = false
                )
            )
        }
        is Task.Scheduled -> {
            val isRepeating = occurrence !is Occurrence.FixedDate && exceptionInfo == null
            val calculatedStartTime = startTime ?: defaultStartTime()
            val calculatedEndTime = if (startTime != null && duration != null) {
                startTime.plus(duration)
            } else {
                calculatedStartTime.plusHours(1)
            }

            EventEditUIState(
                form = EventEditFormData(
                    title = title,
                    notes = notes,
                    color = Color(color),
                    isAllDay = startTime == null,
                    date = baseDate,
                    occurrence = occurrence,
                    rangeStart = rangeStart,
                    rangeEnd = rangeEnd,
                    startTime = calculatedStartTime,
                    endTime = calculatedEndTime,
                    duration = if (startTime == null) duration else null
                ),
                context = EventEditContext(
                    isEdit = true,
                    taskId = id,
                    isScheduled = true,
                    originalDate = baseDate,
                    isRepeatingSeries = isRepeating,
                    exceptionInfo = exceptionInfo
                )
            )
        }
    }
}

fun EventEditUIState.toTask(): Task {
    return if (context.isScheduled) {
        val resolvedOccurrence = when (form.occurrence) {
            is Occurrence.FixedDate -> Occurrence.FixedDate(form.date)
            else -> form.occurrence
        }
        val calculatedDuration = if (form.isAllDay) {
            form.duration
        } else {
            Duration.between(form.startTime, form.endTime)
        }

        Task.Scheduled(
            id = context.taskId ?: 0,
            title = form.title.trim(),
            notes = form.notes,
            color = form.color.toArgb(),
            duration = calculatedDuration,
            occurrence = resolvedOccurrence,
            rangeStart = form.rangeStart,
            rangeEnd = form.rangeEnd,
            startTime = if (form.isAllDay) null else form.startTime,
            exceptionInfo = context.exceptionInfo
        )
    } else {
        Task.Unscheduled(
            id = context.taskId ?: 0,
            title = form.title.trim(),
            notes = form.notes,
            color = form.color.toArgb(),
            duration = form.duration
        )
    }
}
