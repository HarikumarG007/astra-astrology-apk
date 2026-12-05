package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeralaLocationDatabase
import com.example.engine.AstronomicalEphemerisEngine
import com.example.model.*
import com.example.ui.components.KeralaRashiChakraView
import com.example.util.AdMobManager
import com.example.viewmodel.JathakamSubTab
import java.util.Locale

@Composable
fun JathakamScreen(
    birthData: BirthData,
    birthFormRevision: Int = 0,
    report: CompleteJathakamReport,
    selectedSubTab: JathakamSubTab,
    validationError: String?,
    onSelectSubTab: (JathakamSubTab) -> Unit,
    onSelectKeralaLocation: (KeralaLocation) -> Unit,
    onCalculateJathakam: (BirthData, Boolean) -> Unit,
    onRequestSaveHoroscope: () -> Unit,
    rewardedAdEnabled: Boolean = true,
    isRewardedUnlocked: Boolean = false,
    onUnlockRewarded: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal Sub-navigation bar for Jathakam
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(JathakamSubTab.entries) { sub ->
                val selected = (sub == selectedSubTab)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSubTab(sub) },
                    label = { Text(sub.malayalam, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("jathakam_subtab_${sub.name.lowercase()}")
                )
            }
        }

        when (selectedSubTab) {
            JathakamSubTab.BIRTH_DETAILS -> BirthDetailsInputSection(
                initialBirthData = birthData,
                birthFormRevision = birthFormRevision,
                report = report,
                validationError = validationError,
                onSelectKeralaLocation = onSelectKeralaLocation,
                onCalculate = { updated -> onCalculateJathakam(updated, true) },
                onRequestSave = onRequestSaveHoroscope,
                onUnlockRewarded = onUnlockRewarded,
                onShowMessage = onShowMessage
            )
            JathakamSubTab.RASHI_LAGNA -> RashiAndLagnaSection(
                report = report,
                onEditBirthDetails = { onSelectSubTab(JathakamSubTab.BIRTH_DETAILS) }
            )
            JathakamSubTab.NAKSHATRA -> NakshatraDetailsSection(report = report)
            JathakamSubTab.PLANETS -> PlanetaryPositionsSection(report = report)
            JathakamSubTab.BHAVA -> BhavaAnalysisSection(report = report)
            JathakamSubTab.NAVAMSA_DIVISIONAL -> DivisionalChartsSection(report = report)
        }
    }
}

