package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.AuspiciousEmerald
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.MixedAmber
import com.example.ui.theme.TempleGold

/**
 * Subtle Yin-Yang-inspired visual harmony medallion (Visual Design Balance Element Only).
 */
@Composable
fun YinYangBalanceMedallion(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    onClick: (() -> Unit)? = null
) {
    val goldColor = TempleGold
    val darkColor = Color(0xFF0D1322)
    val lightColor = Color(0xFFFBF7EE)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = this.size.minDimension
            val r = d / 2f
            drawArc(
                color = darkColor,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                size = Size(d, d)
            )
            drawArc(
                color = lightColor,
                startAngle = 270f,
                sweepAngle = 180f,
                useCenter = true,
                size = Size(d, d)
            )
            drawCircle(
                color = lightColor,
                radius = r / 2f,
                center = Offset(r, r / 2f)
            )
            drawCircle(
                color = darkColor,
                radius = r / 2f,
                center = Offset(r, r * 1.5f)
            )
            drawCircle(
                color = darkColor,
                radius = r / 6.5f,
                center = Offset(r, r / 2f)
            )
            drawCircle(
                color = goldColor,
                radius = r / 6.5f,
                center = Offset(r, r * 1.5f)
            )
            drawCircle(
                color = goldColor,
                radius = r - 1.5f,
                style = Stroke(width = 2.5f)
            )
        }
    }
}

