package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AiDocTarget
import com.example.data.AiStreamState
import com.example.data.AppLanguage
import com.example.data.ApplicationEntry
import com.example.data.DEFAULT_CHECKLIST_ITEMS
import com.example.data.StudentProfile
import com.example.data.University
import com.example.data.VaultEntry
import com.example.ui.components.GlassCard
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.UniHorizonThemeTokens

private enum class VaultTab { LETTER, CV, CHECKLIST }

@Composable
fun AiVaultScreen(
    savedApplications: List<ApplicationEntry>,
    universities: List<University>,
    vaultEntries: List<VaultEntry>,
    profile: StudentProfile?,
    selectedUniId: String?,
    aiState: AiStreamState,
    onSelectUni: (String) -> Unit,
    onGenerateAi: (AiDocTarget, University, AppLanguage, String, String, List<String>) -> Unit,
    onSaveVault: (String, AppLanguage, String, String, List<String>, Boolean) -> Unit,
    onCopiedToast: () -> Unit,
    onGoToMatches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = UniHorizonThemeTokens.strings
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_vault_banner)
    } else null

    // Resolve saved universities using catalog metadata or tracker entry fallback
    val savedList = remember(savedApplications, universities) {
        val byId = universities.associateBy { it.id }
        savedApplications.filter { it.saved }.map { app ->
            byId[app.universityId] ?: University(
                id = app.universityId,
                name = app.universityName,
                country = app.country,
                city = app.city,
                region = "france_europe",
                program = app.program,
                degree = "masters",
                scholarshipType = app.scholarshipType,
                fullScholarship = false,
                deadlineIso = app.deadlineIso,
                portalUrl = app.portalUrl,
                language = if (app.country.equals("France", true)) "fr" else "en",
                minGpa20 = 14.0,
                annualTuitionUsd = 5000,
                targetMajors = emptyList(),
                requiredLangLevel = "B2"
            )
        }
    }

    val activeUni = savedList.firstOrNull { it.id == selectedUniId } ?: savedList.firstOrNull()
    val activeVault = vaultEntries.firstOrNull { it.universityId == activeUni?.id }

    var activeTab by remember { mutableStateOf(VaultTab.LETTER) }
    var docLanguage by remember(activeUni?.id) {
        mutableStateOf(
            when {
                activeVault != null -> AppLanguage.fromCode(activeVault.docLanguage)
                activeUni?.language == "fr" -> AppLanguage.FR
                else -> AppLanguage.EN
            }
        )
    }
    var letterText by remember(activeUni?.id) { mutableStateOf(activeVault?.motivationLetter.orEmpty()) }
    var cvText by remember(activeUni?.id) { mutableStateOf(activeVault?.academicCvBullets.orEmpty()) }
    var checklistDone by remember(activeUni?.id) { mutableStateOf(activeVault?.checklistDone.orEmpty().toSet()) }

    // Sync local fields when Firestore vault updates arrive
    LaunchedEffect(activeVault?.universityId, activeVault?.updatedAt) {
        if (activeVault != null && aiState !is AiStreamState.Loading && aiState !is AiStreamState.Streaming) {
            if (activeVault.motivationLetter.isNotBlank() && letterText.isBlank()) {
                letterText = activeVault.motivationLetter
            }
            if (activeVault.academicCvBullets.isNotBlank() && cvText.isBlank()) {
                cvText = activeVault.academicCvBullets
            }
            checklistDone = activeVault.checklistDone.toSet()
        }
    }

    // Stream AI tokens directly into the editable editor
    LaunchedEffect(aiState) {
        when (aiState) {
            is AiStreamState.Streaming -> {
                if (aiState.target == AiDocTarget.LETTER) letterText = aiState.text
                else cvText = aiState.text
            }
            is AiStreamState.Success -> {
                if (aiState.target == AiDocTarget.LETTER) letterText = aiState.text
                else cvText = aiState.text
            }
            else -> Unit
        }
    }

    val isGenerating = aiState is AiStreamState.Loading || aiState is AiStreamState.Streaming

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_ai_vault_banner,
                    contentDescription = strings.vaultTitle,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.35f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE60B1120), Color(0x880B1120), Color(0x330B1120))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = strings.vaultTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = strings.vaultSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }

        if (activeUni == null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.noSavedForVaultTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.noSavedForVaultTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onGoToMatches,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("vault_go_matches_btn")
                        ) {
                            Text(strings.goToMatches)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            return@LazyColumn
        }

        // University selector chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.selectUniversity,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedList.forEach { uni ->
                        val selected = uni.id == activeUni.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectUni(uni.id) },
                            label = {
                                Text(
                                    text = uni.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("vault_uni_chip_${uni.id}")
                        )
                    }
                }
            }
        }

        // Mode switcher (Letter / CV / Checklist)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultModeChip(
                    selected = activeTab == VaultTab.LETTER,
                    icon = Icons.Rounded.Description,
                    label = strings.vaultModeLetter,
                    onClick = { activeTab = VaultTab.LETTER },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_mode_letter")
                )
                VaultModeChip(
                    selected = activeTab == VaultTab.CV,
                    icon = Icons.Rounded.WorkOutline,
                    label = strings.vaultModeCv,
                    onClick = { activeTab = VaultTab.CV },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_mode_cv")
                )
                VaultModeChip(
                    selected = activeTab == VaultTab.CHECKLIST,
                    icon = Icons.Rounded.Checklist,
                    label = strings.vaultModeChecklist,
                    onClick = { activeTab = VaultTab.CHECKLIST },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_mode_checklist")
                )
            }
        }

        // AI Error Banner
        if (aiState is AiStreamState.Error) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.aiErrorPrefix}: ${aiState.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        when (activeTab) {
            VaultTab.LETTER, VaultTab.CV -> {
                val isLetter = activeTab == VaultTab.LETTER
                val target = if (isLetter) AiDocTarget.LETTER else AiDocTarget.CV
                val textValue = if (isLetter) letterText else cvText

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.docLanguageLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(AppLanguage.EN, AppLanguage.FR, AppLanguage.AR).forEach { lang ->
                                        FilterChip(
                                            selected = docLanguage == lang,
                                            onClick = { docLanguage = lang },
                                            label = { Text(lang.code.uppercase()) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onGenerateAi(
                                        target,
                                        activeUni,
                                        docLanguage,
                                        letterText,
                                        cvText,
                                        checklistDone.toList()
                                    )
                                },
                                enabled = !isGenerating,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ai_generate_button")
                            ) {
                                if (isGenerating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.generatingWithAi)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isLetter) strings.generateLetterAi else strings.generateCvAi)
                                }
                            }

                            OutlinedTextField(
                                value = textValue,
                                onValueChange = { updated ->
                                    if (isLetter) letterText = updated else cvText = updated
                                },
                                placeholder = {
                                    Text(
                                        if (isLetter) strings.motivationLetterPlaceholder
                                        else strings.cvBulletsPlaceholder
                                    )
                                },
                                minLines = 10,
                                maxLines = 24,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_document_editor")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (textValue.isNotBlank()) {
                                            copyToClipboard(context, textValue)
                                            onCopiedToast()
                                        }
                                    },
                                    enabled = textValue.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_copy_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copyText)
                                }

                                Button(
                                    onClick = {
                                        onSaveVault(
                                            activeUni.id,
                                            docLanguage,
                                            letterText,
                                            cvText,
                                            checklistDone.toList(),
                                            true
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_save_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.saveDraft)
                                }
                            }
                        }
                    }
                }
            }

            VaultTab.CHECKLIST -> {
                val doneCount = DEFAULT_CHECKLIST_ITEMS.count { it.id in checklistDone }
                val progress = doneCount.toFloat() / DEFAULT_CHECKLIST_ITEMS.size.toFloat()

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.vaultModeChecklist,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = strings.checklistProgress(doneCount, DEFAULT_CHECKLIST_ITEMS.size),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (doneCount == DEFAULT_CHECKLIST_ITEMS.size) SuccessEmerald else MaterialTheme.colorScheme.primary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (doneCount == DEFAULT_CHECKLIST_ITEMS.size) SuccessEmerald else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            DEFAULT_CHECKLIST_ITEMS.forEach { itemDef ->
                                val checked = itemDef.id in checklistDone
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val updated = if (checked) checklistDone - itemDef.id else checklistDone + itemDef.id
                                            checklistDone = updated
                                            onSaveVault(
                                                activeUni.id,
                                                docLanguage,
                                                letterText,
                                                cvText,
                                                updated.toList(),
                                                false
                                            )
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isNowChecked ->
                                            val updated = if (isNowChecked) checklistDone + itemDef.id else checklistDone - itemDef.id
                                            checklistDone = updated
                                            onSaveVault(
                                                activeUni.id,
                                                docLanguage,
                                                letterText,
                                                cvText,
                                                updated.toList(),
                                                false
                                            )
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.checklistItemTitle(itemDef.id),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun VaultModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("UniHorizon AI Document", text))
}
