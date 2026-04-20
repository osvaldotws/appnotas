package com.example.notetakingapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.notetakingapp.data.model.*

@Database(
    entities = [
        Note::class, Category::class, Tag::class, NoteTagCrossRef::class,
        NoteVersion::class, SearchHistory::class, SmartFolder::class, Attachment::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun noteVersionDao(): NoteVersionDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun smartFolderDao(): SmartFolderDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create new tables for version 2
                
                // Note Versions table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS note_versions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        noteId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        categoryId INTEGER,
                        tags TEXT,
                        versionNumber INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        changeSummary TEXT,
                        isAutoSaved INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Search History table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS search_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        query TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        resultCount INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Smart Folders table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS smart_folders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT,
                        filterRules TEXT NOT NULL,
                        icon TEXT,
                        color TEXT NOT NULL DEFAULT '#2196F3',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Attachments table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS attachments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        noteId INTEGER NOT NULL,
                        uri TEXT NOT NULL,
                        type TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        fileSize INTEGER NOT NULL DEFAULT 0,
                        mimeType TEXT,
                        thumbnailUri TEXT,
                        createdAt INTEGER NOT NULL,
                        metadata TEXT
                    )
                """.trimIndent())

                // Add new columns to notes table (safe migration with error handling)
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN isEncrypted INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN reminderDate INTEGER") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN attachments TEXT") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN noteType TEXT NOT NULL DEFAULT 'text'") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN parentNoteId INTEGER") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN linkedNoteIds TEXT") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN version INTEGER NOT NULL DEFAULT 1") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN wordCount INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN characterCount INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN estimatedReadTime INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN location TEXT") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN recurrenceRule TEXT") }
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN lastBackupDate INTEGER") }

                // Add new columns to categories table
                runCatching { database.execSQL("ALTER TABLE categories ADD COLUMN parentId INTEGER") }
                runCatching { database.execSQL("ALTER TABLE categories ADD COLUMN description TEXT") }
                runCatching { database.execSQL("ALTER TABLE categories ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE categories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0") }

                // Add new columns to tags table
                runCatching { database.execSQL("ALTER TABLE tags ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE tags ADD COLUMN usageCount INTEGER NOT NULL DEFAULT 0") }
                runCatching { database.execSQL("ALTER TABLE tags ADD COLUMN createdAt INTEGER NOT NULL DEFAULT ${System.currentTimeMillis()}") }

                // Create indexes for better performance
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_isArchived ON notes(isArchived)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_isPinned ON notes(isPinned)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_categoryId ON notes(categoryId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_reminderDate ON notes(reminderDate)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_note_versions_noteId ON note_versions(noteId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_search_history_timestamp ON search_history(timestamp)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_attachments_noteId ON attachments(noteId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_categories_parentId ON categories(parentId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create additional indexes for better query performance
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_updatedAt ON notes(updatedAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_createdAt ON notes(createdAt)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tags_name ON tags(name)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add deletedAt column for Recycle Bin / Trash feature
                runCatching { database.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER") }
                
                // Create index on deletedAt for efficient trash queries
                database.execSQL("CREATE INDEX IF NOT EXISTS index_notes_deletedAt ON notes(deletedAt)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "note_database"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                // Fallback to destructive migration if schema mismatch occurs
                // This ensures app works even if migration fails unexpectedly
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
