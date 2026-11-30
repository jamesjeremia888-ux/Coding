package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.NumerologyEngine
import com.example.ui.components.VortexEnneagramWheel
import com.example.ui.theme.LocalRitualPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VortexScreen(
    onAnchorPhraseAsIntention: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRitualPalette.current
    val doublingSteps = remember { NumerologyEngine.vortexDoublingSequence(12) }

    var activeStepIndex by remember { mutableIntStateOf(0) }
    var selectedManualDigit by remember { mutableIntStateOf(9) }
    var useDecoderHighlight by remember { mutableStateOf(false) }

    var decoderInput by remember { mutableStateOf("") }
    val decoderResult = remember(decoderInput) { NumerologyEngine.analyzeText(decoderInput) }

    val highlightedDigit = if (useDecoderHighlight && decoderInput.isNotBlank()) {
        decoderResult.digitalRoot
    } else {
        selectedManualDigit
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "TESLA VORTEX GEOMETRY",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.morningGold
                    )
                    Text(
                        text = "3·6·9 Frequency Decoder",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Explore the 1-2-4-8-7-5 doubling circuit and the higher-order 3-6-9 harmonic axis.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Interactive Vortex Enneagram Wheel
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        VortexEnneagramWheel(
                            highlightedDigit = highlightedDigit,
                            modifier = Modifier.size(276.dp)
                        )

                        // Digit Selector Chips (1..9)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (d in 1..9) {
                                val isTesla = d == 3 || d == 6 || d == 9
                                FilterChip(
                                    selected = highlightedDigit == d,
                                    onClick = {
                                        useDecoderHighlight = false
                                        selectedManualDigit = d
                                    },
                                    label = {
                                        Text(
                                            text = d.toString(),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (isTesla) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        selectedLabelColor = if (isTesla) palette.morningGold else palette.afternoonCyan
                                    ),
                                    modifier = Modifier.testTag("vortex_node_$d")
                                )
                            }
                        }

                        // Step Through Doubling Sequence
                        val currentVortexStep = doublingSteps[activeStepIndex]
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Doubling Circuit Step ${activeStepIndex + 1}/12",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.afternoonCyan
                                )
                                Text(
                                    text = currentVortexStep.equation,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    useDecoderHighlight = false
                                    activeStepIndex = 0
                                    selectedManualDigit = 9
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vortex_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Axis 9")
                            }
                            Button(
                                onClick = {
                                    useDecoderHighlight = false
                                    val next = (activeStepIndex + 1) % doublingSteps.size
                                    activeStepIndex = next
                                    selectedManualDigit = doublingSteps[next].digitalRoot
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("vortex_step_button")
                            ) {
                                Text("Double (×2)")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Forward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Intention & Numerology Digital Root Decoder
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (decoderResult.isTeslaKey && decoderInput.isNotBlank()) {
                            palette.morningGold.copy(alpha = 0.65f)
                        } else {
                            palette.cardBorder
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Pythagorean Intention Decoder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = decoderInput,
                            onValueChange = {
                                if (it.length <= 180) {
                                    decoderInput = it
                                    useDecoderHighlight = it.isNotBlank()
                                }
                            },
                            label = { Text("Enter an affirmation, name, or date") },
                            placeholder = { Text("e.g., I attract radiant creative flow") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("decoder_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (decoderResult.isTeslaKey) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (decoderResult.isTeslaKey) palette.morningGold else palette.afternoonCyan
                                )
                            ) {
                                Text(
                                    text = decoderResult.digitalRoot.toString(),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (decoderResult.isTeslaKey) palette.morningGold else palette.afternoonCyan,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = decoderResult.archetypeTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (decoderResult.isTeslaKey) "3·6·9 Tesla Harmonic Key" else "Physical Doubling Circuit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (decoderResult.isTeslaKey) palette.morningGold else palette.afternoonCyan
                                )
                            }
                        }

                        if (decoderResult.reductionSteps.isNotEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    decoderResult.reductionSteps.forEach { step ->
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = decoderResult.resonanceDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tuning Tip: ${decoderResult.tuningTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (decoderInput.trim().isNotEmpty()) {
                            Button(
                                onClick = { onAnchorPhraseAsIntention(decoderInput.trim()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("decoder_use_intention_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Anchor as Active Intention")
                            }
                        }
                    }
                }
            }
        }
    }
}
