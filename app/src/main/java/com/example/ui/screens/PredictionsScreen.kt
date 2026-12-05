package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.PeriodClassificationBadge
import com.example.viewmodel.PredictionSubTab

@Composable
fun PredictionsScreen(
    report: CompleteJathakamReport,
    selectedSubTab: PredictionSubTab,
    onSelectSubTab: (PredictionSubTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(PredictionSubTab.entries) { sub ->
                FilterChip(
                    selected = (sub == selectedSubTab),
                    onClick = { onSelectSubTab(sub) },
                    label = { Text(sub.malayalam.cleanPredictionText(), style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("pred_subtab_${sub.name.lowercase()}")
                )
            }
        }

        when (selectedSubTab) {
            PredictionSubTab.CAREER_GOVT_PSC -> CareerAndPscModuleView(report = report)
            PredictionSubTab.EDUCATION -> SingleLifeDomainListView(domains = listOf(report.educationReport))
            PredictionSubTab.MARRIAGE_PARTNER -> SingleLifeDomainListView(
                domains = listOf(report.marriageReport, report.partnerPersonalityReport, report.partnerAppearanceReport)
            )
            PredictionSubTab.FINANCE_BUSINESS -> SingleLifeDomainListView(
                domains = listOf(report.financeReport, report.businessReport)
            )
            PredictionSubTab.PROPERTY_FOREIGN -> SingleLifeDomainListView(
                domains = listOf(report.propertyVehicleReport, report.foreignTravelReport)
            )
            PredictionSubTab.FAMILY_CHILDREN -> SingleLifeDomainListView(
                domains = listOf(report.familyReport, report.childrenReport)
            )
            PredictionSubTab.SPIRITUALITY_LIFESTYLE -> SingleLifeDomainListView(
                domains = listOf(report.spiritualityReport, report.healthLifestyleReport)
            )
            PredictionSubTab.LIFE_TIMELINE -> LifeTimelineView(report.lifeTimeline)
            PredictionSubTab.PERIODIC -> PeriodicHoroscopeView(report.periodicHoroscope)
        }
    }
}

@Composable
private fun CareerAndPscModuleView(
    report: CompleteJathakamReport
) {
    var searchCategory by remember { mutableStateOf("") }
    val filteredCategories = remember(report.careerCategories, searchCategory) {
        if (searchCategory.isBlank()) report.careerCategories
        else report.careerCategories.filter {
            it.titleMalayalam.contains(searchCategory, ignoreCase = true) ||
                it.titleEnglish.contains(searchCategory, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("career_module_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LifeDomainCard(domain = report.careerGeneralReport)
        }

        item {
            OutlinedTextField(
                value = searchCategory,
                onValueChange = { searchCategory = it },
                label = { Text("തൊഴിൽ മേഖല തിരയുക") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("career_category_search")
            )
        }

        items(filteredCategories) { cat ->
            var showTechDetails by remember { mutableStateOf(false) }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .testTag("career_cat_${cat.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cat.titleMalayalam.cleanPredictionText(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        PeriodClassificationBadge(classification = cat.classification)
                    }

                    Text(
                        text = cat.supportingFactorsMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = cat.activeDashaSupportMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${cat.stabilityAndPromotionMal.cleanPredictionText()} ${cat.transitSupportMal.cleanPredictionText()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = cat.challengingFactorsMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = cat.examAndSelectionNoteMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Technical calculations hidden by default so only clean Malayalam predictions appear automatically
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTechDetails = !showTechDetails }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showTechDetails) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Technical Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showTechDetails) {
                        Text(
                            text = "അനുയോജ്യതാ സൂചിക ${cat.suitabilityScore} ശതമാനം ഭാവങ്ങൾ ${cat.relevantHouses.joinToString(" ")} ഗ്രഹങ്ങൾ ${cat.relevantPlanets.joinToString(" ") { it.malayalamName.cleanPredictionText() }} യോഗങ്ങൾ ${cat.relevantYogas.joinToString(" ") { it.cleanPredictionText() }}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleLifeDomainListView(
    domains: List<LifeDomainReport>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(domains) { dom ->
            LifeDomainCard(domain = dom)
        }
    }
}

@Composable
fun LifeDomainCard(domain: LifeDomainReport) {
    var showTechDetails by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .testTag("domain_card_${domain.domainId}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = domain.titleMalayalam.cleanPredictionText(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                PeriodClassificationBadge(classification = domain.classification)
            }

            Text(
                text = domain.summaryMalayalam.cleanPredictionText(),
                style = MaterialTheme.typography.bodyLarge
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            domain.detailedSections.forEach { (heading, content) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = heading.cleanPredictionText(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = content.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Text(
                text = domain.supportivePeriodsMal.cleanPredictionText(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = domain.cautionPeriodsMal.cleanPredictionText(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Technical astrological metadata hidden by default
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTechDetails = !showTechDetails }
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showTechDetails) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle Technical Details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (showTechDetails) {
                Text(
                    text = "പരിശോധിച്ച ഭാവങ്ങൾ ${domain.keyHouses.joinToString(" ")} ഗ്രഹങ്ങൾ ${domain.keyPlanets.joinToString(" ") { it.malayalamName.cleanPredictionText() }}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LifeTimelineView(stages: List<LifeTimelineStage>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("life_timeline_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "ജീവിത കാലഘട്ട പ്രവചനങ്ങൾ",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(stages) { stage ->
            var showTechDetails by remember { mutableStateOf(false) }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stage.titleMalayalam.cleanPredictionText(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        PeriodClassificationBadge(classification = stage.classification)
                    }
                    Text(
                        text = stage.detailedMalayalamNarrative.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stage.majorTransitNoteMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTechDetails = !showTechDetails }
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showTechDetails) "ദശാ യോഗ വിവരങ്ങൾ മറയ്ക്കുക" else "ദശാ യോഗ വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showTechDetails) {
                        Text(
                            text = "${stage.dominantMahadashaMal.cleanPredictionText()} ${stage.dominantAntardashaMal.cleanPredictionText()} ${stage.activeYogasMal.cleanPredictionText()}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodicHoroscopeView(periodic: PeriodicHoroscopeReport) {
    val cards = listOf(
        "ഇന്നത്തെ ഫലം" to periodic.dailyMal.cleanPredictionText(),
        "ഈ ആഴ്ചയിലെ ഫലം" to periodic.weeklyMal.cleanPredictionText(),
        "ഈ മാസത്തെ ഫലം" to periodic.monthlyMal.cleanPredictionText(),
        "ഈ വർഷത്തെ ഫലം" to periodic.yearlyMal.cleanPredictionText()
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(cards) { (title, body) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
