package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.LessonExplanationResult
import com.example.data.model.QuizQuestion
import com.example.data.model.StudentProfile
import com.example.data.model.UnderstandingEvaluation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseTeacherAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FirebaseTeacherAiRepository : TeacherAiRepository {

    private val explanationSchema = Schema.obj(
        properties = mapOf(
            "personaGreeting" to Schema.string(description = "Warm in-character greeting from the teacher persona"),
            "coreConcept" to Schema.string(description = "Clear explanation of the core textbook concept in simple language"),
            "hobbyAnalogyTitle" to Schema.string(description = "Title referencing the student's chosen hobby"),
            "hobbyAnalogyBody" to Schema.string(description = "Rich analogy explaining the concept through the student's hobby"),
            "realWorldBreakdown" to Schema.array(
                items = Schema.string(),
                description = "3 concise numbered takeaway steps"
            ),
            "checkUnderstandingQuestion" to Schema.string(description = "Socratic question asking the student to explain in their own words"),
            "checkHint" to Schema.string(description = "Friendly hint for the understanding check")
        )
    )

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "passed" to Schema.boolean(description = "True if the student demonstrated genuine understanding in their own words"),
            "scorePercent" to Schema.integer(description = "Comprehension score from 0 to 100"),
            "feedback" to Schema.string(description = "Constructive teacher feedback addressing what the student wrote"),
            "coachTip" to Schema.string(description = "Short encouragement or hint for the next step")
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear conceptual MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                        "explanation" to Schema.string(description = "Brief explanation of why the answer is right")
                    )
                ),
                description = "Exactly 15 multiple-choice questions testing understanding"
            )
        )
    )

    private fun buildConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel): GenerationConfig =
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }

    private val primaryExplanationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(explanationSchema, 4096, ThinkingLevel.LOW)
        )
    }

    private val fallbackExplanationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(explanationSchema, 4096, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(evaluationSchema, 4096, ThinkingLevel.LOW)
        )
    }

    private val fallbackEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(evaluationSchema, 4096, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildConfig(quizSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildConfig(quizSchema, 8192, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String,
        pageBitmap: Bitmap? = null
    ): String {
        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            val promptContent = content {
                if (pageBitmap != null) {
                    image(pageBitmap)
                }
                text(promptText)
            }
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
    }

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
        val persona = profile.resolvedPersona
        val hobbies = profile.hobbies.ifEmpty { listOf("Everyday Life") }
        val chosenHobby = hobbies[analogyVariant % hobbies.size]
        val challengesList = profile.challenges.joinToString(", ") { it.title }.ifBlank { "None specified" }

        val prompt = """
            You are ${persona.displayName} (${persona.arabicName}), a ${persona.roleTitle} inside the personal tutoring app "معلّمي" (My Teacher).
            Student profile:
            - Name: ${profile.name.ifBlank { "Student" }}, Age: ${profile.age}, Grade: ${profile.grade}
            - Learning difficulties: $challengesList
            - Target hobby for analogy: $chosenHobby
            Book: "$bookTitle" | Lesson: "$lessonTitle" (Pages $startPage-$endPage, focus: $topicFocus).
            ${if (pageBitmap != null) "An image of the textbook PDF page is attached. Read its actual content and base your explanation on what is on the page!" else ""}
            Teach for TRUE UNDERSTANDING, never memorization. Use clear, warm language tailored to the student's age and grade.
            Provide 3 practical breakdown steps and one open-ended Socratic check question asking the student to explain the idea in their own words.
        """.trimIndent()

        val jsonText = streamJson(primaryExplanationModel, fallbackExplanationModel, prompt, pageBitmap)
        if (jsonText.isBlank()) error("Gemini returned an empty lesson explanation.")
        val json = JSONObject(jsonText)
        val breakdownArr = json.getJSONArray("realWorldBreakdown")
        val breakdown = (0 until breakdownArr.length()).map { breakdownArr.getString(it) }

        return LessonExplanationResult(
            title = lessonTitle,
            personaGreeting = json.getString("personaGreeting"),
            coreConcept = json.getString("coreConcept"),
            hobbyAnalogyTitle = json.getString("hobbyAnalogyTitle"),
            hobbyAnalogyBody = json.getString("hobbyAnalogyBody"),
            realWorldBreakdown = breakdown,
            checkUnderstandingQuestion = json.getString("checkUnderstandingQuestion"),
            checkHint = json.getString("checkHint"),
            isSamplePreview = false
        )
    }

    override suspend fun evaluateUnderstanding(
        lessonTitle: String,
        topicFocus: String,
        studentAnswer: String,
        profile: StudentProfile
    ): UnderstandingEvaluation {
        val persona = profile.resolvedPersona
        val prompt = """
            You are ${persona.displayName} (${persona.arabicName}), evaluating whether a student truly understands "$lessonTitle" (topic: $topicFocus) instead of memorizing.
            Student (${profile.name}, age ${profile.age}, ${profile.grade}, hobbies: ${profile.hobbies.joinToString(", ")}) wrote:
            "$studentAnswer"

            Evaluate generously but honestly:
            - Set passed=true if the student shows a real grasp of the cause-and-effect or core idea in their own words.
            - Set passed=false if it's too vague, off-topic, or fewer than a few meaningful words, and give a helpful hint using their hobbies.
        """.trimIndent()

        val jsonText = streamJson(primaryEvalModel, fallbackEvalModel, prompt, null)
        if (jsonText.isBlank()) error("Gemini returned an empty evaluation.")
        val json = JSONObject(jsonText)

        return UnderstandingEvaluation(
            passed = json.getBoolean("passed"),
            scorePercent = json.optInt("scorePercent", 70).coerceIn(0, 100),
            feedback = json.getString("feedback"),
            coachTip = json.getString("coachTip"),
            isSamplePreview = false
        )
    }

    override suspend fun generateFinalQuiz(
        bookTitle: String,
        lessonTitle: String,
        topicFocus: String,
        profile: StudentProfile,
        pageBitmap: Bitmap?
    ): List<QuizQuestion> {
        val prompt = """
            Create an interactive 15-question multiple-choice quiz testing conceptual understanding (NOT rote memorization) for:
            Book: "$bookTitle" | Lesson: "$lessonTitle" | Topic: $topicFocus
            Student: Age ${profile.age}, ${profile.grade}, Hobbies: ${profile.hobbies.joinToString(", ")}.
            ${if (pageBitmap != null) "Base the questions directly on the attached textbook PDF page content as well as applied real-world scenarios." else ""}
            Return EXACTLY 15 questions, each with 4 distinct options, correctIndex (0-3), and a concise explanation.
        """.trimIndent()

        val jsonText = streamJson(primaryQuizModel, fallbackQuizModel, prompt, pageBitmap)
        if (jsonText.isBlank()) error("Gemini returned an empty quiz.")
        val json = JSONObject(jsonText)
        val arr = json.getJSONArray("questions")
        return (0 until arr.length()).map { idx ->
            val item = arr.getJSONObject(idx)
            val optsArr = item.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            QuizQuestion(
                number = idx + 1,
                question = item.getString("question"),
                options = opts,
                correctIndex = item.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                explanation = item.getString("explanation")
            )
        }
    }
}
