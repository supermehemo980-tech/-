package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentStyle
import com.example.data.model.AppThemeMode
import com.example.data.model.ButtonShapeStyle
import com.example.data.model.FontScaleOption
import com.example.data.model.LearningChallenge
import com.example.data.model.StudentProfile
import com.example.data.model.TeacherPersona
import com.example.ui.components.MoallemiPrimaryButton
import com.example.ui.components.PersonaAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeStudioScreen(
    profile: StudentProfile,
    onUpdateSettings: (
        themeMode: AppThemeMode?,
        accentStyle: AccentStyle?,
        buttonShapeStyle: ButtonShapeStyle?,
        fontScaleOption: FontScaleOption?,
        soundEnabled: Boolean?,
        teacherPersona: TeacherPersona?,
        hobbies: List<String>?,
        challenges: List<LearningChallenge>?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Visual & Teacher Studio",
                    subtitle = "Customize theme, accent colors, button shapes, font size, sound, and persona"
                )
            }

            // Theme Mode
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = profile.resolvedThemeMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateSettings(mode, null, null, null, null, null, null, null)
                                        }
                                        .testTag("theme_mode_${mode.name}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = mode.arabicLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text("Accent Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentStyle.entries.forEach { accent ->
                                val swatchColor = when (accent) {
                                    AccentStyle.EMERALD -> EmeraldPrimary
                                    AccentStyle.INDIGO -> IndigoPrimary
                                    AccentStyle.AMBER -> AmberPrimary
                                    AccentStyle.CORAL -> CoralPrimary
                                }
                                val selected = profile.resolvedAccentStyle == accent
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateSettings(null, accent, null, null, null, null, null, null)
                                        }
                                        .testTag("accent_${accent.name}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) swatchColor else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                        Text(
                                            text = accent.name.lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Button Shape, Font Size & Sound
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Button Shape", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ButtonShapeStyle.entries.forEach { shapeStyle ->
                                FilterChip(
                                    selected = profile.resolvedButtonShape == shapeStyle,
                                    onClick = {
                                        onUpdateSettings(null, null, shapeStyle, null, null, null, null, null)
                                    },
                                    label = { Text(shapeStyle.label) },
                                    modifier = Modifier.testTag("button_shape_${shapeStyle.name}")
                                )
                            }
                        }

                        // Live Button Shape Preview
                        MoallemiPrimaryButton(
                            text = "Button Shape Preview",
                            onClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Font Size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FontScaleOption.entries.forEach { scale ->
                                FilterChip(
                                    selected = profile.resolvedFontScale == scale,
                                    onClick = {
                                        onUpdateSettings(null, null, null, scale, null, null, null, null)
                                    },
                                    label = { Text(scale.label) },
                                    modifier = Modifier.testTag("font_scale_${scale.name}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Sound Effects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Play chime on XP & quiz wins",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = profile.soundEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings(null, null, null, null, enabled, null, null, null)
                                },
                                modifier = Modifier.testTag("sound_toggle_switch")
                            )
                        }
                    }
                }
            }

            // Teacher Persona Picker
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Teacher Persona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TeacherPersona.entries.forEach { persona ->
                            val selected = profile.resolvedPersona == persona
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onUpdateSettings(null, null, null, null, null, persona, null, null)
                                    }
                                    .testTag("studio_persona_${persona.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                else Color.Transparent,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PersonaAvatar(persona = persona, size = 44.dp)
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
                                    if (selected) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hobbies & Learning Challenges quick editor
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Your Hobbies (Max 3)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val hobbyChoices = listOf("Football", "Video Games", "Cooking", "Space & Rockets", "Drawing & Art", "Music", "Basketball")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (hobbyChoices + profile.hobbies).distinct().forEach { hobby ->
                                val selected = profile.hobbies.contains(hobby)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val updated = profile.hobbies.toMutableList()
                                        if (selected && updated.size > 1) {
                                            updated.remove(hobby)
                                        } else if (!selected && updated.size < 3) {
                                            updated.add(hobby)
                                        }
                                        onUpdateSettings(null, null, null, null, null, null, updated, null)
                                    },
                                    label = { Text(hobby) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                AccountSignOutCard()
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AccountSignOutCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val credentialManager = androidx.compose.runtime.remember(context) {
        androidx.credentials.CredentialManager.create(context)
    }
    val userEmail = com.google.firebase.Firebase.auth.currentUser?.email

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Account & Cloud Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!userEmail.isNullOrBlank()) {
                Text(
                    text = "Signed in as $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            com.example.ui.components.MoallemiOutlinedButton(
                text = "Sign Out",
                onClick = { signOut(credentialManager = credentialManager, scope = scope) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            )
        }
    }
}
