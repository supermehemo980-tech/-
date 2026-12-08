package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.TeacherAiRepository
import com.example.data.local.MoallemiDao
import com.example.data.local.ParsedPdfInfo
import com.example.data.local.PdfProcessor
import com.example.data.model.AccentStyle
import com.example.data.model.AppThemeMode
import com.example.data.model.BadgeType
import com.example.data.model.BookEntity
import com.example.data.model.ButtonShapeStyle
import com.example.data.model.FontScaleOption
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LearningChallenge
import com.example.data.model.LessonEntity
import com.example.data.model.LessonExplanationResult
import com.example.data.model.QuizQuestion
import com.example.data.model.StudentProfile
import com.example.data.model.TeacherPersona
import com.example.data.model.UnderstandingEvaluation
import com.example.data.remote.FirestoreMoallemiRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LearningStage {
    EXPLANATION,
    UNDERSTANDING_CHECK,
    QUIZ,
    CELEBRATION
}

data class ActiveLessonSession(
    val lessonId: Long = 0L,
    val book: BookEntity? = null,
    val lesson: LessonEntity? = null,
    val stage: LearningStage = LearningStage.EXPLANATION,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val explanation: LessonExplanationResult? = null,
    val analogyVariant: Int = 0,
    val studentExplanationInput: String = "",
    val evaluation: UnderstandingEvaluation? = null,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val optionSubmitted: Boolean = false,
    val correctCount: Int = 0,
    val earnedXpThisSession: Int = 0,
    val earnedCoinsThisSession: Int = 0,
    val newlyUnlockedBadge: BadgeType? = null
)

