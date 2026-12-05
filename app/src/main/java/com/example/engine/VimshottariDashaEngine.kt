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
        fun evaluateLord(pos: PlanetPosition, weight: Double) {
            val isTrikonaLord = pos.ownedHouses.any { it in listOf(1, 5, 9) }
            val isKendraLord = pos.ownedHouses.any { it in listOf(4, 7, 10) }
            val isDusthanaLordOnly = pos.ownedHouses.isNotEmpty() &&
                pos.ownedHouses.all { it in listOf(6, 8, 12) } && !isTrikonaLord

            if (isTrikonaLord) score += (9 * weight).roundToInt()
            else if (isKendraLord) score += (5 * weight).roundToInt()
            if (isDusthanaLordOnly) score -= (10 * weight).roundToInt()

            when (pos.houseFromLagna) {
                1, 5, 9, 10, 11 -> score += (12 * weight).roundToInt()
                2, 4, 7 -> score += (6 * weight).roundToInt()
                3 -> score += (2 * weight).roundToInt()
                6, 8, 12 -> score -= (15 * weight).roundToInt()
            }
            when (pos.dignity) {
                PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> score += (11 * weight).roundToInt()
                PlanetaryDignity.GREAT_FRIEND, PlanetaryDignity.FRIEND_SIGN -> score += (4 * weight).roundToInt()
                PlanetaryDignity.ENEMY_SIGN -> score -= (9 * weight).roundToInt()
                PlanetaryDignity.DEBILITATED -> score -= (14 * weight).roundToInt()
                else -> {}
            }
            if (pos.isCombust) score -= (8 * weight).roundToInt()
            if (pos.shadbalaRupas >= 6.0) score += (7 * weight).roundToInt()
            else if (pos.shadbalaRupas < 4.6) score -= (9 * weight).roundToInt()

            if (pos.ashtakavargaBindus >= 5) score += (4 * weight).roundToInt()
            else if (pos.ashtakavargaBindus <= 3) score -= (5 * weight).roundToInt()
        }

        evaluateLord(pPos, 0.55)
        evaluateLord(sPos, 0.55)

        val relDist = ((sPos.houseFromLagna - pPos.houseFromLagna + 12) % 12) + 1
        if (relDist in listOf(6, 8, 12)) score -= 14
        if (relDist in listOf(1, 5, 9, 4, 10)) score += 7

        return when {
            score >= 63 -> PeriodClassification.FAVORABLE
            score <= 45 -> PeriodClassification.CHALLENGING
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
        val pos = planetsMap[lord]
        val placementNote = if (pos != null) {
            "${lagnaRashi.malayalamName} ലഗ്നത്തിൽ നിന്ന് ${pos.houseFromLagna}-ാം ഭാവമായ ${pos.rashi.malayalamName} രാശിയിൽ ${pos.dignity.malayalam} അവസ്ഥയിലും ${String.format(Locale.US, "%.1f", pos.shadbalaRupas)} രൂപ ഷഡ്ബലത്തോടെയും ${lord.malayalamName} നിൽക്കുന്നു"
        } else {
            "${lord.malayalamName} മഹാദശ"
        }
        val afflictionNote = buildList {
            if (pos?.houseFromLagna in listOf(6, 8, 12)) add("${pos?.houseFromLagna}-ാം ദുസ്ഥാന സ്ഥിതി")
            if (pos?.dignity in listOf(PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN)) add("${pos?.dignity?.malayalam} ബലക്കുറവ്")
            if (pos?.isCombust == true) add("സൂര്യമൗഢ്യം")
            if ((pos?.shadbalaRupas ?: 6.0) < 4.8) add("കുറഞ്ഞ ഷഡ്ബലം")
        }.joinToString(" ")

        return when (classification) {
            PeriodClassification.FAVORABLE -> """
                സത്യസന്ധമായ Swiss Ephemeris വിലയിരുത്തൽ $placementNote ആയതിനാൽ ഇത് ജാതകത്തിലെ ശക്തവും അനുകൂലവുമായ മഹാദശയാണ്
                തൊഴിൽ രംഗത്ത് സ്ഥാനക്കയറ്റവും പുതിയ ഉത്തരവാദിത്തങ്ങളും വരുമാന വർദ്ധനവും പ്രതീക്ഷിക്കാം പി എസ് സി മത്സരപ്പരീക്ഷകൾ ബിസിനസ്സ് വിപുലീകരണം എന്നിവയ്ക്ക് ഈ കാലയളവ് വ്യക്തമായ പിന്തുണ നൽകും
                ഭൂമി വാഹന നിക്ഷേപങ്ങൾക്കും കുടുംബത്തിൽ മംഗളകർമ്മങ്ങൾക്കും യോഗമുണ്ട് ലഭിക്കുന്ന അവസരങ്ങൾ പാഴാക്കാതെ പ്രയോജനപ്പെടുത്തുക
            """.trimIndent()

            PeriodClassification.MIXED -> """
                സത്യസന്ധമായ Swiss Ephemeris വിലയിരുത്തൽ $placementNote ആയതിനാൽ ഈ മഹാദശ ഗുണദോഷ സമ്മിശ്രമായ ഫലങ്ങളാണ് നൽകുന്നത്
                തൊഴിൽ രംഗത്ത് കഠിനാധ്വാനം കൂടാതെ പെട്ടെന്നുള്ള ഉയർച്ച പ്രതീക്ഷിക്കരുത് കൃത്യമായ ആസൂത്രണത്തോടെ മുന്നോട്ടുപോയാൽ സ്ഥിരത നിലനിർത്താം
                സാമ്പത്തികമായി വരുമാനം ഉണ്ടാകുമെങ്കിലും അപ്രതീക്ഷിത ചെലവുകളും ഇടയ്ക്കിടെയുള്ള മനഃസമ്മർദ്ദവും ഒഴിവാക്കാൻ പണം കരുതലോടെ കൈകാര്യം ചെയ്യണം
            """.trimIndent()

            PeriodClassification.CHALLENGING -> """
                സത്യസന്ധമായ Swiss Ephemeris മുന്നറിയിപ്പ് $placementNote ആയതിനാൽ ($afflictionNote) ഈ മഹാദശ ശരാശരിയിലും താഴ്ന്നതോ പ്രതികൂലമോ ആയ വെല്ലുവിളികൾ നൽകുന്ന കാലഘട്ടമാണ്
                തൊഴിലിടത്തിൽ കടുത്ത സമ്മർദ്ദവും മേലധികാരികളുമായുള്ള അഭിപ്രായഭിന്നതയും ജോലിയിലെ കാലതാമസവും ഉണ്ടാകാൻ സാധ്യതയുണ്ട് ഈ ദശാകാലത്ത് റിസ്ക് എടുത്ത് ജോലി ഉപേക്ഷിക്കുകയോ വലിയ ബിസിനസ്സ് മുതൽമുടക്കുകൾ നടത്തുകയോ ചെയ്യരുത്
                അനാവശ്യ കടബാധ്യതകൾ പണനഷ്ടം ബന്ധങ്ങളിലെ പിരിമുറുക്കം ആരോഗ്യ ശ്രദ്ധക്കുറവ് എന്നിവയ്ക്ക് സാധ്യതയുള്ളതിനാൽ തികഞ്ഞ സാമ്പത്തിക അച്ചടക്കവും ക്ഷമയും ആരോഗ്യ പരിശോധനകളും നിർബന്ധമായി പാലിക്കുക
            """.trimIndent()
        }
    }

    private fun generateAntardashaDetailedMalayalam(
        mahaLord: Planet,
        antarLord: Planet,
        classification: PeriodClassification,
        planetsMap: Map<Planet, PlanetPosition>
    ): List<String> {
        val aPos = planetsMap[antarLord]
        val mPos = planetsMap[mahaLord]
        val relDist = if (aPos != null && mPos != null) ((aPos.houseFromLagna - mPos.houseFromLagna + 12) % 12) + 1 else 1
        val posDesc = if (aPos != null) {
            "${antarLord.malayalamName} ${aPos.houseFromLagna}-ാം ഭാവത്തിൽ (${aPos.dignity.malayalam})"
        } else antarLord.malayalamName

        val careerMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "$posDesc ശക്തമായി നിൽക്കുന്നതിനാൽ തൊഴിൽ രംഗത്ത് മികച്ച പുരോഗതിയും സ്ഥാനക്കയറ്റവും സർക്കാർ പി എസ് സി പരീക്ഷാ വിജയവും പ്രതീക്ഷിക്കാം"
            PeriodClassification.MIXED ->
                "$posDesc സമ്മിശ്ര നിലയിലായതിനാൽ തൊഴിലിൽ കഠിനാധ്വാനം വേണ്ടിവരും ആലോചിക്കാതെയുള്ള ജോലി മാറ്റങ്ങൾ ഒഴിവാക്കണം"
            PeriodClassification.CHALLENGING ->
                "$posDesc പ്രതികൂല നിലയിലും ദശാനാഥനിൽ നിന്ന് $relDist-ാം ഭാവത്തിലും ആയതിനാൽ ജോലിയിൽ തടസ്സങ്ങളും സമ്മർദ്ദവും പ്രതീക്ഷിക്കണം വലിയ മാറ്റങ്ങൾ ഈ അപഹാരത്തിൽ എടുക്കരുത്"
        }

        val financeMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "വരുമാന വർദ്ധനവിനും നിക്ഷേപ ലാഭത്തിനും സമ്പാദ്യം വളർത്താനും അനുകൂലമായ നല്ല സമയമാണ്"
            PeriodClassification.MIXED ->
                "വരവും ചെലവും ഒരുപോലെ നിൽക്കാൻ സാധ്യതയുള്ളതിനാൽ കടം കൊടുക്കലും ആഡംബര ചെലവുകളും നിയന്ത്രിക്കണം"
            PeriodClassification.CHALLENGING ->
                "സാമ്പത്തിക നഷ്ടത്തിനും അപ്രതീക്ഷിത ചെലവുകൾക്കും സാധ്യതയുള്ള മോശം കാലയളവാണ് പുതിയ വായ്പകളോ വലിയ നിക്ഷേപങ്ങളോ ജാമ്യം നിൽക്കലോ കർശനമായി ഒഴിവാക്കുക"
        }

        val marriageFamilyMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "കുടുംബത്തിൽ സമാധാനവും മംഗളകർമ്മങ്ങളും വിവാഹ ആലോചനകളിൽ പുരോഗതിയും ഉണ്ടാകും"
            PeriodClassification.MIXED ->
                "കുടുംബത്തിൽ ചെറിയ അഭിപ്രായവ്യത്യാസങ്ങൾ ഉണ്ടാകാമെങ്കിലും സംയമനത്തോടെയുള്ള സംസാരം സമാധാനം നിലനിർത്തും"
            PeriodClassification.CHALLENGING ->
                "കുടുംബബന്ധങ്ങളിലും ദാമ്പത്യത്തിലും തെറ്റിദ്ധാരണകൾക്കും വാഗ്വാദങ്ങൾക്കും സാധ്യതയുള്ളതിനാൽ തികഞ്ഞ ക്ഷമയും വിട്ടുവീഴ്ചയും ആവശ്യമാണ്"
        }

        val propertyForeignMal = when (classification) {
            PeriodClassification.FAVORABLE ->
                "വസ്തു വാങ്ങൽ വീട് നിർമ്മാണം വാഹന ലാഭം വിദേശ യാത്ര എന്നിവയ്ക്ക് അനുകൂലമായ പിന്തുണ ലഭിക്കും"
            PeriodClassification.MIXED ->
                "വസ്തു വാഹന ഇടപാടുകളിലും യാത്രകളിലും രേഖകൾ കൃത്യമായി പരിശോധിച്ച് കരുതലോടെ മാത്രം മുന്നോട്ടുപോകുക"
            PeriodClassification.CHALLENGING ->
                "ഭൂമി വാഹന ഇടപാടുകളിൽ തർക്കങ്ങളോ യാത്രാ തടസ്സങ്ങളോ ഉണ്ടാകാൻ ഇടയുള്ളതിനാൽ വലിയ ഇടപാടുകൾ അനുകൂല കാലം വരെ മാറ്റിവെക്കുന്നതാണ് ഉചിതം"
        }

        val fullMal = """
            ${mahaLord.malayalamName} ദശയിലെ ${antarLord.malayalamName} അപഹാരം ($posDesc)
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
        val pPos = planetsMap[pratyLord]
        val desc = if (pPos != null) "${pratyLord.malayalamName} (${pPos.houseFromLagna}-ാം ഭാവം)" else pratyLord.malayalamName
        return when (classification) {
            PeriodClassification.FAVORABLE ->
                "$desc അനുകൂലമായി പ്രവർത്തിക്കുന്നതിനാൽ പ്രധാന കാര്യങ്ങൾ തുടങ്ങാനും തൊഴിൽ ധന വിഷയങ്ങളിൽ നല്ല ഫലങ്ങൾ നേടാനും മികച്ച സമയമാണ്"
            PeriodClassification.MIXED ->
                "$desc സമ്മിശ്ര ഫലം നൽകുന്ന സമയമാണ് സമയക്രമത്തിലും ചെലവുകളിലും ശ്രദ്ധ പുലർത്തി മുന്നോട്ട് പോവുക"
            PeriodClassification.CHALLENGING ->
                "$desc പ്രതികൂലമായി നിൽക്കുന്നതിനാൽ ആരോഗ്യക്ഷീണം മനഃസമ്മർദ്ദം അനാവശ്യ തർക്കങ്ങൾ പണനഷ്ടം എന്നിവയ്ക്കെതിരെ ജാഗ്രത പാലിക്കണം"
        }
    }
}
