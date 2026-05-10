package com.example.myapplication.data

import android.content.Context

object DatabaseProvider {
    private var _database: AppDatabase? = null
    val database: AppDatabase
        get() = _database ?: throw IllegalStateException(
            "Database not initialized. Call DatabaseProvider.init(context) in MyApplication.onCreate()."
        )

    fun init(context: Context) {
        _database = AppDatabase.getInstance(context)
    }
}