@Composable
fun PeriodClassificationBadge(
    classification: PeriodClassification,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, icon) = when (classification) {
        PeriodClassification.FAVORABLE -> Triple(
            AuspiciousEmerald.copy(alpha = 0.14f),
            AuspiciousEmerald,
            Icons.Default.CheckCircle
        )
        PeriodClassification.MIXED -> Triple(
            MixedAmber.copy(alpha = 0.14f),
            MixedAmber,
            Icons.Default.RemoveCircleOutline
        )
        PeriodClassification.CHALLENGING -> Triple(
            CautionCoral.copy(alpha = 0.14f),
            CautionCoral,
            Icons.Default.WarningAmber
        )
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = modifier.border(1.dp, textColor.copy(alpha = 0.45f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = classification.englishLabel,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = classification.malayalamLabel,
                color = textColor,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Authentic Kerala-style 12-Rashi Square Chakra View.
 * Fixed clockwise signs starting with Meenam (top-left), Mesham (top-2nd), Idavam (top-3rd), Mithunam (top-right).
 * Uses pure weighted Row/Column layout (no SubcomposeLayout/BoxWithConstraints) so it renders
 * reliably inside any LazyColumn on all devices and emulators.
 */
@Composable
fun KeralaRashiChakraView(
    chartTitleMalayalam: String,
    chartSubtitleMalayalam: String,
    lagnaRashi: Rashi,
    planetSigns: Map<Planet, Rashi>,
    modifier: Modifier = Modifier,
    onRashiSelected: ((Rashi) -> Unit)? = null
) {
    var selectedRashi by remember(lagnaRashi) { mutableStateOf<Rashi?>(lagnaRashi) }
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
    val cellBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val centerBg = MaterialTheme.colorScheme.surface

    @Composable
    fun RowScope.RenderCell(rashi: Rashi, cellModifier: Modifier = Modifier.weight(1f).fillMaxHeight()) {
        val isLagna = (rashi == lagnaRashi)
        val isSelected = (rashi == selectedRashi)
        val houseNum = ((rashi.index - lagnaRashi.index + 12) % 12) + 1
        val planetsInCell = planetSigns.entries
            .filter { it.value == rashi }
            .map { it.key }

        RashiCellBox(
            rashi = rashi,
            houseNumber = houseNum,
            isLagna = isLagna,
            isSelected = isSelected,
            planets = planetsInCell,
            borderColor = borderColor,
            modifier = cellModifier.clickable {
                selectedRashi = rashi
                onRashiSelected?.invoke(rashi)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kerala_rashi_chakra_${chartTitleMalayalam.take(6)}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, borderColor, RoundedCornerShape(14.dp))
                .background(cellBg)
        ) {
            // Top Row (Row 0): Meenam, Mesham, Idavam, Mithunam
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                RenderCell(Rashi.MEENAM)
                RenderCell(Rashi.MESHAM)
                RenderCell(Rashi.IDAVAM)
                RenderCell(Rashi.MITHUNAM)
            }

            // Middle 2 Rows (Rows 1 & 2): Left column (Kumbham, Makaram), Center 2x2 Box, Right column (Karkadakam, Chingam)
            Row(modifier = Modifier.fillMaxWidth().weight(2f)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        RenderCell(Rashi.KUMBHAM)
                    }
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        RenderCell(Rashi.MAKARAM)
                    }
                }

                // 2x2 Center Medallion Box
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .fillMaxHeight()
                        .background(centerBg)
                        .border(1.5.dp, borderColor),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        YinYangBalanceMedallion(size = 28.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = chartTitleMalayalam,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = chartSubtitleMalayalam,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ലഗ്നം: ${lagnaRashi.malayalamName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        RenderCell(Rashi.KARKADAKAM)
                    }
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        RenderCell(Rashi.CHINGAM)
                    }
                }
            }

            // Bottom Row (Row 3): Dhanu, Vrischikam, Thulam, Kanni
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                RenderCell(Rashi.DHANU)
                RenderCell(Rashi.VRISCHIKAM)
                RenderCell(Rashi.THULAM)
                RenderCell(Rashi.KANNI)
            }
        }

        // Selected Rashi Interactive Inspector Bar
        selectedRashi?.let { sel ->
            val houseNum = ((sel.index - lagnaRashi.index + 12) % 12) + 1
            val occupants = planetSigns.entries.filter { it.value == sel }.map { it.key }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${sel.malayalamName} (${houseNum}-ാം ഭാവം) • രാശ്യാധിപൻ: ${sel.lord.malayalamName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (occupants.isEmpty()) "ഈ രാശിയിൽ ഗ്രഹങ്ങളില്ല (ശുദ്ധ ഭാവം)"
                            else "ഗ്രഹങ്ങൾ: ${occupants.joinToString(", ") { it.malayalamName }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RashiCellBox(
    rashi: Rashi,
    houseNumber: Int,
    isLagna: Boolean,
    isSelected: Boolean,
    planets: List<Planet>,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        isLagna -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .background(bgColor)
            .border(0.75.dp, borderColor)
            .padding(4.dp)
    ) {
        // Top row: Rashi Name & House Number
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rashi.malayalamName,
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
            Text(
                text = "$houseNumber",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            )
        }

        // Center: Lagna marker "ല" + Planet Malayalam short codes
        val tokens = buildList {
            if (isLagna) add("ല")
            planets.forEach { add(it.shortCodeMal) }
        }
        if (tokens.isNotEmpty()) {
            Text(
                text = tokens.joinToString(" "),
                fontSize = if (tokens.size > 3) 11.5.sp else 13.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLagna) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(top = 8.dp)
            )
        }
    }
}

/**
 * Honest Swiss-Ephemeris Horoscope Strength Scorecard (6 Areas with Percentage Meters).
 */
