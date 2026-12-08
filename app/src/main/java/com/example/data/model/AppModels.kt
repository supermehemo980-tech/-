package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AppThemeMode(val label: String, val arabicLabel: String) {
    WARM_PAPER("Warm Paper", "ورق دافئ"),
    MIDNIGHT_STUDY("Midnight Study", "دراسة ليلية"),
    FOREST_CALM("Forest Calm", "هدوء الغابة")
}

enum class AccentStyle(val label: String) {
    EMERALD("Emerald Scholar"),
    INDIGO("Royal Indigo"),
    AMBER("Warm Amber"),
    CORAL("Coral Spark")
}

enum class ButtonShapeStyle(val label: String, val cornerDp: Int) {
    PILL("Pill", 50),
    ROUNDED("Soft Rounded", 16),
    SHARP("Crisp Edge", 8)
}

enum class FontScaleOption(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.90f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f),
    EXTRA_LARGE("Extra Large", 1.24f)
}

enum class TeacherPersona(
    val displayName: String,
    val arabicName: String,
    val roleTitle: String,
    val styleGreeting: String,
    val badgeEmoji: String
) {
    LAYLA(
        displayName = "Dr. Layla",
        arabicName = "د. ليلى",
        roleTitle = "Visual Storyteller",
        styleGreeting = "Let's picture this together step by step!",
        badgeEmoji = "🔬"
    ),
    HAKEEM(
        displayName = "Mentor Hakeem",
        arabicName = "الأستاذ حكيم",
        roleTitle = "Calm Socratic Guide",
        styleGreeting = "No rush — once the core idea clicks, everything feels easy.",
        badgeEmoji = "🦉"
    ),
    ZAID(
        displayName = "Coach Zaid",
        arabicName = "كابتن زيد",
        roleTitle = "High-Energy Coach",
        styleGreeting = "Think of this lesson like a championship play!",
        badgeEmoji = "⚡"
    ),
    NOOR(
        displayName = "Noor",
        arabicName = "نور",
        roleTitle = "Friendly Study Buddy",
        styleGreeting = "Hey! Let's break this chapter down in plain everyday words.",
        badgeEmoji = "✨"
    )
}

enum class LearningChallenge(val key: String, val title: String, val arabicTitle: String, val description: String) {
    FAST_TEACHER("fast_teacher", "Fast Teacher", "المعلم يشرح بسرعة", "Takes it step-by-step with breathing room"),
    THEORY_HEAVY("theory_heavy", "Theory-Heavy", "نظري بدون تطبيق", "Leads with real-world examples first"),
    MEMORIZATION("memorization", "Pure Memorization", "الحفظ الصم", "Focuses on why things work, not rote facts"),
    NO_EXPLANATION("no_explanation", "Missing Examples", "قلة الأمثلة", "Uses 2+ analogies from your favorite hobbies")
}

enum class BadgeType(val id: String, val title: String, val description: String, val xpReward: Int) {
    FIRST_BOOK("first_book", "Book Explorer", "Uploaded your first PDF textbook", 50),
    DEEP_THINKER("deep_thinker", "Understanding First", "Explained a concept in your own words", 75),
    QUIZ_CHAMP("quiz_champ", "15/15 Scholar", "Scored 80%+ on a 15-question lesson quiz", 120),
    STREAK_IGNITED("streak_ignited", "Flame Keeper", "Built a multi-day study streak", 80),
    HOBBY_MASTER("hobby_master", "Hobby Connector", "Learned using personalized hobby analogies", 60)
}

@Entity(tableName = "student_profile")
data class StudentProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val age: Int = 15,
    val grade: String = "Grade 10",
    val hobbiesCsv: String = "",
    val challengesCsv: String = "",
    val onboardingCompleted: Boolean = false,
    val xp: Int = 0,
    val coins: Int = 25,
    val streakDays: Int = 1,
    val lastStudyEpochDay: Long = 0L,
    val unlockedBadgesCsv: String = "",
    val themeMode: String = AppThemeMode.WARM_PAPER.name,
    val accentStyle: String = AccentStyle.EMERALD.name,
    val buttonShape: String = ButtonShapeStyle.ROUNDED.name,
    val fontScale: String = FontScaleOption.STANDARD.name,
    val soundEnabled: Boolean = true,
    val teacherPersona: String = TeacherPersona.LAYLA.name
) {
    val hobbies: List<String>
        get() = hobbiesCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }

    val challenges: List<LearningChallenge>
        get() = challengesCsv.split("|")
            .mapNotNull { key -> LearningChallenge.entries.firstOrNull { it.key == key } }

    val unlockedBadges: Set<String>
        get() = unlockedBadgesCsv.split("|").filter { it.isNotBlank() }.toSet()

    val currentLevel: Int
        get() = (xp / 250) + 1

    val xpIntoCurrentLevel: Int
        get() = xp % 250

    val levelTitle: String
        get() = when {
            currentLevel >= 10 -> "Grand Polymath"
            currentLevel >= 7 -> "Master Thinker"
            currentLevel >= 5 -> "Concept Architect"
            currentLevel >= 3 -> "Active Explorer"
            else -> "Curious Apprentice"
        }

    val resolvedThemeMode: AppThemeMode
        get() = AppThemeMode.entries.firstOrNull { it.name == themeMode } ?: AppThemeMode.WARM_PAPER

    val resolvedAccentStyle: AccentStyle
        get() = AccentStyle.entries.firstOrNull { it.name == accentStyle } ?: AccentStyle.EMERALD

    val resolvedButtonShape: ButtonShapeStyle
        get() = ButtonShapeStyle.entries.firstOrNull { it.name == buttonShape } ?: ButtonShapeStyle.ROUNDED

    val resolvedFontScale: FontScaleOption
        get() = FontScaleOption.entries.firstOrNull { it.name == fontScale } ?: FontScaleOption.STANDARD

    val resolvedPersona: TeacherPersona
        get() = TeacherPersona.entries.firstOrNull { it.name == teacherPersona } ?: TeacherPersona.LAYLA
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val fileName: String,
    val localPath: String,
    val pageCount: Int,
    val processedPages: Int,
    val totalLessons: Int,
    val readyLessons: Int,
    val isProcessingComplete: Boolean = false,
    val thumbnailPath: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lessons",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId")]
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bookId: Long,
    val lessonIndex: Int,
    val title: String,
    val startPage: Int,
    val endPage: Int,
    val topicFocus: String,
    val isReady: Boolean = false,
    val isExplanationRead: Boolean = false,
    val isUnderstandingPassed: Boolean = false,
    val studentExplanation: String = "",
    val understandingFeedback: String = "",
    val quizCompleted: Boolean = false,
    val quizScore: Int = 0,
    val totalQuestions: Int = 15
)

data class LessonExplanationResult(
    val title: String,
    val personaGreeting: String,
    val coreConcept: String,
    val hobbyAnalogyTitle: String,
    val hobbyAnalogyBody: String,
    val realWorldBreakdown: List<String>,
    val checkUnderstandingQuestion: String,
    val checkHint: String,
    val isSamplePreview: Boolean = true
)

data class UnderstandingEvaluation(
    val passed: Boolean,
    val scorePercent: Int,
    val feedback: String,
    val coachTip: String,
    val isSamplePreview: Boolean = true
)

data class QuizQuestion(
    val number: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val level: Int,
    val xp: Int,
    val streakDays: Int,
    val isCurrentUser: Boolean
)
