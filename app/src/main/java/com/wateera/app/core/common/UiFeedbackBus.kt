package com.wateera.app.core.common

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shared one-off UI feedback bus allowing decoupled feature ViewModels
 * to surface localized snackbars in the app shell without cross-feature dependencies.
 */
@Singleton
class UiFeedbackBus @Inject constructor() {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun emit(message: String) {
        if (message.isNotBlank()) {
            _messages.tryEmit(message)
        }
    }
}
