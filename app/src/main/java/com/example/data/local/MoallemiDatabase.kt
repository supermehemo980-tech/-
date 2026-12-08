package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookEntity
import com.example.data.model.LessonEntity
import com.example.data.model.StudentProfile

@Database(
    entities = [StudentProfile::class, BookEntity::class, LessonEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MoallemiDatabase : RoomDatabase() {
    abstract fun dao(): MoallemiDao

    companion object {
        @Volatile
        private var instance: MoallemiDatabase? = null

        fun getInstance(context: Context): MoallemiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoallemiDatabase::class.java,
                    "moallemi_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
