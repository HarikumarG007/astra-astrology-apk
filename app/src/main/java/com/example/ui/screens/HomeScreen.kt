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
import com.example.ui.components.DailyMuhurthaCard
import com.example.ui.components.HoroscopeScorecardCard
import com.example.ui.components.KeralaRashiChakraView
import com.example.ui.components.PeriodClassificationBadge
import com.example.ui.components.PersonalGuidanceCard
import com.example.ui.components.YinYangBalanceMedallion
import com.example.ui.theme.AuspiciousEmerald
import com.example.ui.theme.CautionCoral
import com.example.ui.theme.DeepBronzeDark
import com.example.ui.theme.RoyalIndigo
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
        // 1. Hero Banner Card with Adaptive Light / Dark Editorial Scrim
        item {
            val heroTitleColor = if (isDarkTheme) Color(0xFFFFD166) else DeepBronzeDark
            val heroSubtitleColor = if (isDarkTheme) Color(0xFFFBF7EE) else Color(0xFF3E3529)
            val heroBodyColor = if (isDarkTheme) Color.White else Color(0xFF1C1812)
            val heroAccentColor = if (isDarkTheme) Color(0xFFFFD166) else RoyalIndigo
            val heroMetaColor = if (isDarkTheme) Color(0xFFB8C7E0) else Color(0xFF5D5344)
            val scrimColors = if (isDarkTheme) {
                listOf(Color(0x9E080D1A), Color(0xEB0B101E))
            } else {
                listOf(Color(0xDDFBF7EE), Color(0xF5F6EFE2))
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.5f else 0.32f),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_astrology_hero),
                        contentDescription = "Astra Astrology Malayalam Hero Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(colors = scrimColors))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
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
                                        color = heroTitleColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "കേരള പാരമ്പര്യ സമ്പൂർണ്ണ വൈദിക ജ്യോതിഷം",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = heroSubtitleColor,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onToggleTheme,
                                    modifier = Modifier.testTag("home_theme_mode_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                                        tint = heroTitleColor
                                    )
                                }
                                IconButton(
                                    onClick = onRequestSavePrompt,
                                    modifier = Modifier.testTag("home_save_horoscope_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = "Save Horoscope Explicitly",
                                        tint = heroTitleColor
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.35f else 0.2f)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${report.birthData.name} • ${report.birthData.placeNameMalayalam} (${report.birthData.districtMalayalam})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroBodyColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.25f else 0.14f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(50))
                                        .clickable { onNavigateJathakamSub(JathakamSubTab.BIRTH_DETAILS) }
                                        .testTag("home_edit_birth_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Birth Details",
                                            tint = heroTitleColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "തിരുത്തുക",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = heroTitleColor
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "📅 ${report.birthData.formattedDate} • 🕒 ${report.birthData.formattedTimeWithMalayalamPeriod} • ${report.birthData.gender.malayalam}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = heroAccentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ലഗ്നം: ${report.lagnaRashi.malayalamName} • കൂറ്: ${report.chandraRashi.malayalamName} • നക്ഷത്രം: ${report.janmaNakshatra.malayalamName} (പാദം ${report.janmaPada})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = heroBodyColor,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME} • അയനാംശം: ${report.validationSummary.ayanamsaUsedDegrees}",
                                fontSize = 11.sp,
                                color = heroMetaColor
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

        // 2b. Honest Swiss Ephemeris Horoscope Strength Scorecard
        item {
            HoroscopeScorecardCard(scorecard = report.scorecard)
        }

        // 2c. Live Daily Tarabala, Chandrabala & Muhurtham Timings
        item {
            DailyMuhurthaCard(muhurtha = report.dailyMuhurtha)
        }

        // 2d. Honest Yogas vs Doshas Highlights Summary
        item {
            val positiveYogas = report.yogasAndDoshas.filter { !it.isDosha }
            val doshas = report.yogasAndDoshas.filter { it.isDosha }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .testTag("home_yogas_doshas_summary")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ശുഭ യോഗങ്ങളും ജാഗ്രതാ ദോഷങ്ങളും",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onNavigateMoreSub(MoreSubScreen.YOGAS_DOSHAS) }) {
                            Text("എല്ലാം കാണുക →", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = AuspiciousEmerald.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, AuspiciousEmerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "ശുഭ യോഗങ്ങൾ: ${positiveYogas.size}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuspiciousEmerald
                                )
                                Text(
                                    text = positiveYogas.firstOrNull()?.nameMalayalam?.cleanPredictionText()
                                        ?: "പ്രത്യേക ശുഭയോഗങ്ങൾ കുറവാണ്",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }

                        Surface(
                            color = CautionCoral.copy(alpha = if (doshas.isNotEmpty()) 0.12f else 0.06f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, CautionCoral.copy(alpha = if (doshas.isNotEmpty()) 0.4f else 0.2f), RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "ദോഷ/ജാഗ്രതകൾ: ${doshas.size}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (doshas.isNotEmpty()) CautionCoral else AuspiciousEmerald
                                )
                                Text(
                                    text = doshas.firstOrNull()?.nameMalayalam?.cleanPredictionText()
                                        ?: "പ്രധാന ദോഷങ്ങൾ കാണുന്നില്ല",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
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
                            text = "ജന്മ പഞ്ചാംഗ സംഗ്രഹം (Birth Panchanga)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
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
                        Text(
                            text = "ഇപ്പോഴത്തെ ദശാകാലവും ഫലവും",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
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
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ഇന്നത്തെ ഫലവും ഗോചര സമയസൂചനയും",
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

        // 7. Personal Guidance & Traditional Remedies Card
        item {
            PersonalGuidanceCard(guidance = report.personalGuidance)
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
