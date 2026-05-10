package com.example.myapplication.data

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Immutable
data class Account(
    val id: Int,
    val name: String,
    val subtitle: String,
    val password: String,
    val notes: String,
    val color: Color,
    val initial: String,
    val category: String,
    val faviconUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false
)

private val managerJob = SupervisorJob()
private val managerScope = CoroutineScope(Dispatchers.IO + managerJob)
private val replaceAccountsMutex = Mutex()

object AccountManager {
    private val database by lazy { DatabaseProvider.database }

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accountsFlow: StateFlow<List<Account>> = _accounts.asStateFlow()

    fun init() {
        observeAccounts()
    }

    private fun observeAccounts() {
        managerScope.launch {
            database.accountDao().getAllAccounts()
                .retry(3) { cause ->
                    AppLogger.e("AccountManager: Flow collection failed, retrying in 5s", cause)
                    delay(5000)
                    true
                }
                .catch {
                    AppLogger.e("AccountManager: Flow collection failed permanently", it)
                    emit(emptyList())
                }
                .collect { entities ->
                    _accounts.value = entities.map { it.toAccount() }
                }
        }
    }

    suspend fun addAccount(
        name: String,
        subtitle: String,
        password: String,
        notes: String,
        color: Color,
        category: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            database.accountDao().insertAccount(
                AccountEntity(
                    name = name,
                    subtitle = subtitle,
                    password = password,
                    notes = notes,
                    colorValue = color.value.toInt(),
                    initial = name.firstOrNull()?.toString() ?: "?",
                    category = category,
                    faviconUrl = FaviconManager.getFaviconUrl(subtitle)
                )
            )
            true
        } catch (e: Exception) {
            AppLogger.e("AccountManager: addAccount failed", e)
            false
        }
    }

    suspend fun insertAccountDirect(
        name: String,
        subtitle: String,
        password: String,
        notes: String,
        color: Color,
        category: String,
        faviconUrl: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        database.accountDao().insertAccount(
            AccountEntity(
                name = name,
                subtitle = subtitle,
                password = password,
                notes = notes,
                colorValue = color.value.toInt(),
                initial = name.firstOrNull()?.toString() ?: "?",
                category = category,
                faviconUrl = faviconUrl ?: FaviconManager.getFaviconUrl(subtitle),
                updatedAt = updatedAt
            )
        )
    }

    fun deleteAccount(account: Account) {
        managerScope.launch {
            database.accountDao().deleteAccount(account.toEntity())
        }
    }

    suspend fun deleteAccountById(id: Int) {
        val account = database.accountDao().getAccountById(id) ?: return
        database.accountDao().deleteAccount(account)
    }

    suspend fun updateAccount(
        oldAccount: Account,
        name: String,
        subtitle: String,
        password: String,
        notes: String,
        color: Color,
        category: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            database.accountDao().insertAccount(
                AccountEntity(
                    id = oldAccount.id,
                    name = name,
                    subtitle = subtitle,
                    password = password,
                    notes = notes,
                    colorValue = color.value.toInt(),
                    initial = name.firstOrNull()?.toString() ?: oldAccount.initial,
                    category = category,
                    faviconUrl = FaviconManager.getFaviconUrl(subtitle),
                    updatedAt = System.currentTimeMillis()
                )
            )
            true
        } catch (e: Exception) {
            AppLogger.e("AccountManager: updateAccount failed", e)
            false
        }
    }

    suspend fun insertAccounts(accounts: List<AccountEntity>) {
        database.accountDao().insertAccounts(accounts)
    }

    suspend fun clearAllAccounts() {
        database.accountDao().deleteAllAccounts()
    }

    suspend fun replaceAllAccounts(accounts: List<AccountEntity>) {
        replaceAccountsMutex.withLock {
            database.accountDao().replaceAllAccounts(accounts)
        }
    }

    suspend fun mergeAccounts(importedAccounts: List<AccountEntity>) {
        replaceAccountsMutex.withLock {
            val existingAccounts = database.accountDao().getAllAccountsOnce()
            val existingByName = existingAccounts.associateBy { "${it.name}|${it.subtitle}" }
            val mergedList = mutableListOf<AccountEntity>()

            for (imported in importedAccounts) {
                val key = "${imported.name}|${imported.subtitle}"
                val existing = existingByName[key]
                if (existing != null) {
                    mergedList.add(existing.copy(
                        password = imported.password,
                        notes = imported.notes,
                        colorValue = imported.colorValue,
                        category = imported.category,
                        faviconUrl = imported.faviconUrl,
                        updatedAt = System.currentTimeMillis(),
                        favorite = imported.favorite || existing.favorite
                    ))
                } else {
                    mergedList.add(imported)
                }
            }

            for (existing in existingAccounts) {
                val key = "${existing.name}|${existing.subtitle}"
                if (importedAccounts.none { "${it.name}|${it.subtitle}" == key }) {
                    mergedList.add(existing)
                }
            }

            database.accountDao().replaceAllAccounts(mergedList)
        }
    }

    private suspend fun getAllAccountsOnce(): List<AccountEntity> {
        return withContext(Dispatchers.IO) {
            database.accountDao().getAllAccountsOnce()
        }
    }

    suspend fun updateAccountFromRepository(
        id: Int,
        name: String,
        subtitle: String,
        password: String,
        notes: String,
        color: Color,
        category: String,
        oldInitial: String,
        updatedAt: Long
    ) {
        database.accountDao().insertAccount(
            AccountEntity(
                id = id,
                name = name,
                subtitle = subtitle,
                password = password,
                notes = notes,
                colorValue = color.value.toInt(),
                initial = name.firstOrNull()?.toString() ?: oldInitial,
                category = category,
                faviconUrl = FaviconManager.getFaviconUrl(subtitle),
                updatedAt = updatedAt
            )
        )
    }

    suspend fun renameAccountsCategory(oldCategory: String, newCategory: String) {
        database.accountDao().updateAccountsCategory(oldCategory, newCategory)
    }

    suspend fun deleteAccountsByCategory(category: String) {
        database.accountDao().deleteAccountsByCategory(category)
    }

    fun toggleFavorite(account: Account) {
        managerScope.launch {
            try {
                database.accountDao().insertAccount(
                    AccountEntity(
                        id = account.id,
                        name = account.name,
                        subtitle = account.subtitle,
                        password = account.password,
                        notes = account.notes,
                        colorValue = account.color.value.toInt(),
                        initial = account.initial,
                        category = account.category,
                        faviconUrl = account.faviconUrl,
                        updatedAt = account.updatedAt,
                        favorite = !account.favorite
                    )
                )
            } catch (e: Exception) {
                AppLogger.e("AccountManager: toggleFavorite failed", e)
                throw e
            }
        }
    }

    fun cancel() {
        managerJob.cancel()
    }
}

@Composable
fun rememberAccounts(): StateFlow<List<Account>> {
    return remember { AccountManager.accountsFlow }
}
