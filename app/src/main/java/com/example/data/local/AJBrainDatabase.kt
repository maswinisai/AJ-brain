package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        TaskEntity::class,
        ProjectEntity::class,
        FileItemEntity::class,
        ClipboardEntity::class,
        VaultEntryEntity::class,
        ChatMessageEntity::class,
        OpsItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AJBrainDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun projectDao(): ProjectDao
    abstract fun fileHubDao(): FileHubDao
    abstract fun clipboardDao(): ClipboardDao
    abstract fun vaultDao(): VaultDao
    abstract fun chatDao(): ChatDao
    abstract fun opsItemDao(): OpsItemDao

    companion object {
        @Volatile
        private var INSTANCE: AJBrainDatabase? = null

        fun getInstance(context: Context): AJBrainDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AJBrainDatabase::class.java,
                    "aj_brain_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
