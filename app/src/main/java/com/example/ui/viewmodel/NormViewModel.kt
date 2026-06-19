package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.NormEntity
import com.example.data.repository.NormRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class SyncUiState {
    object Idle : SyncUiState()
    object Loading : SyncUiState()
    data class Success(val message: String) : SyncUiState()
    data class Error(val errorMessage: String) : SyncUiState()
}

class NormViewModel(
    application: Application,
    private val repository: NormRepository
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Tất cả")
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _sheetUrl = MutableStateFlow("https://docs.google.com/spreadsheets/d/1zqp6qa_6TqyhhkVa3Ko_sCA0AL4ioC-zifD2zJ0P_eU/edit?usp=sharing")
    val sheetUrl = _sheetUrl.asStateFlow()

    private val _syncState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
    val syncState = _syncState.asStateFlow()

    // Active selection for concrete/mortar volume calculations
    private val _selectedNorm = MutableStateFlow<NormEntity?>(null)
    val selectedNorm = _selectedNorm.asStateFlow()

    private val _enteredVolume = MutableStateFlow("1.0")
    val enteredVolume = _enteredVolume.asStateFlow()

    // Reactive list filtered by query and selected category tab
    val filteredNorms: StateFlow<List<NormEntity>> = combine(
        repository.allNorms,
        _searchQuery,
        _selectedCategory
    ) { norms, query, category ->
        // Auto-preload defaults if db is empty for seamless direct lookup
        if (norms.isEmpty()) {
            viewModelScope.launch {
                repository.loadDefaultNormsIfEmpty()
            }
        }
        
        norms.filter { norm ->
            val matchesCategory = category == "Tất cả" || norm.category.equals(category, ignoreCase = true)
            val matchesQuery = norm.name.contains(query, ignoreCase = true) || 
                               norm.grade.contains(query, ignoreCase = true) ||
                               norm.note.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableGrades: StateFlow<List<String>> = repository.allNorms
        .map { norms ->
            norms.map { it.grade.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun updateSheetUrl(url: String) {
        _sheetUrl.value = url
    }

    fun selectNorm(norm: NormEntity?) {
        _selectedNorm.value = norm
    }

    fun updateVolume(volumeString: String) {
        _enteredVolume.value = volumeString
    }

    fun syncData() {
        viewModelScope.launch {
            _syncState.value = SyncUiState.Loading
            try {
                val csvUrl = convertToExportUrl(_sheetUrl.value)
                val count = repository.syncFromGoogleSheet(csvUrl)
                _syncState.value = SyncUiState.Success("Đồng bộ thành công $count định mức cấu hình.")
                
                // Select first downloaded item as default active calculator
                repository.allNorms.firstOrNull()?.firstOrNull()?.let {
                    _selectedNorm.value = it
                }
            } catch (e: Exception) {
                _syncState.value = SyncUiState.Error(e.localizedMessage ?: "Lỗi kết nối xảy ra. Vui lòng kiểm tra liên kết.")
            }
        }
    }

    fun addCustomNorm(norm: NormEntity) {
        viewModelScope.launch {
            repository.insertNorm(norm)
        }
    }

    fun updateCustomNorm(norm: NormEntity) {
        viewModelScope.launch {
            repository.updateNorm(norm)
        }
    }

    fun deleteNorm(norm: NormEntity) {
        viewModelScope.launch {
            repository.deleteNorm(norm)
            if (_selectedNorm.value?.id == norm.id) {
                _selectedNorm.value = null
            }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            _syncState.value = SyncUiState.Loading
            try {
                repository.clearAllNorms()
                repository.loadDefaultNormsIfEmpty()
                _syncState.value = SyncUiState.Success("Đã khôi phục bộ định mức tiêu chuẩn mẫu.")
                _selectedNorm.value = repository.getDefaultNorms().firstOrNull()
            } catch (e: Exception) {
                _syncState.value = SyncUiState.Error(e.localizedMessage ?: "Không thể đặt lại.")
            }
        }
    }

    fun dismissSyncState() {
        _syncState.value = SyncUiState.Idle
    }

    // Convert editable browser sheet URL into CSV download URL safely
    private fun convertToExportUrl(url: String): String {
        val trimmed = url.trim()
        if (!trimmed.contains("docs.google.com/spreadsheets")) return trimmed
        
        // Extract spreadsheet ID and gid
        val sheetIdRegex = "/d/([a-zA-Z0-9-_]+)".toRegex()
        val sheetIdMatch = sheetIdRegex.find(trimmed)
        val sheetId = sheetIdMatch?.groupValues?.get(1) ?: return trimmed
        
        val gidRegex = "[#&?]gid=([0-9]+)".toRegex()
        val gidMatch = gidRegex.find(trimmed)
        val gid = gidMatch?.groupValues?.get(1)
        
        return if (gid != null) {
            "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv&gid=$gid"
        } else {
            "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv"
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val database = AppDatabase.getDatabase(application)
                val repository = NormRepository(database.normDao)
                return NormViewModel(application, repository) as T
            }
        }
    }
}