@Composable
fun HoroscopeScorecardCard(
    scorecard: List<HoroscopeScorecardItem>,
    modifier: Modifier = Modifier
) {
    if (scorecard.isEmpty()) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .testTag("home_scorecard_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "സത്യസന്ധമായ ജാതക ബല സൂചിക",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ഗ്രഹബലവും ദശാ-ഗോചര നിലയും അടിസ്ഥാനമാക്കിയ യഥാർത്ഥ വിലയിരുത്തൽ",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "Scorecard",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            scorecard.forEach { item ->
                val accentColor = when (item.classification) {
                    PeriodClassification.FAVORABLE -> AuspiciousEmerald
                    PeriodClassification.MIXED -> MixedAmber
                    PeriodClassification.CHALLENGING -> CautionCoral
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.titleMalayalam,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${item.scorePercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (item.scorePercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.16f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.honestVerdictMal,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            PeriodClassificationBadge(classification = item.classification)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Live IST Daily Tarabala, Chandrabala & Muhurtham Timings Card.
 */
@Composable
fun DailyMuhurthaCard(
    muhurtha: DailyMuhurthaTimings?,
    modifier: Modifier = Modifier
) {
    if (muhurtha == null) return
    val isAshtamaChandra = (muhurtha.chandrabalaHouse == 8)
    val taraColor = if (muhurtha.tarabalaIsGood) AuspiciousEmerald else CautionCoral
    val chandraColor = when {
        isAshtamaChandra || muhurtha.chandrabalaHouse in listOf(6, 12) -> CautionCoral
        muhurtha.chandrabalaHouse in listOf(1, 3, 6, 7, 10, 11) -> AuspiciousEmerald
        else -> MixedAmber
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .testTag("daily_muhurtha_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ഇന്നത്തെ താരാബലം, ചന്ദ്രബലം & മുഹൂർത്തം",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${muhurtha.dateFormatted} • ${muhurtha.weekdayMal} • ഇന്നത്തെ നക്ഷത്രം: ${muhurtha.todayNakshatraMal} (${muhurtha.todayChandraRashiMal})",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Daily Muhurtham Timings",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            // Tarabala & Chandrabala Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = taraColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, taraColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "താരാബലം (${muhurtha.tarabalaNumber}/9)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = taraColor
                        )
                        Text(
                            text = muhurtha.tarabalaNameMal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = muhurtha.tarabalaVerdictMal,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = chandraColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, chandraColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (isAshtamaChandra) "അഷ്ടമചന്ദ്രൻ (ജാഗ്രത)" else "ചന്ദ്രബലം (${muhurtha.chandrabalaHouse}-ാം ഭാവം)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = chandraColor
                        )
                        Text(
                            text = muhurtha.todayChandraRashiMal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = muhurtha.chandrabalaVerdictMal,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live IST Timings Grid
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MuhurthaTimingRow("രാഹുകാലം (ഒഴിവാക്കുക)", muhurtha.rahuKalam, CautionCoral)
                    MuhurthaTimingRow("യമകണ്ടകാലം", muhurtha.yamagandam, MixedAmber)
                    MuhurthaTimingRow("ഗുളികകാലം", muhurtha.gulikaKalam, MaterialTheme.colorScheme.secondary)
                    MuhurthaTimingRow("അഭിജിത്ത് മുഹൂർത്തം (ശുഭം)", muhurtha.abhijitMuhurtham, AuspiciousEmerald)
                }
            }
        }
    }
}

@Composable
private fun MuhurthaTimingRow(label: String, value: String, accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
    }
}

/**
 * Personal Guidance, Traditional Remedies & Ratna Caution Card.
 */
@Composable
fun PersonalGuidanceCard(
    guidance: PersonalGuidanceProfile?,
    modifier: Modifier = Modifier
) {
    if (guidance == null) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .testTag("personal_guidance_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "വ്യക്തിഗത മാർഗ്ഗനിർദ്ദേശവും ശാസ്ത്രീയ പരിഹാരങ്ങളും",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Personal Guidance",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            GuidanceFieldRow("അനുകൂല യോഗകാരക ഗ്രഹങ്ങൾ", guidance.beneficialPlanetsMal, AuspiciousEmerald)
            GuidanceFieldRow("പ്രത്യേക ജാഗ്രത വേണ്ട ഗ്രഹങ്ങൾ", guidance.challengingPlanetsMal, CautionCoral)
            GuidanceFieldRow("രത്നധാരണ നിർദ്ദേശം (Ratna Caution)", guidance.luckyRatnaMal, MaterialTheme.colorScheme.primary)
            GuidanceFieldRow("ശുഭ ദിവസങ്ങൾ & നിറങ്ങൾ", "${guidance.luckyDaysMal} • ${guidance.luckyColorsMal}", MaterialTheme.colorScheme.secondary)
            GuidanceFieldRow("അനുകൂല ദിക്ക് & ഇഷ്ടദേവത", "${guidance.luckyDirectionMal} • ${guidance.worshipDeityMal}", MaterialTheme.colorScheme.primary)
            GuidanceFieldRow("ആരോഗ്യ-ജീവിതശൈലി ശ്രദ്ധ", guidance.healthCareFocusMal, MixedAmber)

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = guidance.factualVsTraditionalNoteMal,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun GuidanceFieldRow(label: String, value: String, labelColor: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = labelColor
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
