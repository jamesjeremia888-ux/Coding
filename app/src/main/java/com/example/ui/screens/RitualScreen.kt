package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Intention
import com.example.data.IntentionCategory
import com.example.data.RitualPhase
import com.example.domain.NumerologyEngine
import com.example.ui.SanctuaryDashboard
import com.example.ui.components.RitualOrbitalRing
import com.example.ui.theme.LocalRitualPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RitualScreen(
    dashboard: SanctuaryDashboard,
    selectedPhase: RitualPhase,
    isMutating: Boolean,
    cycleCompletedBanner: Boolean,
    onDismissCycleBanner: () -> Unit,
    onSelectPhase: (RitualPhase) -> Unit,
    onRecordRepetition: (RitualPhase) -> Unit,
    onSaveReflection: (String) -> Unit,
    onActivateIntention: (String) -> Unit,
    onOpenNewIntention: () -> Unit,
    onOpenEditIntention: (Intention) -> Unit,
    onQuickCreateTemplate: (String, IntentionCategory, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRitualPalette.current
    val haptics = LocalHapticFeedback.current
    var showSwitcherSheet by remember { mutableStateOf(false) }

    val activeIntention = dashboard.activeIntention
    val todayLog = dashboard.todayLog
    val morningCount = (todayLog?.morningCount ?: 0L).toInt().coerceIn(0, 3)
    val afternoonCount = (todayLog?.afternoonCount ?: 0L).toInt().coerceIn(0, 6)
    val eveningCount = (todayLog?.eveningCount ?: 0L).toInt().coerceIn(0, 9)
    val strictTyping = dashboard.profile?.strictTypingMode == true

    var typedAffirmation by remember(activeIntention?.id, selectedPhase) { mutableStateOf("") }
    var reflectionText by remember(todayLog?.id, todayLog?.reflectionNote) {
        mutableStateOf(todayLog?.reflectionNote ?: "")
    }
    var pulseTrigger by remember { mutableStateOf(false) }
    val pulseScale by animateFloatAsState(
        targetValue = if (pulseTrigger) 0.96f else 1f,
        animationSpec = spring(stiffness = 450f),
        finishedListener = { pulseTrigger = false },
        label = "sealPulse"
    )

    LaunchedEffect(cycleCompletedBanner) {
        if (cycleCompletedBanner) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vortex_hero_1796060796496),
                        contentDescription = stringResource(R.string.cd_vortex_hero),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, palette.morningGold.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Current streak",
                                        tint = palette.morningGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${dashboard.currentStreak}d Streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = onOpenNewIntention,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("new_intention_top_button"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Column {
                            Text(
                                text = "TODAY'S 3·6·9 SANCTUARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.morningGold
                            )
                            Text(
                                text = dashboard.todayKey,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // 2. Celebratory Cycle Complete Banner
            item {
                AnimatedVisibility(visible = cycleCompletedBanner || todayLog?.completedFlag == true) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        border = BorderStroke(1.dp, palette.morningGold)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Cycle complete",
                                    tint = palette.morningGold
                                )
                                Column {
                                    Text(
                                        text = "3·6·9 Vortex Aligned",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.morningGold
                                    )
                                    Text(
                                        text = "All 18 repetitions sealed for today.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (cycleCompletedBanner) {
                                TextButton(onClick = onDismissCycleBanner) {
                                    Text("Close")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Empty state if user has no intentions yet
            if (activeIntention == null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.morningGold,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_intentions_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.empty_intentions_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenNewIntention,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("empty_create_intention_button")
                            ) {
                                Text(stringResource(R.string.create_intention_cta))
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick-Start Affirmations",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        NumerologyEngine.curatedTemplates.take(3).forEachIndexed { idx, tpl ->
                            OutlinedCard(
                                onClick = {
                                    onQuickCreateTemplate(tpl.title, tpl.category, tpl.recommendedDays)
                                },
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_template_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add template",
                                        tint = palette.morningGold,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 4. Orbital Progress & Active Intention Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = activeIntention.categoryEnum.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.morningGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "ROOT ${activeIntention.digitalRoot}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.afternoonCyan,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = activeIntention.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { showSwitcherSheet = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("switch_intention_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Switch")
                                        }
                                        TextButton(
                                            onClick = { onOpenEditIntention(activeIntention) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("edit_active_intention_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit")
                                        }
                                    }
                                }

                                RitualOrbitalRing(
                                    morningCount = morningCount,
                                    afternoonCount = afternoonCount,
                                    eveningCount = eveningCount,
                                    selectedPhase = selectedPhase,
                                    ringSize = 132.dp
                                )
                            }
                        }
                    }
                }

                // 5. Phase Selector Row (3 Dawn · 6 Solar · 9 Astral)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhaseSelectorCard(
                            phase = RitualPhase.MORNING,
                            count = morningCount,
                            icon = Icons.Rounded.WbTwilight,
                            accent = palette.morningGold,
                            selected = selectedPhase == RitualPhase.MORNING,
                            recommended = dashboard.recommendedPhase == RitualPhase.MORNING,
                            onClick = { onSelectPhase(RitualPhase.MORNING) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phase_tab_morning")
                        )
                        PhaseSelectorCard(
                            phase = RitualPhase.AFTERNOON,
                            count = afternoonCount,
                            icon = Icons.Rounded.WbSunny,
                            accent = palette.afternoonCyan,
                            selected = selectedPhase == RitualPhase.AFTERNOON,
                            recommended = dashboard.recommendedPhase == RitualPhase.AFTERNOON,
                            onClick = { onSelectPhase(RitualPhase.AFTERNOON) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phase_tab_afternoon")
                        )
                        PhaseSelectorCard(
                            phase = RitualPhase.EVENING,
                            count = eveningCount,
                            icon = Icons.Rounded.NightsStay,
                            accent = palette.eveningViolet,
                            selected = selectedPhase == RitualPhase.EVENING,
                            recommended = dashboard.recommendedPhase == RitualPhase.EVENING,
                            onClick = { onSelectPhase(RitualPhase.EVENING) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phase_tab_evening")
                        )
                    }
                }

                // 6. Active Phase Ritual Workspace
                item {
                    val phaseCount = when (selectedPhase) {
                        RitualPhase.MORNING -> morningCount
                        RitualPhase.AFTERNOON -> afternoonCount
                        RitualPhase.EVENING -> eveningCount
                    }
                    val phaseTarget = selectedPhase.targetCount
                    val phaseComplete = phaseCount >= phaseTarget
                    val phaseColor = when (selectedPhase) {
                        RitualPhase.MORNING -> palette.morningGold
                        RitualPhase.AFTERNOON -> palette.afternoonCyan
                        RitualPhase.EVENING -> palette.eveningViolet
                    }

                    val normalizedExpected = activeIntention.title.trim().lowercase()
                    val normalizedTyped = typedAffirmation.trim().lowercase()
                    val strictMatch = normalizedTyped.isNotEmpty() && normalizedTyped == normalizedExpected

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${selectedPhase.title} (${selectedPhase.windowLabel})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = phaseColor
                                    )
                                    Text(
                                        text = "${selectedPhase.subtitle} · $phaseCount / $phaseTarget",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (phaseComplete) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Phase complete",
                                        tint = phaseColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            // Repetition Node Track
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (i in 1..phaseTarget) {
                                    val filled = i <= phaseCount
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (filled) phaseColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                            )
                                    )
                                }
                            }

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "\"${activeIntention.title}\"",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }

                            if (!phaseComplete) {
                                OutlinedTextField(
                                    value = typedAffirmation,
                                    onValueChange = { typedAffirmation = it },
                                    label = {
                                        Text(
                                            if (strictTyping) "Type the affirmation exactly to seal"
                                            else "Write your affirmation (or tap Mindful Seal)"
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            val allowed = if (strictTyping) strictMatch else typedAffirmation.isNotBlank()
                                            if (allowed && !isMutating) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                pulseTrigger = true
                                                onRecordRepetition(selectedPhase)
                                                typedAffirmation = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("affirmation_input")
                                )

                                val canSeal = if (strictTyping) strictMatch && !isMutating else !isMutating

                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        pulseTrigger = true
                                        onRecordRepetition(selectedPhase)
                                        typedAffirmation = ""
                                    },
                                    enabled = canSeal,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = phaseColor,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .scale(pulseScale)
                                        .testTag("seal_repetition_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (strictTyping && !strictMatch) {
                                            "Match Affirmation to Seal (${phaseCount + 1}/$phaseTarget)"
                                        } else {
                                            "Seal Repetition ${phaseCount + 1} of $phaseTarget"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                Text(
                                    text = "All $phaseTarget repetitions for ${selectedPhase.title} are sealed. Move to the next phase when ready.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = phaseColor
                                )
                            }
                        }
                    }
                }

                // 7. Evening Synchronicity / Reflection Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Synchronicity & Gratitude Log",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Note signs, intuitive nudges, or gratitude observed today.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = reflectionText,
                                onValueChange = { if (it.length <= 500) reflectionText = it },
                                placeholder = { Text("What aligned for you today?") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reflection_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${reflectionText.length}/500",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { onSaveReflection(reflectionText) },
                                    enabled = !isMutating,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("save_reflection_button")
                                ) {
                                    Text("Save Note")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSwitcherSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSwitcherSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Active Intention",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    IconButton(
                        onClick = {
                            showSwitcherSheet = false
                            onOpenNewIntention()
                        },
                        modifier = Modifier.testTag("switcher_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New intention",
                            tint = palette.morningGold
                        )
                    }
                }

                val activeList = dashboard.intentions.filter { !it.archivedFlag }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(activeList, key = { it.id }) { item ->
                        val isSelected = item.id == activeIntention?.id
                        OutlinedCard(
                            onClick = {
                                onActivateIntention(item.id)
                                showSwitcherSheet = false
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) palette.morningGold else palette.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("switcher_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.categoryEnum.label} · Root ${item.digitalRoot}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.morningGold
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active",
                                        tint = palette.morningGold,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseSelectorCard(
    phase: RitualPhase,
    count: Int,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    recommended: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = phase.title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "$count/${phase.targetCount}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when (phase) {
                    RitualPhase.MORNING -> "Dawn"
                    RitualPhase.AFTERNOON -> "Solar"
                    RitualPhase.EVENING -> "Astral"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (recommended) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
