package com.minimalauncher.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minimalauncher.data.BedtimeSchedule
import com.minimalauncher.data.BlockRule
import com.minimalauncher.data.BlockType
import com.minimalauncher.data.IntentionLog
import com.minimalauncher.repository.AppRepository
import com.minimalauncher.util.AppBlockManager
import com.minimalauncher.util.BedtimeModeManager
import com.minimalauncher.util.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: AppRepository,
    private val bedtimeModeManager: BedtimeModeManager,
    private val blockManager: AppBlockManager,
    private val prefs: UserPreferences,
) : ViewModel() {

    val blockRules: StateFlow<List<BlockRule>> = repo.blockRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bedtime: StateFlow<BedtimeSchedule?> = bedtimeModeManager.observeBedtime()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val intentionHistory: StateFlow<List<IntentionLog>> = repo.intentionHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val delaySeconds: StateFlow<Int> = prefs.delaySeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)

    val focusPresets: StateFlow<List<Int>> = prefs.focusPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(15, 30, 60))

    fun saveRule(rule: BlockRule) {
        viewModelScope.launch {
            repo.upsertRule(rule)
            blockManager.invalidateCache()
        }
    }

    fun deleteRule(packageName: String) {
        viewModelScope.launch {
            repo.deleteRule(packageName)
            blockManager.invalidateCache()
        }
    }

    fun saveBedtime(schedule: BedtimeSchedule) {
        viewModelScope.launch { bedtimeModeManager.save(schedule) }
    }

    fun setDefaultDelay(seconds: Int) {
        viewModelScope.launch { prefs.setDelaySeconds(seconds) }
    }

    fun setFocusPresets(p1: Int, p2: Int, p3: Int) {
        viewModelScope.launch { prefs.setFocusPresets(p1, p2, p3) }
    }

    fun addTimedRule(packageName: String, dailyMinutes: Int) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName)
            repo.upsertRule(
                (existing ?: BlockRule(packageName)).copy(
                    blockType = BlockType.TIMED,
                    dailyLimitMinutes = dailyMinutes,
                )
            )
            blockManager.invalidateCache()
        }
    }

    fun addScheduledRule(packageName: String, startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName)
            repo.upsertRule(
                (existing ?: BlockRule(packageName)).copy(
                    blockType = BlockType.SCHEDULED,
                    scheduleStartMinutes = startMinutes,
                    scheduleEndMinutes = endMinutes,
                )
            )
            blockManager.invalidateCache()
        }
    }
}
