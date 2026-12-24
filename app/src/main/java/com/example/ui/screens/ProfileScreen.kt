package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CEFR_LEVELS
import com.example.data.EducationLevel
import com.example.data.GpaScale
import com.example.data.StudentProfile
import com.example.data.TARGET_COUNTRY_OPTIONS
import com.example.ui.components.GlassCard
import com.example.ui.theme.UniHorizonThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: StudentProfile?,
    defaultUserName: String,
    onSaveProfile: (StudentProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = UniHorizonThemeTokens.strings

    var fullName by remember { mutableStateOf("") }
    var currentLevel by remember { mutableStateOf(EducationLevel.BACCALAUREATE) }
    var streamMajor by remember { mutableStateOf("") }
    var gpaScale by remember { mutableStateOf(GpaScale.SCALE_20) }
    var gpaText by remember { mutableStateOf("15.5") }
    var arabicLevel by remember { mutableStateOf("native") }
    var frenchLevel by remember { mutableStateOf("B2") }
    var englishLevel by remember { mutableStateOf("B2") }
    var tcfScore by remember { mutableStateOf("") }
    var ieltsScore by remember { mutableStateOf("") }
    var targetCountries by remember { mutableStateOf(setOf("France", "Canada")) }
    var budgetText by remember { mutableStateOf("5000") }
    var careerGoals by remember { mutableStateOf("") }

    LaunchedEffect(profile, defaultUserName) {
        if (profile != null) {
            fullName = profile.fullName.ifBlank { defaultUserName }
            currentLevel = EducationLevel.fromKey(profile.currentLevel)
            streamMajor = profile.streamMajor
            gpaScale = GpaScale.fromKey(profile.gpaScale)
            gpaText = profile.gpaValue.toString()
            arabicLevel = profile.arabicLevel
            frenchLevel = profile.frenchLevel
            englishLevel = profile.englishLevel
            tcfScore = profile.tcfScore
            ieltsScore = profile.ieltsScore
            targetCountries = profile.targetCountries.toSet()
            budgetText = profile.annualBudgetUsd.toString()
            careerGoals = profile.careerGoals
        } else if (fullName.isBlank() && defaultUserName.isNotBlank()) {
            fullName = defaultUserName
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = strings.profileTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.profileSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Personal & Academic section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.fullNameLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    Text(
                        text = strings.currentLevelLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EducationLevel.entries.forEach { level ->
                            val selected = currentLevel == level
                            FilterChip(
                                selected = selected,
                                onClick = { currentLevel = level },
                                label = { Text(strings.levelText(level), maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("profile_level_${level.key}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = streamMajor,
                        onValueChange = { streamMajor = it },
                        label = { Text(strings.streamMajorLabel) },
                        placeholder = { Text(strings.streamMajorPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_major_input")
                    )

                    // GPA + Scale toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = gpaText,
                            onValueChange = { gpaText = it },
                            label = { Text(strings.gpaLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_gpa_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GpaScale.entries.forEach { scale ->
                                FilterChip(
                                    selected = gpaScale == scale,
                                    onClick = { gpaScale = scale },
                                    label = {
                                        Text(
                                            if (scale == GpaScale.SCALE_20) strings.gpaScale20 else strings.gpaScale4
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Languages & Tests section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.languagesSection,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    LanguageLevelRow(
                        label = strings.arabicLabel,
                        selectedLevel = arabicLevel,
                        onSelect = { arabicLevel = it }
                    )
                    LanguageLevelRow(
                        label = strings.frenchLabel,
                        selectedLevel = frenchLevel,
                        onSelect = { frenchLevel = it }
                    )
                    LanguageLevelRow(
                        label = strings.englishLabel,
                        selectedLevel = englishLevel,
                        onSelect = { englishLevel = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = tcfScore,
                            onValueChange = { tcfScore = it },
                            label = { Text(strings.tcfScoreLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ieltsScore,
                            onValueChange = { ieltsScore = it },
                            label = { Text(strings.ieltsScoreLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Targets, Budget & Goals
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.targetCountriesLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TARGET_COUNTRY_OPTIONS.forEach { country ->
                            val selected = country in targetCountries
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    targetCountries = if (selected) targetCountries - country else targetCountries + country
                                },
                                label = { Text(country) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.annualBudgetLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_budget_input")
                    )

                    OutlinedTextField(
                        value = careerGoals,
                        onValueChange = { careerGoals = it },
                        label = { Text(strings.careerGoalsLabel) },
                        placeholder = { Text(strings.careerGoalsPlaceholder) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_goals_input")
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val parsedGpa = gpaText.replace(",", ".").toDoubleOrNull() ?: 15.0
                    val clampedGpa = parsedGpa.coerceIn(0.0, gpaScale.maxVal)
                    val parsedBudget = (budgetText.toLongOrNull() ?: 5000L).coerceIn(0L, 200_000L)
                    onSaveProfile(
                        StudentProfile(
                            fullName = fullName,
                            currentLevel = currentLevel.key,
                            streamMajor = streamMajor,
                            gpaScale = gpaScale.key,
                            gpaValue = clampedGpa,
                            arabicLevel = arabicLevel,
                            frenchLevel = frenchLevel,
                            englishLevel = englishLevel,
                            tcfScore = tcfScore,
                            ieltsScore = ieltsScore,
                            targetCountries = targetCountries.toList(),
                            annualBudgetUsd = parsedBudget,
                            careerGoals = careerGoals
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_profile_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.saveProfile, style = MaterialTheme.typography.titleMedium)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LanguageLevelRow(
    label: String,
    selectedLevel: String,
    onSelect: (String) -> Unit
) {
    val strings = UniHorizonThemeTokens.strings
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CEFR_LEVELS.forEach { lvl ->
                val display = when (lvl) {
                    "none" -> strings.levelNone
                    "native" -> strings.levelNative
                    else -> lvl
                }
                FilterChip(
                    selected = selectedLevel == lvl,
                    onClick = { onSelect(lvl) },
                    label = { Text(display, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}
