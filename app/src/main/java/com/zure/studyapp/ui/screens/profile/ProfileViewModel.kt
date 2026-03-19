package com.zure.studyapp.ui.screens.profile

import androidx.lifecycle.viewModelScope
import com.zure.studyapp.base.BaseViewModel
import com.zure.studyapp.domain.entities.StudyStatistics
import com.zure.studyapp.domain.usecases.GetStudyStatisticsUseCase
import com.zure.studyapp.domain.usecases.ImportQuestionsUseCase
import com.zure.studyapp.utils.BackupManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import android.net.Uri
import javax.inject.Inject

data class ProfileUiState(
    val statistics: StudyStatistics = StudyStatistics.EMPTY,
    val isLoading: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val error: String? = null,
    val snackbarMessage: String? = null,
    val importProgress: Int = 0,
    val isImporting: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getStudyStatisticsUseCase: GetStudyStatisticsUseCase,
    private val importQuestionsUseCase: ImportQuestionsUseCase,
    private val backupManager: BackupManager
) : BaseViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadStatistics()
    }

    fun loadStatistics() {
        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            getStudyStatisticsUseCase()
                .catch { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
                .collect { statistics ->
                    _uiState.value = _uiState.value.copy(
                        statistics = statistics,
                        isLoading = false
                    )
                }
        }
    }

    fun backupData(uri: Uri) {
        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.value = _uiState.value.copy(isBackingUp = true, error = null)
            
            val result = backupManager.backupDatabase(uri)
            
            _uiState.value = _uiState.value.copy(
                isBackingUp = false,
                snackbarMessage = if (result.isSuccess) {
                    "备份成功"
                } else {
                    result.exceptionOrNull()?.message ?: "备份失败"
                }
            )
        }
    }

    fun restoreData(uri: Uri) {
        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.value = _uiState.value.copy(isRestoring = true, error = null)
            
            val result = backupManager.restoreDatabase(uri)
            
            _uiState.value = _uiState.value.copy(
                isRestoring = false,
                snackbarMessage = if (result.isSuccess) {
                    "恢复成功"
                } else {
                    result.exceptionOrNull()?.message ?: "恢复失败"
                }
            )
        }
    }

    fun importFileData(uri: Uri) {
        viewModelScope.launch(coroutineExceptionHandler) {
            _uiState.value = _uiState.value.copy(isImporting = true, importProgress = 0)

            val result = importQuestionsUseCase(uri) { progress ->
                _uiState.value = _uiState.value.copy(importProgress = progress)
            }

            _uiState.value = _uiState.value.copy(
                isImporting = false,
                snackbarMessage = result.fold(
                    onSuccess = { "成功导入 $it 道题目" },
                    onFailure = { it.message ?: "导入失败" }
                )
            )
            // 导入成功后刷新统计
            loadStatistics()
        }
    }

    fun clearSnackbarMessage() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    fun showSnackbarMessage(message: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                snackbarMessage = message
            )
        }
    }
}
