package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BookEntity
import com.example.data.model.LessonEntity
import com.example.data.model.StudentProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface MoallemiDao {
    @Query("SELECT * FROM student_profile WHERE id = 1")
    fun observeProfile(): Flow<StudentProfile?>

    @Query("SELECT * FROM student_profile WHERE id = 1")
    suspend fun getProfileOnce(): StudentProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: StudentProfile)

    @Query("SELECT * FROM books ORDER BY createdAtMillis DESC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getBookOnce(bookId: Long): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity): Long

    @Update
    suspend fun updateBook(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Query("SELECT * FROM lessons WHERE bookId = :bookId ORDER BY lessonIndex ASC")
    fun observeLessonsForBook(bookId: Long): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    fun observeLesson(lessonId: Long): Flow<LessonEntity?>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    suspend fun getLessonOnce(lessonId: Long): LessonEntity?

    @Query("SELECT * FROM lessons WHERE bookId = :bookId ORDER BY lessonIndex ASC")
    suspend fun getLessonsForBookOnce(bookId: Long): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Update
    suspend fun updateLesson(lesson: LessonEntity)

    @Query("SELECT COUNT(*) FROM lessons WHERE quizCompleted = 1")
    fun observeCompletedLessonCount(): Flow<Int>
}
