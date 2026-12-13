package com.qyub.mgr2.presentation.screens.tasks

import androidx.compose.ui.graphics.Color
import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.domain.model.Task
import com.qyub.mgr2.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class EventEditViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeTaskRepository: FakeTaskRepository
    private lateinit var viewModel: EventEditViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeTaskRepository = FakeTaskRepository()
        viewModel = EventEditViewModel(fakeTaskRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `validate rejects blank title`() = runTest {
        viewModel.resetState(isScheduledRoute = false)
        viewModel.setTitle("   ")

        val isValid = viewModel.validate()

        assertFalse(isValid)
        assertEquals("Title cannot be empty", viewModel.uiState.value.errors.titleError)
    }

    @Test
    fun `validate rejects end time before start time for time planned events`() = runTest {
        viewModel.resetState(isScheduledRoute = true)
        viewModel.setTitle("Valid Title")
        viewModel.setStartTime(LocalTime.of(14, 0))
        viewModel.setEndTime(LocalTime.of(13, 0))

        val isValid = viewModel.validate()

        assertFalse(isValid)
        assertEquals("End time must be after start time", viewModel.uiState.value.errors.timeError)
    }

    @Test
    fun `setStartTime auto adjusts endTime if new startTime is after current endTime`() = runTest {
        viewModel.resetState(isScheduledRoute = true)
        viewModel.setStartTime(LocalTime.of(10, 0))
        viewModel.setEndTime(LocalTime.of(11, 0))

        viewModel.setStartTime(LocalTime.of(12, 0))

        assertEquals(LocalTime.of(12, 0), viewModel.uiState.value.form.startTime)
        assertEquals(LocalTime.of(13, 0), viewModel.uiState.value.form.endTime)
    }

    @Test
    fun `submitCreate inserts Unscheduled Task when isScheduled is false`() = runTest {
        viewModel.resetState(isScheduledRoute = false)
        viewModel.setTitle("My Todo Task")
        viewModel.setNotes("Todo notes")
        viewModel.setDurationMinutes(45)

        val success = viewModel.submitCreate()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(success)
        val inserted = fakeTaskRepository.insertedTask
        assertNotNull(inserted)
        assertTrue(inserted is Task.Unscheduled)
        assertEquals("My Todo Task", inserted?.title)
        assertEquals("Todo notes", inserted?.notes)
        assertEquals(Duration.ofMinutes(45), inserted?.duration)
    }

    @Test
    fun `submitCreate inserts Scheduled Task when isScheduled is true`() = runTest {
        val date = LocalDate.of(2026, 11, 1)
        viewModel.resetState(targetDate = date, isScheduledRoute = true)
        viewModel.setTitle("Team Sync")
        viewModel.setStartTime(LocalTime.of(10, 0))
        viewModel.setEndTime(LocalTime.of(11, 30))

        val success = viewModel.submitCreate()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(success)
        val inserted = fakeTaskRepository.insertedTask
        assertNotNull(inserted)
        assertTrue(inserted is Task.Scheduled)
        val scheduled = inserted as Task.Scheduled
        assertEquals("Team Sync", scheduled.title)
        assertEquals(LocalTime.of(10, 0), scheduled.startTime)
        assertEquals(Duration.ofMinutes(90), scheduled.duration)
    }

    @Test
    fun `loadEvent correctly loads Unscheduled task into UI state`() = runTest {
        val unscheduledTask = Task.Unscheduled(
            id = 42,
            title = "Loaded Todo",
            notes = "Loaded Notes",
            color = Color.Blue.value.toInt(),
            duration = Duration.ofMinutes(25)
        )
        fakeTaskRepository.tasksById[42] = unscheduledTask

        viewModel.loadEvent(42, isScheduledRoute = false)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.context.isEdit)
        assertFalse(state.context.isScheduled)
        assertEquals(42, state.context.taskId)
        assertEquals("Loaded Todo", state.form.title)
        assertEquals("Loaded Notes", state.form.notes)
        assertEquals(Duration.ofMinutes(25), state.form.duration)
    }

    @Test
    fun `loadEvent correctly loads Scheduled task into UI state`() = runTest {
        val scheduledTask = Task.Scheduled(
            id = 100,
            title = "Scheduled Meeting",
            notes = "Room 3",
            color = Color.Red.value.toInt(),
            duration = Duration.ofMinutes(60),
            occurrence = Occurrence.FixedDate(LocalDate.of(2026, 11, 5)),
            rangeStart = null,
            rangeEnd = null,
            startTime = LocalTime.of(15, 0)
        )
        fakeTaskRepository.tasksById[100] = scheduledTask

        viewModel.loadEvent(100, isScheduledRoute = true)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.context.isEdit)
        assertTrue(state.context.isScheduled)
        assertEquals(100, state.context.taskId)
        assertEquals("Scheduled Meeting", state.form.title)
        assertFalse(state.form.isAllDay)
        assertEquals(LocalTime.of(15, 0), state.form.startTime)
        assertEquals(LocalTime.of(16, 0), state.form.endTime)
    }

    private class FakeTaskRepository : TaskRepository {
        var insertedTask: Task? = null
        var updatedTask: Task? = null
        val tasksById = mutableMapOf<Int, Task>()

        override suspend fun insertTask(task: Task) {
            insertedTask = task
        }

        override suspend fun updateTask(task: Task) {
            updatedTask = task
        }

        override suspend fun deleteTask(task: Task) {}
        override suspend fun cancelOccurrence(parentTaskId: Int, originalDate: LocalDate) {}
        override suspend fun deleteTaskSeries(parentTaskId: Int) {}
        override fun getTaskById(id: Int): Flow<Task> {
            return tasksById[id]?.let { flowOf(it) } ?: flowOf()
        }

        override fun getEventsForDate(date: LocalDate): Flow<List<Task>> {
            return MutableStateFlow(emptyList())
        }

        override suspend fun preloadEventsForDate(date: LocalDate) {}

        override fun getAllTodos(): Flow<List<Task.Unscheduled>> = flowOf(emptyList())
    }
}
