package com.example.myapplication.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

    @Dao
interface AccountDao {
    @Transaction
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    fun getAllAccounts(): Flow<List<AccountEntity>>

    @Transaction
    @Query("SELECT * FROM accounts ORDER BY id ASC")
    suspend fun getAllAccountsOnce(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Int): AccountEntity?

    @Query("UPDATE accounts SET category = :newCategory WHERE category = :oldCategory")
    suspend fun updateAccountsCategory(oldCategory: String, newCategory: String)

    @Query("DELETE FROM accounts WHERE category = :category")
    suspend fun deleteAccountsByCategory(category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Transaction
    open suspend fun replaceAllAccounts(accounts: List<AccountEntity>) {
        deleteAllAccounts()
        if (accounts.isNotEmpty()) {
            insertAccounts(accounts)
        }
    }

    @Transaction
    suspend fun replaceAllAccountsAtomic(accounts: List<AccountEntity>) {
        val tempAccounts = accounts.map { it.copy(id = -(it.id + 1)) }
        insertAccounts(tempAccounts)
        deleteAllAccounts()
        if (accounts.isNotEmpty()) {
            insertAccounts(accounts)
        }
    }

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAllAccounts()
}
