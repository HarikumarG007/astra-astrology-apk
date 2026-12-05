package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.PeriodClassificationBadge

/**
 * Interactive Vimshottari Dasha Screen:
 * Shows simple, clean Malayalam predictions for Mahadasha -> Antardasha -> Pratyantardasha,
 * while keeping technical astrological metadata hidden by default.
 */
@Composable
fun DashaScreen(report: CompleteJathakamReport) {
    var selectedMaha by remember(report) { mutableStateOf(report.currentMahadasha) }
    var selectedAntar by remember(selectedMaha) {
        mutableStateOf(selectedMaha.antardashas.find { it.isCurrent } ?: selectedMaha.antardashas.first())
    }
    var selectedPraty by remember(selectedAntar) {
        mutableStateOf(selectedAntar.pratyantardashas.find { it.isCurrent } ?: selectedAntar.pratyantardashas.first())
    }
    var showMahaTechDetails by remember { mutableStateOf(false) }
    var showAntarTechDetails by remember { mutableStateOf(false) }
    var showPratyTechDetails by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dasha_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Birth Dasha Balance & Current Active Period Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ദശാകാല ഫലങ്ങൾ",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.birthDashaBalanceMal.cleanPredictionText(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        text = "ഇപ്പോഴത്തെ ദശാകാലം ${report.currentMahadasha.lord.malayalamName.cleanPredictionText()} ദശയിൽ ${report.currentAntardasha.antardashaLord.malayalamName.cleanPredictionText()} അപഹാരം",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "താഴെയുള്ള ദശകളും അപഹാരങ്ങളും തിരഞ്ഞെടുത്ത് ഓരോ കാലഘട്ടത്തിലെയും ലളിതമായ മലയാളം പ്രവചനങ്ങൾ വായിക്കാം",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Level 1: Interactive 9 Mahadasha Timeline Selector
        item {
            Text(
                text = "മഹാദശ തിരഞ്ഞെടുക്കുക",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(report.mahadashas) { maha ->
                    val isSelected = (maha.lord == selectedMaha.lord && maha.startEpochMillis == selectedMaha.startEpochMillis)
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(175.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected || maha.isCurrent) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                selectedMaha = maha
                                selectedAntar = maha.antardashas.find { it.isCurrent } ?: maha.antardashas.first()
                                selectedPraty = selectedAntar.pratyantardashas.find { it.isCurrent } ?: selectedAntar.pratyantardashas.first()
                            }
                            .testTag("maha_card_${maha.lord.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = maha.lord.malayalamName.substringBefore(" "),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (maha.isCurrent) {
                                    Text(
                                        text = "ഇപ്പോൾ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            Text(
                                text = "${maha.startDateFormatted} മുതൽ\n${maha.endDateFormatted} വരെ",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                            Text(
                                text = "ശേഷിക്കുന്നത് ${maha.remainingYearsFormatted.cleanPredictionText()}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Selected Mahadasha Clean Prediction Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedMaha.lord.malayalamName.cleanPredictionText()} മഹാദശ ഫലം",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${selectedMaha.startDateFormatted} മുതൽ ${selectedMaha.endDateFormatted} വരെ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PeriodClassificationBadge(classification = selectedMaha.classification)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        text = selectedMaha.detailedInterpretationMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    // Technical details hidden by default
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMahaTechDetails = !showMahaTechDetails }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showMahaTechDetails) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showMahaTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Mahadasha Technical Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showMahaTechDetails) {
                        Text(
                            text = selectedMaha.lordPlacementSummaryMal.cleanPredictionText(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Level 2: Antardasha Selector inside Selected Mahadasha
        item {
            Text(
                text = "${selectedMaha.lord.malayalamName.substringBefore(" ")} ദശയിലെ അപഹാരങ്ങൾ",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedMaha.antardashas) { antar ->
                    val isSelected = (antar.antardashaLord == selectedAntar.antardashaLord && antar.startEpochMillis == selectedAntar.startEpochMillis)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedAntar = antar
                            selectedPraty = antar.pratyantardashas.find { it.isCurrent } ?: antar.pratyantardashas.first()
                        },
                        label = {
                            Text(
                                "${antar.antardashaLord.malayalamName.substringBefore(" ")}${if (antar.isCurrent) " ഇപ്പോൾ" else ""}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("antar_chip_${antar.antardashaLord.name.lowercase()}")
                    )
                }
            }
        }

        // Selected Antardasha Clean Prediction Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedMaha.lord.malayalamName.substringBefore(" ")} ദശയിൽ ${selectedAntar.antardashaLord.malayalamName.cleanPredictionText()} അപഹാരം",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${selectedAntar.startDateFormatted} മുതൽ ${selectedAntar.endDateFormatted} വരെ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PeriodClassificationBadge(classification = selectedAntar.classification)
                    }

                    Text(
                        text = selectedAntar.detailedInterpretationMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAntarTechDetails = !showAntarTechDetails }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showAntarTechDetails) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showAntarTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Antardasha Technical Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showAntarTechDetails) {
                        Text(
                            text = "സജീവ ഭാവങ്ങൾ ${selectedAntar.relevantHouses.joinToString(" ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Level 3: Pratyantardasha Selector & Clean Prediction
        item {
            Text(
                text = "പ്രത്യന്തരദശ തിരഞ്ഞെടുക്കുക",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedAntar.pratyantardashas) { praty ->
                    val isSelected = (praty.pratyantardashaLord == selectedPraty.pratyantardashaLord && praty.startEpochMillis == selectedPraty.startEpochMillis)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedPraty = praty },
                        label = {
                            Text(
                                "${praty.pratyantardashaLord.malayalamName.substringBefore(" ")}${if (praty.isCurrent) " ഇപ്പോൾ" else ""}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("praty_chip_${praty.pratyantardashaLord.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .testTag("pratyantardasha_detail_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "പ്രത്യന്തരദശ ${selectedPraty.pratyantardashaLord.malayalamName.cleanPredictionText()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        PeriodClassificationBadge(classification = selectedPraty.classification)
                    }
                    Text(
                        text = "${selectedPraty.startDateFormatted} മുതൽ ${selectedPraty.endDateFormatted} വരെ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        text = selectedPraty.interpretationMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPratyTechDetails = !showPratyTechDetails }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showPratyTechDetails) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showPratyTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Pratyantardasha Technical Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showPratyTechDetails) {
                        Text(
                            text = "ബന്ധപ്പെട്ട ഭാവങ്ങൾ ${selectedPraty.relevantHouses.joinToString(" ")} യോഗ സൂചനകൾ ${selectedPraty.relevantYogas.joinToString(" ") { it.cleanPredictionText() }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
