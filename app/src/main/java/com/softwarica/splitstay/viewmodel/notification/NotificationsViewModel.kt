
package com.softwarica.splitstay.viewmodel.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.softwarica.splitstay.model.AppNotification
import com.softwarica.splitstay.repository.NotificationRepository
import com.softwarica.splitstay.repository.NotificationRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NotificationsViewModel(
    private val repo: NotificationRepository = NotificationRepositoryImpl()
) : ViewModel() {

    private val _notifications =
        MutableStateFlow<List<AppNotification>>(emptyList())

    val notifications: StateFlow<List<AppNotification>> = _notifications

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repo.getNotifications().onSuccess { list ->
                _notifications.value = list
            }
        }
    }

    fun markRead(id: String) {
        _notifications.update { list ->
            list.map {
                if (it.id == id) it.copy(isRead = true) else it
            }
        }

        viewModelScope.launch {
            repo.markRead(id).onFailure {
                load()
            }
        }
    }

    fun markAllRead() {
        _notifications.update { list ->
            list.map { it.copy(isRead = true) }
        }

        viewModelScope.launch {
            repo.markAllRead().onFailure {
                load()
            }
        }
    }

    class Factory : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {
            if (modelClass.isAssignableFrom(
                    NotificationsViewModel::class.java
                )
            ) {
                return NotificationsViewModel() as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class: ${modelClass.name}"
            )
        }
    }
}
