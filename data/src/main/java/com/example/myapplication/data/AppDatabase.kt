package com.example.myapplication.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import net.sqlcipher.database.SupportFactory

private const val MIGRATION_TIMESTAMP = 1704067200000L // 2024-01-01 00:00:00 UTC

@Database(entities = [AccountEntity::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun safeAddColumn(db: SupportSQLiteDatabase, table: String, column: String, defaultValue: String, type: String = "TEXT") {
            val cursor = db.query("PRAGMA table_info($table)")
            val columns = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex >= 0) columns.add(cursor.getString(nameIndex))
            }
            cursor.close()
            if (!columns.contains(column)) {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $type NOT NULL DEFAULT $defaultValue")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val passphrase = DatabaseKeyManager.getPassphrase()
                val factory = SupportFactory(passphrase)

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .openHelperFactory(factory)
                    .addMigrations(object : Migration(1, 2) {
                        override fun migrate(database: SupportSQLiteDatabase) {
                            safeAddColumn(database, "accounts", "category", "'默认'")
                        }
                    })
                    .addMigrations(object : Migration(2, 3) {
                        override fun migrate(database: SupportSQLiteDatabase) {
                            safeAddColumn(database, "accounts", "faviconUrl", "''")
                        }
                    })
                    .addMigrations(object : Migration(3, 4) {
                        override fun migrate(database: SupportSQLiteDatabase) {
                            safeAddColumn(database, "accounts", "updatedAt", "$MIGRATION_TIMESTAMP", "INTEGER")
                        }
                    })
                    .addMigrations(object : Migration(4, 5) {
                        override fun migrate(database: SupportSQLiteDatabase) {
                            safeAddColumn(database, "accounts", "favorite", "0", "INTEGER")
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
