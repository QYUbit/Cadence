package com.qyub.mgr2.presentation.screens.tasks

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qyub.mgr2.domain.model.EventExceptionInfo
import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.domain.model.Task
import com.qyub.mgr2.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class EventEditViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventEditUIState())
    val uiState: StateFlow<EventEditUIState> = _uiState.asStateFlow()

    private var loadedEventId: Int? = null
    private var loadedTargetDate: LocalDate? = null

    fun loadEvent(id: Int, targetDate: LocalDate? = null, isScheduledRoute: Boolean = true) {
        if (loadedEventId == id && loadedTargetDate == targetDate) return
        viewModelScope.launch {
            val task = taskRepository.getTaskById(id).first()
            _uiState.update { task.toEventEditUIState(targetDate, isScheduledRoute) }
            loadedEventId = id
            loadedTargetDate = targetDate
        }
    }

    fun resetState(targetDate: LocalDate? = null, isScheduledRoute: Boolean = true) {
        loadedEventId = null
        loadedTargetDate = null
        val initialDate = targetDate ?: LocalDate.now()
        val initialStartTime = defaultStartTime()
        _uiState.update {
            EventEditUIState(
                form = EventEditFormData(
                    date = initialDate,
                    occurrence = Occurrence.FixedDate(initialDate),
                    startTime = initialStartTime,
                    endTime = initialStartTime.plusHours(1)
                ),
                context = EventEditContext(
                    isEdit = false,
                    taskId = null,
                    isScheduled = isScheduledRoute,
                    originalDate = initialDate
                )
            )
        }
    }

    fun validate(): Boolean {
        val currentState = _uiState.value
        val titleError = if (currentState.form.title.trim().isEmpty()) "Title cannot be empty" else null
        val timeError = if (currentState.context.isScheduled && !currentState.form.isAllDay) {
            if (!currentState.form.endTime.isAfter(currentState.form.startTime)) {
                "End time must be after start time"
            } else null
        } else null

        _uiState.update {
            it.copy(
                errors = EventEditValidationErrors(
                    titleError = titleError,
                    timeError = timeError
                )
            )
        }

        return titleError == null && timeError == null
    }

    suspend fun submitCreate(): Boolean {
        if (!validate()) return false
        taskRepository.insertTask(_uiState.value.toTask())
        return true
    }

    suspend fun submitEdit(saveIndividually: Boolean = false): Boolean {
        if (!validate()) return false
        val state = _uiState.value
        if (state.context.isRepeatingSeries && saveIndividually) {
            val parentId = state.context.taskId ?: return false
            val exceptionTask = Task.Scheduled(
                id = 0,
                title = state.form.title.trim(),
                notes = state.form.notes,
                color = state.form.color.toArgb(),
                duration = if (state.form.isAllDay) state.form.duration else Duration.between(state.form.startTime, state.form.endTime),
                occurrence = Occurrence.FixedDate(state.form.date),
                rangeStart = state.form.date,
                rangeEnd = state.form.date,
                startTime = if (state.form.isAllDay) null else state.form.startTime,
                exceptionInfo = EventExceptionInfo(
                    exceptionParentId = parentId,
                    originalDate = state.context.originalDate,
                    isCanceled = false
                )
            )
            taskRepository.insertTask(exceptionTask)
        } else {
            taskRepository.updateTask(state.toTask())
        }
        return true
    }

    fun setTitle(title: String) {
        _uiState.update {
            it.copy(
                form = it.form.copy(title = title),
                errors = it.errors.copy(titleError = if (title.trim().isNotEmpty()) null else it.errors.titleError)
            )
        }
    }

    fun setNotes(notes: String?) {
        _uiState.update { it.copy(form = it.form.copy(notes = notes)) }
    }

    fun setColor(color: Color) {
        _uiState.update { it.copy(form = it.form.copy(color = color)) }
    }

    fun setOccurrence(occurrence: Occurrence) {
        _uiState.update {
            val baseDate = when (occurrence) {
                is Occurrence.FixedDate -> occurrence.date
                else -> it.form.date
            }
            it.copy(form = it.form.copy(occurrence = occurrence, date = baseDate))
        }
    }

    fun setDate(date: LocalDate) {
        _uiState.update {
            val newOccurrence = when (it.form.occurrence) {
                is Occurrence.FixedDate -> Occurrence.FixedDate(date)
                else -> it.form.occurrence
            }
            it.copy(form = it.form.copy(date = date, occurrence = newOccurrence))
        }
    }

    fun setAllDay(isAllDay: Boolean) {
        _uiState.update { state ->
            val newStartTime = state.form.startTime
            val newEndTime = if (!isAllDay) newStartTime.plusHours(1) else state.form.endTime
            state.copy(
                form = state.form.copy(
                    isAllDay = isAllDay,
                    startTime = newStartTime,
                    endTime = newEndTime,
                    duration = if (isAllDay) null else state.form.duration
                ),
                errors = state.errors.copy(timeError = null)
            )
        }
    }

    fun setStartTime(startTime: LocalTime) {
        _uiState.update { state ->
            val adjustedEndTime = if (!state.form.endTime.isAfter(startTime)) {
                startTime.plusHours(1)
            } else {
                state.form.endTime
            }
            state.copy(
                form = state.form.copy(
                    startTime = startTime,
                    endTime = adjustedEndTime
                ),
                errors = state.errors.copy(timeError = null)
            )
        }
    }

    fun setEndTime(endTime: LocalTime) {
        _uiState.update { state ->
            val timeError = if (!endTime.isAfter(state.form.startTime)) {
                "End time must be after start time"
            } else null
            state.copy(
                form = state.form.copy(endTime = endTime),
                errors = state.errors.copy(timeError = timeError)
            )
        }
    }

    fun setDuration(duration: Duration?) {
        _uiState.update { it.copy(form = it.form.copy(duration = duration)) }
    }

    fun setDurationMinutes(minutes: Long?) {
        val duration = minutes?.takeIf { it > 0 }?.let { Duration.ofMinutes(it) }
        setDuration(duration)
    }
}