class MoallemiViewModel(
    private val currentUserId: String,
    private val dao: MoallemiDao,
    private val pdfProcessor: PdfProcessor,
    private val aiRepository: TeacherAiRepository,
    private val firestoreRepo: FirestoreMoallemiRepository
) : ViewModel() {

    val profile: StateFlow<StudentProfile> = dao.observeProfile()
        .map { it ?: StudentProfile() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = StudentProfile()
        )

    val books: StateFlow<List<BookEntity>> = dao.observeBooks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val completedLessonsCount: StateFlow<Int> = dao.observeCompletedLessonCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val leaderboard: StateFlow<List<LeaderboardEntry>> = firestoreRepo.observeLeaderboard(currentUserId)
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            Log.w("MoallemiVM", "Leaderboard stream error", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _isImportingPdf = MutableStateFlow(false)
    val isImportingPdf: StateFlow<Boolean> = _isImportingPdf.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _session = MutableStateFlow(ActiveLessonSession())
    val session: StateFlow<ActiveLessonSession> = _session.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    init {
        ensureProfileInitialized()
        observeRemoteProfileSync()
    }

    private fun observeRemoteProfileSync() {
        viewModelScope.launch {
            firestoreRepo.observeProfile(currentUserId)
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    Log.w("MoallemiVM", "Remote profile sync error", error)
                }
                .collectLatest { remote ->
                    if (remote != null) {
                        val local = dao.getProfileOnce()
                        if (local == null || (!local.onboardingCompleted && remote.onboardingCompleted)) {
                            dao.upsertProfile(remote.toDomain())
                        }
                    }
                }
        }
    }

    private fun ensureProfileInitialized() {
        viewModelScope.launch {
            val existing = dao.getProfileOnce()
            if (existing == null) {
                dao.upsertProfile(StudentProfile())
            } else {
                refreshDailyStreak(existing)
            }
        }
    }

    private suspend fun persistProfileBoth(updated: StudentProfile) {
        dao.upsertProfile(updated)
        firestoreRepo.saveProfile(currentUserId, updated).onFailure { err ->
            Log.w("MoallemiVM", "Firestore profile sync failed: ${err.message}")
        }
    }

    private suspend fun refreshDailyStreak(current: StudentProfile) {
        val today = LocalDate.now().toEpochDay()
        val last = current.lastStudyEpochDay
        if (last == 0L) {
            persistProfileBoth(current.copy(lastStudyEpochDay = today, streakDays = 1))
        } else if (today - last == 1L) {
            val updatedStreak = current.streakDays + 1
            val updatedBadges = if (updatedStreak >= 3) {
                (current.unlockedBadges + BadgeType.STREAK_IGNITED.id).joinToString("|")
            } else {
                current.unlockedBadgesCsv
            }
            persistProfileBoth(
                current.copy(
                    streakDays = updatedStreak,
                    lastStudyEpochDay = today,
                    unlockedBadgesCsv = updatedBadges
                )
            )
        } else if (today - last > 1L) {
            persistProfileBoth(current.copy(streakDays = 1, lastStudyEpochDay = today))
        }
    }

    fun clearImportError() {
        _importError.value = null
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun completeOnboarding(
        name: String,
        age: Int,
        grade: String,
        hobbies: List<String>,
        challenges: List<LearningChallenge>,
        persona: TeacherPersona
    ) {
        viewModelScope.launch {
            val current = dao.getProfileOnce() ?: StudentProfile()
            val today = LocalDate.now().toEpochDay()
            val updated = current.copy(
                name = name.trim().ifBlank { "Student" },
                age = age.coerceIn(7, 99),
                grade = grade.trim().ifBlank { "Grade 10" },
                hobbiesCsv = hobbies.take(3).joinToString("|"),
                challengesCsv = challenges.joinToString("|") { it.key },
                teacherPersona = persona.name,
                onboardingCompleted = true,
                lastStudyEpochDay = today,
                xp = current.xp + 50,
                coins = current.coins + 25
            )
            persistProfileBoth(updated)
            playSuccessTone(current.soundEnabled)
        }
    }

    fun updateVisualSettings(
        themeMode: AppThemeMode? = null,
        accentStyle: AccentStyle? = null,
        buttonShapeStyle: ButtonShapeStyle? = null,
        fontScaleOption: FontScaleOption? = null,
        soundEnabled: Boolean? = null,
        teacherPersona: TeacherPersona? = null,
        hobbies: List<String>? = null,
        challenges: List<LearningChallenge>? = null
    ) {
        viewModelScope.launch {
            val current = dao.getProfileOnce() ?: StudentProfile()
            val updated = current.copy(
                themeMode = themeMode?.name ?: current.themeMode,
                accentStyle = accentStyle?.name ?: current.accentStyle,
                buttonShape = buttonShapeStyle?.name ?: current.buttonShape,
                fontScale = fontScaleOption?.name ?: current.fontScale,
                soundEnabled = soundEnabled ?: current.soundEnabled,
                teacherPersona = teacherPersona?.name ?: current.teacherPersona,
                hobbiesCsv = hobbies?.take(3)?.joinToString("|") ?: current.hobbiesCsv,
                challengesCsv = challenges?.joinToString("|") { it.key } ?: current.challengesCsv
            )
            persistProfileBoth(updated)
        }
    }

    fun importPdf(uri: Uri, onImported: (Long) -> Unit) {
        viewModelScope.launch {
            _isImportingPdf.value = true
            _importError.value = null
            try {
                val parsed = pdfProcessor.importPdfFromUri(uri)
                val bookId = persistParsedBookAndStartProgressiveIndexing(parsed)
                _isImportingPdf.value = false
                onImported(bookId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "PDF import failed", e)
                _isImportingPdf.value = false
                _importError.value = e.localizedMessage ?: "Failed to read the PDF file."
            }
        }
    }

    fun loadStarterPdf(onImported: (Long) -> Unit) {
        viewModelScope.launch {
            _isImportingPdf.value = true
            _importError.value = null
            try {
                val parsed = pdfProcessor.generateAndImportStarterPdf()
                val bookId = persistParsedBookAndStartProgressiveIndexing(parsed)
                _isImportingPdf.value = false
                onImported(bookId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "Starter PDF generation failed", e)
                _isImportingPdf.value = false
                _importError.value = e.localizedMessage ?: "Could not load starter PDF."
            }
        }
    }

    private suspend fun persistParsedBookAndStartProgressiveIndexing(parsed: ParsedPdfInfo): Long {
        val totalLessons = parsed.lessonPlans.size
        val bookEntity = BookEntity(
            title = parsed.displayTitle,
            fileName = parsed.fileName,
            localPath = parsed.localPdfPath,
            pageCount = parsed.pageCount,
            processedPages = parsed.lessonPlans.firstOrNull()?.endPage ?: parsed.pageCount,
            totalLessons = totalLessons,
            readyLessons = 1,
            isProcessingComplete = totalLessons <= 1,
            thumbnailPath = parsed.thumbnailPath
        )
        val bookId = dao.insertBook(bookEntity)
        val savedBook = bookEntity.copy(id = bookId)
        firestoreRepo.syncBook(currentUserId, bookId, savedBook)

        val lessonEntities = parsed.lessonPlans.mapIndexed { idx, plan ->
            LessonEntity(
                bookId = bookId,
                lessonIndex = plan.index,
                title = plan.title,
                startPage = plan.startPage,
                endPage = plan.endPage,
                topicFocus = plan.topicFocus,
                isReady = idx == 0
            )
        }
        dao.insertLessons(lessonEntities)
        lessonEntities.forEach { lesson ->
            firestoreRepo.syncLesson(currentUserId, bookId, lesson)
        }

        val currentProfile = dao.getProfileOnce() ?: StudentProfile()
        if (!currentProfile.unlockedBadges.contains(BadgeType.FIRST_BOOK.id)) {
            val badges = (currentProfile.unlockedBadges + BadgeType.FIRST_BOOK.id).joinToString("|")
            persistProfileBoth(
                currentProfile.copy(
                    unlockedBadgesCsv = badges,
                    xp = currentProfile.xp + BadgeType.FIRST_BOOK.xpReward,
                    coins = currentProfile.coins + 20
                )
            )
            _toastBanner.value = "Badge Unlocked: ${BadgeType.FIRST_BOOK.title} (+${BadgeType.FIRST_BOOK.xpReward} XP)"
        }

        if (totalLessons > 1) {
            launchProgressiveIndexing(bookId)
        }
        return bookId
    }

    private fun launchProgressiveIndexing(bookId: Long) {
        viewModelScope.launch {
            val lessons = dao.getLessonsForBookOnce(bookId)
            for (i in 1 until lessons.size) {
                delay(1800L)
                val latestBook = dao.getBookOnce(bookId) ?: return@launch
                val targetLesson = dao.getLessonOnce(lessons[i].id) ?: continue
                val updatedLesson = targetLesson.copy(isReady = true)
                dao.updateLesson(updatedLesson)
                firestoreRepo.syncLesson(currentUserId, bookId, updatedLesson)

                val readyCount = i + 1
                val complete = readyCount >= lessons.size
                val updatedBook = latestBook.copy(
                    readyLessons = readyCount,
                    processedPages = targetLesson.endPage,
                    isProcessingComplete = complete
                )
                dao.updateBook(updatedBook)
                firestoreRepo.syncBook(currentUserId, bookId, updatedBook)
            }
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch {
            dao.deleteBook(bookId)
            firestoreRepo.deleteBook(currentUserId, bookId)
        }
    }

    fun observeBook(bookId: Long): Flow<BookEntity?> = dao.observeBook(bookId)

    fun observeLessons(bookId: Long): Flow<List<LessonEntity>> = dao.observeLessonsForBook(bookId)

    suspend fun loadPdfPageBitmap(localPdfPath: String, pageIndex: Int): Bitmap? {
        return pdfProcessor.renderPageBitmap(localPdfPath, pageIndex)
    }

    fun startLessonSession(lessonId: Long) {
        viewModelScope.launch {
            _session.value = ActiveLessonSession(lessonId = lessonId, isLoading = true)
            val lesson = dao.getLessonOnce(lessonId)
            val book = lesson?.let { dao.getBookOnce(it.bookId) }
            if (lesson == null || book == null) {
                _session.value = ActiveLessonSession(
                    lessonId = lessonId,
                    isLoading = false,
                    errorMessage = "Lesson not found."
                )
                return@launch
            }
            try {
                val currentProfile = dao.getProfileOnce() ?: StudentProfile()
                val pageBitmap = pdfProcessor.renderPageBitmap(book.localPath, (lesson.startPage - 1).coerceAtLeast(0), targetWidth = 850)
                val explanation = aiRepository.generateLessonExplanation(
                    bookTitle = book.title,
                    lessonTitle = lesson.title,
                    topicFocus = lesson.topicFocus,
                    startPage = lesson.startPage,
                    endPage = lesson.endPage,
                    profile = currentProfile,
                    analogyVariant = 0,
                    pageBitmap = pageBitmap
                )
                val updatedLesson = lesson.copy(isExplanationRead = true)
                dao.updateLesson(updatedLesson)
                firestoreRepo.syncLesson(currentUserId, book.id, updatedLesson)

                _session.value = ActiveLessonSession(
                    lessonId = lessonId,
                    book = book,
                    lesson = updatedLesson,
                    stage = LearningStage.EXPLANATION,
                    isLoading = false,
                    explanation = explanation,
                    studentExplanationInput = lesson.studentExplanation
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("MoallemiVM", "Lesson explanation timed out", e)
                _session.value = ActiveLessonSession(
                    lessonId = lessonId,
                    book = book,
                    lesson = lesson,
                    isLoading = false,
                    errorMessage = "Gemini timed out while explaining this page. Please tap retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "Lesson explanation failed", e)
                _session.value = ActiveLessonSession(
                    lessonId = lessonId,
                    book = book,
                    lesson = lesson,
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Failed to generate AI explanation."
                )
            }
        }
    }

    fun requestAnotherHobbyAnalogy() {
        val state = _session.value
        val lesson = state.lesson ?: return
        val book = state.book ?: return
        viewModelScope.launch {
            _session.value = state.copy(isLoading = true, errorMessage = null)
            try {
                val nextVariant = state.analogyVariant + 1
                val currentProfile = dao.getProfileOnce() ?: StudentProfile()
                val pageBitmap = pdfProcessor.renderPageBitmap(book.localPath, (lesson.startPage - 1).coerceAtLeast(0), targetWidth = 850)
                val explanation = aiRepository.generateLessonExplanation(
                    bookTitle = book.title,
                    lessonTitle = lesson.title,
                    topicFocus = lesson.topicFocus,
                    startPage = lesson.startPage,
                    endPage = lesson.endPage,
                    profile = currentProfile,
                    analogyVariant = nextVariant,
                    pageBitmap = pageBitmap
                )
                _session.value = _session.value.copy(
                    isLoading = false,
                    analogyVariant = nextVariant,
                    explanation = explanation
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("MoallemiVM", "Analogy switch timed out", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = "Timed out switching analogy. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "Analogy switch failed", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to switch analogy.")
            }
        }
    }

    fun proceedToUnderstandingCheck() {
        _session.value = _session.value.copy(stage = LearningStage.UNDERSTANDING_CHECK, errorMessage = null)
    }

    fun backToExplanation() {
        _session.value = _session.value.copy(stage = LearningStage.EXPLANATION, errorMessage = null)
    }

    fun updateStudentExplanationInput(text: String) {
        _session.value = _session.value.copy(studentExplanationInput = text)
    }

    fun submitUnderstandingCheck() {
        val state = _session.value
        val lesson = state.lesson ?: return
        val book = state.book ?: return
        viewModelScope.launch {
            _session.value = state.copy(isLoading = true, errorMessage = null)
            try {
                val currentProfile = dao.getProfileOnce() ?: StudentProfile()
                val result = aiRepository.evaluateUnderstanding(
                    lessonTitle = lesson.title,
                    topicFocus = lesson.topicFocus,
                    studentAnswer = state.studentExplanationInput,
                    profile = currentProfile
                )
                val updatedLesson = lesson.copy(
                    isUnderstandingPassed = result.passed || lesson.isUnderstandingPassed,
                    studentExplanation = state.studentExplanationInput,
                    understandingFeedback = result.feedback
                )
                dao.updateLesson(updatedLesson)
                firestoreRepo.syncLesson(currentUserId, book.id, updatedLesson)

                if (result.passed) {
                    playSuccessTone(currentProfile.soundEnabled)
                    val updatedBadges = (currentProfile.unlockedBadges +
                        BadgeType.DEEP_THINKER.id +
                        BadgeType.HOBBY_MASTER.id).joinToString("|")
                    persistProfileBoth(
                        currentProfile.copy(
                            xp = currentProfile.xp + 40,
                            coins = currentProfile.coins + 10,
                            unlockedBadgesCsv = updatedBadges
                        )
                    )
                }
                _session.value = _session.value.copy(
                    isLoading = false,
                    lesson = updatedLesson,
                    evaluation = result
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("MoallemiVM", "Understanding check timed out", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = "Evaluation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "Understanding check failed", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to evaluate response.")
            }
        }
    }

    fun startFinalQuiz() {
        val state = _session.value
        val lesson = state.lesson ?: return
        val book = state.book ?: return
        if (!lesson.isUnderstandingPassed) return

        viewModelScope.launch {
            _session.value = state.copy(isLoading = true, errorMessage = null)
            try {
                val currentProfile = dao.getProfileOnce() ?: StudentProfile()
                val pageBitmap = pdfProcessor.renderPageBitmap(book.localPath, (lesson.startPage - 1).coerceAtLeast(0), targetWidth = 850)
                val questions = aiRepository.generateFinalQuiz(
                    bookTitle = book.title,
                    lessonTitle = lesson.title,
                    topicFocus = lesson.topicFocus,
                    profile = currentProfile,
                    pageBitmap = pageBitmap
                )
                _session.value = _session.value.copy(
                    isLoading = false,
                    stage = LearningStage.QUIZ,
                    quizQuestions = questions,
                    currentQuestionIndex = 0,
                    selectedOptionIndex = null,
                    optionSubmitted = false,
                    correctCount = 0,
                    earnedXpThisSession = 40,
                    earnedCoinsThisSession = 10
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("MoallemiVM", "Quiz generation timed out", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = "Quiz generation timed out. Please tap retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MoallemiVM", "Quiz generation failed", e)
                _session.value = _session.value.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun selectQuizOption(index: Int) {
        val state = _session.value
        if (state.optionSubmitted) return
        _session.value = state.copy(selectedOptionIndex = index)
    }

    fun submitQuizAnswer() {
        val state = _session.value
        val selected = state.selectedOptionIndex ?: return
        val question = state.quizQuestions.getOrNull(state.currentQuestionIndex) ?: return
        if (state.optionSubmitted) return

        val isCorrect = selected == question.correctIndex
        val newCorrectCount = if (isCorrect) state.correctCount + 1 else state.correctCount
        val xpDelta = if (isCorrect) 15 else 5
        val coinDelta = if (isCorrect) 4 else 1

        viewModelScope.launch {
            val currentProfile = dao.getProfileOnce() ?: StudentProfile()
            if (isCorrect) playSuccessTone(currentProfile.soundEnabled)
            _session.value = state.copy(
                optionSubmitted = true,
                correctCount = newCorrectCount,
                earnedXpThisSession = state.earnedXpThisSession + xpDelta,
                earnedCoinsThisSession = state.earnedCoinsThisSession + coinDelta
            )
        }
    }

    fun advanceQuizOrFinish() {
        val state = _session.value
        val nextIndex = state.currentQuestionIndex + 1
        if (nextIndex < state.quizQuestions.size) {
            _session.value = state.copy(
                currentQuestionIndex = nextIndex,
                selectedOptionIndex = null,
                optionSubmitted = false
            )
            return
        }

        viewModelScope.launch {
            val lesson = state.lesson ?: return@launch
            val book = state.book ?: return@launch
            val total = state.quizQuestions.size.coerceAtLeast(1)
            val passThreshold = (total * 0.8).toInt()
            val currentProfile = dao.getProfileOnce() ?: StudentProfile()

            var unlockedBadge: BadgeType? = null
            val badgeSet = currentProfile.unlockedBadges.toMutableSet()
            if (state.correctCount >= passThreshold && !badgeSet.contains(BadgeType.QUIZ_CHAMP.id)) {
                badgeSet.add(BadgeType.QUIZ_CHAMP.id)
                unlockedBadge = BadgeType.QUIZ_CHAMP
            }

            val bonusXp = unlockedBadge?.xpReward ?: 0
            val totalSessionXp = state.earnedXpThisSession + bonusXp
            val totalSessionCoins = state.earnedCoinsThisSession + 25

            persistProfileBoth(
                currentProfile.copy(
                    xp = currentProfile.xp + totalSessionXp,
                    coins = currentProfile.coins + totalSessionCoins,
                    unlockedBadgesCsv = badgeSet.joinToString("|")
                )
            )

            val updatedLesson = lesson.copy(
                quizCompleted = true,
                quizScore = maxOf(lesson.quizScore, state.correctCount),
                totalQuestions = total
            )
            dao.updateLesson(updatedLesson)
            firestoreRepo.syncLesson(currentUserId, book.id, updatedLesson)
            playSuccessTone(currentProfile.soundEnabled)

            _session.value = state.copy(
                lesson = updatedLesson,
                stage = LearningStage.CELEBRATION,
                earnedXpThisSession = totalSessionXp,
                earnedCoinsThisSession = totalSessionCoins,
                newlyUnlockedBadge = unlockedBadge
            )
        }
    }

    private fun playSuccessTone(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 45)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 120)
        }
    }
}
