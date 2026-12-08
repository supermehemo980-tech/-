package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.LearningChallenge
import com.example.data.model.LessonExplanationResult
import com.example.data.model.QuizQuestion
import com.example.data.model.StudentProfile
import com.example.data.model.UnderstandingEvaluation
import kotlinx.coroutines.delay

/**
 * Single abstraction for all AI tutoring, comprehension evaluation, and quiz generation.
 */
interface TeacherAiRepository {
    suspend fun generateLessonExplanation(
        bookTitle: String,
        lessonTitle: String,
        topicFocus: String,
        startPage: Int,
        endPage: Int,
        profile: StudentProfile,
        analogyVariant: Int,
        pageBitmap: Bitmap? = null
    ): LessonExplanationResult

    suspend fun evaluateUnderstanding(
        lessonTitle: String,
        topicFocus: String,
        studentAnswer: String,
        profile: StudentProfile
    ): UnderstandingEvaluation

    suspend fun generateFinalQuiz(
        bookTitle: String,
        lessonTitle: String,
        topicFocus: String,
        profile: StudentProfile,
        pageBitmap: Bitmap? = null
    ): List<QuizQuestion>
}

class PlaceholderTeacherAiRepository : TeacherAiRepository {

    override suspend fun generateLessonExplanation(
        bookTitle: String,
        lessonTitle: String,
        topicFocus: String,
        startPage: Int,
        endPage: Int,
        profile: StudentProfile,
        analogyVariant: Int,
        pageBitmap: Bitmap?
    ): LessonExplanationResult {
        delay(350)
        val persona = profile.resolvedPersona
        val hobbies = profile.hobbies.ifEmpty { listOf("Everyday Life") }
        val chosenHobby = hobbies[analogyVariant % hobbies.size]
        val challenges = profile.challenges

        val pacingNote = when {
            challenges.contains(LearningChallenge.FAST_TEACHER) ->
                "We will go at a calm, steady pace—one idea at a time."
            challenges.contains(LearningChallenge.THEORY_HEAVY) ->
                "Instead of dry theory, let's jump straight into how this works in real life."
            challenges.contains(LearningChallenge.MEMORIZATION) ->
                "Don't memorize definitions—focus on the 'why' behind every rule."
            else ->
                "I've packed this lesson with clear examples tailored just for you, ${profile.name.ifBlank { "Scholar" }}."
        }

        val analogy = buildHobbyAnalogy(chosenHobby, topicFocus, bookTitle)

        return LessonExplanationResult(
            title = lessonTitle,
            personaGreeting = "${persona.arabicName} (${persona.displayName}): \"${persona.styleGreeting} $pacingNote\"",
            coreConcept = "From pages $startPage–$endPage of \"$bookTitle\", the heart of $topicFocus is understanding how one change causes a predictable result.",
            hobbyAnalogyTitle = "Explained Through Your Hobby: $chosenHobby",
            hobbyAnalogyBody = analogy,
            realWorldBreakdown = listOf(
                "1. Spot the Trigger: Identify the main factor driving change in $topicFocus.",
                "2. Trace the Chain: Ask 'If I double this input, what happens to the output?'",
                "3. Common Trap: Avoid confusing surface labels with the underlying cause-and-effect."
            ),
            checkUnderstandingQuestion = "In your own words (1–2 sentences), why does $topicFocus matter, or how would you explain it to a friend who loves $chosenHobby?",
            checkHint = "Tip: Mention what causes the change and what happens as a result!",
            isSamplePreview = true
        )
    }

    override suspend fun evaluateUnderstanding(
        lessonTitle: String,
        topicFocus: String,
        studentAnswer: String,
        profile: StudentProfile
    ): UnderstandingEvaluation {
        delay(300)
        val wordCount = studentAnswer.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val persona = profile.resolvedPersona
        return if (wordCount >= 6) {
            UnderstandingEvaluation(
                passed = true,
                scorePercent = 88,
                feedback = "${persona.displayName}: Spot on! You explained $topicFocus in your own reasoning.",
                coachTip = "You've unlocked the 15-question Final Mastery Quiz!",
                isSamplePreview = true
            )
        } else {
            UnderstandingEvaluation(
                passed = false,
                scorePercent = 45,
                feedback = "${persona.displayName}: Give me a little more detail in at least 6 words.",
                coachTip = "Start with 'It works because...'",
                isSamplePreview = true
            )
        }
    }

    override suspend fun generateFinalQuiz(
        bookTitle: String,
        lessonTitle: String,
        topicFocus: String,
        profile: StudentProfile,
        pageBitmap: Bitmap?
    ): List<QuizQuestion> {
        delay(350)
        return (1..15).map { num ->
            QuizQuestion(
                number = num,
                question = "Question $num about $topicFocus in \"$bookTitle\": What is the core principle?",
                options = listOf(
                    "Cause and effect determines how the system responds",
                    "Pure memorization without examples",
                    "Ignoring context and direction",
                    "Skipping feedback"
                ),
                correctIndex = 0,
                explanation = "Understanding the cause-and-effect relationship unlocks true mastery."
            )
        }
    }

    private fun buildHobbyAnalogy(hobby: String, topicFocus: String, bookTitle: String): String {
        return "Think about $hobby! Every action creates a predictable response, mirroring $topicFocus in \"$bookTitle\"."
    }
}
