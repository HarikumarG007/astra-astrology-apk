package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.AstronomicalEphemerisEngine
import com.example.model.CompleteJathakamReport
import com.example.model.cleanPredictionText
import com.example.ui.components.KeralaRashiChakraView
import com.example.ui.components.PeriodClassificationBadge
import com.example.ui.components.YinYangBalanceMedallion
import com.example.viewmodel.*

@Composable
fun HomeScreen(
    report: CompleteJathakamReport,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateTab: (MainNavTab) -> Unit,
    onNavigateJathakamSub: (JathakamSubTab) -> Unit,
    onNavigatePredictionSub: (PredictionSubTab) -> Unit,
    onNavigateMoreSub: (MoreSubScreen) -> Unit,
    onRequestSavePrompt: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Banner Card with Yin-Yang Visual Harmony Balance
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(215.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_astrology_hero),
                        contentDescription = "Astra Astrology Malayalam Hero Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x99080D1A),
                                        Color(0xE60B101E)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                YinYangBalanceMedallion(
                                    size = 38.dp,
                                    onClick = onToggleTheme,
                                    modifier = Modifier.testTag("yin_yang_theme_toggle")
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Astra Astrology Malayalam",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFFFD166),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "കേരള പാരമ്പര്യ സമ്പൂർണ്ണ വൈദിക ജ്യോതിഷം",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFBF7EE),
                                        fontSize = 12.5.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = onRequestSavePrompt,
                                modifier = Modifier.testTag("home_save_horoscope_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = "Save Horoscope Explicitly",
                                    tint = Color(0xFFFFD166)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${report.birthData.name} • ${report.birthData.placeNameMalayalam} (${report.birthData.districtMalayalam})",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "📅 ${report.birthData.formattedDate} • 🕒 ${report.birthData.formattedTimeWithMalayalamPeriod}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFD166),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ലഗ്നം: ${report.lagnaRashi.malayalamName} • കൂറ്: ${report.chandraRashi.malayalamName} • നക്ഷത്രം: ${report.janmaNakshatra.malayalamName} (പാദം ${report.janmaPada})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFE39F)
                            )
                            Text(
                                text = "${AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME} • അയനാംശം: ${report.validationSummary.ayanamsaUsedDegrees}",
                                fontSize = 11.sp,
                                color = Color(0xFFB8C7E0)
                            )
                        }
                    }
                }
            }
        }

        // 1b. Premium ₹99 Full Horoscope PDF & My Reports Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "പൂർണ്ണ ജാതക റിപ്പോർട്ട് (14-Section PDF)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "രാശി & നവാംശക ചാർട്ട്, 12 ഭാവം, ദശ, PSC/KAS & ഇമെയിൽ ഡെലിവറി",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "₹99",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateMoreSub(MoreSubScreen.ASTRA_PREMIUM_CHECKOUT) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_btn_premium_99")
                        ) {
                            Text("₹99 റിപ്പോർട്ട് നേടുക", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onNavigateMoreSub(MoreSubScreen.MY_REPORTS) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_btn_my_reports")
                        ) {
                            Text("എന്റെ റിപ്പോർട്ടുകൾ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Primary 8 Quick Action Buttons Grid (Exact required buttons)
        item {
            Text(
                text = "പ്രധാന സേവനങ്ങൾ (Quick Actions)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            data class QuickAction(
                val tag: String,
                val labelMal: String,
                val subEng: String,
                val icon: ImageVector,
                val onClick: () -> Unit
            )

            val actions = listOf(
                QuickAction("btn_my_jathakam", "എന്റെ ജാതകം", "Birth & Chart", Icons.Default.AutoAwesome) {
                    onNavigateJathakamSub(JathakamSubTab.BIRTH_DETAILS)
                },
                QuickAction("btn_detailed_pred", "വിശദമായ ഫലം", "Predictions", Icons.AutoMirrored.Filled.MenuBook) {
                    onNavigatePredictionSub(PredictionSubTab.CAREER_GOVT_PSC)
                },
                QuickAction("btn_dasha", "ദശ", "Vimshottari", Icons.Default.Timeline) {
                    onNavigateTab(MainNavTab.DASHA)
                },
                QuickAction("btn_yogas", "യോഗങ്ങൾ", "Yogas & Doshas", Icons.Default.Stars) {
                    onNavigateMoreSub(MoreSubScreen.YOGAS_DOSHAS)
                },
                QuickAction("btn_panchanga", "പഞ്ചാംഗം", "Panchanga", Icons.Default.WbSunny) {
                    onNavigateMoreSub(MoreSubScreen.PANCHANGA)
                },
                QuickAction("btn_career", "Career", "തൊഴിൽ & PSC", Icons.Default.Work) {
                    onNavigatePredictionSub(PredictionSubTab.CAREER_GOVT_PSC)
                },
                QuickAction("btn_marriage", "Marriage", "വിവാഹം & പൊരുത്തം", Icons.Default.Favorite) {
                    onNavigatePredictionSub(PredictionSubTab.MARRIAGE_PARTNER)
                },
                QuickAction("btn_reports", "Reports", "സമ്പൂർണ്ണ PDF", Icons.Default.PictureAsPdf) {
                    onNavigateMoreSub(MoreSubScreen.COMPLETE_REPORT_PDF)
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (rowItems in actions.chunked(2)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (act in rowItems) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { act.onClick() }
                                    .testTag(act.tag)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = act.icon,
                                                contentDescription = act.labelMal,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = act.labelMal,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = act.subEng,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Today's / Active Panchanga Summary Card (Tithi, Nakshatra, Karana, Vara, Yoga)
        item {
            val p = report.panchanga
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "പഞ്ചാംഗ സംഗ്രഹം (Panchanga)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { onNavigateMoreSub(MoreSubScreen.PANCHANGA) }) {
                            Text("വിശദമായി →", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    PanchangaKeyValueRow("തിഥി (Tithi)", "${p.tithiMalayalam} (${p.pakshaMalayalam})")
                    PanchangaKeyValueRow("നക്ഷത്രം (Nakshatra)", "${p.nakshatra.malayalamName} (പാദം ${p.nakshatraPada}) • അധിപൻ: ${p.nakshatra.lord.malayalamName}")
                    PanchangaKeyValueRow("കരണം (Karana)", "${p.karana.nameMalayalam} (${p.karana.nameEnglish}) • ${p.karana.natureMal}")
                    PanchangaKeyValueRow("നിത്യയോഗം & വാരം", "${p.nityaYogaMalayalam} • ${p.varaMalayalam}")
                    PanchangaKeyValueRow("മലയാള മാസം", "${p.malayalamMasa} • ${p.samvatsaraMalayalam}")
                    PanchangaKeyValueRow("സൂര്യോദയം / അസ്തമയം", "${p.sunriseFormatted} / ${p.sunsetFormatted}")
                }
            }
        }

        // 4. Current Mahadasha, Antardasha & Pratyantardasha Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ഇപ്പോഴത്തെ ദശാകാലവും ഫലവും",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        PeriodClassificationBadge(classification = report.currentAntardasha.classification)
                    }

                    Text(
                        text = "മഹാദശ ${report.currentMahadasha.lord.malayalamName.cleanPredictionText()}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "അപഹാരം ${report.currentAntardasha.antardashaLord.malayalamName.cleanPredictionText()}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { report.currentMahadasha.elapsedPercentage / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = report.currentAntardasha.careerAndPscMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        // 5. Interactive Kerala Rashi Chakra Preview on Home
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "കേരള ശൈലി രാശിചക്രം",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    KeralaRashiChakraView(
                        chartTitleMalayalam = "രാശിചക്രം",
                        chartSubtitleMalayalam = "${report.janmaNakshatra.malayalamName} ${report.chandraRashi.malayalamName}",
                        lagnaRashi = report.lagnaRashi,
                        planetSigns = report.planets.associate { it.planet to it.rashi }
                    )
                }
            }
        }

        // 6. Important Transit & Quick Prediction Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ഇന്നത്തെ ഫലവും പ്രധാന സമയസൂചനയും",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = report.periodicHoroscope.dailyMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Text(
                        text = report.transitReport.jupiterTransitDetailedMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = report.transitReport.saturnTransitDetailedMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PanchangaKeyValueRow(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
