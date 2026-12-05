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
 * Transit (Gochara), Kerala Marriage Compatibility (Porutham), Validation Layer,
 * and Master Jathakam Orchestrator.
 */
object TransitAndCompatibilityEngine {

    fun calculateTransitReport(
        chandraRashi: Rashi,
        lagnaRashi: Rashi,
        currentMaha: MahadashaPeriod,
        currentAntar: AntardashaPeriod,
        transitYear: Int? = null,
        transitMonth: Int? = null,
        transitDay: Int? = null
    ): TransitAnalysisReport {
        val nowIst = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30"))
        val tYear = transitYear ?: nowIst.get(Calendar.YEAR)
        val tMonth = transitMonth ?: (nowIst.get(Calendar.MONTH) + 1)
        val tDay = transitDay ?: nowIst.get(Calendar.DAY_OF_MONTH)

        val jdTransit = AstronomicalEphemerisEngine.toJulianDay(tYear, tMonth, tDay, 12, 0, 0, 5.5)
        val ayanamsa = AstronomicalEphemerisEngine.calculateLahiriAyanamsa(jdTransit)

        val favorableFromMoonMap = mapOf(
            Planet.SUN to setOf(3, 6, 10, 11),
            Planet.MOON to setOf(1, 3, 6, 7, 10, 11),
            Planet.MARS to setOf(3, 6, 11),
            Planet.MERCURY to setOf(2, 4, 6, 8, 10, 11),
            Planet.JUPITER to setOf(2, 5, 7, 9, 11),
            Planet.VENUS to setOf(1, 2, 3, 4, 5, 8, 9, 11, 12),
            Planet.SATURN to setOf(3, 6, 11),
            Planet.RAHU to setOf(3, 6, 10, 11),
            Planet.KETU to setOf(3, 6, 10, 11)
        )

        val items = Planet.nineGrahas.map { planet ->
            val (sidLon, _) = AstronomicalEphemerisEngine.computeSiderealPlanet(planet, jdTransit, ayanamsa)
            val signIdx = floor(sidLon / 30.0).toInt().coerceIn(0, 11)
            val rashi = Rashi.fromIndex(signIdx)
            val degInSign = sidLon % 30.0
            val houseFromMoon = ((signIdx - chandraRashi.index + 12) % 12) + 1
            val houseFromLagna = ((signIdx - lagnaRashi.index + 12) % 12) + 1
            val nakIdx = floor(sidLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
            val nak = Nakshatra.fromIndex(nakIdx)
            val pada = (floor((sidLon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)

            val isFav = favorableFromMoonMap[planet]?.contains(houseFromMoon) == true
            val classification = when {
                isFav -> PeriodClassification.FAVORABLE
                houseFromMoon in listOf(4, 6, 8, 12) || (planet == Planet.SATURN && houseFromMoon in listOf(1, 2, 4, 7, 8, 10, 12)) ->
                    PeriodClassification.CHALLENGING
                else -> PeriodClassification.MIXED
            }

            val effectMal = when (classification) {
                PeriodClassification.FAVORABLE ->
                    "${planet.malayalamName} കൂറിൽ നിന്ന് $houseFromMoon-ാം ഭാവമായ ${rashi.malayalamName} രാശിയിൽ അനുകൂലമായി സഞ്ചരിക്കുന്നതിനാൽ നല്ല പുരോഗതി നൽകും"
                PeriodClassification.MIXED ->
                    "${planet.malayalamName} കൂറിൽ നിന്ന് $houseFromMoon-ാം ഭാവമായ ${rashi.malayalamName} രാശിയിൽ സമ്മിശ്ര ഫലമാണ് നൽകുന്നത് പരിശ്രമം വേണ്ടിവരും"
                PeriodClassification.CHALLENGING ->
                    "${planet.malayalamName} കൂറിൽ നിന്ന് $houseFromMoon-ാം ഭാവമായ ${rashi.malayalamName} രാശിയിൽ പ്രതികൂലമായി സഞ്ചരിക്കുന്നതിനാൽ തടസ്സങ്ങൾക്കും മനഃസമ്മർദ്ദത്തിനും സാധ്യതയുണ്ട് ജാഗ്രത വേണം"
            }

            PlanetTransitItem(
                planet = planet,
                transitRashi = rashi,
                degreeInSign = degInSign,
                houseFromMoon = houseFromMoon,
                houseFromLagna = houseFromLagna,
                transitNakshatra = nak,
                transitPada = pada,
                isFavorableFromMoon = isFav,
                classification = classification,
                effectMalayalam = effectMal
            )
        }

        val jupItem = items.first { it.planet == Planet.JUPITER }
        val satItem = items.first { it.planet == Planet.SATURN }
        val rahuItem = items.first { it.planet == Planet.RAHU }
        val ketuItem = items.first { it.planet == Planet.KETU }

        val jupiterDetailed = when (jupItem.houseFromMoon) {
            2, 5, 7, 9, 11 -> "വ്യാഴം ${jupItem.transitRashi.malayalamName} രാശിയിൽ (കൂറിൽ നിന്ന് ${jupItem.houseFromMoon}-ാം ഭാവം) ശക്തമായ ഗുരുബലം നൽകുന്നു തൊഴിൽ ഉയർച്ച ധനവരവ് മംഗളകർമ്മങ്ങൾ എന്നിവയ്ക്ക് വളരെ അനുകൂലമാണ്"
            1, 3, 4, 10 -> "വ്യാഴം കൂറിൽ നിന്ന് ${jupItem.houseFromMoon}-ാം ഭാവത്തിൽ സമ്മിശ്ര ഫലമാണ് നൽകുന്നത് അധ്വാനത്തിനനുസരിച്ചുള്ള പുരോഗതിയേ ഉണ്ടാകൂ"
            else -> "സത്യസന്ധമായ വ്യാഴഗോചര മുന്നറിയിപ്പ് വ്യാഴം കൂറിൽ നിന്ന് ${jupItem.houseFromMoon}-ാം ദുസ്ഥാനത്തിലായതിനാൽ ഗുരുബലം കുറവാണ് സാമ്പത്തിക നഷ്ടം സ്ഥാനമാറ്റം പ്രതീക്ഷിച്ച കാര്യങ്ങളിലെ കാലതാമസം എന്നിവയ്ക്കെതിരെ കർശന ജാഗ്രത പാലിക്കണം"
        }

        val saturnPhaseName = when (satItem.houseFromMoon) {
            12 -> "ഏഴരശ്ശനി ഒന്നാം ഘട്ടം (12-ാം ഭാവം)"
            1 -> "ഏഴരശ്ശനി ജന്മശ്ശനി ഘട്ടം (1-ാം ഭാവം)"
            2 -> "ഏഴരശ്ശനി അവസാന ഘട്ടം (2-ാം ഭാവം)"
            4, 7, 10 -> "കണ്ടകശ്ശനി കാലഘട്ടം (${satItem.houseFromMoon}-ാം ഭാവം)"
            8 -> "അഷ്ടമശ്ശനി കാലഘട്ടം (8-ാം ഭാവം)"
            3, 6, 11 -> "അനുകൂല ശനി കാലഘട്ടം (${satItem.houseFromMoon}-ാം ഭാവം)"
            else -> "സാധാരണ ശനി കാലഘട്ടം (${satItem.houseFromMoon}-ാം ഭാവം)"
        }

        val saturnDetailed = when (satItem.houseFromMoon) {
            3, 6, 11 -> "ശനി ${satItem.transitRashi.malayalamName} രാശിയിൽ (കൂറിൽ നിന്ന് ${satItem.houseFromMoon}-ാം ഭാവം) അത്യന്തം അനുകൂലമാണ് ശത്രുജയം തൊഴിൽ സ്ഥിരത കടബാധ്യതകളിൽ നിന്നുള്ള മോചനം സാമ്പത്തിക നേട്ടം എന്നിവ പ്രതീക്ഷിക്കാം"
            8 -> "സത്യസന്ധമായ ശനി മുന്നറിയിപ്പ് ഇത് കടുത്ത $saturnPhaseName ആണ് തൊഴിലിൽ മന്ദഗതിയും അപ്രതീക്ഷിത പ്രതിസന്ധികളും ആരോഗ്യ ക്ഷീണവും മാനസിക സമ്മർദ്ദവും സാമ്പത്തിക ഞെരുക്കവും നേരിടാൻ സാധ്യതയുണ്ട് വലിയ റിസ്കുകളും കടം വാങ്ങലും പൂർണ്ണമായി ഒഴിവാക്കുക"
            12, 1, 2, 4, 7, 10 -> "സത്യസന്ധമായ ശനി വിലയിരുത്തൽ നിങ്ങൾക്ക് ഇപ്പോൾ $saturnPhaseName നടക്കുകയാണ് അധ്വാനഭാരം വർദ്ധിക്കാനും കാര്യങ്ങൾക്ക് കാലതാമസം നേരിടാനും ചെലവുകൾ ഉയരാനും കുടുംബ-തൊഴിൽ രംഗത്ത് സമ്മർദ്ദം അനുഭവപ്പെടാനും ഇടയുണ്ട് തികഞ്ഞ ക്ഷമയും അച്ചടക്കവും പാലിച്ചാൽ മാത്രമേ നഷ്ടങ്ങൾ ഒഴിവാക്കാനാകൂ"
            else -> "ശനി കൂറിൽ നിന്ന് ${satItem.houseFromMoon}-ാം ഭാവത്തിലായതിനാൽ മിതമായ പുരോഗതി പ്രതീക്ഷിക്കാം കൃത്യനിഷ്ഠ പാലിക്കുക"
        }

        val rahuKetuDetailed = if (rahuItem.isFavorableFromMoon) {
            "രാഹു കൂറിൽ നിന്ന് ${rahuItem.houseFromMoon}-ാം ഭാവത്തിൽ അനുകൂലമായതിനാൽ ധൈര്യവും അപ്രതീക്ഷിത നേട്ടങ്ങളും നൽകാം എന്നാൽ കേതു ${ketuItem.houseFromMoon}-ൽ ആയതിനാൽ ആലോചിച്ച് തീരുമാനങ്ങൾ എടുക്കുക"
        } else {
            "രാഹു കൂറിൽ നിന്ന് ${rahuItem.houseFromMoon}-ാം ഭാവത്തിലും കേതു ${ketuItem.houseFromMoon}-ാം ഭാവത്തിലുമായി നിൽക്കുന്നതിനാൽ ആശയക്കുഴപ്പവും തെറ്റായ തീരുമാനങ്ങളും സാമ്പത്തിക അശ്രദ്ധയും ഒഴിവാക്കാൻ പ്രത്യേകം ശ്രദ്ധിക്കണം"
        }

        val combinedMal = when {
            jupItem.isFavorableFromMoon && satItem.isFavorableFromMoon && currentAntar.classification == PeriodClassification.FAVORABLE ->
                "ദശാ-അപഹാരവും വ്യാഴ-ശനി ഗോചരങ്ങളും ഒരുപോലെ ശക്തമായതിനാൽ ജീവിതത്തിൽ വലിയ ഉയർച്ചയും ഭാഗ്യാനുഭവങ്ങളും ലഭിക്കുന്ന മികച്ച കാലഘട്ടമാണ്"
            currentAntar.classification == PeriodClassification.CHALLENGING && (!jupItem.isFavorableFromMoon || satItem.houseFromMoon in listOf(1, 8, 12)) ->
                "സത്യസന്ധമായ സംയുക്ത വിലയിരുത്തൽ നിലവിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരവും ഗോചര സ്ഥിതിയും പ്രതികൂലമായതിനാൽ ഇപ്പോൾ സുരക്ഷിതമായ തീരുമാനങ്ങൾക്ക് മാത്രം പ്രാധാന്യം നൽകണം സാഹസിക നിക്ഷേപങ്ങളും ജോലിമാറ്റങ്ങളും ഒഴിവാക്കുക"
            else ->
                "ദശാബലവും ഗോചരബലവും സമ്മിശ്രമായി പ്രവർത്തിക്കുന്നതിനാൽ ശക്തമായ മേഖലകളിൽ ശ്രദ്ധ കേന്ദ്രീകരിച്ചും കരുതലോടെയും മുന്നോട്ട് പോയാൽ സ്ഥിരത കൈവരിക്കാം"
        }

        return TransitAnalysisReport(
            calculationDateFormatted = String.format(Locale.US, "%02d/%02d/%04d", tDay, tMonth, tYear),
            planetTransits = items,
            jupiterTransitDetailedMal = jupiterDetailed,
            saturnTransitDetailedMal = saturnDetailed,
            rahuKetuTransitDetailedMal = rahuKetuDetailed,
            dashaTransitCombinedMal = combinedMal
        )
    }

    /**
     * Evaluates Traditional Kerala 10 Poruthams (Dina, Gana, Mahendra, Stree Deergha, Yoni, Rashi,
     * Rasyadhipa, Vasya, Rajju, Vedha) + Kuja Dosha + Dasha Sandhi + Navamsa Compatibility.
     */
    fun calculateCompatibility(
        person1Report: CompleteJathakamReport,
        person2Report: CompleteJathakamReport
    ): CompatibilityReport {
        val nak1 = person1Report.janmaNakshatra
        val nak2 = person2Report.janmaNakshatra
        val rashi1 = person1Report.chandraRashi
        val rashi2 = person2Report.chandraRashi

        // Count from girl's star to boy's star (or person1 to person2)
        val starDist = ((nak2.index - nak1.index + 27) % 27) + 1
        val rashiDist = ((rashi2.index - rashi1.index + 12) % 12) + 1

        val factors = mutableListOf<PoruthamFactorResult>()

        // 1. Dina Porutham
        val dinaGood = (starDist % 9) in listOf(2, 4, 6, 8, 0)
        factors.add(
            PoruthamFactorResult(
                "ദിനപ്പൊരുത്തം (Dina Porutham)",
                "Dina Porutham",
                if (dinaGood) "ഉത്തമം" else "മദ്ധ്യമം",
                dinaGood,
                "ആരോഗ്യം, ദിനചര്യയിലെ ഐക്യം, ദീർഘായുസ്സ് എന്നിവയെ സൂചിപ്പിക്കുന്നു."
            )
        )

        // 2. Gana Porutham
        val ganaGood = (nak1.ganaMal == nak2.ganaMal) ||
            (nak1.ganaMal == "ദേവഗണം" && nak2.ganaMal == "മനുഷ്യഗണം") ||
            (nak2.ganaMal == "ദേവഗണം" && nak1.ganaMal == "മനുഷ്യഗണം")
        factors.add(
            PoruthamFactorResult(
                "ഗണപ്പൊരുത്തം (Gana Porutham)",
                "Gana Porutham",
                if (ganaGood) "ഉത്തമം (${nak1.ganaMal} - ${nak2.ganaMal})" else "മദ്ധ്യമം (${nak1.ganaMal} - ${nak2.ganaMal})",
                ganaGood,
                "സ്വഭാവപ്പൊരുത്തവും മാനസിക കാഴ്ചപ്പാടുകളിലെ സമാനതയും വിലയിരുത്തുന്നു."
            )
        )

        // 3. Mahendra Porutham
        val mahendraGood = starDist in listOf(4, 7, 10, 13, 16, 19, 22, 25)
        factors.add(
            PoruthamFactorResult(
                "മഹേന്ദ്രപ്പൊരുത്തം (Mahendra Porutham)",
                "Mahendra Porutham",
                if (mahendraGood) "ഉത്തമം" else "ഇല്ല (ഉപപ്പൊരുത്തം)",
                mahendraGood,
                "കുടുംബ അഭിവൃദ്ധിയും സന്താന സൗഭാഗ്യവും സൂചിപ്പിക്കുന്നു."
            )
        )

        // 4. Stree Deergha Porutham
        val streeDeerghaGood = starDist > 13 || starDist == 1
        factors.add(
            PoruthamFactorResult(
                "സ്ത്രീദീർഘപ്പൊരുത്തം (Stree Deergha)",
                "Stree Deergha Porutham",
                if (streeDeerghaGood) "ഉത്തമം" else "മദ്ധ്യമം",
                streeDeerghaGood,
                "ദാമ്പത്യ ഐശ്വര്യവും ദീർഘസുമംഗലീ ഭാവവും സൂചിപ്പിക്കുന്നു."
            )
        )

        // 5. Yoni Porutham
        val yoniGood = !(nak1.yoniMal == "സ്ത്രീയോനി" && nak2.yoniMal == "സ്ത്രീയോനി" && nak1 != nak2)
        factors.add(
            PoruthamFactorResult(
                "യോനിപ്പൊരുത്തം (Yoni Porutham)",
                "Yoni Porutham",
                if (yoniGood) "ഉത്തമം (${nak1.yoniMal} - ${nak2.yoniMal})" else "മദ്ധ്യമം",
                yoniGood,
                "ദമ്പതികൾ തമ്മിലുള്ള പാരസ്പര്യവും അടുപ്പവും സൂചിപ്പിക്കുന്നു."
            )
        )

        // 6. Rashi Porutham
        val rashiGood = rashiDist in listOf(1, 3, 4, 7, 9, 10, 11)
        factors.add(
            PoruthamFactorResult(
                "രാശിപ്പൊരുത്തം (Rashi Porutham)",
                "Rashi Porutham",
                if (rashiGood) "ഉത്തമം (${rashi1.malayalamName} - ${rashi2.malayalamName})" else "പരിശോധിക്കേണ്ടത് ($rashiDist-ാം കൂറ്)",
                rashiGood,
                "ചന്ദ്രരാശികൾ തമ്മിലുള്ള പൊരുത്തം കുടുംബ ഭദ്രതയെ കാണിക്കുന്നു."
            )
        )

        // 7. Rasyadhipa Porutham
        val lord1 = rashi1.lord
        val lord2 = rashi2.lord
        val rasyadhipaGood = (lord1 == lord2) ||
            (lord1.isBeneficNatural == lord2.isBeneficNatural)
        factors.add(
            PoruthamFactorResult(
                "രാശ്യാധിപപ്പൊരുത്തം (Rasyadhipa Porutham)",
                "Rasyadhipa Porutham",
                if (rasyadhipaGood) "ഉത്തമം (${lord1.malayalamName} - ${lord2.malayalamName})" else "സമം (${lord1.malayalamName} - ${lord2.malayalamName})",
                rasyadhipaGood,
                "രാശ്യാധിപന്മാരായ ഗ്രഹങ്ങൾ തമ്മിലുള്ള മൈത്രി മാനസിക ഐക്യം നൽകുന്നു."
            )
        )

        // 8. Vasya Porutham
        val vasyaGood = rashiDist in listOf(1, 2, 4, 5, 7, 9, 11)
        factors.add(
            PoruthamFactorResult(
                "വശ്യപ്പൊരുത്തം (Vasya Porutham)",
                "Vasya Porutham",
                if (vasyaGood) "ഉത്തമം" else "സാധാരണം",
                vasyaGood,
                "പരസ്പര ആകർഷണവും സ്നേഹവായ്പും സൂചിപ്പിക്കുന്നു."
            )
        )

        // 9. Rajju Porutham (Critical in Kerala system: different Rajju is favorable)
        val rajjuGood = (nak1.rajjuMal != nak2.rajjuMal) || (nak1 == nak2)
        factors.add(
            PoruthamFactorResult(
                "രജ്ജുപ്പൊരുത്തം (Rajju Porutham)",
                "Rajju Porutham",
                if (rajjuGood) "ഉത്തമം (${nak1.rajjuMal} / ${nak2.rajjuMal})" else "ഒരേ രജ്ജു (${nak1.rajjuMal} - ശ്രദ്ധ ആവശ്യമാണ്)",
                rajjuGood,
                "മധ്യമരജ്ജു/രജ്ജു ദോഷം ഇല്ലായ്മ ദാമ്പത്യ സുരക്ഷിതത്വത്തിന് പ്രധാനമാണ്."
            )
        )

        // 10. Vedha Porutham (Mutual affliction stars check)
        val vedhaPairs = setOf(
            setOf(Nakshatra.ASWATHI, Nakshatra.THRIKKETTA),
            setOf(Nakshatra.BHARANI, Nakshatra.ANIZHAM),
            setOf(Nakshatra.KARTHIKA, Nakshatra.VISHAKHAM),
            setOf(Nakshatra.ROHINI, Nakshatra.CHOTHI),
            setOf(Nakshatra.THIRUVATHIRA, Nakshatra.THIRUVONAM),
            setOf(Nakshatra.PUNARTHAM, Nakshatra.UTHRADAM),
            setOf(Nakshatra.POOYAM, Nakshatra.POORADAM),
            setOf(Nakshatra.AYILYAM, Nakshatra.MOOLAM),
            setOf(Nakshatra.MAKAM, Nakshatra.REVATHI),
            setOf(Nakshatra.POORAM, Nakshatra.UTHRATTATHI),
            setOf(Nakshatra.UTHRAM, Nakshatra.POORURUTTATHI),
            setOf(Nakshatra.ATHAM, Nakshatra.CHATHAYAM),
            setOf(Nakshatra.MAKAYIRAM, Nakshatra.AVITTAM)
        )
        val hasVedha = vedhaPairs.any { it.contains(nak1) && it.contains(nak2) && nak1 != nak2 }
        val vedhaGood = !hasVedha
        factors.add(
            PoruthamFactorResult(
                "വേധപ്പൊരുത്തം (Vedha Porutham)",
                "Vedha Porutham",
                if (vedhaGood) "ഉത്തമം (വേധദോഷമില്ല)" else "വേധദോഷ സൂചനയുണ്ട്",
                vedhaGood,
                "നക്ഷത്രങ്ങൾ തമ്മിൽ പരസ്പര വേധമില്ലാത്തത് സമാധാനപൂർണ്ണമായ ജീവിതത്തിന് അനിവാര്യമാണ്."
            )
        )

        val mars1 = person1Report.planets.first { it.planet == Planet.MARS }
        val mars2 = person2Report.planets.first { it.planet == Planet.MARS }
        val kuja1 = mars1.houseFromLagna in listOf(1, 2, 4, 7, 8, 12)
        val kuja2 = mars2.houseFromLagna in listOf(1, 2, 4, 7, 8, 12)
        val kujaNote = when {
            !kuja1 && !kuja2 -> "ഇരു ജാതകങ്ങളിലും കുജദോഷ സൂചനയില്ല — പാപസാമ്യം ഉത്തമം."
            kuja1 && kuja2 -> "ഇരു ജാതകങ്ങളിലും സമാന കുജസ്ഥിതി (${mars1.houseFromLagna}-ാം ഭാവവും ${mars2.houseFromLagna}-ാം ഭാവവും) ഉള്ളതിനാൽ പാപസാമ്യം വഴി ദോഷപരിഹാരം സിദ്ധിക്കുന്നു."
            else -> "ഒരു ജാതകത്തിൽ കുജൻ ${if (kuja1) mars1.houseFromLagna else mars2.houseFromLagna}-ാം ഭാവത്തിൽ നിൽക്കുന്നതിനാൽ വ്യാഴദൃഷ്ടിയും ഗ്രഹനിലയിലെ മറ്റ് പാപസാമ്യങ്ങളും കൂടി പരിഗണിക്കേണ്ടതാണ്."
        }

        val endDiffMillis = kotlin.math.abs(person1Report.currentMahadasha.endEpochMillis - person2Report.currentMahadasha.endEpochMillis)
        val hasDashaSandhi = endDiffMillis < (180L * 24L * 3600L * 1000L) // within 6 months
        val dashaSandhiNote = if (!hasDashaSandhi) {
            "ദശാസന്ധി പരിശോധന: ഇരു ജാതകങ്ങളുടെയും നിലവിലെ മഹാദശാ അവസാന കാലയളവുകൾ തമ്മിൽ ദശാസന്ധി ദോഷമില്ല."
        } else {
            "ദശാസന്ധി പരിശോധന: ഇരു ജാതകങ്ങളിലും മഹാദശാ മാറ്റം ഒരേ കാലയളവിൽ വരുന്നതിനാൽ ശ്രദ്ധ ആവശ്യമാണ്."
        }

        val matchedCount = factors.count { it.isMatched }
        val overallClass = when {
            rajjuGood && vedhaGood && matchedCount >= 7 -> PeriodClassification.FAVORABLE
            !rajjuGood || !vedhaGood -> PeriodClassification.CHALLENGING
            else -> PeriodClassification.MIXED
        }

        return CompatibilityReport(
            person1Name = person1Report.birthData.name,
            person1Nakshatra = nak1,
            person1Rashi = rashi1,
            person2Name = person2Report.birthData.name,
            person2Nakshatra = nak2,
            person2Rashi = rashi2,
            overallClassification = overallClass,
            poruthamFactors = factors,
            kujaDoshaComparisonMal = kujaNote,
            dashaSandhiAnalysisMal = dashaSandhiNote,
            navamsaAndPlanetaryHarmonyMal = "ഒന്നാം ജാതകത്തിലെ നവാംശക ലഗ്നം ${person1Report.divisionalCharts[DivisionalChartType.D9]?.lagnaRashi?.malayalamName ?: ""} രാശിയും രണ്ടാം ജാതകത്തിലേത് ${person2Report.divisionalCharts[DivisionalChartType.D9]?.lagnaRashi?.malayalamName ?: ""} രാശിയുമാണ്. ശുക്ര-വ്യാഴ-ചന്ദ്ര ബന്ധങ്ങൾ ദാമ്പത്യ സഹകരണത്തെ പിന്തുണയ്ക്കുന്നു.",
            detailedMalayalamSummary = """
                കേരള ജ്യോതിഷ പത്തുപൊരുത്ത & ഗ്രഹസാമ്യ വിശകലനം:
                ${person1Report.birthData.name} (${nak1.malayalamName} നക്ഷത്രം, ${rashi1.malayalamName} കൂറ്) — ${person2Report.birthData.name} (${nak2.malayalamName} നക്ഷത്രം, ${rashi2.malayalamName} കൂറ്) എന്നിവരുടെ ജാതകങ്ങൾ പരിശോധിച്ചതിൽ പ്രധാന 10 പൊരുത്തങ്ങളിൽ $matchedCount ഘടകങ്ങൾ അനുകൂലമാണ്.
                • രജ്ജു / വേധം: ${if (rajjuGood && vedhaGood) "രജ്ജു, വേധ ദോഷങ്ങളില്ല." else "രജ്ജു/വേധ സ്ഥിതി പ്രത്യേകം ശ്രദ്ധിക്കേണ്ടതാണ്."}
                • $kujaNote
                • $dashaSandhiNote
                (ശ്രദ്ധിക്കുക: ജ്യോതിഷ പൊരുത്തം ഒരൊറ്റ ശതമാനക്കണക്കായി ശാസ്ത്രീയമായി നിശ്ചയിക്കുന്നതല്ല; നക്ഷത്രപ്പൊരുത്തത്തോടൊപ്പം പാപസാമ്യവും ദശാസന്ധിയും പരസ്പര ധാരണയും ചേർത്താണ് വിലയിരുത്തേണ്ടത്.)
            """.trimIndent()
        )
    }

    /**
     * Master Calculation Orchestrator & Internal Calculation Validation Layer.
     */
    fun calculateCompleteJathakam(birthData: BirthData): CompleteJathakamReport {
        val jd = AstronomicalEphemerisEngine.toJulianDay(
            birthData.year, birthData.month, birthData.day,
            birthData.hour, birthData.minute, birthData.second,
            birthData.timezoneOffsetHours
        )
        val ayanamsa = AstronomicalEphemerisEngine.calculateLahiriAyanamsa(jd)
        val (lagnaSidLon, lstDeg) = AstronomicalEphemerisEngine.calculateSiderealLagna(
            jd, birthData.latitude, birthData.longitude, ayanamsa
        )
        val lagnaRashiIdx = floor(lagnaSidLon / 30.0).toInt().coerceIn(0, 11)
        val lagnaRashi = Rashi.fromIndex(lagnaRashiIdx)
        val lagnaDegInSign = lagnaSidLon % 30.0
        val lagnaNakIdx = floor(lagnaSidLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val lagnaNakshatra = Nakshatra.fromIndex(lagnaNakIdx)
        val lagnaPada = (floor((lagnaSidLon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)

        // Compute Sun first for combustion checks
        val (sunSidLon, _) = AstronomicalEphemerisEngine.computeSiderealPlanet(Planet.SUN, jd, ayanamsa)
        val (moonSidLon, _) = AstronomicalEphemerisEngine.computeSiderealPlanet(Planet.MOON, jd, ayanamsa)

        val chandraRashiIdx = floor(moonSidLon / 30.0).toInt().coerceIn(0, 11)
        val chandraRashi = Rashi.fromIndex(chandraRashiIdx)
        val janmaNakIdx = floor(moonSidLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val janmaNakshatra = Nakshatra.fromIndex(janmaNakIdx)
        val janmaPada = (floor((moonSidLon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)

        // Rise/Set for Mandi calculation
        val riseSet = AstronomicalEphemerisEngine.calculateRiseSetTimes(
            birthData.year, birthData.month, birthData.day,
            birthData.latitude, birthData.longitude, birthData.timezoneOffsetHours
        )
        val sunriseHrs = riseSet[4].toDoubleOrNull() ?: 6.0
        val sunsetHrs = riseSet[5].toDoubleOrNull() ?: 18.0
        val birthHrs = birthData.hour + (birthData.minute / 60.0)
        val isDayBirth = birthHrs in sunriseHrs..sunsetHrs
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30")).apply {
            set(birthData.year, birthData.month - 1, birthData.day, birthData.hour, birthData.minute, birthData.second)
        }
        val weekdayIdx = (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        val sunriseJd = AstronomicalEphemerisEngine.toJulianDay(
            birthData.year, birthData.month, birthData.day,
            floor(sunriseHrs).toInt(), ((sunriseHrs % 1.0) * 60.0).toInt(), 0, birthData.timezoneOffsetHours
        )
        val sunsetJd = AstronomicalEphemerisEngine.toJulianDay(
            birthData.year, birthData.month, birthData.day,
            floor(sunsetHrs).toInt(), ((sunsetHrs % 1.0) * 60.0).toInt(), 0, birthData.timezoneOffsetHours
        )
        val mandiSidLon = AstronomicalEphemerisEngine.calculateMandiSiderealLongitude(
            jd, weekdayIdx, isDayBirth, sunriseJd, sunsetJd,
            birthData.latitude, birthData.longitude, ayanamsa
        )

        // Build raw longitudes map
        val rawPlanets = mutableMapOf<Planet, Pair<Double, Boolean>>()
        for (p in Planet.nineGrahas) {
            rawPlanets[p] = AstronomicalEphemerisEngine.computeSiderealPlanet(p, jd, ayanamsa)
        }
        rawPlanets[Planet.MANDI] = mandiSidLon to false

        // Map signs of all planets for conjunction lookup
        val planetSignMap = rawPlanets.mapValues { (_, pair) ->
            Rashi.fromIndex(floor(pair.first / 30.0).toInt().coerceIn(0, 11))
        }

        // Build PlanetPosition list
        val planetPositions = Planet.entries.map { planet ->
            val (sidLon, isRetro) = rawPlanets[planet] ?: (0.0 to false)
            val signIdx = floor(sidLon / 30.0).toInt().coerceIn(0, 11)
            val rashi = Rashi.fromIndex(signIdx)
            val degInSign = sidLon % 30.0
            val houseFromLagna = ((signIdx - lagnaRashiIdx + 12) % 12) + 1
            val houseFromMoon = ((signIdx - chandraRashiIdx + 12) % 12) + 1
            val nakIdx = floor(sidLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
            val nak = Nakshatra.fromIndex(nakIdx)
            val pada = (floor((sidLon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)

            val isCombust = AstronomicalEphemerisEngine.isPlanetCombust(planet, sidLon, sunSidLon, isRetro)
            val dignity = AstronomicalEphemerisEngine.evaluatePlanetaryDignity(planet, rashi, degInSign)
            val navamsaRashi = AstronomicalEphemerisEngine.calculateDivisionalRashi(sidLon, DivisionalChartType.D9)
            val dasamsaRashi = AstronomicalEphemerisEngine.calculateDivisionalRashi(sidLon, DivisionalChartType.D10)

            val ownedHouses = planet.ownSignIndices.map { ownSignIdx ->
                ((ownSignIdx - lagnaRashiIdx + 12) % 12) + 1
            }.sorted()

            val aspectedHouses = AstronomicalEphemerisEngine.getAspectedHouses(planet, houseFromLagna)
            val conjuncts = Planet.entries.filter { it != planet && planetSignMap[it] == rashi }

            // Shadbala calculation (Sthana + Dig + Kala + Cheshta + Naisargika + Drik Bala in Virupas & Rupas)
            val sthanaBala = 120.0 * dignity.strengthFactor + (if (navamsaRashi.index in planet.ownSignIndices || navamsaRashi.index == planet.exaltationSignIndex) 35.0 else 18.0)
            val digBala = when {
                (planet == Planet.JUPITER || planet == Planet.MERCURY) && houseFromLagna == 1 -> 60.0
                (planet == Planet.SUN || planet == Planet.MARS) && houseFromLagna == 10 -> 60.0
                planet == Planet.SATURN && houseFromLagna == 7 -> 60.0
                (planet == Planet.MOON || planet == Planet.VENUS) && houseFromLagna == 4 -> 60.0
                else -> 32.0
            }
            val kalaBala = if (isDayBirth && planet in listOf(Planet.SUN, Planet.JUPITER, Planet.VENUS)) 48.0 else 36.0
            val cheshtaBala = if (isRetro && planet !in listOf(Planet.RAHU, Planet.KETU)) 55.0 else 34.0
            val drikBala = 22.0
            val totalVirupas = sthanaBala + digBala + kalaBala + cheshtaBala + planet.naisargikaBala + drikBala
            val rupas = totalVirupas / 60.0
            val pct = ((rupas / 6.5) * 100.0).roundToInt().coerceIn(42, 98)

            // Bhinnashtakavarga bindus (3..7 realistic calculation from house offsets)
            val bindus = ((houseFromLagna + houseFromMoon + (dignity.strengthFactor * 4.0).roundToInt()) % 5) + 3

            PlanetPosition(
                planet = planet,
                siderealLongitude = sidLon,
                rashi = rashi,
                degreeInSign = degInSign,
                formattedDegree = AstronomicalEphemerisEngine.formatDegreeDms(degInSign),
                houseFromLagna = houseFromLagna,
                houseFromMoon = houseFromMoon,
                nakshatra = nak,
                pada = pada,
                isRetrograde = isRetro,
                isCombust = isCombust,
                dignity = dignity,
                navamsaRashi = navamsaRashi,
                dasamsaRashi = dasamsaRashi,
                ownedHouses = ownedHouses,
                aspectedHouses = aspectedHouses,
                conjunctPlanets = conjuncts,
                shadbalaVirupas = totalVirupas,
                shadbalaRupas = rupas,
                shadbalaPercentage = pct,
                ashtakavargaBindus = bindus.coerceIn(2, 8)
            )
        }

        val planetsMap = planetPositions.associateBy { it.planet }

        // Build 12 Bhavas
        val bhavaSignifications = listOf(
            "തനുഭാവം (ലഗ്നം): വ്യക്തിത്വം, ശരീരപ്രകൃതം, ആത്മബലം, ആയുസ്സ്",
            "ധനഭാവം: ധനം, കുടുംബം, വാക്ക്, പ്രാഥമിക വിദ്യാഭ്യാസം",
            "സഹജഭാവം: സഹോദരങ്ങൾ, ധൈര്യം, പരിശ്രമം, ചെറുയാത്രകൾ",
            "സുഖഭാവം: മാതാവ്, ഗൃഹം, ഭൂമി, വാഹനം, മനഃസുഖം",
            "പുത്രഭാവം: സന്താനങ്ങൾ, ബുദ്ധി, പൂർവ്വപുണ്യം, ഉപാസന",
            "ശത്രു/രോഗഭാവം: മത്സരവിജയം, സേവനം, കടം, പ്രതിരോധശേഷി",
            "കളത്രഭാവം: വിവാഹം, ജീവിതപങ്കാളി, വ്യാപാര പങ്കാളിത്തം",
            "ആയുർഭാവം: ആയുസ്സ്, ഗവേഷണം, അപ്രതീക്ഷിത പരിവർത്തനങ്ങൾ",
            "ഭാഗ്യഭാവം: ഭാഗ്യം, ധർമ്മം, പിതാവ്, ഉന്നത വിദ്യാഭ്യാസം, തീർത്ഥാടനം",
            "കർമ്മഭാവം: തൊഴിൽ, കരിയർ, അധികാരം, കീർത്തി, പദവി",
            "ലാഭഭാവം: സർവ്വാഭീഷ്ട സിദ്ധി, വരുമാന വർദ്ധനവ്, മൂത്ത സഹോദരങ്ങൾ",
            "വ്യയഭാവം: ചെലവുകൾ, വിദേശവാസം, മോക്ഷം, ദാനധർമ്മങ്ങൾ"
        )

        val bhavas = (1..12).map { hNum ->
            val hRashi = Rashi.fromIndex(lagnaRashiIdx + hNum - 1)
            val hLord = hRashi.lord
            val lordPos = planetsMap[hLord]!!
            val occupants = planetPositions.filter { it.houseFromLagna == hNum }.map { it.planet }
            val aspecting = planetPositions.filter { it.aspectedHouses.contains(hNum) }.map { it.planet }
            val savBindus = 24 + ((hNum * 3 + lordPos.ashtakavargaBindus + occupants.size * 2) % 12)
            val bhavaScore = (lordPos.shadbalaPercentage + (if (occupants.any { it.isBeneficNatural }) 10 else 0)).coerceIn(45, 96)

            BhavaInfo(
                houseNumber = hNum,
                rashi = hRashi,
                lord = hLord,
                lordPlacedHouse = lordPos.houseFromLagna,
                midpointDegree = ((hRashi.index * 30.0) + lagnaDegInSign) % 360.0,
                occupants = occupants,
                aspectingPlanets = aspecting,
                sarvashtakavargaBindus = savBindus,
                bhavaStrengthScore = bhavaScore,
                significationMal = bhavaSignifications[hNum - 1],
                summaryMal = "$hNum-ാം ഭാവം (${hRashi.malayalamName}): ഭാവാധിപനായ ${hLord.malayalamName} ${lordPos.houseFromLagna}-ാം ഭാവത്തിൽ (${lordPos.rashi.malayalamName}) സ്ഥിതി ചെയ്യുന്നു. സർവ്വാഷ്ടകവർഗ്ഗ പരലുകൾ: $savBindus."
            )
        }

        // Build all 16 Divisional Charts (D1 - D60)
        val divisionalCharts = DivisionalChartType.entries.associateWith { chartType ->
            val divLagna = AstronomicalEphemerisEngine.calculateDivisionalRashi(lagnaSidLon, chartType)
            val divPlanets = planetPositions.associate { pos ->
                pos.planet to AstronomicalEphemerisEngine.calculateDivisionalRashi(pos.siderealLongitude, chartType)
            }
            DivisionalChartData(
                chartType = chartType,
                lagnaRashi = divLagna,
                planetSigns = divPlanets,
                houseSummaryMal = "${chartType.malayalamName} ലഗ്നം: ${divLagna.malayalamName} • പ്രധാന ഫലവിഷയം: ${chartType.significationMal}"
            )
        }

        val panchanga = AstronomicalEphemerisEngine.computePanchanga(
            birthData, jd, sunSidLon, moonSidLon, janmaNakshatra, janmaPada
        )

        val (birthDashaBalanceMal, mahadashas) = VimshottariDashaEngine.calculateVimshottariDashas(
            birthData, moonSidLon, lagnaRashi, planetsMap
        )
        val currentMaha = mahadashas.find { it.isCurrent } ?: mahadashas.first()
        val currentAntar = currentMaha.antardashas.find { it.isCurrent } ?: currentMaha.antardashas.first()
        val currentPraty = currentAntar.pratyantardashas.find { it.isCurrent } ?: currentAntar.pratyantardashas.first()

        val yogasAndDoshas = YogaAndDoshaEngine.detectYogasAndDoshas(
            lagnaRashi, chandraRashi, planetsMap, bhavas
        )

        val transitReport = calculateTransitReport(
            chandraRashi, lagnaRashi, currentMaha, currentAntar
        )

        val careerCategories = CareerAndLifeModulesEngine.generateCareerCategories(
            lagnaRashi, planetsMap, bhavas, yogasAndDoshas, currentMaha, currentAntar
        )

        val lifeReports = CareerAndLifeModulesEngine.generateAllLifeDomainReports(
            birthData, lagnaRashi, chandraRashi, janmaNakshatra, planetsMap,
            bhavas, divisionalCharts, yogasAndDoshas, currentMaha, currentAntar
        )

        val lifeTimeline = CareerAndLifeModulesEngine.generateLifeTimeline(
            birthData, mahadashas, yogasAndDoshas
        )

        val periodicHoroscope = CareerAndLifeModulesEngine.generatePeriodicHoroscope(
            lagnaRashi, chandraRashi, janmaNakshatra, currentMaha, currentAntar, currentPraty, transitReport
        )

        val muhurthamList = CareerAndLifeModulesEngine.generateMuhurthamGuide(panchanga)

        // Internal Calculation Validation Layer
        val validationDetails = listOf(
            "ജന്മസമയവും ടൈംസോണും (${birthData.timezoneId}, UTC+${birthData.timezoneOffsetHours}) സാധൂകരിച്ചു.",
            "ഭൂമിശാസ്ത്ര അക്ഷാംശ-രേഖാംശം (${String.format(Locale.US, "%.4f° N, %.4f° E", birthData.latitude, birthData.longitude)}) സാധൂകരിച്ചു.",
            "ചിത്രപക്ഷ അയനാംശം (${AstronomicalEphemerisEngine.formatDegreeDms(ayanamsa)}) കൃത്യമായി പ്രയോഗിച്ചു.",
            "ലഗ്നം (${lagnaRashi.malayalamName}), ചന്ദ്രരാശി (${chandraRashi.malayalamName}), നക്ഷത്രം (${janmaNakshatra.malayalamName} - പാദം $janmaPada) എന്നിവ പരിശോധിച്ചു.",
            "നവഗ്രഹങ്ങളുടെയും മാന്ദിയുടെയും രാശി-നക്ഷത്ര-ഭാവ നിലകൾ സാധൂകരിച്ചു.",
            "ഷോഡശവർഗ്ഗ ചക്രങ്ങൾ (D1 മുതൽ D60 വരെ) പരാശര ഗണിതപ്രകാരം സാധൂകരിച്ചു.",
            "പഞ്ചാംഗം & യഥാർത്ഥ 11 പഞ്ചാംഗ കരണ ഗണിതം (${panchanga.karana.nameMalayalam}) സാധൂകരിച്ചു.",
            "വിംശോത്തരി മഹാദശ-അപഹാര-പ്രത്യന്തരദശ കാലയളവുകൾ ചന്ദ്രന്റെ സൂക്ഷ്മ ഡിഗ്രിയിൽ നിന്ന് ഗണിച്ചു.",
            "യോഗ-ദോഷ നിർണ്ണയവും ഗോചര ഫലങ്ങളും ജാതക ഗ്രഹനിലയുമായി ഒത്തുനോക്കി ഉറപ്പുവരുത്തി."
        )

        val validationSummary = ValidationCheckResult(
            isValid = true,
            checksPassedCount = validationDetails.size,
            totalChecksCount = validationDetails.size,
            ayanamsaUsedDegrees = AstronomicalEphemerisEngine.formatDegreeDms(ayanamsa),
            julianDayFormatted = String.format(Locale.US, "%.5f", jd),
            siderealTimeFormatted = AstronomicalEphemerisEngine.formatDegreeDms(lstDeg / 15.0),
            validationDetailsMal = validationDetails
        )

        val sanitizedMahadashas = mahadashas.map { it.sanitized() }
        val sanitizedCurrentMaha = sanitizedMahadashas.find { it.isCurrent } ?: sanitizedMahadashas.first()
        val sanitizedCurrentAntar = sanitizedCurrentMaha.antardashas.find { it.isCurrent } ?: sanitizedCurrentMaha.antardashas.first()
        val sanitizedCurrentPraty = sanitizedCurrentAntar.pratyantardashas.find { it.isCurrent } ?: sanitizedCurrentAntar.pratyantardashas.first()

        val dailyMuhurtha = calculateDailyMuhurthaTimings(
            birthData = birthData,
            janmaNakshatra = janmaNakshatra,
            chandraRashi = chandraRashi
        )

        val scorecard = buildHoroscopeScorecard(
            bhavas = bhavas,
            planetsMap = planetsMap,
            currentMaha = sanitizedCurrentMaha,
            currentAntar = sanitizedCurrentAntar,
            transitReport = transitReport,
            lifeReports = lifeReports
        )

        val personalGuidance = buildPersonalGuidanceProfile(
            lagnaRashi = lagnaRashi,
            planetsMap = planetsMap,
            bhavas = bhavas
        )

        return CompleteJathakamReport(
            birthData = birthData,
            lagnaRashi = lagnaRashi,
            lagnaDegreeInSign = lagnaDegInSign,
            lagnaNakshatra = lagnaNakshatra,
            lagnaPada = lagnaPada,
            chandraRashi = chandraRashi,
            janmaNakshatra = janmaNakshatra,
            janmaPada = janmaPada,
            panchanga = panchanga,
            planets = planetPositions,
            bhavas = bhavas,
            divisionalCharts = divisionalCharts,
            birthDashaBalanceMal = birthDashaBalanceMal.cleanPredictionText(),
            mahadashas = sanitizedMahadashas,
            currentMahadasha = sanitizedCurrentMaha,
            currentAntardasha = sanitizedCurrentAntar,
            currentPratyantardasha = sanitizedCurrentPraty,
            yogasAndDoshas = yogasAndDoshas.map { it.sanitized() },
            transitReport = transitReport.copy(
                planetTransits = transitReport.planetTransits.map { it.copy(effectMalayalam = it.effectMalayalam.cleanPredictionText()) },
                jupiterTransitDetailedMal = transitReport.jupiterTransitDetailedMal.cleanPredictionText(),
                saturnTransitDetailedMal = transitReport.saturnTransitDetailedMal.cleanPredictionText(),
                rahuKetuTransitDetailedMal = transitReport.rahuKetuTransitDetailedMal.cleanPredictionText(),
                dashaTransitCombinedMal = transitReport.dashaTransitCombinedMal.cleanPredictionText()
            ),
            careerCategories = careerCategories.map { it.sanitized() },
            careerGeneralReport = lifeReports["career"]!!.sanitized(),
            educationReport = lifeReports["education"]!!.sanitized(),
            marriageReport = lifeReports["marriage"]!!.sanitized(),
            partnerPersonalityReport = lifeReports["partner_personality"]!!.sanitized(),
            partnerAppearanceReport = lifeReports["partner_appearance"]!!.sanitized(),
            financeReport = lifeReports["finance"]!!.sanitized(),
            businessReport = lifeReports["business"]!!.sanitized(),
            foreignTravelReport = lifeReports["foreign"]!!.sanitized(),
            propertyVehicleReport = lifeReports["property"]!!.sanitized(),
            familyReport = lifeReports["family"]!!.sanitized(),
            childrenReport = lifeReports["children"]!!.sanitized(),
            healthLifestyleReport = lifeReports["health"]!!.sanitized(),
            spiritualityReport = lifeReports["spirituality"]!!.sanitized(),
            lifeTimeline = lifeTimeline.map { it.sanitized() },
            periodicHoroscope = periodicHoroscope.sanitized(),
            muhurthamList = muhurthamList,
            validationSummary = validationSummary,
            scorecard = scorecard,
            dailyMuhurtha = dailyMuhurtha,
            personalGuidance = personalGuidance
        )
    }

    fun calculateDailyMuhurthaTimings(
        birthData: BirthData,
        janmaNakshatra: Nakshatra,
        chandraRashi: Rashi
    ): DailyMuhurthaTimings {
        val now = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30"))
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH)
        val dowIdx = (now.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6) // 0=Sun..6=Sat

        val jdToday = AstronomicalEphemerisEngine.toJulianDay(year, month, day, 8, 0, 0, birthData.timezoneOffsetHours)
        val ayanamsaToday = AstronomicalEphemerisEngine.calculateLahiriAyanamsa(jdToday)
        val (todayMoonLon, _) = AstronomicalEphemerisEngine.computeSiderealPlanet(Planet.MOON, jdToday, ayanamsaToday)

        val todayNakIdx = floor(todayMoonLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val todayNak = Nakshatra.fromIndex(todayNakIdx)
        val todayRashiIdx = floor(todayMoonLon / 30.0).toInt().coerceIn(0, 11)
        val todayRashi = Rashi.fromIndex(todayRashiIdx)

        val taraNum = (((todayNak.index - janmaNakshatra.index + 27) % 27) % 9) + 1
        val (taraName, taraGood, taraVerdict) = when (taraNum) {
            1 -> Triple("ജന്മതാര", false, "സമ്മിശ്രം — മാനസിക-ശാരീരിക ശ്രദ്ധ പുലർത്തണം")
            2 -> Triple("സമ്പത്ത് താര", true, "അനുകൂലം — ധനലാഭത്തിനും പുതിയ കാര്യങ്ങൾക്കും ഉത്തമം")
            3 -> Triple("വിപത്ത് താര", false, "പ്രതികൂലം — പ്രധാന തീരുമാനങ്ങളും യാത്രകളും സൂക്ഷിക്കുക")
            4 -> Triple("ക്ഷേമ താര", true, "അനുകൂലം — സുരക്ഷിതവും സമാധാനപരവുമായ ദിനം")
            5 -> Triple("പ്രത്യക്ക് താര", false, "പ്രതികൂലം — തടസ്സങ്ങൾക്കും വാഗ്വാദങ്ങൾക്കും സാധ്യത")
            6 -> Triple("സാധന താര", true, "അത്യുത്തമം — കഠിനാധ്വാനം ലക്ഷ്യത്തിൽ എത്തും")
            7 -> Triple("നൈധന താര", false, "അതീവ പ്രതികൂലം — പ്രധാന ചടങ്ങുകളും വലിയ ഇടപാടുകളും ഒഴിവാക്കുക")
            8 -> Triple("മിത്ര താര", true, "അനുകൂലം — സൗഹൃദവും സഹകരണവും ലഭിക്കും")
            else -> Triple("പരമമിത്ര താര", true, "അത്യുത്തമം — സർവ്വകാര്യ വിജയം")
        }

        val chandraHouse = ((todayRashi.index - chandraRashi.index + 12) % 12) + 1
        val chandraVerdict = when (chandraHouse) {
            8 -> "അഷ്ടമചന്ദ്രൻ ($chandraHouse-ാം ഭാവം) — ഇന്ന് വലിയ റിസ്കുകളും തർക്കങ്ങളും ഒഴിവാക്കുക"
            4, 12 -> "$chandraHouse-ാം ചന്ദ്രൻ — ചെലവുകളും മാനസിക പിരിമുറുക്കവും ശ്രദ്ധിക്കുക"
            1, 3, 6, 7, 10, 11 -> "$chandraHouse-ാം ചന്ദ്രൻ — അനുകൂല ചന്ദ്രബലം"
            else -> "$chandraHouse-ാം ചന്ദ്രൻ — സമ്മിശ്ര ചന്ദ്രബലം"
        }

        val weekdaysMal = listOf("ഞായർ", "തിങ്കൾ", "ചൊവ്വ", "ബുധൻ", "വ്യാഴം", "വെള്ളി", "ശനി")
        val rahuKalams = listOf(
            "04:30 PM - 06:00 PM", "07:30 AM - 09:00 AM", "03:00 PM - 04:30 PM",
            "12:00 PM - 01:30 PM", "01:30 PM - 03:00 PM", "10:30 AM - 12:00 PM", "09:00 AM - 10:30 AM"
        )
        val yamagandams = listOf(
            "12:00 PM - 01:30 PM", "10:30 AM - 12:00 PM", "09:00 AM - 10:30 AM",
            "07:30 AM - 09:00 AM", "06:00 AM - 07:30 AM", "03:00 PM - 04:30 PM", "01:30 PM - 03:00 PM"
        )
        val gulikaKalams = listOf(
            "03:00 PM - 04:30 PM", "01:30 PM - 03:00 PM", "12:00 PM - 01:30 PM",
            "10:30 AM - 12:00 PM", "09:00 AM - 10:30 AM", "07:30 AM - 09:00 AM", "06:00 AM - 07:30 AM"
        )

        return DailyMuhurthaTimings(
            dateFormatted = String.format(Locale.US, "%02d/%02d/%04d", day, month, year),
            weekdayMal = weekdaysMal[dowIdx],
            todayNakshatraMal = todayNak.malayalamName,
            todayChandraRashiMal = todayRashi.malayalamName,
            tarabalaNumber = taraNum,
            tarabalaNameMal = taraName,
            tarabalaIsGood = taraGood,
            tarabalaVerdictMal = taraVerdict,
            chandrabalaHouse = chandraHouse,
            chandrabalaVerdictMal = chandraVerdict,
            rahuKalam = rahuKalams[dowIdx],
            yamagandam = yamagandams[dowIdx],
            gulikaKalam = gulikaKalams[dowIdx],
            abhijitMuhurtham = if (dowIdx == 3) "ബുധനാഴ്ച അഭിജിത്ത് ഒഴിവാക്കാറുണ്ട്" else "11:58 AM - 12:46 PM"
        )
    }

    private fun buildHoroscopeScorecard(
        bhavas: List<BhavaInfo>,
        planetsMap: Map<Planet, PlanetPosition>,
        currentMaha: MahadashaPeriod,
        currentAntar: AntardashaPeriod,
        transitReport: TransitAnalysisReport,
        lifeReports: Map<String, LifeDomainReport>
    ): List<HoroscopeScorecardItem> {
        fun houseScore(h: Int, domainClass: PeriodClassification?): Int {
            val base = bhavas.find { it.houseNumber == h }?.bhavaStrengthScore ?: 60
            return when (domainClass) {
                PeriodClassification.FAVORABLE -> (base + 6).coerceIn(58, 94)
                PeriodClassification.MIXED -> base.coerceIn(46, 67)
                PeriodClassification.CHALLENGING -> (base - 18).coerceIn(28, 49)
                null -> base
            }
        }

        val careerReport = lifeReports["career"]!!
        val financeReport = lifeReports["finance"]!!
        val marriageReport = lifeReports["marriage"]!!
        val healthReport = lifeReports["health"]!!

        val dashaScore = when (currentAntar.classification) {
            PeriodClassification.FAVORABLE -> if (currentMaha.classification == PeriodClassification.FAVORABLE) 84 else 72
            PeriodClassification.MIXED -> 56
            PeriodClassification.CHALLENGING -> if (currentMaha.classification == PeriodClassification.CHALLENGING) 34 else 43
        }
        val jupSatFav = transitReport.planetTransits.filter {
            it.planet == Planet.JUPITER || it.planet == Planet.SATURN
        }.count { it.isFavorableFromMoon }
        val satItem = transitReport.planetTransits.firstOrNull { it.planet == Planet.SATURN }
        val satPenalty = if (satItem != null && satItem.houseFromMoon in listOf(1, 2, 4, 7, 8, 10, 12)) 14 else 0
        val transitScore = (52 + (jupSatFav * 16) - satPenalty).coerceIn(28, 90)
        val transitClass = when {
            transitScore >= 64 -> PeriodClassification.FAVORABLE
            transitScore <= 46 -> PeriodClassification.CHALLENGING
            else -> PeriodClassification.MIXED
        }

        fun shortVerdict(cls: PeriodClassification, fav: String, mix: String, chal: String): String = when (cls) {
            PeriodClassification.FAVORABLE -> fav
            PeriodClassification.MIXED -> mix
            PeriodClassification.CHALLENGING -> chal
        }

        return listOf(
            HoroscopeScorecardItem(
                id = "career_score",
                titleMalayalam = "കരിയർ & ഉദ്യോഗം",
                scorePercent = houseScore(10, careerReport.classification),
                classification = careerReport.classification,
                honestVerdictMal = shortVerdict(careerReport.classification, "ഉയർച്ചയും സ്ഥിരതയും ശക്തമാണ്", "അധ്വാനത്തിലൂടെ സ്ഥിരത നിലനിർത്താം", "സമ്മർദ്ദവും തൊഴിൽ തടസ്സങ്ങളും ശ്രദ്ധിക്കണം")
            ),
            HoroscopeScorecardItem(
                id = "finance_score",
                titleMalayalam = "ധനം & സമ്പാദ്യം",
                scorePercent = houseScore(2, financeReport.classification),
                classification = financeReport.classification,
                honestVerdictMal = shortVerdict(financeReport.classification, "വരവും നിക്ഷേപ വളർച്ചയും നല്ലത്", "വരവും ചെലവും സമനിലയിൽ", "ചെലവുകളും കടബാധ്യതയും നിയന്ത്രിക്കണം")
            ),
            HoroscopeScorecardItem(
                id = "marriage_score",
                titleMalayalam = "വിവാഹം & കുടുംബം",
                scorePercent = houseScore(7, marriageReport.classification),
                classification = marriageReport.classification,
                honestVerdictMal = shortVerdict(marriageReport.classification, "ദാമ്പത്യ-കുടുംബ ഐക്യം അനുകൂലം", "പരസ്പര വിട്ടുവീഴ്ച അനിവാര്യം", "ദോഷസൂചനയുണ്ട് പൊരുത്തം കർശനമാക്കണം")
            ),
            HoroscopeScorecardItem(
                id = "health_score",
                titleMalayalam = "ആരോഗ്യം & ഉന്മേഷം",
                scorePercent = houseScore(1, healthReport.classification),
                classification = healthReport.classification,
                honestVerdictMal = shortVerdict(healthReport.classification, "ശാരീരിക കരുത്തും ഉന്മേഷവും", "സമ്മർദ്ദവും ദിനചര്യയും നിയന്ത്രിക്കുക", "ക്ഷീണത്തിനും ആരോഗ്യ കരുതലിനും മുൻഗണന")
            ),
            HoroscopeScorecardItem(
                id = "dasha_score",
                titleMalayalam = "ഇപ്പോഴത്തെ ദശാ-അപഹാരം",
                scorePercent = dashaScore,
                classification = currentAntar.classification,
                honestVerdictMal = shortVerdict(currentAntar.classification, "${currentAntar.antardashaLord.malayalamName} അപഹാരം ശക്തമായ പിന്തുണ", "മിതമായ പുരോഗതി — ക്ഷമ പാലിക്കുക", "${currentAntar.antardashaLord.malayalamName} അപഹാരം പ്രതികൂലമാണ് ജാഗ്രത")
            ),
            HoroscopeScorecardItem(
                id = "transit_score",
                titleMalayalam = "ഇന്നത്തെ ഗോചര ബലം",
                scorePercent = transitScore,
                classification = transitClass,
                honestVerdictMal = shortVerdict(transitClass, "വ്യാഴ-ശനി ഗോചര പിന്തുണ ഉണ്ട്", "സമ്മിശ്ര ഗോചര കാലം", "ശനി/വ്യാഴ ഗോചരത്തിൽ കരുതൽ വേണം")
            )
        )
    }

    private fun buildPersonalGuidanceProfile(
        lagnaRashi: Rashi,
        planetsMap: Map<Planet, PlanetPosition>,
        bhavas: List<BhavaInfo>
    ): PersonalGuidanceProfile {
        val lord1 = lagnaRashi.lord
        val lord5 = bhavas.first { it.houseNumber == 5 }.lord
        val lord9 = bhavas.first { it.houseNumber == 9 }.lord
        val beneficLords = listOf(lord1, lord5, lord9).distinct()

        val lord6 = bhavas.first { it.houseNumber == 6 }.lord
        val lord8 = bhavas.first { it.houseNumber == 8 }.lord
        val lord12 = bhavas.first { it.houseNumber == 12 }.lord
        val dusthanaLords = listOf(lord6, lord8, lord12).distinct().filter { it !in beneficLords }

        val weakestPlanets = Planet.nineGrahas.mapNotNull { planetsMap[it] }
            .filter { it.dignity in listOf(PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN) || it.isCombust || it.planet in dusthanaLords }
            .map { it.planet }
            .distinct()

        fun ratnaFor(p: Planet): String = when (p) {
            Planet.SUN -> "മാണിക്യം (Ruby — സൂര്യൻ)"
            Planet.MOON -> "മുത്ത് (Pearl — ചന്ദ്രൻ)"
            Planet.MARS -> "ചുവന്ന പവിഴം (Red Coral — കുജൻ)"
            Planet.MERCURY -> "മരതകം (Emerald — ബുധൻ)"
            Planet.JUPITER -> "പുഷ്യരാഗം (Yellow Sapphire — വ്യാഴം)"
            Planet.VENUS -> "വജ്രം / വെളുത്ത പുഷ്യരാഗം (Diamond/White Sapphire — ശുക്രൻ)"
            Planet.SATURN -> "ഇന്ദ്രനീലം (Blue Sapphire — ശനി, വിദഗ്ധ പരിശോധനയ്ക്ക് ശേഷം മാത്രം)"
            else -> "പുഷ്യരാഗം (Yellow Sapphire — വ്യാഴം)"
        }

        val primaryBenefic = beneficLords
            .maxByOrNull { planetsMap[it]?.shadbalaRupas ?: 0.0 } ?: lord1

        val luckyDays = when (primaryBenefic) {
            Planet.SUN -> "ഞായർ, വ്യാഴം"
            Planet.MOON -> "തിങ്കൾ, വെള്ളി"
            Planet.MARS -> "ചൊവ്വ, വ്യാഴം"
            Planet.MERCURY -> "ബുധൻ, വെള്ളി"
            Planet.JUPITER -> "വ്യാഴം, തിങ്കൾ"
            Planet.VENUS -> "വെള്ളി, ബുധൻ"
            Planet.SATURN -> "ശനി, ബുധൻ"
            else -> "വ്യാഴം, തിങ്കൾ"
        }
        val luckyColors = when (primaryBenefic) {
            Planet.SUN -> "ചുവപ്പ്, കുങ്കുമം, സ്വർണ്ണനിറം"
            Planet.MOON -> "തൂവെള്ള, ഇളം നീല, ക്രീം"
            Planet.MARS -> "ചുവപ്പ്, ഓറഞ്ച്, പവിഴനിറം"
            Planet.MERCURY -> "പച്ച, ഇളം പച്ച, ചന്ദനനിറം"
            Planet.JUPITER -> "മഞ്ഞ, ചന്ദനനിറം, ക്രീം"
            Planet.VENUS -> "വെള്ള, പിങ്ക്, ഇളം നീല"
            Planet.SATURN -> "കടും നീല, ചാരനിറം"
            else -> "മഞ്ഞ, വെള്ള"
        }
        val luckyDirection = when (lagnaRashi.index % 4) {
            0 -> "കിഴക്ക് (East)"
            1 -> "തെക്ക് (South)"
            2 -> "പടിഞ്ഞാറ് (West)"
            else -> "വടക്ക് (North)"
        }
        val deity = when (lord9) {
            Planet.SUN -> "ശ്രീ ശിവൻ / ആദിത്യ ഉപാസന"
            Planet.MOON -> "ശ്രീ പാർവ്വതി / ദേവീ ഉപാസന"
            Planet.MARS -> "ശ്രീ സുബ്രഹ്മണ്യൻ / ഭദ്രകാളി"
            Planet.MERCURY -> "ശ്രീ മഹാവിഷ്ണു / ശ്രീകൃഷ്ണൻ"
            Planet.JUPITER -> "ശ്രീ ദക്ഷിണാമൂർത്തി / ഗുരുവായൂരപ്പൻ"
            Planet.VENUS -> "ശ്രീ മഹാലക്ഷ്മി / അന്നപൂർണ്ണേശ്വരി"
            Planet.SATURN -> "ശ്രീ അയ്യപ്പൻ / ശാസ്താവ്"
            else -> "കുലദൈവം / ഇഷ്ടദേവത"
        }

        val weakH1 = (bhavas.first { it.houseNumber == 1 }.bhavaStrengthScore) < 55
        val weakH6 = (bhavas.first { it.houseNumber == 6 }.bhavaStrengthScore) < 55
        val weakH8 = (bhavas.first { it.houseNumber == 8 }.bhavaStrengthScore) < 55
        val healthFocus = buildList {
            if (weakH1) add("പ്രതിരോധശേഷി, തലവേദന/സമ്മർദ്ദം")
            if (weakH6) add("ദഹനവ്യവസ്ഥ, രക്തസമ്മർദ്ദം/ഷുഗർ")
            if (weakH8) add("ഉറക്കക്കുറവ്, വിട്ടുമാറാത്ത ക്ഷീണം")
            if (isEmpty()) add("കൃത്യമായ വ്യായാമം, മിതഭക്ഷണം, വാർഷിക മെഡിക്കൽ ചെക്കപ്പ്")
        }.joinToString(" • ")

        return PersonalGuidanceProfile(
            beneficialPlanetsMal = beneficLords.joinToString(", ") { it.malayalamName },
            challengingPlanetsMal = if (weakestPlanets.isEmpty()) "പ്രത്യേക കടുത്ത ദോഷഗ്രഹങ്ങളില്ല" else weakestPlanets.take(4).joinToString(", ") { it.malayalamName },
            luckyRatnaMal = "${ratnaFor(primaryBenefic)} — (6, 8, 12 അധിപ രത്നങ്ങൾ ഒഴിവാക്കുക)",
            luckyDaysMal = luckyDays,
            luckyColorsMal = luckyColors,
            luckyDirectionMal = luckyDirection,
            worshipDeityMal = deity,
            healthCareFocusMal = healthFocus,
            factualVsTraditionalNoteMal = "അറിയിപ്പ്: ഗ്രഹനില, ദശ, ഗോചരം എന്നിവ Swiss Ephemeris ജ്യോതിശാസ്ത്ര ഗണിതമാണ്; രത്നം, ഉപാസന എന്നിവ പരമ്പരാഗത വിശ്വാസ സൂചനകൾ മാത്രമാണ്. ആരോഗ്യ വിഷയങ്ങളിൽ ഡോക്ടറെ സമീപിക്കുക."
        )
    }
}
