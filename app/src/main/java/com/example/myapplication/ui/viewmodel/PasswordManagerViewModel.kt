package com.example.myapplication.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.AccountManager
import com.example.myapplication.ui.components.BottomNavTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

private const val PASSWORD_AUTO_HIDE_MS = 10_000L
private const val DELETE_AUTO_DISMISS_MS = 2_000L

@OptIn(kotlinx.coroutines.FlowPreview::class)
class PasswordManagerViewModel : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _debouncedQuery = MutableStateFlow("")
    val debouncedQuery: StateFlow<String> = _debouncedQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _showExportDialog = MutableStateFlow(false)
    val showExportDialog: StateFlow<Boolean> = _showExportDialog.asStateFlow()

    private val _exportedUri = MutableStateFlow<Uri?>(null)
    val exportedUri: StateFlow<Uri?> = _exportedUri.asStateFlow()

    private val _activeTab = MutableStateFlow(BottomNavTab.Password)
    val activeTab: StateFlow<BottomNavTab> = _activeTab.asStateFlow()

    private val _visiblePasswordAccountId = MutableStateFlow<Int?>(null)
    val visiblePasswordAccountId: StateFlow<Int?> = _visiblePasswordAccountId.asStateFlow()

    private var passwordAutoHideJob: Job? = null

    val accounts = AccountManager.accountsFlow

    private val _categories = MutableStateFlow<List<String>>(emptyList())
    val categoriesFlow: StateFlow<List<String>> = _categories.asStateFlow()

    private val _favoritesCount = MutableStateFlow(0)
    val favoritesCount: StateFlow<Int> = _favoritesCount.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private var debounceJob: Job? = null

    init {
        viewModelScope.launch {
            accounts.collect { accountList ->
                _isInitialLoading.value = false
                _categories.value = accountList
                    .map { it.category }
                    .distinct()
                    .ifEmpty { listOf("默认") }
                _favoritesCount.value = accountList.count { it.favorite }
                validateSelectedCategory()
            }
        }
        debounceJob = viewModelScope.launch {
            _query.debounce(300L).collect { debounced ->
                _debouncedQuery.value = debounced
            }
        }
    }

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun onCategorySelected(category: String?) {
        _selectedCategory.value = category
        validateSelectedCategory()
    }

    private fun validateSelectedCategory() {
        val categories = categoriesFlow.value
        val current = _selectedCategory.value
        if (current != null && !categories.contains(current) && current != "收藏") {
            _selectedCategory.value = null
        }
    }

    fun onActiveTabSelected(tab: BottomNavTab) {
        _activeTab.value = tab
    }

    fun onExportResult(uri: Uri?) {
        _exportedUri.value = uri
        _showExportDialog.value = uri != null
    }

    fun onImportResult(message: String?) {
        _toastMessage.value = message
    }

    fun dismissExportDialog() {
        _showExportDialog.value = false
        _exportedUri.value = null
    }

    fun showToast(message: String?) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun setShowPasswordForAccount(accountId: Int) {
        passwordAutoHideJob?.cancel()
        _visiblePasswordAccountId.value = accountId
        passwordAutoHideJob = viewModelScope.launch {
            delay(PASSWORD_AUTO_HIDE_MS)
            hidePasswordForAccount()
        }
    }

    fun hidePasswordForAccount() {
        passwordAutoHideJob?.cancel()
        passwordAutoHideJob = null
        _visiblePasswordAccountId.value = null
    }

    private val _pendingDeleteAccountId = MutableStateFlow<Int?>(null)
    val pendingDeleteAccountId: StateFlow<Int?> = _pendingDeleteAccountId.asStateFlow()

    private var deleteAutoHideJob: Job? = null

    fun showDeleteForAccount(accountId: Int) {
        deleteAutoHideJob?.cancel()
        _pendingDeleteAccountId.value = accountId
        deleteAutoHideJob = viewModelScope.launch {
            delay(DELETE_AUTO_DISMISS_MS)
            _pendingDeleteAccountId.value = null
        }
    }

    fun clearPendingDelete() {
        deleteAutoHideJob?.cancel()
        deleteAutoHideJob = null
        _pendingDeleteAccountId.value = null
    }

    override fun onCleared() {
        super.onCleared()
        passwordAutoHideJob?.cancel()
        deleteAutoHideJob?.cancel()
        debounceJob?.cancel()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PasswordManagerViewModel() as T
        }
    }
}
