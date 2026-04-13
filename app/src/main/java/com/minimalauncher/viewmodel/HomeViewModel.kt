package com.minimalauncher.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minimalauncher.data.FocusSession
import com.minimalauncher.data.PinnedApp
import com.minimalauncher.model.AppInfo
import com.minimalauncher.repository.AppRepository
import com.minimalauncher.util.FocusSessionManager
import com.minimalauncher.util.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PinnedAppUi(
    val info: AppInfo,
    val openCountToday: Int,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: AppRepository,
    private val focusSessionManager: FocusSessionManager,
    private val prefs: UserPreferences,
) : ViewModel() {

    val allApps: StateFlow<List<AppInfo>> = repo.apps

    val pinnedApps: StateFlow<List<PinnedApp>> = repo.pinnedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<FocusSession?> = focusSessionManager.observeActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bedtimeActive: StateFlow<Boolean> = prefs.bedtimeCurrentlyActive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _openCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val openCounts: StateFlow<Map<String, Int>> = _openCounts.asStateFlow()

    init {
        refreshOpenCounts()
    }

    fun refreshOpenCounts() {
        viewModelScope.launch {
            _openCounts.value = repo.getAllTodayOpenCounts()
        }
    }

    fun startFocusSession(minutes: Int) {
        viewModelScope.launch { focusSessionManager.start(minutes) }
    }

    fun endFocusSession() {
        viewModelScope.launch { focusSessionManager.end() }
    }
}
