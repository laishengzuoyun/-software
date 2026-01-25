package com.example.firstapplication

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Tag::class, Note::class], version = 5, exportSchema = false)
abstract class NoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    
    companion object {
        @Volatile
        private var Instance: NoteDatabase? = null

        fun getDatabase(context: Context): NoteDatabase {
            // 如果Instance不为空，则返回它
            // 如果为null，则创建数据库实例
            return Instance ?: synchronized(this) {
                println("开始创建数据库实例")
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NoteDatabase::class.java,
                    "note_database"
                )
                    .fallbackToDestructiveMigration() // 版本更新时销毁旧表并创建新表
                    .allowMainThreadQueries() // 允许在主线程查询（仅用于调试）
                    .build()
                println("数据库实例创建成功")
                Instance = instance
                instance
            }
        }
    }
}