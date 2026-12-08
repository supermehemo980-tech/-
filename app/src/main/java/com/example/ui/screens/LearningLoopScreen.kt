package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StudentProfile
import com.example.ui.components.MoallemiOutlinedButton
import com.example.ui.components.MoallemiPrimaryButton
import com.example.ui.components.PersonaAvatar
import com.example.ui.components.SampleAiNoticeBanner
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldSpark
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActiveLessonSession
import com.example.ui.viewmodel.LearningStage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningLoopScreen(
    profile: StudentProfile,
    session: ActiveLessonSession,
    onBack: () -> Unit,
    onBackToExplanation: () -> Unit,
    onRequestAnotherAnalogy: () -> Unit,
    onProceedToUnderstanding: () -> Unit,
    onExplanationInputChange: (String) -> Unit,
    onSubmitUnderstanding: () -> Unit,
    onStartQuiz: () -> Unit,
    onSelectQuizOption: (Int) -> Unit,
    onSubmitQuizAnswer: () -> Unit,
    onNextQuizQuestion: () -> Unit,
    onFinishLesson: () -> Unit
) {
    BackHandler {
        if (session.stage == LearningStage.UNDERSTANDING_CHECK) {
            onBackToExplanation()
        } else {
            onBack()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = session.lesson?.title ?: "Lesson",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (session.stage) {
                                LearningStage.EXPLANATION -> "1/3 • Hobby Explanation"
                                LearningStage.UNDERSTANDING_CHECK -> "2/3 • Check Understanding"
                                LearningStage.QUIZ -> "3/3 • Final 15-MCQ Mastery Quiz"
                                LearningStage.CELEBRATION -> "Lesson Mastered!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (session.stage == LearningStage.UNDERSTANDING_CHECK) {
                                onBackToExplanation()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("learning_loop_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LearningStageStepper(currentStage = session.stage)

                if (session.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "${profile.resolvedPersona.arabicName} is preparing your personalized lesson...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (!session.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = session.errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            MoallemiPrimaryButton(
                                text = "Try Again",
                                onClick = {
                                    when (session.stage) {
                                        LearningStage.EXPLANATION -> onRequestAnotherAnalogy()
                                        LearningStage.UNDERSTANDING_CHECK -> onSubmitUnderstanding()
                                        LearningStage.QUIZ -> onStartQuiz()
                                        LearningStage.CELEBRATION -> onFinishLesson()
                                    }
                                }
                            )
                        }
                    }
                } else {
                    when (session.stage) {
                        LearningStage.EXPLANATION -> ExplanationStageContent(
                            profile = profile,
                            session = session,
                            onRequestAnotherAnalogy = onRequestAnotherAnalogy,
                            onProceedToUnderstanding = onProceedToUnderstanding,
                            modifier = Modifier.weight(1f)
                        )

                        LearningStage.UNDERSTANDING_CHECK -> UnderstandingStageContent(
                            profile = profile,
                            session = session,
                            onInputChange = onExplanationInputChange,
                            onSubmitCheck = onSubmitUnderstanding,
                            onStartQuiz = onStartQuiz,
                            modifier = Modifier.weight(1f)
                        )

                        LearningStage.QUIZ -> QuizStageContent(
                            session = session,
                            onSelectOption = onSelectQuizOption,
                            onSubmitAnswer = onSubmitQuizAnswer,
                            onNextQuestion = onNextQuizQuestion,
                            modifier = Modifier.weight(1f)
                        )

                        LearningStage.CELEBRATION -> CelebrationStageContent(
                            profile = profile,
                            session = session,
                            onFinish = onFinishLesson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningStageStepper(currentStage: LearningStage) {
    val stages = listOf(
        "Explain" to (currentStage.ordinal >= 0),
        "Understand" to (currentStage.ordinal >= 1),
        "15-Quiz" to (currentStage.ordinal >= 2),
        "Rewards" to (currentStage.ordinal >= 3)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        stages.forEachIndexed { idx, (label, reached) ->
            val isActive = currentStage.ordinal == idx
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                color = when {
                    isActive -> MaterialTheme.colorScheme.primary
                    reached -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        isActive -> MaterialTheme.colorScheme.onPrimary
                        reached -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ExplanationStageContent(
    profile: StudentProfile,
    session: ActiveLessonSession,
    onRequestAnotherAnalogy: () -> Unit,
    onProceedToUnderstanding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val explanation = session.explanation ?: return
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (explanation.isSamplePreview) {
                SampleAiNoticeBanner()
            }

            // Teacher Persona Greeting
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PersonaAvatar(persona = profile.resolvedPersona, size = 50.dp)
                    Text(
                        text = explanation.personaGreeting,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Core Concept Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = GoldSpark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "The Big Idea (Pages ${session.lesson?.startPage}–${session.lesson?.endPage})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = explanation.coreConcept,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Hobby-Tailored Analogy Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = explanation.hobbyAnalogyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = explanation.hobbyAnalogyBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (profile.hobbies.size > 1) {
                        MoallemiOutlinedButton(
                            text = "Explain With Another Hobby",
                            onClick = onRequestAnotherAnalogy,
                            leadingIcon = {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier.testTag("switch_hobby_analogy_button")
                        )
                    }
                }
            }

            // Key Breakdown Points
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "How To Think About It",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    explanation.realWorldBreakdown.forEach { bullet ->
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        MoallemiPrimaryButton(
            text = "I Got It! Check My Understanding",
            onClick = onProceedToUnderstanding,
            leadingIcon = {
                Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("proceed_to_understanding_button")
        )
    }
}

@Composable
private fun UnderstandingStageContent(
    profile: StudentProfile,
    session: ActiveLessonSession,
    onInputChange: (String) -> Unit,
    onSubmitCheck: () -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val explanation = session.explanation
    val passed = session.lesson?.isUnderstandingPassed == true

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (explanation?.isSamplePreview == true) {
                SampleAiNoticeBanner()
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PersonaAvatar(persona = profile.resolvedPersona, size = 40.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Understanding Gate (No Quiz Until You Truly Get It!)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = explanation?.checkUnderstandingQuestion
                            ?: "Explain the main idea of this lesson in your own words.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (!explanation?.checkHint.isNullOrBlank()) {
                        Text(
                            text = explanation!!.checkHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = session.studentExplanationInput,
                onValueChange = onInputChange,
                label = { Text("Explain it in your own words") },
                placeholder = { Text("Write 1–2 sentences showing why it works (e.g. It works because when you push harder...)") },
                minLines = 4,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("understanding_explanation_input")
            )

            MoallemiPrimaryButton(
                text = "Check My Understanding",
                enabled = session.studentExplanationInput.trim().isNotEmpty(),
                onClick = onSubmitCheck,
                leadingIcon = {
                    Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_understanding_button")
            )

            val eval = session.evaluation
            if (eval != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (eval.passed) SuccessGreen.copy(alpha = 0.13f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.5.dp,
                        if (eval.passed) SuccessGreen else ErrorCrimson
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (eval.passed) Icons.Filled.CheckCircle else Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = if (eval.passed) SuccessGreen else ErrorCrimson
                            )
                            Text(
                                text = if (eval.passed) {
                                    "Comprehension Verified (${eval.scorePercent}%) • +40 XP!"
                                } else {
                                    "Almost there — Let's refine your explanation"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = eval.feedback,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = eval.coachTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        MoallemiPrimaryButton(
            text = if (passed) "Unlock & Start 15-Question Quiz" else "Complete Check Above to Unlock Quiz",
            enabled = passed,
            onClick = onStartQuiz,
            leadingIcon = {
                Icon(
                    imageVector = if (passed) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("start_final_quiz_button")
        )
    }
}

@Composable
private fun QuizStageContent(
    session: ActiveLessonSession,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val questions = session.quizQuestions
    val question = questions.getOrNull(session.currentQuestionIndex) ?: return
    val total = questions.size

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (session.explanation?.isSamplePreview == true) {
                SampleAiNoticeBanner()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question ${session.currentQuestionIndex + 1} of $total",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Score: ${session.correctCount} • +${session.earnedXpThisSession} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (session.currentQuestionIndex + 1).toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Text(
                    text = question.question,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(16.dp)
                )
            }

            question.options.forEachIndexed { idx, optionText ->
                val isSelected = session.selectedOptionIndex == idx
                val isSubmitted = session.optionSubmitted
                val isCorrectOption = idx == question.correctIndex

                val bgColor = when {
                    isSubmitted && isCorrectOption -> SuccessGreen.copy(alpha = 0.16f)
                    isSubmitted && isSelected && !isCorrectOption -> ErrorCrimson.copy(alpha = 0.16f)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    else -> MaterialTheme.colorScheme.surface
                }
                val borderColor = when {
                    isSubmitted && isCorrectOption -> SuccessGreen
                    isSubmitted && isSelected && !isCorrectOption -> ErrorCrimson
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isSubmitted) { onSelectOption(idx) }
                        .testTag("quiz_option_$idx"),
                    shape = RoundedCornerShape(16.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected || (isSubmitted && isCorrectOption)) 2.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ('A' + idx).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (session.optionSubmitted) {
                val gotItRight = session.selectedOptionIndex == question.correctIndex
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (gotItRight) SuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (gotItRight) "Correct! +15 XP • +4 Coins" else "Not quite — +5 XP for trying!",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (gotItRight) SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (!session.optionSubmitted) {
            MoallemiPrimaryButton(
                text = "Submit Answer",
                enabled = session.selectedOptionIndex != null,
                onClick = onSubmitAnswer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_submit_answer_button")
            )
        } else {
            val isLast = session.currentQuestionIndex == total - 1
            MoallemiPrimaryButton(
                text = if (isLast) "Finish Quiz & Claim Rewards" else "Next Question (${session.currentQuestionIndex + 2}/$total)",
                onClick = onNextQuestion,
                leadingIcon = {
                    Icon(
                        imageVector = if (isLast) Icons.Filled.EmojiEvents else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_next_button")
            )
        }
    }
}

@Composable
private fun CelebrationStageContent(
    profile: StudentProfile,
    session: ActiveLessonSession,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val total = session.quizQuestions.size.coerceAtLeast(15)
    val score = session.correctCount
    val percent = (score * 100) / total

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_mastery_trophy),
            contentDescription = "Mastery Trophy",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(148.dp)
                .clip(CircleShape)
        )

        Text(
            text = "مبارك ${profile.name.ifBlank { "Scholar" }}! Lesson Mastered",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "You understood the core concept AND completed all $total quiz questions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Share Card Preview
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "معلّمي • Mastery Card",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = session.lesson?.title ?: "Lesson Complete",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RewardStatBox(
                        label = "Quiz Score",
                        value = "$score/$total ($percent%)",
                        icon = { Icon(Icons.Filled.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    RewardStatBox(
                        label = "Earned XP",
                        value = "+${session.earnedXpThisSession}",
                        icon = { Icon(Icons.Filled.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                    RewardStatBox(
                        label = "Coins",
                        value = "+${session.earnedCoinsThisSession}",
                        icon = { Icon(Icons.Filled.MonetizationOn, null, tint = GoldSpark, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                session.newlyUnlockedBadge?.let { badge ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.EmojiEvents, null, tint = GoldSpark)
                            Column {
                                Text(
                                    text = "Badge Unlocked: ${badge.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = badge.description,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        MoallemiOutlinedButton(
            text = "Share Achievement Card",
            onClick = {
                val shareText = "I just mastered \"${session.lesson?.title}\" on معلّمي (My Teacher) with $score/$total ($percent%) and earned +${session.earnedXpThisSession} XP! 🎓✨"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Achievement"))
            },
            leadingIcon = {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("share_achievement_button")
        )

        MoallemiPrimaryButton(
            text = "Back to Book Lessons",
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("finish_lesson_button")
        )
    }
}

@Composable
private fun RewardStatBox(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            icon()
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
