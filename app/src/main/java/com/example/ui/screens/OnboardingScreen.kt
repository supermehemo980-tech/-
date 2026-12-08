package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LearningChallenge
import com.example.data.model.TeacherPersona
import com.example.ui.components.MoallemiOutlinedButton
import com.example.ui.components.MoallemiPrimaryButton
import com.example.ui.components.PersonaAvatar

private val SuggestedHobbies = listOf(
    "Football",
    "Video Games",
    "Cooking",
    "Space & Rockets",
    "Drawing & Art",
    "Music",
    "Basketball",
    "Coding & Robotics",
    "Photography",
    "Reading Stories"
)

private val GradePresets = listOf(
    "Grade 6", "Grade 8", "Grade 10", "Grade 11", "Grade 12", "University"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (
        name: String,
        age: Int,
        grade: String,
        hobbies: List<String>,
        challenges: List<LearningChallenge>,
        persona: TeacherPersona
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("16") }
    var grade by remember { mutableStateOf("Grade 10") }

    val selectedHobbies = remember { mutableStateListOf<String>() }
    var customHobby by remember { mutableStateOf("") }

    val selectedChallenges = remember { mutableStateListOf(LearningChallenge.THEORY_HEAVY) }
    var selectedPersona by remember { mutableStateOf(TeacherPersona.LAYLA) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            // Top bar with step progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step > 1) {
                        IconButton(
                            onClick = { step -= 1 },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step"
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "Moallemi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Column {
                        Text(
                            text = "معلّمي • My Teacher",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Step $step of 3 — Personalize your teacher",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$step / 3",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { step / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        1 -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_study_desk),
                                contentDescription = "Study textbook with hobbies",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(22.dp))
                            )
                            Text(
                                text = "Understanding beats memorization.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Tell us a little about yourself so معلّمي speaks at your exact level.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Your Name (الاسم)") },
                                placeholder = { Text("e.g. Adam, Sara, Omar") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = ageText,
                                    onValueChange = { input ->
                                        if (input.length <= 2 && input.all { it.isDigit() }) {
                                            ageText = input
                                        }
                                    },
                                    label = { Text("Age") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.4f)
                                        .testTag("onboarding_age_input")
                                )
                                OutlinedTextField(
                                    value = grade,
                                    onValueChange = { grade = it },
                                    label = { Text("Grade / Level") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .testTag("onboarding_grade_input")
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GradePresets.forEach { preset ->
                                    FilterChip(
                                        selected = grade == preset,
                                        onClick = { grade = preset },
                                        label = { Text(preset) }
                                    )
                                }
                            }
                        }

                        2 -> {
                            Text(
                                text = "Pick up to 3 hobbies you love",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Your AI teacher will translate tricky textbook lessons into examples from your favorite hobbies (${selectedHobbies.size}/3 selected).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val allChoices = (SuggestedHobbies + selectedHobbies).distinct()
                                allChoices.forEach { hobby ->
                                    val isSelected = selectedHobbies.contains(hobby)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (isSelected) {
                                                selectedHobbies.remove(hobby)
                                            } else if (selectedHobbies.size < 3) {
                                                selectedHobbies.add(hobby)
                                            }
                                        },
                                        label = { Text(hobby) },
                                        leadingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("hobby_chip_$hobby")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customHobby,
                                    onValueChange = { customHobby = it },
                                    label = { Text("Add another hobby") },
                                    placeholder = { Text("e.g. Chess, Swimming") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                MoallemiOutlinedButton(
                                    text = "Add",
                                    enabled = customHobby.isNotBlank() && selectedHobbies.size < 3,
                                    onClick = {
                                        val trimmed = customHobby.trim()
                                        if (trimmed.isNotBlank() && !selectedHobbies.contains(trimmed) && selectedHobbies.size < 3) {
                                            selectedHobbies.add(trimmed)
                                            customHobby = ""
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = "What makes lessons hard for you?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Select any pain points so your teacher adapts automatically.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LearningChallenge.entries.forEach { challenge ->
                                val active = selectedChallenges.contains(challenge)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (active && selectedChallenges.size > 1) {
                                                selectedChallenges.remove(challenge)
                                            } else if (!active) {
                                                selectedChallenges.add(challenge)
                                            }
                                        }
                                        .testTag("challenge_${challenge.key}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${challenge.title} • ${challenge.arabicTitle}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = challenge.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Choose Your Teacher Persona",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TeacherPersona.entries.forEach { persona ->
                                    val chosen = selectedPersona == persona
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { selectedPersona = persona }
                                            .testTag("persona_${persona.name}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (chosen) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                        else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            if (chosen) 2.dp else 1.dp,
                                            if (chosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            PersonaAvatar(persona = persona, size = 46.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${persona.arabicName} (${persona.displayName})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = persona.roleTitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (chosen) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Bottom CTA
            MoallemiPrimaryButton(
                text = if (step < 3) "Continue" else "Start Learning (+50 XP)",
                onClick = {
                    if (step == 1) {
                        step = 2
                    } else if (step == 2) {
                        if (selectedHobbies.isEmpty()) {
                            selectedHobbies.add("Football")
                        }
                        step = 3
                    } else {
                        onComplete(
                            name.ifBlank { "Student" },
                            ageText.toIntOrNull() ?: 16,
                            grade.ifBlank { "Grade 10" },
                            selectedHobbies.toList().ifEmpty { listOf("Football") },
                            selectedChallenges.toList(),
                            selectedPersona
                        )
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_continue_button")
            )
        }
    }
}
