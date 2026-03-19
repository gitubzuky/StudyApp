package com.zure.studyapp.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// 1. 基础类：处理通用的错误和协程逻辑
open class BaseViewModel : ViewModel() {
    private val _errorFlow = MutableSharedFlow<String>()
    val errorFlow: SharedFlow<String> = _errorFlow.asSharedFlow()

    protected val coroutineExceptionHandler = CoroutineExceptionHandler {
        _, throwable ->
        viewModelScope.launch {
            _errorFlow.emit(throwable.message ?: "An unknown error occurred")
        }
    }

    protected fun launchSafe(block: suspend CoroutineScope.() -> Unit) {
        viewModelScope.launch(coroutineExceptionHandler) {
            block()
        }
    }
}

// 2. 状态类：专门用于需要管理 State 的场景
abstract class BaseStateViewModel<S>(initialState: S) : BaseViewModel() {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    protected fun setState(reduce: S.() -> S) {
        _state.value = _state.value.reduce()
    }
}
