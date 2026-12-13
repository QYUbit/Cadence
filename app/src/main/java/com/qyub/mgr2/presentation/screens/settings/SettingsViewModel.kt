package com.qyub.mgr2.presentation.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qyub.mgr2.data.db.dao.TaskDao
import com.qyub.mgr2.data.db.entity.TaskEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class SettingsUiState(
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val taskDao: TaskDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val jsonFormat = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun getExportJson(): String {
        val tasks = taskDao.getAllTasks()
        return jsonFormat.encodeToString(tasks)
    }

    fun importJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                } ?: throw Exception("Could not read file")

                val tasks = jsonFormat.decodeFromString<List<TaskEntity>>(jsonString)
                taskDao.deleteAllTasks()
                taskDao.insertAll(tasks)
                _uiState.update { it.copy(message = "Data imported successfully (${tasks.size} tasks)", isError = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Import failed: ${e.localizedMessage}", isError = true) }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
