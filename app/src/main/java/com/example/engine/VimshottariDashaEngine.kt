package com.example.engine

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Accurate Vimshottari Dasha, Antardasha & Pratyantardasha Calculation and Personalized Malayalam Prediction Engine.
 * Calculates strictly from the actual Moon Sidereal Longitude in its Nakshatra (13° 20' span).
 */
object VimshottariDashaEngine {

    private const val NAKSHATRA_SPAN_DEG = 360.0 / 27.0
    private const val MILLIS_PER_YEAR = (365.2425 * 24.0 * 3600.0 * 1000.0)

    private fun formatEpochDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("GMT+05:30")
        return sdf.format(Date(epochMillis))
    }

    fun calculateVimshottariDashas(
        birthData: BirthData,
        moonSiderealLon: Double,
        lagnaRashi: Rashi,
        planetsMap: Map<Planet, PlanetPosition>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Pair<String, List<MahadashaPeriod>> {
        val normMoon = AstronomicalEphemerisEngine.normalizeDegrees(moonSiderealLon)
        val nakIndex = floor(normMoon / NAKSHATRA_SPAN_DEG).toInt().coerceIn(0, 26)
        val nakshatra = Nakshatra.fromIndex(nakIndex)
        val degInNak = normMoon - (nakIndex * NAKSHATRA_SPAN_DEG)
        val remainingFraction = ((NAKSHATRA_SPAN_DEG - degInNak) / NAKSHATRA_SPAN_DEG).coerceIn(0.001, 1.0)

        val birthLord = nakshatra.lord
        val fullYears = birthLord.dashaYears.toDouble()
        val balanceYearsTotal = fullYears * remainingFraction
        val balY = floor(balanceYearsTotal).toInt()
        val remMonthsTotal = (balanceYearsTotal - balY) * 12.0
        val balM = floor(remMonthsTotal).toInt()
        val balD = ((remMonthsTotal - balM) * 30.0).roundToInt().coerceIn(0, 30)

        val birthDashaBalanceMal = "${birthLord.malayalamName} മഹാദശ ശിഷ്ടം: $balY വർഷം, $balM മാസം, $balD ദിവസം"

        val birthCal = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30")).apply {
            set(birthData.year, birthData.month - 1, birthData.day, birthData.hour, birthData.minute, birthData.second)
            set(Calendar.MILLISECOND, 0)
        }
        val birthEpochMillis = birthCal.timeInMillis

        val elapsedBeforeBirthMillis = ((fullYears - balanceYearsTotal) * MILLIS_PER_YEAR).toLong()
        var currentMahaStart = birthEpochMillis - elapsedBeforeBirthMillis

        val order = Planet.vimshottariOrder
        val startOrderIdx = order.indexOf(birthLord).coerceAtLeast(0)
        val mahadashas = mutableListOf<MahadashaPeriod>()

        for (i in 0 until 9) {
            val mahaLord = order[(startOrderIdx + i) % 9]
            val mahaYears = mahaLord.dashaYears.toDouble()
            val mahaDurationMillis = (mahaYears * MILLIS_PER_YEAR).toLong()
            val mahaEnd = currentMahaStart + mahaDurationMillis
            val displayStart = if (i == 0) birthEpochMillis else currentMahaStart

            val isCurrentMaha = nowEpochMillis in displayStart..mahaEnd
            val elapsedPct = when {
                nowEpochMillis <= displayStart -> 0
                nowEpochMillis >= mahaEnd -> 100
                else -> (((nowEpochMillis - displayStart).toDouble() / (mahaEnd - displayStart).coerceAtLeast(1L)) * 100.0).roundToInt().coerceIn(1, 99)
            }
            val remYears = if (nowEpochMillis < mahaEnd) {
                val baseFrom = maxOf(nowEpochMillis, displayStart)
                val yrs = (mahaEnd - baseFrom).toDouble() / MILLIS_PER_YEAR
                String.format(Locale.US, "%.1f വർഷം", yrs)
            } else {
                "പൂർത്തിയായി"
            }

            val mahaPos = planetsMap[mahaLord]
            val mahaClass = evaluatePeriodClassification(mahaLord, mahaLord, planetsMap)

            val antardashas = mutableListOf<AntardashaPeriod>()
            val antarStartIdx = order.indexOf(mahaLord).coerceAtLeast(0)
            var currentAntarStart = currentMahaStart

            for (j in 0 until 9) {
                val antarLord = order[(antarStartIdx + j) % 9]
                val antarYears = (mahaYears * antarLord.dashaYears.toDouble()) / 120.0
                val antarMillis = (antarYears * MILLIS_PER_YEAR).toLong()
                val antarEnd = currentAntarStart + antarMillis

                if (antarEnd > birthEpochMillis) {
                    val effectiveAntarStart = maxOf(currentAntarStart, birthEpochMillis)
                    val isCurrentAntar = nowEpochMillis in effectiveAntarStart..antarEnd
                    val antarClass = evaluatePeriodClassification(mahaLord, antarLord, planetsMap)

                    val pratyantars = mutableListOf<PratyantardashaPeriod>()
                    val pratyStartIdx = order.indexOf(antarLord).coerceAtLeast(0)
                    var currentPratyStart = currentAntarStart

                    for (k in 0 until 9) {
                        val pratyLord = order[(pratyStartIdx + k) % 9]
                        val pratyYears = (antarYears * pratyLord.dashaYears.toDouble()) / 120.0
                        val pratyMillis = (pratyYears * MILLIS_PER_YEAR).toLong()
                        val pratyEnd = currentPratyStart + pratyMillis

                        if (pratyEnd > birthEpochMillis) {
                            val effPratyStart = maxOf(currentPratyStart, birthEpochMillis)
                            val isCurrentPraty = nowEpochMillis in effPratyStart..pratyEnd
                            val pratyClass = evaluatePeriodClassification(antarLord, pratyLord, planetsMap)
                            val relHouses = buildRelevantHouses(mahaLord, antarLord, pratyLord, planetsMap)
                            pratyantars.add(
                                PratyantardashaPeriod(
                                    mahadashaLord = mahaLord,
                                    antardashaLord = antarLord,
                                    pratyantardashaLord = pratyLord,
                                    startEpochMillis = effPratyStart,
                                    endEpochMillis = pratyEnd,
                                    startDateFormatted = formatEpochDate(effPratyStart),
                                    endDateFormatted = formatEpochDate(pratyEnd),
                                    isCurrent = isCurrentPraty,
                                    classification = pratyClass,
                                    relevantHouses = relHouses,
                                    relevantYogas = buildRelevantYogaNames(mahaLord, antarLord, pratyLord, planetsMap),
                                    transitSupportMal = "ഗോചരത്തിൽ വ്യാഴത്തിന്റെയും ശനിയുടെയും ഭാവസ്ഥിതി അനുസരിച്ച് ${relHouses.joinToString(", ")} ഭാവങ്ങളുടെ ഫലങ്ങൾ സജീവമാകുന്നു.",
                                    interpretationMal = generatePratyantardashaMalayalam(
                                        mahaLord, antarLord, pratyLord, pratyClass, relHouses, planetsMap
                                    )
                                )
                            )
                        }
                        currentPratyStart = pratyEnd
                    }

                    val antarHouses = buildRelevantHouses(mahaLord, antarLord, null, planetsMap)
                    val antarNarratives = generateAntardashaDetailedMalayalam(
                        mahaLord, antarLord, antarClass, planetsMap
                    )

                    antardashas.add(
                        AntardashaPeriod(
                            mahadashaLord = mahaLord,
                            antardashaLord = antarLord,
                            startEpochMillis = effectiveAntarStart,
                            endEpochMillis = antarEnd,
                            startDateFormatted = formatEpochDate(effectiveAntarStart),
                            endDateFormatted = formatEpochDate(antarEnd),
                            durationMonthsFormatted = String.format(Locale.US, "%.1f മാസം", antarYears * 12.0),
                            isCurrent = isCurrentAntar,
                            classification = antarClass,
                            relevantHouses = antarHouses,
                            careerAndPscMal = antarNarratives[0],
                            financeAndBusinessMal = antarNarratives[1],
                            marriageAndFamilyMal = antarNarratives[2],
                            propertyAndForeignMal = antarNarratives[3],
                            detailedInterpretationMal = antarNarratives[4],
                            pratyantardashas = pratyantars
                        )
                    )
                }
                currentAntarStart = antarEnd
            }

            val mahaPlacementSummary = if (mahaPos != null) {
                "${mahaLord.malayalamName} ${mahaPos.rashi.malayalamName} രാശിയിൽ (${mahaPos.houseFromLagna}-ാം ഭാവം), ${mahaPos.nakshatra.malayalamName} നക്ഷത്രം ${mahaPos.pada}-ാം പാദം • ${mahaPos.dignity.malayalam}"
            } else {
                "${mahaLord.malayalamName} മഹാദശ"
            }

            mahadashas.add(
                MahadashaPeriod(
                    lord = mahaLord,
                    startEpochMillis = displayStart,
                    endEpochMillis = mahaEnd,
                    startDateFormatted = formatEpochDate(displayStart),
                    endDateFormatted = formatEpochDate(mahaEnd),
                    durationYears = mahaYears,
                    isCurrent = isCurrentMaha,
                    elapsedPercentage = elapsedPct,
                    remainingYearsFormatted = remYears,
                    classification = mahaClass,
                    lordPlacementSummaryMal = mahaPlacementSummary,
                    detailedInterpretationMal = generateMahadashaDetailedMalayalam(
                        mahaLord, mahaClass, lagnaRashi, planetsMap
                    ),
                    antardashas = antardashas
                )
            )
            currentMahaStart = mahaEnd
        }

        return birthDashaBalanceMal to mahadashas
    }

    private fun evaluatePeriodClassification(
        primaryLord: Planet,
        subLord: Planet,
        planetsMap: Map<Planet, PlanetPosition>
    ): PeriodClassification {
        val pPos = planetsMap[primaryLord] ?: return PeriodClassification.MIXED
        val sPos = planetsMap[subLord] ?: return PeriodClassification.MIXED

        var score = 50
        when (pPos.houseFromLagna) {
            1, 4, 5, 7, 9, 10, 11 -> score += 14
            2, 3 -> score += 5
            6, 8, 12 -> score -= 16
        }
        when (sPos.houseFromLagna) {
            1, 4, 5, 7, 9, 10, 11 -> score += 14
            2, 3 -> score += 4
            6, 8, 12 -> score -= 15
        }
        when (pPos.dignity) {
            PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> score += 12
            PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN -> score -= 12
            else -> {}
        }
        when (sPos.dignity) {
            PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> score += 12
            PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN -> score -= 12
            else -> {}
        }
        if (sPos.isCombust) score -= 7
        val relDist = ((sPos.houseFromLagna - pPos.houseFromLagna + 12) % 12) + 1
        if (relDist == 6 || relDist == 8 || relDist == 12) score -= 10
        if (relDist == 1 || relDist == 5 || relDist == 9 || relDist == 4 || relDist == 10) score += 8

        return when {
            score >= 64 -> PeriodClassification.FAVORABLE
            score <= 42 -> PeriodClassification.CHALLENGING
            else -> PeriodClassification.MIXED
        }
    }

    private fun buildRelevantHouses(
        mahaLord: Planet,
        antarLord: Planet,
        pratyLord: Planet?,
        planetsMap: Map<Planet, PlanetPosition>
    ): List<Int> {
        val set = sortedSetOf<Int>()
        planetsMap[mahaLord]?.let {
            set.add(it.houseFromLagna)
            set.addAll(it.ownedHouses)
        }
        planetsMap[antarLord]?.let {
            set.add(it.houseFromLagna)
            set.addAll(it.ownedHouses)
        }
        if (pratyLord != null) {
            planetsMap[pratyLord]?.let {
                set.add(it.houseFromLagna)
                set.addAll(it.ownedHouses)
            }
        }
        return set.toList()
    }

    private fun buildRelevantYogaNames(
        mahaLord: Planet,
        antarLord: Planet,
        pratyLord: Planet,
        planetsMap: Map<Planet, PlanetPosition>
    ): List<String> {
        val list = mutableListOf<String>()
        val mPos = planetsMap[mahaLord]
        val aPos = planetsMap[antarLord]
        if (mPos != null && aPos != null) {
            if (mPos.houseFromLagna in listOf(1, 4, 7, 10) || aPos.houseFromLagna in listOf(1, 4, 7, 10)) {
                list.add("കേന്ദ്രാധിപത്യ-ത്രികോണ ബന്ധം")
            }
            if (mPos.ownedHouses.any { it in listOf(2, 11) } || aPos.ownedHouses.any { it in listOf(2, 11) }) {
                list.add("ധന-ലാഭ ഭാവ ഉത്തേജനം")
            }
            if (mPos.ownedHouses.contains(10) || aPos.ownedHouses.contains(10) || pratyLord == Planet.SUN || pratyLord == Planet.SATURN) {
                list.add("കർമ്മഭാവ സജീവത")
            }
        }
        if (list.isEmpty()) list.add("ദശാ-അപഹാര ഗ്രഹയോഗ ബന്ധം")
        return list
    }

    private fun generateMahadashaDetailedMalayalam(
        lord: Planet,
        classification: PeriodClassification,
        lagnaRashi: Rashi,
        planetsMap: Map<Planet, PlanetPosition>
    ): String {
        return when (classification) {
            PeriodClassification.FAVORABLE -> """
                ${lord.malayalamName} ദശാകാലം പൊതുവെ ജീവിതത്തിൽ നല്ല പുരോഗതിയും സന്തോഷവും നൽകുന്ന അനുകൂല കാലഘട്ടമാണ്
                തൊഴിൽ രംഗത്ത് പുതിയ അവസരങ്ങളും സ്ഥാനക്കയറ്റവും മേലധികാരികളുടെ അംഗീകാരവും ലഭിക്കും സർക്കാർ ജോലി പി എസ് സി മത്സരപ്പരീക്ഷകൾ എന്നിവയ്ക്ക് ശ്രമിക്കുന്നവർക്ക് ഈ കാലഘട്ടത്തിൽ മികച്ച വിജയം കൈവരിക്കാൻ സാധിക്കും
                വരുമാനം മെച്ചപ്പെടാനും ഭൂമി വീട് വാഹനം സ്വർണ്ണം എന്നിവ സ്വന്തമാക്കാനും സമ്പാദ്യം വർദ്ധിപ്പിക്കാനും യോഗമുണ്ട്
                കുടുംബത്തിൽ സമാധാനവും മംഗളകർമ്മങ്ങളും നടക്കും മനസ്സിന് സന്തോഷവും ആത്മവിശ്വാസവും നൽകുന്ന അനുഭവങ്ങൾ ഈ ദശാകാലത്ത് വന്നുചേരും
            """.trimIndent()

            PeriodClassification.MIXED -> """
                ${lord.malayalamName} ദശാകാലം പരിശ്രമത്തിന് അനുസരിച്ച് ഘട്ടംഘട്ടമായി നല്ല ഫലങ്ങൾ ലഭിക്കുന്ന കാലഘട്ടമാണ്
                തൊഴിൽ രംഗത്ത് ആത്മാർത്ഥമായി പ്രവർത്തിക്കുന്നതിലൂടെ സ്ഥിരതയും പുരോഗതിയും നിലനിർത്താൻ സാധിക്കും മത്സരപ്പരീക്ഷകളിൽ വിജയിക്കാൻ ചിട്ടയായ പഠനവും തുടർച്ചയായ പരിശീലനവും ആവശ്യമാണ്
                നല്ല വരുമാനം വന്നുചേരുമെങ്കിലും കുടുംബാവശ്യങ്ങൾക്കായുള്ള ചെലവുകളും വർദ്ധിക്കാൻ സാധ്യതയുള്ളതിനാൽ പണം സൂക്ഷിച്ച് കൈകാര്യം ചെയ്യുന്നത് ഗുണം ചെയ്യും
                കുടുംബാംഗങ്ങളോട് സൗമ്യമായി സംസാരിക്കുന്നതും പ്രധാന തീരുമാനങ്ങൾ എല്ലാവരുമായി ആലോചിച്ച് എടുക്കുന്നതും ജീവിതത്തിൽ സമാധാനം നൽകും
            """.trimIndent()

            PeriodClassification.CHALLENGING -> """
                ${lord.malayalamName} ദശാകാലത്ത് എല്ലാ കാര്യങ്ങളിലും അല്പം കൂടുതൽ ക്ഷമയും ശ്രദ്ധയും പുലർത്തേണ്ട സമയമാണ്
                തൊഴിലിടത്തിൽ തിടുക്കത്തിൽ തീരുമാനങ്ങൾ എടുക്കുകയോ ജോലി ഉപേക്ഷിക്കുകയോ ചെയ്യരുത് കഠിനാധ്വാനവും സത്യസന്ധതയും വഴി തടസ്സങ്ങളെ മറികടക്കാൻ സാധിക്കും
                വലിയ സാമ്പത്തിക ഇടപാടുകൾ വായ്പകൾ മറ്റുള്ളവർക്ക് ജാമ്യം നിൽക്കൽ എന്നിവ ഈ കാലയളവിൽ ഒഴിവാക്കുന്നത് നല്ലതാണ്
                കുടുംബത്തിൽ തർക്കങ്ങൾ ഒഴിവാക്കി സമാധാനത്തോടെ നീങ്ങുക ദിവസവും അല്പസമയം പ്രാർത്ഥനയ്ക്കായി മാറ്റിവെക്കുന്നത് മനസ്സിന് വലിയ ആശ്വാസവും കരുത്തും നൽകും
            """.trimIndent()
        }
    }

    private fun generateAntardashaDetailedMalayalam(
        mahaLord: Planet,
        antarLord: Planet,
        classification: PeriodClassification,
        planetsMap: Map<Planet, PlanetPosition>
    ): List<String> {
        val careerMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "തൊഴിൽ രംഗത്ത് പുതിയ ഉത്തരവാദിത്തങ്ങളും സ്ഥാനക്കയറ്റവും ലഭിക്കാൻ അനുകൂലമായ സമയമാണ് സർക്കാർ ജോലി പി എസ് സി പരീക്ഷകൾ എന്നിവയിൽ നല്ല വിജയം പ്രതീക്ഷിക്കാം"
            PeriodClassification.MIXED ->
                "തൊഴിലിൽ സ്ഥിരത നിലനിർത്താൻ അല്പം കൂടുതൽ പരിശ്രമം ആവശ്യമാണ് പുതിയ ജോലിയിലേക്കോ സംരംഭങ്ങളിലേക്കോ മാറുമ്പോൾ നന്നായി ആലോചിച്ച് തീരുമാനമെടുക്കുക"
            PeriodClassification.CHALLENGING ->
                "തൊഴിലിടത്തിൽ സഹപ്രവർത്തകരുമായും മേലധികാരികളുമായും തർക്കങ്ങൾ ഒഴിവാക്കി സമാധാനത്തോടെ ജോലി ചെയ്യുക തിടുക്കത്തിലുള്ള ജോലി മാറ്റം ഈ സമയത്ത് ഒഴിവാക്കണം"
        }

        val financeMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "സാമ്പത്തിക നില മെച്ചപ്പെടാനും മുൻപ് നടത്തിയ നിക്ഷേപങ്ങളിൽ നിന്ന് ലാഭം ലഭിക്കാനും സാധ്യതയുണ്ട് ഭാവിക്കായി പണം സമ്പാദിക്കാൻ നല്ല സമയമാണ്"
            PeriodClassification.MIXED ->
                "വരുമാനത്തോടൊപ്പം ചെലവുകളും വരാൻ സാധ്യതയുള്ളതിനാൽ അനാവശ്യ ചെലവുകൾ കുറച്ച് സാമ്പത്തിക അച്ചടക്കം പാലിക്കുക"
            PeriodClassification.CHALLENGING ->
                "വലിയ കടങ്ങൾ വാങ്ങുന്നതും പരിചയമില്ലാത്ത സാമ്പത്തിക ഇടപാടുകളിൽ ഏർപ്പെടുന്നതും ഈ കാലയളവിൽ ഒഴിവാക്കണം"
        }

        val marriageFamilyMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "കുടുംബത്തിൽ സന്തോഷവും സമാധാനവും മംഗളകാര്യങ്ങളും നടക്കും അവിവാഹിതർക്ക് നല്ല വിവാഹ ആലോചനകൾ വന്നുചേരാൻ സാധ്യതയുണ്ട്"
            PeriodClassification.MIXED ->
                "കുടുംബാംഗങ്ങളുടെ അഭിപ്രായങ്ങളെ മാനിച്ച് മുന്നോട്ട് പോകുന്നത് വീട്ടിൽ ഐക്യവും സന്തോഷവും നിലനിർത്താൻ സഹായിക്കും"
            PeriodClassification.CHALLENGING ->
                "ദാമ്പത്യത്തിലും കുടുംബബന്ധങ്ങളിലും ചെറിയ കാര്യങ്ങളെ ചൊല്ലിയുള്ള പിണക്കങ്ങൾ ഒഴിവാക്കി ക്ഷമയോടെ സംസാരിക്കുക"
        }

        val propertyForeignMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "വീട് നിർമ്മാണം വസ്തു വാങ്ങൽ വാഹനം സ്വന്തമാക്കൽ വിദേശയാത്ര എന്നിവയ്ക്ക് അനുകൂലമായ അവസരങ്ങൾ വന്നുചേരും"
            else ->
                "വസ്തു വാഹന ഇടപാടുകളിലും യാത്രകളിലും രേഖകൾ കൃത്യമായി പരിശോധിച്ച് കരുതലോടെ തീരുമാനങ്ങൾ എടുക്കുക"
        }

        val fullMal = """
            ${mahaLord.malayalamName} ദശയിലെ ${antarLord.malayalamName} അപഹാര കാലഘട്ട ഫലം
            തൊഴിൽ ഫലം $careerMal
            സാമ്പത്തിക ഫലം $financeMal
            കുടുംബവും വിവാഹവും $marriageFamilyMal
            വീടും യാത്രയും $propertyForeignMal
        """.trimIndent()

        return listOf(careerMal, financeMal, marriageFamilyMal, propertyForeignMal, fullMal)
    }

    private fun generatePratyantardashaMalayalam(
        mahaLord: Planet,
        antarLord: Planet,
        pratyLord: Planet,
        classification: PeriodClassification,
        relHouses: List<Int>,
        planetsMap: Map<Planet, PlanetPosition>
    ): String {
        return when (classification) {
            PeriodClassification.FAVORABLE ->
                "ഈ ചെറിയ കാലയളവിൽ തൊഴിൽ പഠനം കുടുംബം എന്നീ കാര്യങ്ങളിൽ മനസ്സിന് സന്തോഷം നൽകുന്ന നല്ല അനുഭവങ്ങൾ ഉണ്ടാകും പ്രധാന കാര്യങ്ങൾ തുടങ്ങാൻ നല്ല സമയമാണ്"
            PeriodClassification.MIXED ->
                "സാധാരണ രീതിയിലുള്ള പുരോഗതി അനുഭവപ്പെടുന്ന സമയമാണ് ചെലവുകളിലും സമയക്രമത്തിലും ശ്രദ്ധ പുലർത്തി മുന്നോട്ട് പോവുക"
            PeriodClassification.CHALLENGING ->
                "ആരോഗ്യം തൊഴിൽ പണമിടപാടുകൾ എന്നിവയിൽ തിടുക്കം ഒഴിവാക്കി സമാധാനത്തോടെയും ശ്രദ്ധയോടെയും പ്രവർത്തിക്കേണ്ട സമയമാണ്"
        }
    }
}
