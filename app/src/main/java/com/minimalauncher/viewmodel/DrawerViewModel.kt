package com.minimalauncher.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.minimalauncher.data.BlockRule
import com.minimalauncher.data.BlockType
import com.minimalauncher.model.AppInfo
import com.minimalauncher.repository.AppRepository
import com.minimalauncher.util.AppBlockManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DrawerViewModel @Inject constructor(
    private val repo: AppRepository,
    private val blockManager: AppBlockManager,
) : ViewModel() {

    val allApps: StateFlow<List<AppInfo>> = repo.apps

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val filteredApps: StateFlow<List<AppInfo>> = allApps.combine(_query) { apps, q ->
        if (q.isBlank()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockRules: StateFlow<Map<String, BlockRule>> = repo.blockRules
        .map { list -> list.associateBy { it.packageName } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun setQuery(q: String) { _query.value = q }

    fun pinApp(packageName: String) {
        viewModelScope.launch { repo.pinApp(packageName) }
    }

    fun unpinApp(packageName: String) {
        viewModelScope.launch { repo.unpinApp(packageName) }
    }

    fun blockPermanently(packageName: String) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName)
            repo.upsertRule(
                (existing ?: BlockRule(packageName)).copy(blockType = BlockType.PERMANENT)
            )
            blockManager.invalidateCache()
        }
    }

    fun unblock(packageName: String) {
        viewModelScope.launch {
            repo.deleteRule(packageName)
            blockManager.invalidateCache()
        }
    }

    fun setIntentionPrompt(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName) ?: BlockRule(packageName, blockType = BlockType.TIMED)
            repo.upsertRule(existing.copy(intentionPromptEnabled = enabled))
            blockManager.invalidateCache()
        }
    }

    fun setDelaySeconds(packageName: String, seconds: Int) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName) ?: BlockRule(packageName, blockType = BlockType.TIMED)
            repo.upsertRule(existing.copy(delaySeconds = seconds))
            blockManager.invalidateCache()
        }
    }

    fun tagAsDistracting(packageName: String, distracting: Boolean) {
        viewModelScope.launch {
            val existing = repo.getRule(packageName) ?: BlockRule(packageName, blockType = BlockType.TIMED)
            repo.upsertRule(existing.copy(isDistracting = distracting))
            blockManager.invalidateCache()
        }
    }
}
