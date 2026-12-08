package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.BookEntity
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LessonEntity
import com.example.data.model.StudentProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val age: Long = 15L,
    val grade: String = "Grade 10",
    val hobbies: List<String> = emptyList(),
    val challenges: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val xp: Long = 0L,
    val coins: Long = 25L,
    val streakDays: Long = 1L,
    val lastStudyEpochDay: Long = 0L,
    val unlockedBadges: List<String> = emptyList(),
    val themeMode: String = "WARM_PAPER",
    val accentStyle: String = "EMERALD",
    val buttonShape: String = "ROUNDED",
    val fontScale: String = "STANDARD",
    val soundEnabled: Boolean = true,
    val teacherPersona: String = "LAYLA",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StudentProfile = StudentProfile(
        id = 1,
        name = name,
        age = age.toInt(),
        grade = grade,
        hobbiesCsv = hobbies.joinToString("|"),
        challengesCsv = challenges.joinToString("|"),
        onboardingCompleted = onboardingCompleted,
        xp = xp.toInt(),
        coins = coins.toInt(),
        streakDays = streakDays.toInt(),
        lastStudyEpochDay = lastStudyEpochDay,
        unlockedBadgesCsv = unlockedBadges.joinToString("|"),
        themeMode = themeMode,
        accentStyle = accentStyle,
        buttonShape = buttonShape,
        fontScale = fontScale,
        soundEnabled = soundEnabled,
        teacherPersona = teacherPersona
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreBook(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val fileName: String = "",
    val localPath: String = "",
    val pageCount: Long = 1L,
    val processedPages: Long = 1L,
    val totalLessons: Long = 1L,
    val readyLessons: Long = 1L,
    val processingComplete: Boolean = false,
    val thumbnailPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): BookEntity = BookEntity(
        id = id.toLongOrNull() ?: id.hashCode().toLong().and(0x7FFFFFFFL),
        title = title,
        fileName = fileName,
        localPath = localPath,
        pageCount = pageCount.toInt(),
        processedPages = processedPages.toInt(),
        totalLessons = totalLessons.toInt(),
        readyLessons = readyLessons.toInt(),
        isProcessingComplete = processingComplete,
        thumbnailPath = thumbnailPath,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val lessonIndex: Long = 1L,
    val title: String = "",
    val startPage: Long = 1L,
    val endPage: Long = 1L,
    val topicFocus: String = "",
    val ready: Boolean = false,
    val explanationRead: Boolean = false,
    val understandingPassed: Boolean = false,
    val studentExplanation: String = "",
    val understandingFeedback: String = "",
    val quizCompleted: Boolean = false,
    val quizScore: Long = 0L,
    val totalQuestions: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLeaderboardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreMoallemiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(userId: String, profile: StudentProfile): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user write rejected" }
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            val safeName = profile.name.take(60)
            val safeGrade = profile.grade.ifBlank { "Grade 10" }.take(40)
            val safeHobbies = profile.hobbies.take(3)
            val safeChallenges = profile.challenges.map { it.key }.take(4)
            val safeBadges = profile.unlockedBadges.toList().take(10)

            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "age" to profile.age.coerceIn(7, 99).toLong(),
                    "grade" to safeGrade,
                    "hobbies" to safeHobbies,
                    "challenges" to safeChallenges,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "xp" to profile.xp.coerceAtLeast(0).toLong(),
                    "coins" to profile.coins.coerceAtLeast(0).toLong(),
                    "streakDays" to profile.streakDays.coerceAtLeast(0).toLong(),
                    "lastStudyEpochDay" to profile.lastStudyEpochDay.coerceAtLeast(0L),
                    "unlockedBadges" to safeBadges,
                    "themeMode" to profile.themeMode,
                    "accentStyle" to profile.accentStyle,
                    "buttonShape" to profile.buttonShape,
                    "fontScale" to profile.fontScale,
                    "soundEnabled" to profile.soundEnabled,
                    "teacherPersona" to profile.teacherPersona,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "name" to safeName,
                    "age" to profile.age.coerceIn(7, 99).toLong(),
                    "grade" to safeGrade,
                    "hobbies" to safeHobbies,
                    "challenges" to safeChallenges,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "xp" to profile.xp.coerceAtLeast(0).toLong(),
                    "coins" to profile.coins.coerceAtLeast(0).toLong(),
                    "streakDays" to profile.streakDays.coerceAtLeast(0).toLong(),
                    "lastStudyEpochDay" to profile.lastStudyEpochDay.coerceAtLeast(0L),
                    "unlockedBadges" to safeBadges,
                    "themeMode" to profile.themeMode,
                    "accentStyle" to profile.accentStyle,
                    "buttonShape" to profile.buttonShape,
                    "fontScale" to profile.fontScale,
                    "soundEnabled" to profile.soundEnabled,
                    "teacherPersona" to profile.teacherPersona,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            syncLeaderboardEntry(uid, profile)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboardEntry(uid: String, profile: StudentProfile) {
        if (!profile.onboardingCompleted) return
        val path = "leaderboard/$uid"
        try {
            val docRef = db.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            val displayName = profile.name.ifBlank { "Student" }.take(60)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "level" to profile.currentLevel.toLong(),
                        "xp" to profile.xp.coerceAtLeast(0).toLong(),
                        "streakDays" to profile.streakDays.coerceAtLeast(0).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "level" to profile.currentLevel.toLong(),
                        "xp" to profile.xp.coerceAtLeast(0).toLong(),
                        "streakDays" to profile.streakDays.coerceAtLeast(0).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    fun observeLeaderboard(currentUserId: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .orderBy("xp", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreLeaderboardDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.mapIndexed { idx, doc ->
                        LeaderboardEntry(
                            rank = idx + 1,
                            name = doc.displayName,
                            level = doc.level.toInt(),
                            xp = doc.xp.toInt(),
                            streakDays = doc.streakDays.toInt(),
                            isCurrentUser = doc.userId == currentUserId
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncBook(userId: String, localBookId: Long, book: BookEntity): Result<Unit> {
        val docId = "book_$localBookId"
        val path = "users/$userId/books/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("books").document(docId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to book.title.take(120).ifBlank { "Study Book" },
                    "fileName" to book.fileName.take(160).ifBlank { "book.pdf" },
                    "localPath" to book.localPath.take(500),
                    "pageCount" to book.pageCount.coerceIn(1, 5000).toLong(),
                    "processedPages" to book.processedPages.coerceIn(0, 5000).toLong(),
                    "totalLessons" to book.totalLessons.coerceIn(1, 50).toLong(),
                    "readyLessons" to book.readyLessons.coerceIn(0, 50).toLong(),
                    "processingComplete" to book.isProcessingComplete,
                    "thumbnailPath" to book.thumbnailPath?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "processedPages" to book.processedPages.coerceIn(0, 5000).toLong(),
                    "readyLessons" to book.readyLessons.coerceIn(0, 50).toLong(),
                    "processingComplete" to book.isProcessingComplete,
                    "thumbnailPath" to book.thumbnailPath?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBook(userId: String, localBookId: Long): Result<Unit> {
        val docId = "book_$localBookId"
        val path = "users/$userId/books/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("books").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLesson(userId: String, localBookId: Long, lesson: LessonEntity): Result<Unit> {
        val docId = "lesson_${localBookId}_${lesson.lessonIndex}"
        val path = "users/$userId/lessons/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("lessons").document(docId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "bookId" to "book_$localBookId",
                    "lessonIndex" to lesson.lessonIndex.coerceIn(1, 100).toLong(),
                    "title" to lesson.title.take(160).ifBlank { "Lesson" },
                    "startPage" to lesson.startPage.coerceIn(1, 5000).toLong(),
                    "endPage" to lesson.endPage.coerceIn(1, 5000).toLong(),
                    "topicFocus" to lesson.topicFocus.take(160).ifBlank { "Core Concepts" },
                    "ready" to lesson.isReady,
                    "explanationRead" to lesson.isExplanationRead,
                    "understandingPassed" to lesson.isUnderstandingPassed,
                    "studentExplanation" to lesson.studentExplanation.take(2000),
                    "understandingFeedback" to lesson.understandingFeedback.take(2000),
                    "quizCompleted" to lesson.quizCompleted,
                    "quizScore" to lesson.quizScore.coerceIn(0, 50).toLong(),
                    "totalQuestions" to lesson.totalQuestions.coerceIn(1, 50).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "ready" to lesson.isReady,
                    "explanationRead" to lesson.isExplanationRead,
                    "understandingPassed" to lesson.isUnderstandingPassed,
                    "studentExplanation" to lesson.studentExplanation.take(2000),
                    "understandingFeedback" to lesson.understandingFeedback.take(2000),
                    "quizCompleted" to lesson.quizCompleted,
                    "quizScore" to lesson.quizScore.coerceIn(0, 50).toLong(),
                    "totalQuestions" to lesson.totalQuestions.coerceIn(1, 50).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