@Composable
private fun BirthDetailsInputSection(
    initialBirthData: BirthData,
    birthFormRevision: Int,
    report: CompleteJathakamReport,
    validationError: String?,
    onSelectKeralaLocation: (KeralaLocation) -> Unit,
    onCalculate: (BirthData) -> Unit,
    onRequestSave: () -> Unit,
    onUnlockRewarded: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    // Key strictly on birthFormRevision so selecting a location NEVER wipes unsaved Name/Gender/DOB/Time!
    var name by remember(birthFormRevision) { mutableStateOf(initialBirthData.name) }
    var gender by remember(birthFormRevision) { mutableStateOf(initialBirthData.gender) }
    var yearStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.year.toString()) }
    var monthStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.month.toString()) }
    var dayStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.day.toString()) }
    var hourStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.hour12.toString()) }
    var minuteStr by remember(birthFormRevision) { mutableStateOf(String.format(Locale.US, "%02d", initialBirthData.minute)) }
    var secondStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.second.toString()) }
    var isPm by remember(birthFormRevision) { mutableStateOf(initialBirthData.isPm) }

    var placeMal by remember(birthFormRevision) { mutableStateOf(initialBirthData.placeNameMalayalam) }
    var placeEng by remember(birthFormRevision) { mutableStateOf(initialBirthData.placeNameEnglish) }
    var districtMal by remember(birthFormRevision) { mutableStateOf(initialBirthData.districtMalayalam) }
    var districtEng by remember(birthFormRevision) { mutableStateOf(initialBirthData.districtEnglish) }
    var latStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.latitude.toString()) }
    var lonStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.longitude.toString()) }
    var tzOffsetStr by remember(birthFormRevision) { mutableStateOf(initialBirthData.timezoneOffsetHours.toString()) }
    var tzId by remember(birthFormRevision) { mutableStateOf(initialBirthData.timezoneId) }

    LaunchedEffect(
        birthFormRevision,
        initialBirthData.placeNameMalayalam,
        initialBirthData.latitude,
        initialBirthData.longitude
    ) {
        placeMal = initialBirthData.placeNameMalayalam
        placeEng = initialBirthData.placeNameEnglish
        districtMal = initialBirthData.districtMalayalam
        districtEng = initialBirthData.districtEnglish
        latStr = initialBirthData.latitude.toString()
        lonStr = initialBirthData.longitude.toString()
        tzOffsetStr = initialBirthData.timezoneOffsetHours.toString()
        tzId = initialBirthData.timezoneId
    }

    var locationSearchQuery by remember { mutableStateOf("") }
    var selectedDistrictFilter by remember { mutableStateOf<String?>(null) }
    var showAdvancedCoordinates by remember { mutableStateOf(false) }

    val matchingLocations = remember(locationSearchQuery, selectedDistrictFilter) {
        KeralaLocationDatabase.searchAllLocations(locationSearchQuery, selectedDistrictFilter)
    }

    fun resolve24Hour(): Int {
        val raw = hourStr.toIntOrNull() ?: return -1
        return when {
            raw in 1..12 -> BirthData.to24Hour(raw, isPm)
            raw in 0..23 -> raw
            else -> -1
        }
    }

    val displayHour12 = (hourStr.toIntOrNull() ?: 9).let {
        when {
            it == 0 -> 12
            it > 12 -> it - 12
            else -> it
        }
    }
    val displayMin = (minuteStr.toIntOrNull() ?: 30).coerceIn(0, 59)
    val displayAmPm = if (isPm) "PM (വൈകുന്നേരം / ഉച്ചയ്ക്ക്)" else "AM (രാവിലെ / പുലർച്ചെ)"

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("birth_details_form"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ജനന വിവരങ്ങൾ (Birth Details)",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Mobile-friendly Active Summary Pill showing Date & 12-Hour AM/PM Time
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "തിരഞ്ഞെടുത്ത തീയതി & സമയം (AM/PM)",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%02d/%02d/%04d • %02d:%02d %s",
                                        dayStr.toIntOrNull() ?: 15,
                                        monthStr.toIntOrNull() ?: 5,
                                        yearStr.toIntOrNull() ?: 1996,
                                        displayHour12,
                                        displayMin,
                                        if (isPm) "PM" else "AM"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isPm) "PM" else "AM",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (validationError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("പേര് (Name)") },
                        placeholder = { Text("നിങ്ങളുടെ പേര് ഇവിടെ ടൈപ്പ് ചെയ്യുക") },
                        trailingIcon = {
                            if (name.isNotEmpty()) {
                                IconButton(onClick = { name = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear Name")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("input_birth_name")
                    )

                    // Gender selector with full-width mobile buttons + selected checkmarks
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ലിംഗഭേദം (Gender)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Gender.entries.forEach { g ->
                                val isSel = (gender == g)
                                FilterChip(
                                    selected = isSel,
                                    onClick = { gender = g },
                                    leadingIcon = if (isSel) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = {
                                        Text(
                                            text = g.malayalam,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("gender_chip_${g.name.lowercase()}")
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Section 1: Mobile-Friendly Date of Birth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. ജനന തീയതി (Date of Birth)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalButton(
                            onClick = {
                                val y = yearStr.toIntOrNull() ?: 1996
                                val m = (monthStr.toIntOrNull() ?: 5) - 1
                                val d = dayStr.toIntOrNull() ?: 15
                                DatePickerDialog(context, { _, selY, selM, selD ->
                                    yearStr = selY.toString()
                                    monthStr = (selM + 1).toString()
                                    dayStr = selD.toString()
                                }, y, m, d).show()
                            },
                            modifier = Modifier.testTag("btn_open_date_picker")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("കലണ്ടർ", fontSize = 12.5.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = dayStr,
                            onValueChange = { dayStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("തീയതി (DD)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("input_birth_day")
                        )
                        OutlinedTextField(
                            value = monthStr,
                            onValueChange = { monthStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("മാസം (MM)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("input_birth_month")
                        )
                        OutlinedTextField(
                            value = yearStr,
                            onValueChange = { yearStr = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("വർഷം (YYYY)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f).testTag("input_birth_year")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Section 2: Mobile-Friendly 12-Hour Birth Time with AM / PM
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "2. ജനന സമയം (Birth Time — AM / PM)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = displayAmPm,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                val h24 = resolve24Hour().let { if (it in 0..23) it else 9 }
                                val min = minuteStr.toIntOrNull() ?: 30
                                TimePickerDialog(context, { _, selH, selM ->
                                    isPm = selH >= 12
                                    val h12 = when {
                                        selH == 0 -> 12
                                        selH > 12 -> selH - 12
                                        else -> selH
                                    }
                                    hourStr = h12.toString()
                                    minuteStr = String.format(Locale.US, "%02d", selM)
                                }, h24, min, false).show()
                            },
                            modifier = Modifier.testTag("btn_open_time_picker")
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = "Pick Time", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ക്ലോക്ക് (AM/PM)", fontSize = 12.5.sp)
                        }
                    }

                    // Prominent AM / PM Mobile Selector Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { isPm = false },
                            colors = if (!isPm) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("am_pm_chip_am")
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AM (രാവിലെ)", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { isPm = true },
                            colors = if (isPm) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("am_pm_chip_pm")
                        ) {
                            Icon(Icons.Default.NightsStay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PM (വൈകുന്നേരം)", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Hour (1-12), Minute (00-59), Second Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = hourStr,
                            onValueChange = {
                                val digits = it.filter { ch -> ch.isDigit() }.take(2)
                                val num = digits.toIntOrNull()
                                if (num != null && num in 13..23) {
                                    isPm = true
                                    hourStr = (num - 12).toString()
                                } else if (num == 0 && digits.length == 2) {
                                    isPm = false
                                    hourStr = "12"
                                } else {
                                    hourStr = digits
                                }
                            },
                            label = { Text("മണിക്കൂർ (1-12)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("input_birth_hour")
                        )
                        OutlinedTextField(
                            value = minuteStr,
                            onValueChange = { minuteStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("മിനിറ്റ് (00-59)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("input_birth_minute")
                        )
                        OutlinedTextField(
                            value = secondStr,
                            onValueChange = { secondStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("സെക്കൻഡ്") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).testTag("input_birth_second")
                        )
                    }
                }
            }
        }

        // Comprehensive Kerala Location Search Card (Malayalam & English)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "കേരള ജനന സ്ഥലം തിരഞ്ഞെടുക്കുക (Kerala Location Database)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    // Selected Location Pill + Quick Search
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$placeMal ($placeEng)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "$districtMal • ${String.format(Locale.US, "%.4f° N, %.4f° E", latStr.toDoubleOrNull() ?: 8.5241, lonStr.toDoubleOrNull() ?: 76.9366)} • UTC+${tzOffsetStr}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = locationSearchQuery,
                        onValueChange = { locationSearchQuery = it },
                        label = { Text("സ്ഥലം തിരയുക (ഉദാ: പന്തളം, Kochi, Chennai, Dubai)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Location") },
                        trailingIcon = {
                            if (locationSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { locationSearchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("kerala_location_search_input")
                    )

                    // 14 Kerala Districts + India/Gulf Filter Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedDistrictFilter == null,
                                onClick = { selectedDistrictFilter = null },
                                label = { Text("എല്ലാം (കേരളം)") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedDistrictFilter == "INDIA_GULF",
                                onClick = {
                                    selectedDistrictFilter = if (selectedDistrictFilter == "INDIA_GULF") null else "INDIA_GULF"
                                },
                                label = { Text("പ്രധാന നഗരങ്ങൾ (India/Gulf)") }
                            )
                        }
                        items(KeralaLocationDatabase.districts) { (distMal, distEng) ->
                            FilterChip(
                                selected = selectedDistrictFilter == distMal,
                                onClick = {
                                    selectedDistrictFilter = if (selectedDistrictFilter == distMal) null else distMal
                                },
                                label = { Text("$distMal ($distEng)") }
                            )
                        }
                    }

                    Text(
                        text = "${matchingLocations.size} സ്ഥലങ്ങൾ ലഭ്യമാണ് (താഴെ ടാപ്പ് ചെയ്ത് തിരഞ്ഞെടുക്കുക)",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Matching Locations List (Up to 24 results visible cleanly with tap-to-select)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (matchingLocations.isEmpty()) {
                            Text(
                                text = "തിരച്ചിലിൽ സ്ഥലം കണ്ടെത്തിയില്ല — 'Advanced Coordinates' വഴി സ്ഥലപ്പേരും അക്ഷാംശ-രേഖാംശവും നൽകാം.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        matchingLocations.take(24).forEach { loc ->
                            val isSelected = (loc.nameMalayalam == placeMal && loc.districtMalayalam == districtMal)
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        placeMal = loc.nameMalayalam
                                        placeEng = loc.nameEnglish
                                        districtMal = loc.districtMalayalam
                                        districtEng = loc.districtEnglish
                                        latStr = loc.latitude.toString()
                                        lonStr = loc.longitude.toString()
                                        tzOffsetStr = loc.timezoneOffsetHours.toString()
                                        tzId = loc.timezoneId
                                        onSelectKeralaLocation(loc)
                                    }
                                    .testTag("location_item_${loc.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${loc.nameMalayalam} (${loc.nameEnglish})",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${loc.districtMalayalam} • ${loc.categoryMalayalam} • ${loc.talukMalayalam}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = String.format(Locale.US, "%.2f°N\n%.2f°E", loc.latitude, loc.longitude),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (isSelected) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Advanced Manual Latitude / Longitude Override Toggle
                    TextButton(
                        onClick = { showAdvancedCoordinates = !showAdvancedCoordinates },
                        modifier = Modifier.testTag("toggle_manual_coordinates")
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (showAdvancedCoordinates) "അക്ഷാംശ-രേഖാംശ ക്രമീകരണം മറയ്ക്കുക"
                            else "അക്ഷാംശം / രേഖാംശം സ്വയം തിരുത്താൻ (Advanced Coordinates)"
                        )
                    }

                    if (showAdvancedCoordinates) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = placeMal,
                                onValueChange = {
                                    placeMal = it
                                    placeEng = it
                                },
                                label = { Text("ഇഷ്ടമുള്ള സ്ഥലത്തിന്റെ പേര് (Custom Place Name)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_manual_place")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = latStr,
                                    onValueChange = { latStr = it },
                                    label = { Text("Latitude (°N)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("input_manual_lat")
                                )
                                OutlinedTextField(
                                    value = lonStr,
                                    onValueChange = { lonStr = it },
                                    label = { Text("Longitude (°E)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("input_manual_lon")
                                )
                                OutlinedTextField(
                                    value = tzOffsetStr,
                                    onValueChange = { tzOffsetStr = it },
                                    label = { Text("UTC Offset") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f).testTag("input_manual_tz")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calculate Jathakam Button & Reward Ad Trigger Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val updated = BirthData(
                            name = name.trim(),
                            gender = gender,
                            year = yearStr.toIntOrNull() ?: -1,
                            month = monthStr.toIntOrNull() ?: -1,
                            day = dayStr.toIntOrNull() ?: -1,
                            hour = resolve24Hour(),
                            minute = minuteStr.toIntOrNull() ?: -1,
                            second = secondStr.toIntOrNull() ?: 0,
                            placeNameMalayalam = placeMal,
                            placeNameEnglish = placeEng,
                            districtMalayalam = districtMal,
                            districtEnglish = districtEng,
                            latitude = latStr.toDoubleOrNull() ?: 8.5241,
                            longitude = lonStr.toDoubleOrNull() ?: 76.9366,
                            timezoneId = tzId,
                            timezoneOffsetHours = tzOffsetStr.toDoubleOrNull() ?: 5.5
                        )
                        onCalculate(updated)
                        AdMobManager.showRewardedAd(
                            context = context,
                            onRewardEarned = onUnlockRewarded,
                            onAdMessage = onShowMessage
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("calculate_jathakam_button")
                ) {
                    Icon(Icons.Default.AutoGraph, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ജാതകം കാണുക / ഗണിക്കുക (Calculate Jathakam)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onRequestSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("optional_save_jathakam_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ജാതകം ഉപകരണത്തിൽ സംരക്ഷിക്കുക (Save)")
                }
            }
        }
    }
}

@Composable
private fun RashiAndLagnaSection(
    report: CompleteJathakamReport,
    onEditBirthDetails: () -> Unit = {}
) {
    val d9 = report.divisionalCharts[DivisionalChartType.D9]!!
    var showTechSummary by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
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
                            text = "ജാതക സംഗ്രഹവും നക്ഷത്ര ഫലവും",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onEditBirthDetails,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("btn_edit_birth_from_rashi")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Birth Details", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("തിരുത്തുക", fontSize = 12.sp)
                        }
                    }
                    PanchangaKeyValueRow("ജാതകൻ / പേര്", "${report.birthData.name} (${report.birthData.gender.malayalam})")
                    PanchangaKeyValueRow("ജനന വിവരങ്ങൾ", "${report.birthData.formattedDate} ${report.birthData.formattedTimeWithMalayalamPeriod.cleanPredictionText()}")
                    PanchangaKeyValueRow("ജനന സ്ഥലം", "${report.birthData.placeNameMalayalam} ${report.birthData.districtMalayalam}")
                    PanchangaKeyValueRow("ജന്മലഗ്നം", report.lagnaRashi.malayalamName)
                    PanchangaKeyValueRow("ജന്മരാശി കൂറ്", report.chandraRashi.malayalamName)
                    PanchangaKeyValueRow("ജന്മനക്ഷത്രം", "${report.janmaNakshatra.malayalamName} പാദം ${report.janmaPada}")
                    PanchangaKeyValueRow("ദശാ ശിഷ്ടം", report.birthDashaBalanceMal.cleanPredictionText())
                    Text(
                        text = report.janmaNakshatra.characteristicsMal.cleanPredictionText(),
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTechSummary = !showTechSummary }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showTechSummary) "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ മറയ്ക്കുക" else "ജ്യോതിഷ ഗണിത വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showTechSummary) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Technical Summary",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showTechSummary) {
                        PanchangaKeyValueRow("ഗണിത രീതി", "${AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME} അയനാംശം ${report.validationSummary.ayanamsaUsedDegrees}")
                        PanchangaKeyValueRow("ലഗ്ന ഡിഗ്രി", "${AstronomicalEphemerisEngine.formatDegreeDms(report.lagnaDegreeInSign)} ലഗ്നാധിപൻ ${report.lagnaRashi.lord.malayalamName.cleanPredictionText()}")
                        PanchangaKeyValueRow("ലഗ്ന നക്ഷത്രം", "${report.lagnaNakshatra.malayalamName} പാദം ${report.lagnaPada}")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "രാശിചക്രം",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    KeralaRashiChakraView(
                        chartTitleMalayalam = "രാശിചക്രം",
                        chartSubtitleMalayalam = "${report.birthData.name} ${report.janmaNakshatra.malayalamName}",
                        lagnaRashi = report.lagnaRashi,
                        planetSigns = report.planets.associate { it.planet to it.rashi }
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "നവാംശക ചക്രം",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    KeralaRashiChakraView(
                        chartTitleMalayalam = "നവാംശകം",
                        chartSubtitleMalayalam = d9.chartType.significationMal.cleanPredictionText(),
                        lagnaRashi = d9.lagnaRashi,
                        planetSigns = d9.planetSigns
                    )
                }
            }
        }
    }
}

@Composable
private fun NakshatraDetailsSection(report: CompleteJathakamReport) {
    val nak = report.janmaNakshatra
    var inspectedNak by remember(nak) { mutableStateOf(nak) }
    var showNakTech by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ജന്മനക്ഷത്ര ഫലം ${nak.malayalamName} പാദം ${report.janmaPada}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${nak.characteristicsMal.cleanPredictionText()}\n\n${nak.malayalamName} നക്ഷത്രത്തിൽ ജനിച്ചതിനാൽ സ്വന്തം പരിശ്രമത്തിലൂടെ ജീവിതത്തിൽ നല്ല ഉയർച്ചയും കുടുംബാംഗങ്ങളുടെ സ്നേഹവും സമൂഹത്തിൽ ആദരവും നേടാൻ സാധിക്കും",
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showNakTech = !showNakTech }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showNakTech) "നക്ഷത്ര സാങ്കേതിക വിവരങ്ങൾ മറയ്ക്കുക" else "നക്ഷത്ര സാങ്കേതിക വിവരങ്ങൾ കാണുക",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = if (showNakTech) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Nakshatra Technical Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showNakTech) {
                        PanchangaKeyValueRow("നക്ഷത്രാധിപൻ", nak.lord.malayalamName.cleanPredictionText())
                        PanchangaKeyValueRow("അധിദേവത", nak.deityMal.cleanPredictionText())
                        PanchangaKeyValueRow("ഗണം", nak.ganaMal.cleanPredictionText())
                        PanchangaKeyValueRow("യോനി മൃഗം", "${nak.yoniMal} ${nak.animalMal}")
                        PanchangaKeyValueRow("രജ്ജു വൃക്ഷം പക്ഷി", "${nak.rajjuMal} ${nak.vrikshaMal} ${nak.pakshiMal}")
                    }
                }
            }
        }

        // All 27 Nakshatras Encyclopedia Browser
        item {
            Text(
                text = "27 നക്ഷത്രങ്ങളുടെയും സമ്പൂർണ്ണ പട്ടിക (All 27 Nakshatras):",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Nakshatra.entries) { itemNak ->
                    FilterChip(
                        selected = (inspectedNak == itemNak),
                        onClick = { inspectedNak = itemNak },
                        label = { Text("${itemNak.index + 1}. ${itemNak.malayalamName}") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${inspectedNak.index + 1}. ${inspectedNak.malayalamName} (${inspectedNak.englishName}) — നാല് പാദങ്ങളും സവിശേഷതകളും",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "അധിപൻ: ${inspectedNak.lord.malayalamName} | ദേവത: ${inspectedNak.deityMal} | ഗണം: ${inspectedNak.ganaMal} | യോനി: ${inspectedNak.yoniMal} | രജ്ജു: ${inspectedNak.rajjuMal} | വൃക്ഷം: ${inspectedNak.vrikshaMal}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = inspectedNak.characteristicsMal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanetaryPositionsSection(report: CompleteJathakamReport) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "നവഗ്രഹ നില, മൗഢ്യം, വക്രം, ഷഡ്ബലം & അഷ്ടകവർഗ്ഗം",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(report.planets) { pos ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${pos.planet.malayalamName} (${pos.planet.shortCodeMal})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = pos.dignity.malayalam,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "രാശി: ${pos.rashi.malayalamName} (${pos.formattedDegree}) • ലഗ്നാൽ ${pos.houseFromLagna}-ാം ഭാവം • ചന്ദ്രനാൽ ${pos.houseFromMoon}-ാം ഭാവം",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "നക്ഷത്രം: ${pos.nakshatra.malayalamName} (പാദം ${pos.pada}) • നവാംശകം (D9): ${pos.navamsaRashi.malayalamName} • ദശാംശം (D10): ${pos.dasamsaRashi.malayalamName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val flags = buildList {
                        if (pos.isRetrograde) add("വക്രഗതി (Retrograde)")
                        else add("നേർഗതി (Direct)")
                        if (pos.isCombust) add("മൗഢ്യം (Combust)")
                        if (pos.ownedHouses.isNotEmpty()) add("ആധിപത്യം: ${pos.ownedHouses.joinToString(", ")} ഭാവങ്ങൾ")
                        if (pos.aspectedHouses.isNotEmpty()) add("ദൃഷ്ടി: ${pos.aspectedHouses.joinToString(", ")} ഭാവങ്ങൾ")
                        if (pos.conjunctPlanets.isNotEmpty()) add("യോഗം: ${pos.conjunctPlanets.joinToString(", ") { it.malayalamName }}")
                    }
                    Text(
                        text = flags.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pos.planet != Planet.MANDI) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ഷഡ്ബലം: ${String.format(Locale.US, "%.2f", pos.shadbalaRupas)} രൂപം (${pos.shadbalaPercentage}%)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "അഷ്ടകവർഗ്ഗ പരൽ: ${pos.ashtakavargaBindus} ബിന്ദു",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BhavaAnalysisSection(report: CompleteJathakamReport) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "ദ്വാദശ ഭാവ ബലവും സർവ്വാഷ്ടകവർഗ്ഗവും (12 Bhavas)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(report.bhavas) { bhava ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${bhava.houseNumber}-ാം ഭാവം — ${bhava.rashi.malayalamName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ഭാവബലം: ${bhava.bhavaStrengthScore}% | പരൽ: ${bhava.sarvashtakavargaBindus}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text(
                        text = bhava.significationMal,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "ഭാവാധിപൻ: ${bhava.lord.malayalamName} (${bhava.lordPlacedHouse}-ാം ഭാവത്തിൽ സ്ഥിതി ചെയ്യുന്നു)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "ഭാവത്തിൽ നിൽക്കുന്ന ഗ്രഹങ്ങൾ: ${if (bhava.occupants.isEmpty()) "ഇല്ല" else bhava.occupants.joinToString(", ") { it.malayalamName }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ഭാവത്തിലേക്ക് ദൃഷ്ടി ചെയ്യുന്ന ഗ്രഹങ്ങൾ: ${if (bhava.aspectingPlanets.isEmpty()) "ഇല്ല" else bhava.aspectingPlanets.joinToString(", ") { it.malayalamName }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DivisionalChartsSection(report: CompleteJathakamReport) {
    var selectedChartType by remember { mutableStateOf(DivisionalChartType.D9) }
    val chartData = report.divisionalCharts[selectedChartType] ?: report.divisionalCharts[DivisionalChartType.D1]!!

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "ഷോഡശവർഗ്ഗ ചക്രങ്ങൾ (Complete D1 – D60 Divisional Charts)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DivisionalChartType.entries) { cType ->
                    FilterChip(
                        selected = (selectedChartType == cType),
                        onClick = { selectedChartType = cType },
                        label = { Text("${cType.code}: ${cType.malayalamName.substringBefore(" ")}") },
                        modifier = Modifier.testTag("div_chart_chip_${cType.code.lowercase()}")
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${chartData.chartType.code} — ${chartData.chartType.malayalamName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = chartData.houseSummaryMal,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    KeralaRashiChakraView(
                        chartTitleMalayalam = "${chartData.chartType.code} ${chartData.chartType.malayalamName.substringBefore(" ")}",
                        chartSubtitleMalayalam = chartData.chartType.significationMal,
                        lagnaRashi = chartData.lagnaRashi,
                        planetSigns = chartData.planetSigns
                    )
                }
            }
        }

        // Planet Positions in selected Divisional Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${chartData.chartType.code} ഗ്രഹനില പട്ടിക",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    PanchangaKeyValueRow("ലഗ്നം (Ascendant)", chartData.lagnaRashi.malayalamName)
                    chartData.planetSigns.forEach { (planet, rashi) ->
                        val hNum = ((rashi.index - chartData.lagnaRashi.index + 12) % 12) + 1
                        PanchangaKeyValueRow(planet.malayalamName, "${rashi.malayalamName} ($hNum-ാം ഭാവം)")
                    }
                }
            }
        }
    }
}
