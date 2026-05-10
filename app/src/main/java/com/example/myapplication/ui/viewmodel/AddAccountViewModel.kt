package com.example.myapplication.ui.viewmodel

import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Account
import com.example.myapplication.data.AccountColors
import com.example.myapplication.data.AccountManager
import com.example.myapplication.data.AppLogger
import com.example.myapplication.data.CategoryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AddAccountViewModel(
    private val onNavigateBack: () -> Unit,
    private val onSaveAccount: (name: String, subtitle: String, password: String, notes: String, color: ComposeColor, category: String) -> Unit,
    private val accountToEdit: Account? = null
) : ViewModel() {

    private val _name = MutableStateFlow(accountToEdit?.name ?: "")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _subtitle = MutableStateFlow(accountToEdit?.subtitle ?: "")
    val subtitle: StateFlow<String> = _subtitle.asStateFlow()

    private val _password = MutableStateFlow(accountToEdit?.password ?: "")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _notes = MutableStateFlow(accountToEdit?.notes ?: "")
    val notes: StateFlow<String> = _notes.asStateFlow()

    private val _selectedColor = MutableStateFlow(accountToEdit?.color ?: AccountColors.AccountNavy)
    val selectedColor: StateFlow<ComposeColor> = _selectedColor.asStateFlow()

    private val _selectedCategory = MutableStateFlow(accountToEdit?.category ?: "默认")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _passwordVisible = MutableStateFlow(false)
    val passwordVisible: StateFlow<Boolean> = _passwordVisible.asStateFlow()

    private val _showPasswordGenerator = MutableStateFlow(false)
    val showPasswordGenerator: StateFlow<Boolean> = _showPasswordGenerator.asStateFlow()

    private val _showCategoryDropdown = MutableStateFlow(false)
    val showCategoryDropdown: StateFlow<Boolean> = _showCategoryDropdown.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    val isEditMode: Boolean = accountToEdit != null

    val categories: List<String> = CategoryManager.getCategories()

    val isFormValid: Boolean
        get() = _name.value.isNotBlank() && _subtitle.value.isNotBlank()

    fun updateName(value: String) {
        _name.value = value
        _saveError.value = null
    }

    fun updateSubtitle(value: String) {
        _subtitle.value = value
        _saveError.value = null
    }

    fun updatePassword(value: String) {
        _password.value = value
    }

    fun updateNotes(value: String) {
        _notes.value = value
    }

    fun updateColor(value: ComposeColor) {
        _selectedColor.value = value
    }

    fun togglePasswordVisibility() {
        _passwordVisible.value = !_passwordVisible.value
    }

    fun openPasswordGenerator() {
        _showPasswordGenerator.value = true
    }

    fun closePasswordGenerator() {
        _showPasswordGenerator.value = false
    }

    fun setGeneratedPassword(pwd: String) {
        _password.value = pwd
        _showPasswordGenerator.value = false
    }

    fun openCategoryDropdown() {
        _showCategoryDropdown.value = true
    }

    fun closeCategoryDropdown() {
        _showCategoryDropdown.value = false
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        _showCategoryDropdown.value = false
    }

    fun clearSaveError() {
        _saveError.value = null
    }

    fun save() {
        if (!isFormValid) {
            _saveError.value = "Please fill in required fields"
            return
        }

        val currentAccount = accountToEdit
        if (isEditMode && currentAccount == null) {
            _saveError.value = "Account not found"
            return
        }

        viewModelScope.launch {
            try {
                AppLogger.d("AddAccountViewModel.save: isEditMode=$isEditMode, name=${_name.value}")
                if (isEditMode) {
                    val success = AccountManager.updateAccount(
                        currentAccount!!,
                        name = _name.value,
                        subtitle = _subtitle.value,
                        password = _password.value,
                        notes = _notes.value,
                        color = _selectedColor.value,
                        category = _selectedCategory.value
                    )
                    if (!success) {
                        AppLogger.e("AddAccountViewModel.save: updateAccount returned false")
                        _saveError.value = "Failed to update account"
                        return@launch
                    }
                } else {
                    val success = AccountManager.addAccount(
                        name = _name.value,
                        subtitle = _subtitle.value,
                        password = _password.value,
                        notes = _notes.value,
                        color = _selectedColor.value,
                        category = _selectedCategory.value
                    )
                    if (!success) {
                        AppLogger.e("AddAccountViewModel.save: addAccount returned false")
                        _saveError.value = "Failed to save account"
                        return@launch
                    }
                }
                AppLogger.d("AddAccountViewModel.save: success, navigating back")
                onNavigateBack()
            } catch (e: Exception) {
                AppLogger.e("AddAccountViewModel.save: exception", e)
                _saveError.value = e.message ?: "Save failed"
            }
        }
    }

    class Factory(
        private val onNavigateBack: () -> Unit,
        private val onSaveAccount: (name: String, subtitle: String, password: String, notes: String, color: ComposeColor, category: String) -> Unit,
        private val accountToEdit: Account? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!AddAccountViewModel::class.java.isAssignableFrom(modelClass)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            return AddAccountViewModel(onNavigateBack, onSaveAccount, accountToEdit) as T
        }
    }
}
