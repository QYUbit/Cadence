package com.qyub.mgr2.presentation.screens.todos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qyub.mgr2.domain.model.Task
import com.qyub.mgr2.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TodosUIState(
    val todos: List<Task.Unscheduled> = emptyList(),
    val selectedTodo: Task.Unscheduled? = null
)

@HiltViewModel
class TodosViewModel @Inject constructor(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _todosFlow = MutableStateFlow<List<Task.Unscheduled>>(emptyList())
    private val _selectedTodo = MutableStateFlow<Task.Unscheduled?>(null)

    init {
        viewModelScope.launch {
            taskRepository.getAllTodos().collect { todos ->
                _todosFlow.value = todos
                if (_selectedTodo.value != null && todos.none { it.id == _selectedTodo.value?.id }) {
                    _selectedTodo.value = null
                }
            }
        }
    }

    val uiState: StateFlow<TodosUIState> = combine(_todosFlow, _selectedTodo) { todos, selected ->
        TodosUIState(todos = todos, selectedTodo = selected)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodosUIState()
    )

    fun selectTodo(todo: Task.Unscheduled?) {
        _selectedTodo.value = todo
    }

    fun deleteTodo(todo: Task.Unscheduled) {
        viewModelScope.launch {
            taskRepository.deleteTask(todo)
            if (_selectedTodo.value?.id == todo.id) {
                _selectedTodo.value = null
            }
        }
    }

    fun scheduleTask(task: Task.Scheduled) {
        viewModelScope.launch {
            taskRepository.updateTask(task)
            if (_selectedTodo.value?.id == task.id) {
                _selectedTodo.value = null
            }
        }
    }
}
