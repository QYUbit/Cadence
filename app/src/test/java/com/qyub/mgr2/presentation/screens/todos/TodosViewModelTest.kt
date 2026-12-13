package com.qyub.mgr2.presentation.screens.todos

import com.qyub.mgr2.domain.model.Occurrence
import com.qyub.mgr2.domain.model.Task
import com.qyub.mgr2.domain.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodosViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeRepository: FakeTodosRepository
    private lateinit var viewModel: TodosViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeTodosRepository()
        viewModel = TodosViewModel(fakeRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiStateEmitsTodosFromRepository() = runTest {
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        val todo = Task.Unscheduled(id = 1, title = "Buy Milk", notes = "From store", color = 0, duration = null)
        fakeRepository.todosFlow.value = listOf(todo)

        val state = viewModel.uiState.first { it.todos.isNotEmpty() }
        assertEquals(1, state.todos.size)
        assertEquals("Buy Milk", state.todos[0].title)
        job.cancel()
    }

    @Test
    fun deleteTodoTriggersDeleteTask() = runTest {
        val todo = Task.Unscheduled(id = 1, title = "Buy Milk", notes = null, color = 0, duration = null)
        viewModel.deleteTodo(todo)

        assertEquals(1, fakeRepository.deletedTasks.size)
        assertEquals(todo, fakeRepository.deletedTasks[0])
    }

    @Test
    fun selectTodoUpdatesSelectedTodoInState() = runTest {
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        val todo = Task.Unscheduled(id = 1, title = "Buy Milk", notes = null, color = 0, duration = null)

        viewModel.selectTodo(todo)
        val state = viewModel.uiState.first { it.selectedTodo != null }
        assertEquals(todo, state.selectedTodo)

        viewModel.selectTodo(null)
        val stateNull = viewModel.uiState.first { it.selectedTodo == null }
        assertEquals(null, stateNull.selectedTodo)
        job.cancel()
    }

    @Test
    fun scheduleTaskCallsUpdateTaskOnRepository() = runTest {
        val job = backgroundScope.launch { viewModel.uiState.collect {} }
        val todo = Task.Unscheduled(id = 1, title = "Buy Milk", notes = null, color = 0, duration = null)
        viewModel.selectTodo(todo)

        val scheduledTask = Task.Scheduled(
            id = 1,
            title = "Buy Milk",
            notes = null,
            color = 0,
            duration = null,
            occurrence = Occurrence.FixedDate(LocalDate.now()),
            rangeStart = LocalDate.now(),
            rangeEnd = LocalDate.now(),
            startTime = null
        )

        viewModel.scheduleTask(scheduledTask)

        assertEquals(1, fakeRepository.updatedTasks.size)
        assertEquals(scheduledTask, fakeRepository.updatedTasks[0])
        val state = viewModel.uiState.value
        assertEquals(null, state.selectedTodo)
        job.cancel()
    }
}

class FakeTodosRepository : TaskRepository {
    val todosFlow = MutableStateFlow<List<Task.Unscheduled>>(emptyList())
    val deletedTasks = mutableListOf<Task>()
    val updatedTasks = mutableListOf<Task>()

    override suspend fun insertTask(task: Task) {}
    override suspend fun updateTask(task: Task) {
        updatedTasks.add(task)
    }
    override suspend fun deleteTask(task: Task) {
        deletedTasks.add(task)
    }
    override suspend fun cancelOccurrence(parentTaskId: Int, originalDate: LocalDate) {}
    override suspend fun deleteTaskSeries(parentTaskId: Int) {}
    override fun getTaskById(id: Int): Flow<Task> = flowOf()
    override fun getEventsForDate(date: LocalDate): Flow<List<Task>> = flowOf()
    override suspend fun preloadEventsForDate(date: LocalDate) {}
    override fun getAllTodos(): Flow<List<Task.Unscheduled>> = todosFlow
}
