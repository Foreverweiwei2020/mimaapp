package com.example.myapplication.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val subtitle: String,
    val password: String,
    val notes: String,
    val colorValue: Int,
    val initial: String,
    val category: String,
    val faviconUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val favorite: Boolean = false
)
