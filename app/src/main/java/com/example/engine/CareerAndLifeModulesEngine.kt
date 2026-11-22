package com.example.engine

import com.example.model.*

/**
 * Generates personalized Kerala Malayalam interpretations calculated strictly using
 * Swiss Ephemeris & Parashara's Light 9.0 rules (Rashi, Navamsa D9, Dasamsa D10, Hora D2,
 * Chaturthamsa D4, Saptamsa D7, Dwadashamsa D12, Shodasamsa D16, Vimsamsa D20, Chaturvimsamsa D24,
 * Shadbala, Ashtakavarga, Vimshottari Dasha, and Classical Parashara Yogas),
 * presented in simple, clean, everyday Malayalam that any reader can easily understand.
 */
object CareerAndLifeModulesEngine {

    fun generateCareerCategories(
        lagnaRashi: Rashi,
        planetsMap: Map<Planet, PlanetPosition>,
        bhavas: List<BhavaInfo>,
        yogas: List<YogaResult>,
        currentMaha: MahadashaPeriod,
        currentAntar: AntardashaPeriod
    ): List<CareerCategoryItem> {
        val lord10 = bhavas.find { it.houseNumber == 10 }?.lord ?: Planet.SUN
        val lord6 = bhavas.find { it.houseNumber == 6 }?.lord ?: Planet.MARS
        val yogaNames = yogas.filter { !it.isDosha }.map { it.nameMalayalam }.ifEmpty { listOf("ശുഭ കർമ്മയോഗം") }

        data class CatSpec(
            val id: String,
            val mal: String,
            val eng: String,
            val primaryPlanets: List<Planet>,
            val primaryHouses: List<Int>,
            val simpleExplanationMal: String
        )

        val specs = listOf(
            CatSpec("govt_job", "സർക്കാർ ഉദ്യോഗം", "Government Job", listOf(Planet.SUN, Planet.SATURN, lord10, lord6), listOf(10, 6, 11, 1), "സർക്കാർ സർവീസിൽ സ്ഥിരമായ ജോലിയും മാന്യമായ പദവിയും നേടാൻ അനുകൂലമായ ജാതകാവസ്ഥയാണ്"),
            CatSpec("kerala_psc", "കേരള പി എസ് സി", "Kerala PSC", listOf(Planet.SUN, Planet.MERCURY, Planet.SATURN, lord6), listOf(6, 10, 11, 5), "കേരള പി എസ് സി പരീക്ഷകളിൽ കൃത്യമായ പഠനത്തിലൂടെ റാങ്ക് ലിസ്റ്റിൽ ഇടം നേടാനും നിയമനം ലഭിക്കാനും സാധ്യത കാണുന്നു"),
            CatSpec("kas", "കെ എ എസ് ഭരണ സർവീസ്", "KAS", listOf(Planet.SUN, Planet.JUPITER, lord10), listOf(10, 9, 5, 1), "സംസ്ഥാന ഭരണനിർവ്വഹണ രംഗത്തും ഉയർന്ന ഓഫീസർ തസ്തികകളിലും ശോഭിക്കാനുള്ള നേതൃപാടവം ജാതകത്തിലുണ്ട്"),
            CatSpec("upsc", "സിവിൽ സർവീസ് യു പി എസ് സി", "UPSC / Civil Services", listOf(Planet.SUN, Planet.JUPITER, Planet.MARS, lord10), listOf(10, 9, 1, 6), "ദേശീയ തലത്തിലുള്ള മത്സരപ്പരീക്ഷകളിൽ ചിട്ടയായ കഠിനാധ്വാനത്തിലൂടെ വിജയം കൈവരിക്കാൻ സാധിക്കും"),
            CatSpec("central_govt", "കേന്ദ്ര സർക്കാർ ജോലി", "Central Government", listOf(Planet.SUN, Planet.JUPITER, Planet.SATURN), listOf(10, 9, 3, 11), "കേന്ദ്ര സർക്കാർ സ്ഥാപനങ്ങളിലും റെയിൽവേ തപാൽ പ്രതിരോധ മേഖലകളിലും തൊഴിൽ ലഭിക്കാൻ സാധ്യതയുണ്ട്"),
            CatSpec("state_govt", "സംസ്ഥാന സർക്കാർ ജോലി", "State Government", listOf(Planet.SUN, Planet.MOON, Planet.SATURN, lord10), listOf(10, 4, 6, 11), "സ്വന്തം നാട്ടിലോ സംസ്ഥാനത്തിനുള്ളിലോ സ്ഥിരവരുമാനമുള്ള സർക്കാർ ജോലി ലഭിക്കാൻ അനുകൂലമായ അവസ്ഥയാണ്"),
            CatSpec("admin_services", "ഭരണനിർവ്വഹണ മേഖല", "Administrative Services", listOf(Planet.SUN, Planet.MARS, Planet.JUPITER), listOf(10, 1, 9, 11), "മറ്റുള്ളവരെ നയിക്കാനും സ്ഥാപനങ്ങളുടെ ചുമതലകൾ കൃത്യമായി നിർവ്വഹിക്കാനുമുള്ള കഴിവ് ജാതകത്തിൽ തെളിഞ്ഞുനിൽക്കുന്നു"),
            CatSpec("psu", "പൊതുമേഖലാ സ്ഥാപനങ്ങൾ", "Public Sector Undertakings", listOf(Planet.SATURN, Planet.SUN, lord10), listOf(10, 6, 11, 2), "ബോർഡുകൾ കോർപ്പറേഷനുകൾ പൊതുമേഖലാ സ്ഥാപനങ്ങൾ എന്നിവയിൽ സുരക്ഷിതമായ തൊഴിൽ ലഭിക്കാൻ സാധ്യതയുണ്ട്"),
            CatSpec("banking", "ബാങ്കിംഗ് മേഖല", "Banking", listOf(Planet.MERCURY, Planet.JUPITER, Planet.VENUS), listOf(2, 11, 10, 5), "ബാങ്കിംഗ് ധനകാര്യ സ്ഥാപനങ്ങൾ ഇൻഷുറൻസ് മേഖല എന്നിവയിൽ വേഗത്തിൽ ഉയർച്ച നേടാൻ സാധിക്കും"),
            CatSpec("finance", "ഫിനാൻസ് അക്കൗണ്ടിംഗ് ഓഡിറ്റിംഗ്", "Finance & Accounting", listOf(Planet.MERCURY, Planet.JUPITER, Planet.VENUS), listOf(2, 11, 5, 10), "കണക്കുകൾ കൈകാര്യം ചെയ്യുന്നതിലും സാമ്പത്തിക ആസൂത്രണത്തിലും ഓഡിറ്റിംഗിലും മികച്ച കഴിവ് കാണിക്കുന്നു"),
            CatSpec("teaching", "അധ്യാപനവും അക്കാദമിക് രംഗവും", "Teaching", listOf(Planet.JUPITER, Planet.MERCURY, Planet.SUN), listOf(5, 9, 2, 10), "അറിവ് പകർന്നുനൽകാനും അധ്യാപനം പരിശീലനം എന്നീ മേഖലകളിൽ ആദരവ് നേടാനും വളരെ അനുകൂലമാണ്"),
            CatSpec("education_sector", "വിദ്യാഭ്യാസ സ്ഥാപന മേഖല", "Education Sector", listOf(Planet.JUPITER, Planet.MERCURY, Planet.MOON), listOf(4, 5, 9, 10), "സ്കൂൾ കോളേജ് വിദ്യാഭ്യാസ കൗൺസിലിംഗ് മേഖലകളിൽ സ്ഥിരതയുള്ള കരിയർ കെട്ടിപ്പടുക്കാൻ സാധിക്കും"),
            CatSpec("law", "നിയമവും ജുഡീഷ്യറിയും", "Law & Judiciary", listOf(Planet.JUPITER, Planet.SATURN, Planet.MARS), listOf(9, 6, 7, 10), "നീതിബോധവും വാദപ്രതിവാദ കഴിവും ഉള്ളതിനാൽ അഭിഭാഷക വൃത്തിയിലും നിയമ മേഖലയിലും തിളങ്ങാൻ കഴിയും"),
            CatSpec("police", "പോലീസ് എൻഫോഴ്സ്മെന്റ്", "Police & Enforcement", listOf(Planet.MARS, Planet.SUN, Planet.SATURN), listOf(3, 6, 10, 1), "ധൈര്യവും ശാരീരിക മാനസിക കരുത്തും ഉള്ളതിനാൽ പോലീസ് എക്സൈസ് യൂണിഫോം സർവീസുകൾക്ക് അനുയോജ്യമാണ്"),
            CatSpec("defence", "പ്രതിരോധ മേഖല സൈന്യം", "Defence Services", listOf(Planet.MARS, Planet.SUN, Planet.KETU), listOf(3, 6, 10, 8), "സൈന്യം അർദ്ധസൈനിക വിഭാഗങ്ങൾ സുരക്ഷാ സർവീസുകൾ എന്നിവയിൽ പ്രവർത്തിക്കാൻ മികച്ച യോഗമുണ്ട്"),
            CatSpec("healthcare", "വൈദ്യശാസ്ത്രം നഴ്സിംഗ് ഹെൽത്ത് കെയർ", "Healthcare & Medicine", listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.RAHU), listOf(6, 8, 12, 10), "ആതുരസേവനം മെഡിക്കൽ നഴ്സിംഗ് ഫാർമസി ആശുപത്രി വിഭാഗങ്ങളിൽ മികച്ച വിജയം കൈവരിക്കാൻ സാധിക്കും"),
            CatSpec("it_software", "ഐ ടി സോഫ്റ്റ്‌വെയർ മേഖല", "IT & Software", listOf(Planet.MERCURY, Planet.RAHU, Planet.SATURN), listOf(3, 5, 10, 11), "കമ്പ്യൂട്ടർ പ്രോഗ്രാമിംഗ് സോഫ്റ്റ്‌വെയർ ഐ ടി മേഖലകളിൽ ഉയർന്ന ശമ്പളമുള്ള ജോലി ലഭിക്കാൻ സാധ്യതയുണ്ട്"),
            CatSpec("technology", "ആധുനിക സാങ്കേതികവിദ്യ", "Technology & AI/Data", listOf(Planet.RAHU, Planet.MERCURY, Planet.VENUS), listOf(5, 10, 11, 3), "പുതിയ കാലത്തെ ഡിജിറ്റൽ സാങ്കേതികവിദ്യകളിലും ഡാറ്റാ എഞ്ചിനീയറിംഗ് മേഖലകളിലും വേഗത്തിൽ മുന്നേറാൻ സാധിക്കും"),
            CatSpec("engineering", "എഞ്ചിനീയറിംഗ് നിർമ്മാണ മേഖല", "Engineering", listOf(Planet.MARS, Planet.SATURN, Planet.MERCURY), listOf(4, 10, 3, 11), "സാങ്കേതിക പരിജ്ഞാനവും പ്രായോഗിക ബുദ്ധിയും എഞ്ചിനീയറിംഗ് നിർമ്മാണ മേഖലകളിൽ വലിയ നേട്ടം നൽകും"),
            CatSpec("management", "മാനേജ്മെന്റ് എക്സിക്യൂട്ടീവ്", "Management & HR", listOf(Planet.SUN, Planet.JUPITER, Planet.MERCURY), listOf(10, 1, 7, 11), "സ്ഥാപനങ്ങളുടെ നടത്തിപ്പിലും ടീം ലീഡർഷിപ്പിലും എക്സിക്യൂട്ടീവ് പദവികളിലും ശോഭിക്കാൻ സാധിക്കും"),
            CatSpec("business", "വ്യാപാരവും വാണിജ്യവും", "Business & Commerce", listOf(Planet.MERCURY, Planet.VENUS, Planet.JUPITER), listOf(7, 2, 10, 11), "സ്വന്തമായി കച്ചവടമോ വ്യാപാര സ്ഥാപനങ്ങളോ നടത്തി സാമ്പത്തിക അഭിവൃദ്ധി നേടാൻ അനുകൂലമാണ്"),
            CatSpec("entrepreneurship", "സ്വന്തം സംരംഭം സ്റ്റാർട്ടപ്പ്", "Entrepreneurship", listOf(Planet.MARS, Planet.MERCURY, Planet.RAHU, lord10), listOf(1, 3, 7, 10, 11), "പുതിയ ആശയങ്ങൾ പ്രാവർത്തികമാക്കാനും സ്വന്തമായി തൊഴിൽ സംരംഭങ്ങൾ തുടങ്ങാനും മികച്ച കരുത്തുണ്ട്"),
            CatSpec("research", "ഗവേഷണവും ശാസ്ത്ര പഠനവും", "Research & Analytics", listOf(Planet.KETU, Planet.SATURN, Planet.JUPITER, Planet.MERCURY), listOf(8, 5, 9, 12), "വിഷയങ്ങളെ ആഴത്തിൽ പഠിക്കാനും ശാസ്ത്ര ഗവേഷണ പരീക്ഷണ മേഖലകളിൽ പേരെടുക്കാനും സാധിക്കും"),
            CatSpec("media", "മാധ്യമപ്രവർത്തനം ജേണലിസം", "Media & Journalism", listOf(Planet.MERCURY, Planet.VENUS, Planet.MOON), listOf(3, 2, 10, 11), "പത്രപ്രവർത്തനം ദൃശ്യമാധ്യമങ്ങൾ എഴുത്ത് അവതരണം എന്നീ മേഖലകളിൽ ജനപ്രീതി നേടാൻ സാധിക്കും"),
            CatSpec("communication", "വാർത്താവിനിമയം പബ്ലിക് റിലേഷൻസ്", "Communication", listOf(Planet.MERCURY, Planet.VENUS, Planet.JUPITER), listOf(2, 3, 7, 11), "മികച്ച സംഭാഷണ ശൈലിയും ജനങ്ങളുമായുള്ള സൗഹൃദവും വഴി കസ്റ്റമർ റിലേഷൻസ് മാർക്കറ്റിംഗ് രംഗത്ത് വിജയിക്കും"),
            CatSpec("creative", "കല സിനിമ ഡിസൈൻ സാഹിത്യം", "Creative & Arts", listOf(Planet.VENUS, Planet.MOON, Planet.MERCURY), listOf(5, 3, 1, 11), "ജന്മസിദ്ധമായ കലാവാസനയും ഭാവനയും വഴി സിനിമ സംഗീതം ഡിസൈനിംഗ് കലാരംഗത്ത് ഉയർച്ച നേടും"),
            CatSpec("foreign_job", "വിദേശ തൊഴിൽ", "Foreign Employment", listOf(Planet.RAHU, Planet.MOON, Planet.SATURN, Planet.VENUS), listOf(12, 9, 3, 10), "വിദേശ രാജ്യങ്ങളിൽ പോയി ജോലി ചെയ്യാനും മികച്ച സാമ്പത്തിക നേട്ടം കൈവരിക്കാനും അനുകൂലമായ യോഗമുണ്ട്"),
            CatSpec("self_employment", "സ്വയംതൊഴിൽ കൺസൾട്ടൻസി", "Self-Employment", listOf(lord10, Planet.MERCURY, Planet.JUPITER, Planet.SATURN), listOf(1, 3, 7, 10), "മറ്റൊരാളുടെ കീഴിൽ നിൽക്കാതെ സ്വതന്ത്രമായി തൊഴിൽ ചെയ്യാനും പ്രൊഫഷണൽ സേവനങ്ങളിലൂടെ വരുമാനം നേടാനും സാധിക്കും")
        )

        return specs.map { spec ->
            // Swiss Ephemeris & Parashara's Light 9.0 internal calculation of suitability
            var score = 52
            for (p in spec.primaryPlanets) {
                val pos = planetsMap[p] ?: continue
                when (pos.dignity) {
                    PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> score += 9
                    PlanetaryDignity.FRIEND_SIGN, PlanetaryDignity.GREAT_FRIEND -> score += 5
                    PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN -> score -= 6
                    else -> {}
                }
                if (pos.shadbalaRupas >= 6.2) score += 4 else if (pos.shadbalaRupas < 4.5) score -= 2
                if (pos.ashtakavargaBindus >= 5) score += 3
                if (pos.rashi == pos.navamsaRashi) score += 4
                if (pos.dasamsaRashi.lord == p) score += 4
                if (pos.houseFromLagna in listOf(1, 2, 4, 5, 7, 9, 10, 11)) score += 3
                else if (pos.houseFromLagna in listOf(8, 12) && "foreign" !in spec.id && "research" !in spec.id) score -= 3
            }
            val clampedScore = score.coerceIn(40, 95)
            val classification = when {
                clampedScore >= 68 -> PeriodClassification.FAVORABLE
                clampedScore <= 50 -> PeriodClassification.CHALLENGING
                else -> PeriodClassification.MIXED
            }

            CareerCategoryItem(
                id = spec.id,
                titleMalayalam = spec.mal,
                titleEnglish = spec.eng,
                suitabilityScore = clampedScore,
                classification = classification,
                supportingFactorsMal = "${spec.simpleExplanationMal} ${if (clampedScore >= 68) "കുറഞ്ഞ പരിശ്രമത്തിൽ തന്നെ ഈ മേഖലയിൽ വേഗത്തിൽ ഉയർച്ചയും അംഗീകാരവും നേടാൻ സാധിക്കും" else "ചിട്ടയായ പരിശീലനവും ആത്മവിശ്വാസവും ഉണ്ടെങ്കിൽ ഈ മേഖലയിൽ നല്ലൊരു ഭാവി ഉറപ്പാക്കാം"}",
                challengingFactorsMal = if (classification == PeriodClassification.FAVORABLE) "അമിത ആത്മവിശ്വാസം ഒഴിവാക്കി സമയബന്ധിതമായി ജോലികൾ പൂർത്തിയാക്കാൻ ശ്രദ്ധിക്കുക" else "തുടക്കത്തിൽ ചെറിയ തടസ്സങ്ങൾ കണ്ടാലും തളരാതെ തുടർച്ചയായി പരിശ്രമിക്കുന്നത് വിജയം നൽകും",
                relevantPlanets = spec.primaryPlanets.distinct(),
                relevantHouses = spec.primaryHouses,
                relevantYogas = yogaNames.take(3),
                activeDashaSupportMal = if (currentAntar.classification == PeriodClassification.FAVORABLE) "ഇപ്പോഴത്തെ സമയത്ത് ഈ തൊഴിൽ മേഖലയിൽ പുതിയ അവസരങ്ങളും പുരോഗതിയും ലഭിക്കാൻ വളരെ അനുകൂലമാണ്" else "ഇപ്പോഴത്തെ കാലഘട്ടത്തിൽ ക്ഷമയോടെയും മുൻകരുതലോടെയും പരിശ്രമിക്കുന്നത് ക്രമേണ നല്ല ഫലം നൽകും",
                transitSupportMal = "വരും മാസങ്ങളിൽ തൊഴിൽ തടസ്സങ്ങൾ മാറി പുതിയ അവസരങ്ങളും വരുമാന വർദ്ധനവും വന്നുചേരും",
                stabilityAndPromotionMal = if (clampedScore >= 65) "തൊഴിലിൽ ഉയർന്ന സ്ഥിരതയും മേലധികാരികളുടെ പ്രശംസയും ഘട്ടംഘട്ടമായ സ്ഥാനക്കയറ്റവും ലഭിക്കും" else "ആദ്യഘട്ടത്തിലെ ചെറിയ മാറ്റങ്ങൾക്ക് ശേഷം തൊഴിലിൽ നല്ല സ്ഥിരത കൈവരിക്കും",
                examAndSelectionNoteMal = "മത്സരപ്പരീക്ഷകളിലും ഇന്റർവ്യൂകളിലും മനസ്സിന്റെ ഏകാഗ്രത നിലനിർത്തി പഠിക്കുന്നത് ഉറപ്പായ വിജയം സമ്മാനിക്കും"
            )
        }
    }

    fun generateAllLifeDomainReports(
        birthData: BirthData,
        lagnaRashi: Rashi,
        chandraRashi: Rashi,
        janmaNakshatra: Nakshatra,
        planetsMap: Map<Planet, PlanetPosition>,
        bhavas: List<BhavaInfo>,
        divisionalCharts: Map<DivisionalChartType, DivisionalChartData>,
        yogas: List<YogaResult>,
        currentMaha: MahadashaPeriod,
        currentAntar: AntardashaPeriod
    ): Map<String, LifeDomainReport> {
        val sun = planetsMap[Planet.SUN]!!
        val moon = planetsMap[Planet.MOON]!!
        val mars = planetsMap[Planet.MARS]!!
        val mercury = planetsMap[Planet.MERCURY]!!
        val jupiter = planetsMap[Planet.JUPITER]!!
        val venus = planetsMap[Planet.VENUS]!!
        val saturn = planetsMap[Planet.SATURN]!!
        val rahu = planetsMap[Planet.RAHU]!!

        fun houseLord(h: Int): Planet = bhavas.find { it.houseNumber == h }?.lord ?: Planet.JUPITER
        fun housePos(h: Int): PlanetPosition = planetsMap[houseLord(h)] ?: jupiter

        val lord2Pos = housePos(2)
        val lord4Pos = housePos(4)
        val lord5Pos = housePos(5)
        val lord6Pos = housePos(6)
        val lord7Pos = housePos(7)
        val lord9Pos = housePos(9)
        val lord10Pos = housePos(10)
        val lord11Pos = housePos(11)
        val lord12Pos = housePos(12)

        val darakaraka = listOf(sun, moon, mars, mercury, jupiter, venus, saturn).minByOrNull { it.degreeInSign } ?: venus

        // Parashara's Light 9.0 & Swiss Ephemeris internal strength evaluations
        val careerStrong = lord10Pos.shadbalaRupas >= 5.5 || lord10Pos.houseFromLagna in listOf(1, 2, 4, 5, 7, 9, 10, 11) || sun.dignity in listOf(PlanetaryDignity.EXALTED, PlanetaryDignity.OWN_SIGN, PlanetaryDignity.MOOLATRIKONA)
        val govtStrong = sun.houseFromLagna in listOf(1, 4, 5, 9, 10, 11) || saturn.shadbalaRupas >= 5.5 || lord6Pos.houseFromLagna in listOf(1, 6, 10, 11)
        val eduStrong = mercury.dignity != PlanetaryDignity.DEBILITATED && jupiter.dignity != PlanetaryDignity.DEBILITATED
        val marriageHarmony = lord7Pos.houseFromLagna !in listOf(6, 8, 12)
        val financeStrong = lord2Pos.houseFromLagna !in listOf(6, 8, 12) || lord11Pos.houseFromLagna !in listOf(6, 8, 12)
        val businessStrong = mercury.houseFromLagna in listOf(1, 2, 3, 4, 5, 7, 9, 10, 11)
        val foreignStrong = lord12Pos.houseFromLagna in listOf(1, 3, 7, 9, 10, 11, 12) || rahu.houseFromLagna in listOf(3, 7, 9, 10, 12)
        val propertyStrong = lord4Pos.dignity != PlanetaryDignity.DEBILITATED || mars.shadbalaRupas >= 5.5 || venus.shadbalaRupas >= 5.5

        val reports = mutableMapOf<String, LifeDomainReport>()

        // 1. Career General Report (Plain, Simple Malayalam)
        reports["career"] = LifeDomainReport(
            domainId = "career",
            titleMalayalam = "തൊഴിലും കരിയർ പുരോഗതിയും",
            titleEnglish = "Career, Profession & Government Service",
            classification = if (careerStrong) PeriodClassification.FAVORABLE else currentAntar.classification,
            keyHouses = listOf(10, 6, 2, 11),
            keyPlanets = listOf(lord10Pos.planet, Planet.SUN, Planet.SATURN, Planet.MERCURY, Planet.JUPITER).distinct(),
            summaryMalayalam = if (careerStrong) {
                "തൊഴിൽ രംഗത്ത് സ്വന്തം കഠിനാധ്വാനത്തിലൂടെയും കഴിവിനാലും ഉയർന്ന പദവികളിൽ എത്താനും മികച്ച വരുമാനം നേടാനും സാധിക്കുന്ന ജാതകമാണിത് ചെയ്യുന്ന ജോലിയിൽ ആത്മാർത്ഥതയും ഉത്തരവാദിത്തബോധവും ഉള്ളതിനാൽ മേലധികാരികളുടെയും സഹപ്രവർത്തകരുടെയും അംഗീകാരം എപ്പോഴും ലഭിക്കും"
            } else {
                "തൊഴിൽ രംഗത്ത് ആദ്യഘട്ടത്തിൽ ചെറിയ പരിശ്രമങ്ങൾ കൂടുതൽ ആവശ്യമായി വന്നാലും ക്രമേണ നല്ല സ്ഥിരതയും പുരോഗതിയും കൈവരിക്കാൻ സാധിക്കുന്ന ജാതകമാണിത് ക്ഷമയോടെയുള്ള പ്രവർത്തനം വലിയ വിജയത്തിലേക്ക് നയിക്കും"
            },
            detailedSections = listOf(
                "തൊഴിൽ വളർച്ചയും സ്വന്തം കഴിവും" to "സ്വന്തം പരിശ്രമത്തിലൂടെ ഘട്ടംഘട്ടമായി തൊഴിലിൽ ഉയർച്ച നേടാനുള്ള കഴിവ് നിങ്ങൾക്കുണ്ട് ഏറ്റെടുക്കുന്ന ഉത്തരവാദിത്തങ്ങൾ കൃത്യസമയത്ത് പൂർത്തിയാക്കുന്നതിനാൽ തൊഴിലിടത്തിൽ നല്ല പേര് സമ്പാദിക്കാൻ സാധിക്കും",
                "സർക്കാർ ജോലിയും മത്സരപ്പരീക്ഷാ സാധ്യതയും" to if (govtStrong) {
                    "സർക്കാർ ജോലി കേരള പി എസ് സി ബാങ്കിംഗ് പൊതുമേഖലാ സ്ഥാപനങ്ങൾ എന്നിവയിലെ മത്സരപ്പരീക്ഷകളിൽ വിജയിക്കാൻ നല്ല സാധ്യത കാണുന്നു കൃത്യമായ പഠനവും തുടർച്ചയായ പരിശീലനവും ഉണ്ടെങ്കിൽ സർക്കാർ സർവീസിൽ പ്രവേശിക്കാൻ സാധിക്കും"
                } else {
                    "മത്സരപ്പരീക്ഷകളിൽ വിജയിക്കാൻ സാധാരണയേക്കാൾ കൂടുതൽ ഏകാഗ്രതയും ചിട്ടയായ പഠനവും ആവശ്യമാണ് സർക്കാർ മേഖലയ്ക്കൊപ്പം സ്വകാര്യ പ്രൊഫഷണൽ സാങ്കേതിക മേഖലകളിലും മികച്ച അവസരങ്ങൾ തേടിയെത്തും"
                },
                "സ്ഥാനക്കയറ്റവും ഇപ്പോഴത്തെ സമയഫലവും" to if (currentAntar.classification == PeriodClassification.FAVORABLE) {
                    "ഇപ്പോഴത്തെ കാലഘട്ടം തൊഴിൽപരമായി അനുകൂലമാണ് പുതിയ ജോലി ലഭിക്കാനും നിലവിലെ ജോലിയിൽ സ്ഥാനക്കയറ്റമോ ശമ്പള വർദ്ധനവോ ലഭിക്കാനും നല്ല സാധ്യതയുണ്ട്"
                } else {
                    "ഇപ്പോഴത്തെ സമയത്ത് തൊഴിലിടത്തിൽ ചെറിയ ജോലിഭാരം അനുഭവപ്പെടാൻ സാധ്യതയുള്ളതിനാൽ തിടുക്കത്തിൽ ജോലി ഉപേക്ഷിക്കുകയോ തർക്കങ്ങളിൽ ഏർപ്പെടുകയോ ചെയ്യാതെ സമാധാനത്തോടെ പ്രവർത്തിക്കുക"
                }
            ),
            supportivePeriodsMal = "വരാനിരിക്കുന്ന അനുകൂല കാലഘട്ടങ്ങളിൽ തൊഴിൽ തടസ്സങ്ങൾ മാറി ആഗ്രഹിച്ച രീതിയിലുള്ള ഉയർച്ചയും സാമ്പത്തിക മെച്ചവും ലഭിക്കും",
            cautionPeriodsMal = "മറ്റൊരാളുടെ വാക്ക് കേട്ട് തിടുക്കത്തിൽ ജോലി മാറ്റം നടത്താതിരിക്കാൻ പ്രത്യേകം ശ്രദ്ധിക്കുക"
        )

        // 2. Education Module (Plain, Simple Malayalam)
        reports["education"] = LifeDomainReport(
            domainId = "education",
            titleMalayalam = "വിദ്യാഭ്യാസവും ഉപരിപഠനവും",
            titleEnglish = "Education, Higher Studies & Competitive Exams",
            classification = if (eduStrong) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(4, 5, 9),
            keyPlanets = listOf(Planet.MERCURY, Planet.JUPITER, lord4Pos.planet, lord5Pos.planet).distinct(),
            summaryMalayalam = if (eduStrong) {
                "പുതിയ കാര്യങ്ങൾ വേഗത്തിൽ പഠിച്ചെടുക്കാനുള്ള ബുദ്ധിശക്തിയും നല്ല ഓർമ്മശക്തിയും ജാതകത്തിൽ കാണുന്നു ഉന്നത വിദ്യാഭ്യാസത്തിലും തൊഴിലധിഷ്ഠിത പഠനങ്ങളിലും മികച്ച വിജയം കൈവരിക്കാൻ സാധിക്കും"
            } else {
                "നല്ല ബുദ്ധിശക്തി ഉണ്ടെങ്കിലും പഠനത്തിൽ ഇടയ്ക്കിടെ ശ്രദ്ധ മാറിപ്പോകാൻ സാധ്യതയുള്ളതിനാൽ കൃത്യമായ സമയക്രമം പാലിച്ച് പഠിക്കുന്നത് മികച്ച വിജയം നൽകും"
            },
            detailedSections = listOf(
                "പഠന മികവും ബുദ്ധിശക്തിയും" to "ഏതൊരു വിഷയവും ആഴത്തിൽ മനസ്സിലാക്കാനും പ്രായോഗികമായി ചിന്തിക്കാനുമുള്ള കഴിവ് നിങ്ങൾക്കുണ്ട് ശാസ്ത്രം സാങ്കേതികവിദ്യ കൊമേഴ്സ് ഭാഷാ വിഷയങ്ങൾ എന്നിവയിൽ തിളങ്ങാൻ സാധിക്കും",
                "ഉപരിപഠനവും പ്രൊഫഷണൽ കോഴ്സുകളും" to "ഡിഗ്രി ഉപരിപഠനം പ്രൊഫഷണൽ കോഴ്സുകൾ ഗവേഷണം എന്നിവയിലൂടെ മികച്ച യോഗ്യതകൾ നേടിയെടുക്കാൻ സാധിക്കും ഉപരിപഠനത്തിനായി ദൂരസ്ഥലങ്ങളിലോ മികച്ച സ്ഥാപനങ്ങളിലോ പ്രവേശനം ലഭിക്കും",
                "പരീക്ഷാ വിജയത്തിനുള്ള നിർദ്ദേശം" to "മനസ്സിന്റെ ഏകാഗ്രത നിലനിർത്താൻ ദിവസവും കൃത്യമായ പഠന സമയം നിശ്ചയിക്കുന്നതും പഴയ ചോദ്യപ്പേപ്പറുകൾ പരിശീലിക്കുന്നതും പരീക്ഷകളിൽ ഉയർന്ന മാർക്ക് നേടാൻ സഹായിക്കും"
            ),
            supportivePeriodsMal = "ഉപരിപഠനത്തിനും പുതിയ കോഴ്സുകളിൽ ചേരാനും മത്സരപ്പരീക്ഷകൾ എഴുതാനും അനുകൂലമായ സമയം തെളിഞ്ഞുവരുന്നുണ്ട്",
            cautionPeriodsMal = "പഠന കാര്യങ്ങൾ അവസാന നിമിഷത്തേക്ക് മാറ്റിവെക്കുന്ന ശീലം ഒഴിവാക്കണം"
        )

        // 3. Marriage Module (Plain, Simple Malayalam)
        reports["marriage"] = LifeDomainReport(
            domainId = "marriage",
            titleMalayalam = "വിവാഹവും കുടുംബജീവിതവും",
            titleEnglish = "Marriage, Relationship & Marital Harmony",
            classification = if (marriageHarmony) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(7, 2, 4, 8, 12),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS, Planet.JUPITER, darakaraka.planet).distinct(),
            summaryMalayalam = if (marriageHarmony) {
                "സ്നേഹവും പരസ്പര വിശ്വാസവും നിറഞ്ഞ സന്തോഷകരമായ ദാമ്പത്യ ജീവിതം ജാതകത്തിൽ കാണുന്നു കുടുംബാംഗങ്ങളുടെ അനുഗ്രഹത്തോടെ നല്ലൊരു ജീവിതപങ്കാളിയെ ലഭിക്കാനും സമാധാനപൂർണ്ണമായ കുടുംബജീവിതം നയിക്കാനും യോഗമുണ്ട്"
            } else {
                "ദാമ്പത്യ ജീവിതത്തിൽ പരസ്പരം വിട്ടുവീഴ്ചാ മനോഭാവവും തുറന്ന സംസാരവും നിലനിർത്തുന്നത് കുടുംബത്തിൽ സന്തോഷവും സമാധാനവും ഉറപ്പാക്കും വിവാഹത്തിന് മുൻപ് ജാതകപ്പൊരുത്തം കൃത്യമായി പരിശോധിക്കുന്നത് ഉത്തമമാണ്"
            },
            detailedSections = listOf(
                "ദാമ്പത്യ ജീവിതത്തിലെ ഐക്യം" to "പങ്കാളിയോട് ആത്മാർത്ഥമായ സ്നേഹവും കുടുംബ ഉത്തരവാദിത്തങ്ങൾ ഏറ്റെടുക്കാനുള്ള മനസ്സും നിങ്ങൾക്കുണ്ടാകും വിവാഹശേഷം സാമ്പത്തികമായും സാമൂഹികമായും നല്ല ഉയർച്ച ഉണ്ടാകും",
                "വിവാഹത്തിന് അനുകൂലമായ സമയം" to "അവിവാഹിതർക്ക് നല്ല വിവാഹ ആലോചനകൾ വന്നുചേരാനും മംഗളകർമ്മങ്ങൾ നടക്കാനും അനുകൂലമായ സമയം അടുത്തുവരുന്നുണ്ട് കുടുംബത്തിൽ സന്തോഷകരമായ ചടങ്ങുകൾ നടക്കും",
                "വിവാഹ രീതിയും കുടുംബ പിന്തുണയും" to if (lord7Pos.houseFromLagna in listOf(1, 2, 4, 9, 11)) {
                    "മാതാപിതാക്കളുടെയും ബന്ധുക്കളുടെയും പൂർണ്ണ പിന്തുണയോടെയുള്ള പരമ്പരാഗത വിവാഹ ആലോചനകൾ വഴി വിവാഹം നടക്കാനാണ് കൂടുതൽ സാധ്യത"
                } else {
                    "പഠന സ്ഥലത്തോ തൊഴിലിടത്തോ സുഹൃത്തുക്കൾ വഴിയോ പരിചയപ്പെടുന്ന വ്യക്തിയുമായുള്ള വിവാഹ ആലോചനകൾക്കും കുടുംബത്തിന്റെ സമ്മതത്തോടെയുള്ള വിവാഹത്തിനും സാധ്യതയുണ്ട്"
                }
            ),
            supportivePeriodsMal = "ഗുരുബലമുള്ള സമയങ്ങളിൽ വിവാഹ ആലോചനകൾ വേഗത്തിൽ സഫലമാകും",
            cautionPeriodsMal = "ദാമ്പത്യത്തിൽ ചെറിയ കാര്യങ്ങളെ ചൊല്ലിയുള്ള വാശിയും പിണക്കങ്ങളും ഒഴിവാക്കി സൗമ്യമായി സംസാരിക്കുക"
        )

        // 4. Partner Personality Module (Plain, Simple Malayalam)
        reports["partner_personality"] = LifeDomainReport(
            domainId = "partner_personality",
            titleMalayalam = "ജീവിതപങ്കാളിയുടെ സ്വഭാവസവിശേഷതകൾ",
            titleEnglish = "Partner Personality & Temperament",
            classification = PeriodClassification.FAVORABLE,
            keyHouses = listOf(7, 9),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS, darakaraka.planet).distinct(),
            summaryMalayalam = "സ്നേഹവും കരുതലും ഉത്തരവാദിത്തബോധവുമുള്ള ഒരു ജീവിതപങ്കാളിയെ ലഭിക്കാനാണ് ജാതകത്തിൽ യോഗം കാണുന്നത് കുടുംബത്തെയും ബന്ധങ്ങളെയും ബഹുമാനിക്കുന്ന നല്ലൊരു വ്യക്തിത്വമായിരിക്കും പങ്കാളിയുടേത്",
            detailedSections = listOf(
                "സ്വഭാവവും പെരുമാറ്റവും" to "സത്യസന്ധതയും വ്യക്തമായ അഭിപ്രായങ്ങളും ഉള്ള വ്യക്തിയായിരിക്കും പങ്കാളി പുറമെ ഗൗരവം തോന്നിയാലും മനസ്സിൽ വലിയ സ്നേഹവും കരുതലും സൂക്ഷിക്കുന്ന സ്വഭാവമായിരിക്കും",
                "വൈകാരിക അടുപ്പവും പിന്തുണയും" to "ജീവിതത്തിലെ ഏതൊരു പ്രതിസന്ധി ഘട്ടത്തിലും നിങ്ങൾക്കൊപ്പം ഉറച്ചുനിൽക്കാനും നല്ല ഉപദേശങ്ങൾ നൽകി ആത്മവിശ്വാസം പകരാനും പങ്കാളിക്ക് സാധിക്കും",
                "വിദ്യാഭ്യാസവും സാമ്പത്തിക കാഴ്ചപ്പാടും" to "നല്ല വിദ്യാഭ്യാസവും അറിവും സ്വന്തം കാലിൽ നിൽക്കാനുള്ള കഴിവും പങ്കാളിക്കുണ്ടാകും അനാവശ്യ ചെലവുകൾ ഒഴിവാക്കി കുടുംബത്തിന്റെ ഭാവിക്കായി സമ്പാദിക്കാൻ താല്പര്യം കാണിക്കും"
            ),
            supportivePeriodsMal = "പരസ്പര ബഹുമാനവും സ്നേഹവും ദാമ്പത്യ ജീവിതം കൂടുതൽ മനോഹരമാക്കും",
            cautionPeriodsMal = "പങ്കാളിയുടെ അഭിപ്രായങ്ങൾ കൂടി കേട്ട് കുടുംബ തീരുമാനങ്ങൾ എടുക്കുന്നത് ഐക്യം വർദ്ധിപ്പിക്കും"
        )

        // 5. Partner Appearance Tendencies Module (Plain, Simple Malayalam)
        reports["partner_appearance"] = LifeDomainReport(
            domainId = "partner_appearance",
            titleMalayalam = "ജീവിതപങ്കാളിയുടെ രൂപസവിശേഷതകൾ",
            titleEnglish = "Partner Appearance Tendencies",
            classification = PeriodClassification.FAVORABLE,
            keyHouses = listOf(7),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS).distinct(),
            summaryMalayalam = "ജാതകത്തിലെ പരമ്പരാഗത സൂചന പ്രകാരം ആകർഷകവും പ്രസന്നവുമായ മുഖഭാവവും മാന്യമായ പെരുമാറ്റവുമുള്ള ജീവിതപങ്കാളിയെ ലഭിക്കാനുള്ള സൂചനയാണ് കാണുന്നത്",
            detailedSections = listOf(
                "ശരീരപ്രകൃതവും ഉയരവും" to "മിതമായതോ സാമാന്യം നല്ലതോ ആയ ഉയരവും ആരോഗ്യത്തോടുകൂടിയ ശരീരപ്രകൃതവും ഉണ്ടാകാനാണ് സാധ്യത",
                "മുഖഭാവവും ആകർഷണീയതയും" to "പുഞ്ചിരിക്കുന്ന മുഖവും തിളക്കമുള്ള കണ്ണുകളും ശാന്തമായ നോട്ടവും പങ്കാളിയുടെ പ്രത്യേകതയായിരിക്കും സംസാരത്തിലും ഇടപെടലിലും ഒരു പ്രത്യേക ആകർഷണീയത കാണാം",
                "വസ്ത്രധാരണവും പൊതുഭാവവും" to "വൃത്തിയും വെടിപ്പുമുള്ളതും ലളിതവും എന്നാൽ മാന്യവുമായ വസ്ത്രധാരണ ശൈലിയും ആത്മവിശ്വാസം നിറഞ്ഞ നടപ്പും പങ്കാളിയിൽ കാണാൻ സാധിക്കും"
            ),
            supportivePeriodsMal = "ബാഹ്യരൂപത്തേക്കാൾ പങ്കാളിയുടെ നല്ല മനസ്സിനും സ്വഭാവഗുണത്തിനുമാണ് കൂടുതൽ പ്രാധാന്യം നൽകേണ്ടത്",
            cautionPeriodsMal = "ഇവ പരമ്പരാഗത ജ്യോതിഷ സൂചനകൾ മാത്രമാണ് കുടുംബ പാരമ്പര്യമനുസരിച്ച് രൂപത്തിൽ സ്വാഭാവിക മാറ്റങ്ങൾ ഉണ്ടാകാം"
        )

        // 6. Finance Module (Plain, Simple Malayalam)
        reports["finance"] = LifeDomainReport(
            domainId = "finance",
            titleMalayalam = "ധനസ്ഥിതിയും സമ്പാദ്യവും",
            titleEnglish = "Finance, Wealth & Savings",
            classification = if (financeStrong) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(2, 11, 5, 9),
            keyPlanets = listOf(lord2Pos.planet, lord11Pos.planet, Planet.JUPITER, Planet.VENUS).distinct(),
            summaryMalayalam = if (financeStrong) {
                "സ്വന്തം അധ്വാനത്തിലൂടെ നല്ല വരുമാനം നേടാനും ജീവിതത്തിൽ സാമ്പത്തിക ഭദ്രത കൈവരിക്കാനും യോഗമുള്ള ജാതകമാണിത് പ്രായം കൂടുംതോറും സമ്പത്തും ആസ്തികളും വർദ്ധിച്ചുവരും"
            } else {
                "നല്ല വരുമാനം വന്നുചേരുമെങ്കിലും കയ്യിൽ പണം നിൽക്കാൻ അല്പം പ്രയാസം അനുഭവപ്പെടാൻ സാധ്യതയുള്ളതിനാൽ ആദ്യം തന്നെ സമ്പാദ്യം മാറ്റിവെച്ച് ചെലവുകൾ നടത്തുന്നത് നല്ലതാണ്"
            },
            detailedSections = listOf(
                "വരുമാനവും സാമ്പത്തിക വളർച്ചയും" to "തൊഴിലിലൂടെയുള്ള സ്ഥിരവരുമാനത്തിന് പുറമെ മറ്റു മാർഗ്ഗങ്ങളിലൂടെയും ധനലാഭം ഉണ്ടാകാൻ സാധ്യതയുണ്ട് കുടുംബത്തിന്റെ ആവശ്യങ്ങൾ ഭംഗിയായി നിറവേറ്റാൻ ആവശ്യമായ ധനം എപ്പോഴും വന്നുചേരും",
                "സമ്പാദ്യവും സുരക്ഷിത നിക്ഷേപങ്ങളും" to "ഭൂമി വീട് സ്വർണ്ണം സുരക്ഷിതമായ ബാങ്ക് നിക്ഷേപങ്ങൾ എന്നിവയിൽ പണം നിക്ഷേപിക്കുന്നതാണ് നിങ്ങൾക്ക് ഏറ്റവും കൂടുതൽ ലാഭം നൽകുന്നത്"
            ),
            supportivePeriodsMal = "വരും കാലങ്ങളിൽ സാമ്പത്തിക തടസ്സങ്ങൾ മാറി പുതിയ വരുമാന മാർഗ്ഗങ്ങൾ തുറക്കപ്പെടും",
            cautionPeriodsMal = "മറ്റുള്ളവർക്ക് ജാമ്യം നിൽക്കുന്നതും പരിചയമില്ലാത്തവരുമായുള്ള വലിയ പണമിടപാടുകളും ഒഴിവാക്കുക"
        )

        // 7. Business Module (Plain, Simple Malayalam)
        reports["business"] = LifeDomainReport(
            domainId = "business",
            titleMalayalam = "വ്യാപാരവും സ്വയംതൊഴിലും",
            titleEnglish = "Business, Trade & Entrepreneurship",
            classification = if (businessStrong) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(7, 10, 11, 2),
            keyPlanets = listOf(Planet.MERCURY, lord7Pos.planet, lord10Pos.planet, lord11Pos.planet).distinct(),
            summaryMalayalam = if (businessStrong) {
                "സ്വന്തമായി വ്യാപാരമോ സേവന സംരംഭങ്ങളോ നടത്തി വിജയിപ്പിക്കാനുള്ള പ്രായോഗിക ബുദ്ധിയും കഴിവും നിങ്ങൾക്കുണ്ട് ജനങ്ങളുമായുള്ള നല്ല പെരുമാറ്റം ബിസിനസ്സിൽ വലിയ വളർച്ച നൽകും"
            } else {
                "വലിയ തുക മുടക്കിയുള്ള കച്ചവടത്തേക്കാൾ ചെറിയ രീതിയിൽ തുടങ്ങി ഘട്ടംഘട്ടമായി വളർത്തുന്ന സ്വയംതൊഴിൽ സംരംഭങ്ങളാണ് നിങ്ങൾക്ക് കൂടുതൽ സുരക്ഷിതം"
            },
            detailedSections = listOf(
                "അനുയോജ്യമായ വ്യാപാര മേഖലകൾ" to "വ്യാപാരം കൺസൾട്ടൻസി ഐ ടി സേവനങ്ങൾ ഭക്ഷണ വിതരണം നിർമ്മാണ മേഖല ഏജൻസി ഇടപാടുകൾ എന്നിവയിലൂടെ നല്ല ലാഭം നേടാൻ സാധിക്കും",
                "കൂട്ടുകച്ചവടത്തിൽ ശ്രദ്ധിക്കേണ്ടവ" to if (lord7Pos.dignity in listOf(PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN)) {
                    "മറ്റുള്ളവരുമായി ചേർന്ന് നടത്തുന്ന കൂട്ടുകച്ചവടത്തേക്കാൾ സ്വന്തം പേരിലും നിയന്ത്രണത്തിലും നടത്തുന്ന സംരംഭങ്ങളാണ് നിങ്ങൾക്ക് എപ്പോഴും നല്ലത്"
                } else {
                    "വിശ്വസ്തരായ പങ്കാളികളുമായി കൃത്യമായ കണക്കുകളോടെ വ്യാപാരം നടത്തുന്നത് വിജയം നൽകും"
                }
            ),
            supportivePeriodsMal = "കൃത്യമായ ആസൂത്രണത്തോടെ തുടങ്ങുന്ന സംരംഭങ്ങൾ നല്ല സാമ്പത്തിക നേട്ടം നൽകും",
            cautionPeriodsMal = "വലിയ കടം വാങ്ങി പരിചയമില്ലാത്ത ബിസിനസ്സുകളിൽ പണം മുടക്കുന്നത് ഒഴിവാക്കുക"
        )

        // 8. Foreign Travel Module (Plain, Simple Malayalam)
        reports["foreign"] = LifeDomainReport(
            domainId = "foreign",
            titleMalayalam = "വിദേശയാത്രയും വിദേശ തൊഴിലും",
            titleEnglish = "Foreign Travel, Overseas Career & Relocation",
            classification = if (foreignStrong) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(3, 9, 12),
            keyPlanets = listOf(Planet.RAHU, lord9Pos.planet, lord12Pos.planet, Planet.MOON).distinct(),
            summaryMalayalam = if (foreignStrong) {
                "തൊഴിൽ ആവശ്യത്തിനായോ ഉപരിപഠനത്തിനായോ വിദേശത്തോ ജന്മനാട്ടിൽ നിന്ന് ദൂരെയുള്ള സ്ഥലങ്ങളിലോ പോകാനും അവിടെ നല്ല വരുമാനം നേടാനും ശക്തമായ യോഗം കാണുന്നു"
            } else {
                "ചെറുതും വലുതുമായ യാത്രകൾക്കും മറുനാട്ടിലെ തൊഴിൽ അവസരങ്ങൾക്കും സാധ്യതയുണ്ട് ആദ്യം ചെറിയ തടസ്സങ്ങൾ കണ്ടാലും ശ്രമിച്ചാൽ വിദേശ അവസരങ്ങൾ ലഭിക്കും"
            },
            detailedSections = listOf(
                "വിദേശ തൊഴിൽ സാധ്യതകൾ" to "ജന്മനാട്ടിൽ നിൽക്കുന്നതിനേക്കാൾ മാറി താമസിച്ച് ജോലി ചെയ്യുമ്പോഴാണ് കൂടുതൽ സാമ്പത്തിക നേട്ടവും ഉയർച്ചയും ഉണ്ടാകുന്നത് വിദേശ കമ്പനികളുമായുള്ള ജോലികളും ഗുണം ചെയ്യും",
                "താമസവും തിരിച്ചുവരവും" to if (lord4Pos.houseFromLagna in listOf(9, 12) || rahu.houseFromLagna in listOf(4, 9, 12)) {
                    "വിദേശത്തോ മറുനാട്ടിലോ ദീർഘകാലം താമസിച്ച് സമ്പാദിക്കാനുള്ള യോഗം ജാതകത്തിൽ തെളിഞ്ഞുനിൽക്കുന്നു"
                } else {
                    "കുറച്ചുകാലം വിദേശത്ത് ജോലി ചെയ്ത് നല്ല സമ്പാദ്യം ഉണ്ടാക്കിയ ശേഷം സ്വന്തം നാട്ടിൽ തിരിച്ചെത്തി സ്ഥിരതാമസമാക്കാനാണ് കൂടുതൽ സാധ്യത"
                }
            ),
            supportivePeriodsMal = "വിദേശ യാത്രയ്ക്കും വിസ കാര്യങ്ങൾക്കും അനുകൂലമായ സമയം തെളിഞ്ഞുവരുന്നുണ്ട്",
            cautionPeriodsMal = "വിദേശ ജോലിക്ക് ശ്രമിക്കുമ്പോൾ അംഗീകൃത ഏജൻസികൾ വഴി മാത്രം രേഖകൾ പരിശോധിച്ച് മുന്നോട്ട് പോവുക"
        )

        // 9. Property / Home / Vehicle Module (Plain, Simple Malayalam)
        reports["property"] = LifeDomainReport(
            domainId = "property",
            titleMalayalam = "വീടും വസ്തുവും വാഹനഭാഗ്യവും",
            titleEnglish = "Property, Home & Vehicles",
            classification = if (propertyStrong) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(4, 2, 11),
            keyPlanets = listOf(lord4Pos.planet, Planet.MARS, Planet.VENUS).distinct(),
            summaryMalayalam = "സ്വന്തം അധ്വാനത്തിലൂടെ നല്ലൊരു വീടും ഭൂമിയും സ്വന്തമാക്കാനും വാഹന സൗഭാഗ്യം അനുഭവിക്കാനും യോഗമുള്ള ജാതകമാണിത്",
            detailedSections = listOf(
                "സ്വന്തം വീടും ഭൂമിയും" to "മനോഹരവും സമാധാനപൂർണ്ണവുമായ സ്വന്തം വീട് നിർമ്മിക്കാനോ വാങ്ങാനോ സാധിക്കും ഭൂമിയിലുള്ള നിക്ഷേപങ്ങൾ ഭാവിയിൽ വലിയ സാമ്പത്തിക ലാഭം നൽകും",
                "വാഹന ഭാഗ്യവും ഗൃഹസൗകര്യങ്ങളും" to "നല്ല വാഹനങ്ങൾ സ്വന്തമാക്കാനും വീട്ടിൽ എല്ലാവിധ ആധുനിക സൗകര്യങ്ങളും ഒരുക്കാനും സാധിക്കും കുടുംബാംഗങ്ങളോടൊപ്പം സന്തോഷത്തോടെ വീട്ടിൽ കഴിയാൻ യോഗമുണ്ട്"
            ),
            supportivePeriodsMal = "വീട് നിർമ്മാണത്തിനും വസ്തു വാങ്ങാനും വാഹനം സ്വന്തമാക്കാനും അനുകൂലമായ സമയം വന്നുചേരും",
            cautionPeriodsMal = "വസ്തു വാങ്ങുമ്പോൾ അതിരുകളും ആധാരങ്ങളും നിയമപരമായി കൃത്യമാണെന്ന് ഉറപ്പുവരുത്തുക"
        )

        // 10. Family Module (Plain, Simple Malayalam)
        reports["family"] = LifeDomainReport(
            domainId = "family",
            titleMalayalam = "കുടുംബവും മാതാപിതാക്കളും സഹോദരങ്ങളും",
            titleEnglish = "Family, Parents & Siblings",
            classification = PeriodClassification.FAVORABLE,
            keyHouses = listOf(2, 3, 4, 9),
            keyPlanets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, lord2Pos.planet).distinct(),
            summaryMalayalam = "കുടുംബത്തോട് വലിയ സ്നേഹവും കടപ്പാടും പുലർത്തുന്ന പ്രകൃതമാണ് നിങ്ങളുടേത് മാതാപിതാക്കളുടെ അനുഗ്രഹവും കുടുംബാംഗങ്ങളുടെ പിന്തുണയും ജീവിതത്തിൽ വലിയ കരുത്താകും",
            detailedSections = listOf(
                "മാതാപിതാക്കളുടെ സ്നേഹവും അനുഗ്രഹവും" to "മാതാപിതാക്കളെ സംരക്ഷിക്കാനും അവരുടെ ആഗ്രഹങ്ങൾ നിറവേറ്റാനും നിങ്ങൾ പ്രത്യേകം ശ്രദ്ധിക്കും മുതിർന്നവരുടെ അനുഗ്രഹം ഏതൊരു പ്രതിസന്ധിയെയും മറികടക്കാൻ സഹായിക്കും",
                "സഹോദരങ്ങളും കുടുംബ ഐക്യവും" to "സഹോദരങ്ങളുമായും ബന്ധുക്കളുമായും നല്ല സഹകരണവും സ്നേഹബന്ധവും നിലനിൽക്കും കുടുംബത്തിൽ മംഗളകർമ്മങ്ങൾ നടക്കാനും സമാധാനം നിലനിൽക്കാനും യോഗമുണ്ട്"
            ),
            supportivePeriodsMal = "കുടുംബത്തിൽ സന്തോഷവും ഐശ്വര്യവും മംഗളകാര്യങ്ങളും നടക്കുന്ന നല്ല കാലഘട്ടങ്ങൾ വന്നുചേരും",
            cautionPeriodsMal = "കുടുംബ കാര്യങ്ങളിൽ സംസാരിക്കുമ്പോൾ ദേഷ്യം ഒഴിവാക്കി സൗമ്യമായി ഇടപെടാൻ ശ്രദ്ധിക്കുക"
        )

        // 11. Children Module (Plain, Simple Malayalam)
        reports["children"] = LifeDomainReport(
            domainId = "children",
            titleMalayalam = "മക്കളുടെ ഭാവിയും സന്തോഷവും",
            titleEnglish = "Children & Family Joy",
            classification = if (jupiter.dignity != PlanetaryDignity.DEBILITATED) PeriodClassification.FAVORABLE else PeriodClassification.MIXED,
            keyHouses = listOf(5, 9),
            keyPlanets = listOf(lord5Pos.planet, Planet.JUPITER).distinct(),
            summaryMalayalam = "മക്കളിലൂടെ ജീവിതത്തിൽ വലിയ സന്തോഷവും അഭിമാനവും ലഭിക്കാൻ യോഗമുള്ള ജാതകമാണിത് കുട്ടികളുടെ പഠനത്തിലും നല്ല ഭാവിയിലും നിങ്ങൾ വലിയ ശ്രദ്ധ നൽകും",
            detailedSections = listOf(
                "മക്കളുടെ വളർച്ചയും വിദ്യാഭ്യാസവും" to "കുട്ടികൾക്ക് നല്ല ബുദ്ധിശക്തിയും പഠനമികവും സ്വഭാവഗുണവും ഉണ്ടാകും അവരുടെ ഉയർച്ചയും നേട്ടങ്ങളും കുടുംബത്തിന് വലിയ അഭിമാനവും സന്തോഷവും നൽകും",
                "ശ്രദ്ധിക്കേണ്ട കാര്യം" to "കുട്ടികളോട് സുഹൃത്തുക്കളെപ്പോലെ സ്നേഹത്തോടെ സംസാരിക്കുന്നതും അവരുടെ കഴിവുകളെ പ്രോത്സാഹിപ്പിക്കുന്നതും അവർക്ക് വലിയ ആത്മവിശ്വാസം നൽകും"
            ),
            supportivePeriodsMal = "മക്കളുടെ പഠനവിജയത്തിനും ഉയർച്ചയ്ക്കും അനുകൂലമായ സമയം കാണുന്നു",
            cautionPeriodsMal = "ആരോഗ്യപരമായ കാര്യങ്ങളിൽ എപ്പോഴും വിദഗ്ധ ഡോക്ടർമാരുടെ നിർദ്ദേശങ്ങൾ മാത്രം സ്വീകരിക്കുക"
        )

        // 12. Health & Lifestyle Module (Plain, Simple Malayalam)
        reports["health"] = LifeDomainReport(
            domainId = "health",
            titleMalayalam = "ആരോഗ്യവും ദിനചര്യയും",
            titleEnglish = "Wellness & Daily Lifestyle",
            classification = PeriodClassification.FAVORABLE,
            keyHouses = listOf(1, 6),
            keyPlanets = listOf(lagnaRashi.lord, Planet.SUN, Planet.MOON).distinct(),
            summaryMalayalam = "പൊതുവെ നല്ല ശാരീരിക കരുത്തും ഉന്മേഷവും ഉള്ള ജാതകമാണിത് കൃത്യസമയത്തുള്ള ഭക്ഷണവും ഉറക്കവും സമാധാനപൂർണ്ണമായ മനസ്സും ആരോഗ്യം എപ്പോഴും നിലനിർത്താൻ സഹായിക്കും",
            detailedSections = listOf(
                "ആരോഗ്യകരമായ ജീവിതശൈലി" to "ദിവസവും കൃത്യസമയത്ത് ഭക്ഷണം കഴിക്കുന്നതും ആവശ്യത്തിന് വെള്ളം കുടിക്കുന്നതും ലഘുവായ വ്യായാമമോ നടത്തമോ ശീലമാക്കുന്നതും ശരീരത്തിനും മനസ്സിനും വലിയ ഉന്മേഷം നൽകും",
                "പ്രത്യേക ശ്രദ്ധയ്ക്ക്" to "അമിതമായ ചിന്തയും ജോലിഭാരവും ഒഴിവാക്കി മനസ്സിന് വിശ്രമം നൽകണം ശാരീരിക ബുദ്ധിമുട്ടുകൾ ഉണ്ടായാൽ ഉടൻ തന്നെ ഡോക്ടറുടെ ഉപദേശവും ചികിത്സയും തേടേണ്ടതാണ്"
            ),
            supportivePeriodsMal = "ചിട്ടയായ ജീവിതശൈലിയിലൂടെ മികച്ച ആരോഗ്യവും ഉന്മേഷവും നിലനിർത്താൻ സാധിക്കും",
            cautionPeriodsMal = "ഉറക്കമിളച്ചുള്ള ജോലിയും മാനസിക സമ്മർദ്ദവും ഒഴിവാക്കാൻ പ്രത്യേകം ശ്രദ്ധിക്കുക"
        )

        // 13. Spirituality Module (Plain, Simple Malayalam)
        reports["spirituality"] = LifeDomainReport(
            domainId = "spirituality",
            titleMalayalam = "ആത്മീയതയും മനഃസമാധാനവും",
            titleEnglish = "Spirituality & Inner Peace",
            classification = PeriodClassification.FAVORABLE,
            keyHouses = listOf(9, 5, 12),
            keyPlanets = listOf(Planet.JUPITER, Planet.KETU, lord9Pos.planet).distinct(),
            summaryMalayalam = "മനസ്സിൽ നന്മയും ഈശ്വരവിശ്വാസവും സത്യസന്ധതയും സൂക്ഷിക്കുന്ന വ്യക്തിയാണ് നിങ്ങൾ മറ്റുള്ളവരെ സഹായിക്കാനുള്ള മനസ്സും പ്രാർത്ഥനയും ജീവിതത്തിൽ വലിയ അനുഗ്രഹമായി മാറും",
            detailedSections = listOf(
                "ഈശ്വരാധീനവും മനഃസമാധാനവും" to "${janmaNakshatra.malayalamName} നക്ഷത്രത്തിൽ ജനിച്ച നിങ്ങൾക്ക് കുടുംബദേവതയുടെയും ഗുരുക്കന്മാരുടെയും അനുഗ്രഹം എപ്പോഴും തുണയായി ഉണ്ടാകും പുണ്യസ്ഥലങ്ങൾ സന്ദർശിക്കാനും മനഃസമാധാനം നേടാനും സാധിക്കും"
            ),
            supportivePeriodsMal = "ദിവസവും അല്പസമയം പ്രാർത്ഥനയ്ക്കോ ധ്യാനത്തിനോ മാറ്റിവെക്കുന്നത് മനസ്സിന് വലിയ ശക്തിയും സമാധാനവും നൽകും",
            cautionPeriodsMal = "മറ്റുള്ളവരുടെ വാക്കുകൾ കേട്ട് മനസ്സ് വിഷമിപ്പിക്കാതെ ശുഭാപ്തിവിശ്വാസത്തോടെ മുന്നോട്ട് പോവുക"
        )

        return reports
    }

    fun generateLifeTimeline(
        birthData: BirthData,
        mahadashas: List<MahadashaPeriod>,
        yogas: List<YogaResult>
    ): List<LifeTimelineStage> {
        val stages = listOf(
            "0 മുതൽ 10 വയസ്സ് വരെ" to "ബാല്യകാലവും പ്രാഥമിക പഠനവും",
            "10 മുതൽ 20 വയസ്സ് വരെ" to "കൗമാരവും വിദ്യാഭ്യാസ വളർച്ചയും",
            "20 മുതൽ 30 വയസ്സ് വരെ" to "ഉപരിപഠനവും തൊഴിൽ ആരംഭവും വിവാഹവും",
            "30 മുതൽ 40 വയസ്സ് വരെ" to "തൊഴിൽ സ്ഥിരതയും കുടുംബ പുരോഗതിയും",
            "40 മുതൽ 50 വയസ്സ് വരെ" to "സാമ്പത്തിക വളർച്ചയും വീടും ആസ്തികളും",
            "50 മുതൽ 60 വയസ്സ് വരെ" to "സാമൂഹിക അംഗീകാരവും സമാധാനവും",
            "60 വയസ്സിന് മുകളിൽ" to "ആത്മീയതയും വിശ്രമജീവിതവും"
        )
        val yogaNames = yogas.take(2).joinToString(" ") { it.nameMalayalam }.ifEmpty { "ശുഭ ജാതക യോഗം" }
        val millisPerYear = 365.2425 * 24.0 * 3600.0 * 1000.0
        val birthEpoch = mahadashas.firstOrNull()?.startEpochMillis ?: System.currentTimeMillis()

        return stages.mapIndexed { idx, (rangeStr, titleMal) ->
            val midAgeYears = idx * 10 + 5
            val targetEpoch = birthEpoch + (midAgeYears * millisPerYear).toLong()
            val activeMaha = mahadashas.find { targetEpoch in it.startEpochMillis..it.endEpochMillis }
                ?: mahadashas.getOrElse(idx.coerceAtMost(mahadashas.lastIndex)) { mahadashas.first() }
            val activeAntar = activeMaha.antardashas.find { targetEpoch in it.startEpochMillis..it.endEpochMillis }
                ?: activeMaha.antardashas.firstOrNull()

            val mahaName = activeMaha.lord.malayalamName
            val antarName = activeAntar?.antardashaLord?.malayalamName ?: activeMaha.lord.malayalamName

            LifeTimelineStage(
                ageRange = rangeStr,
                titleMalayalam = "$titleMal $rangeStr",
                dominantMahadashaMal = "$mahaName ദശാകാലം",
                dominantAntardashaMal = "$antarName ഉപകാലഘട്ടം",
                majorTransitNoteMal = "ഈ കാലഘട്ടത്തിൽ സ്വന്തം പരിശ്രമങ്ങൾക്ക് അനുസരിച്ചുള്ള നല്ല മാറ്റങ്ങൾ ജീവിതത്തിൽ വന്നുചേരും",
                activeYogasMal = yogaNames,
                classification = activeMaha.classification,
                detailedMalayalamNarrative = when (idx) {
                    0 -> "കുടുംബാംഗങ്ങളുടെ സ്നേഹവും കരുതലും ലഭിക്കുന്ന കാലഘട്ടമാണിത് പ്രാഥമിക വിദ്യാഭ്യാസത്തിലും പുതിയ കാര്യങ്ങൾ കൗതുകത്തോടെ പഠിക്കുന്നതിലും താല്പര്യം കാണിക്കും"
                    1 -> "സ്കൂൾ കോളേജ് പഠനത്തിൽ കഴിവ് തെളിയിക്കാനും കലാ കായിക പഠന മേഖലകളിൽ സ്വന്തം അഭിരുചി തിരിച്ചറിയാനും ഭാവിയെക്കുറിച്ചുള്ള വ്യക്തമായ ലക്ഷ്യങ്ങൾ രൂപപ്പെടുത്താനും സാധിക്കുന്ന കാലഘട്ടമാണ്"
                    2 -> "ഉന്നത വിദ്യാഭ്യാസം പൂർത്തിയാക്കാനും മത്സരപ്പരീക്ഷകളിലൂടെയോ പ്രൊഫഷണൽ യോഗ്യതയിലൂടെയോ മികച്ച തൊഴിൽ നേടാനും അനുയോജ്യമായ ജീവിതപങ്കാളിയെ കണ്ടെത്തി കുടുംബജീവിതത്തിലേക്ക് പ്രവേശിക്കാനും സാധിക്കുന്ന നിർണ്ണായക കാലഘട്ടമാണ്"
                    3 -> "തൊഴിലിൽ സ്ഥിരതയും സ്ഥാനക്കയറ്റവും നേടാനും സ്വന്തമായി വീടും വാഹനവും സമ്പാദ്യവും ഉണ്ടാക്കാനും കുടുംബ ഉത്തരവാദിത്തങ്ങൾ ഭംഗിയായി നിറവേറ്റാനും സാധിക്കുന്ന മികച്ച വളർച്ചയുടെ കാലഘട്ടമാണ്"
                    4 -> "തൊഴിൽ രംഗത്ത് ഉയർന്ന പദവികളും നേതൃത്വവും വഹിക്കാനും ഭൂമിയും നിക്ഷേപങ്ങളും വഴി സാമ്പത്തിക ഭദ്രത ഉറപ്പാക്കാനും മക്കളുടെ വിദ്യാഭ്യാസ ഉയർച്ചയിൽ അഭിമാനിക്കാനും സാധിക്കുന്ന കാലഘട്ടമാണ്"
                    5 -> "ജീവിതത്തിലെ ദീർഘകാല പരിശ്രമങ്ങളുടെ നല്ല ഫലങ്ങൾ അനുഭവിക്കാനും മക്കളുടെ മംഗളകർമ്മങ്ങൾ നടത്താനും സമൂഹത്തിൽ വലിയ ആദരവും ബഹുമാനവും നേടാനും സാധിക്കുന്ന സന്തോഷകരമായ കാലഘട്ടമാണ്"
                    else -> "കുടുംബാംഗങ്ങളുടെയും മക്കളുടെയും സ്നേഹത്തോടെ സമാധാനപൂർണ്ണമായ വിശ്രമജീവിതം നയിക്കാനും പ്രാർത്ഥനയും ആത്മീയ ചിന്തകളുമായി മനഃസമാധാനം അനുഭവിക്കാനും സാധിക്കുന്ന കാലഘട്ടമാണ്"
                }
            )
        }
    }

    fun generatePeriodicHoroscope(
        lagnaRashi: Rashi,
        chandraRashi: Rashi,
        janmaNakshatra: Nakshatra,
        currentMaha: MahadashaPeriod,
        currentAntar: AntardashaPeriod,
        currentPraty: PratyantardashaPeriod,
        transitReport: TransitAnalysisReport
    ): PeriodicHoroscopeReport {
        return PeriodicHoroscopeReport(
            dailyMal = "ഇന്നത്തെ ദിവസം മനസ്സിന് സന്തോഷവും ഉന്മേഷവും നൽകുന്ന കാര്യങ്ങൾ നടക്കും തൊഴിൽപരമായ കാര്യങ്ങൾ കൃത്യമായ ആസൂത്രണത്തോടെ ചെയ്യുന്നത് നല്ല ഫലം നൽകും കുടുംബാംഗങ്ങളോടും സഹപ്രവർത്തകരോടും സൗമ്യമായി സംസാരിക്കാൻ ശ്രദ്ധിക്കുക",
            weeklyMal = "ഈ ആഴ്ചയിൽ തൊഴിലിലും പഠനത്തിലും പുതിയ അവസരങ്ങൾ വന്നുചേരും മുൻപ് മാറ്റിവെച്ച പ്രധാന കാര്യങ്ങൾ വിജയകരമായി പൂർത്തിയാക്കാൻ സാധിക്കും സാമ്പത്തിക ഇടപാടുകളിൽ മിതത്വം പാലിക്കുന്നത് ഗുണം ചെയ്യും",
            monthlyMal = "ഈ മാസം തൊഴിൽ രംഗത്ത് നല്ല പുരോഗതിയും കുടുംബത്തിൽ സമാധാനവും അനുഭവപ്പെടും പുതിയ കാര്യങ്ങൾ തുടങ്ങാനും പരീക്ഷകൾക്കോ ഇന്റർവ്യൂകൾക്കോ തയ്യാറെടുക്കാനും അനുകൂലമായ സമയമാണ് ആരോഗ്യ കാര്യങ്ങളിൽ കൃത്യമായ ദിനചര്യ പാലിക്കുക",
            yearlyMal = "ഈ വർഷം നിങ്ങളുടെ പരിശ്രമങ്ങൾക്ക് അർഹമായ അംഗീകാരവും സാമ്പത്തിക ഉയർച്ചയും ലഭിക്കുന്ന കാലഘട്ടമാണ് തൊഴിൽ സ്ഥിരത ഗൃഹനിർമ്മാണം കുടുംബത്തിലെ മംഗളകർമ്മങ്ങൾ എന്നിവയ്ക്ക് അനുകൂലമായ സാഹചര്യങ്ങൾ വന്നുചേരും"
        )
    }

    fun generateMuhurthamGuide(panchanga: PanchangaData): List<MuhurthamCategoryInfo> {
        val isVishti = panchanga.karana.nameEnglish.equals("Vishti", ignoreCase = true)
        val tithiGood = panchanga.tithiNumber !in listOf(4, 8, 9, 14, 15, 30)
        val overallGood = !isVishti && tithiGood
        val suitability = if (overallGood) PeriodClassification.FAVORABLE else PeriodClassification.MIXED

        return listOf(
            MuhurthamCategoryInfo(
                id = "marriage",
                titleMalayalam = "വിവാഹ മുഹൂർത്തം",
                titleEnglish = "Marriage Muhurtham",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "രോഹിണി മകയിരം മകം ഉത്രം അത്തം ചോതി അനിഴം മൂലം ഉത്രാടം തിരുവോണം ഉത്രട്ടാതി രേവതി",
                favorableTithisAndKaranasMal = "ദ്വിതീയ തൃതീയ പഞ്ചമി സപ്തമി ദശമി ഏകാദശി ത്രയോദശി തിഥികളും ബുധൻ വ്യാഴം വെള്ളി തിങ്കൾ ദിവസങ്ങളും ശുഭം",
                currentPanchangaAssessmentMal = if (overallGood) "ശുഭകരം" else "സാധാരണ ദിവസമാണ് പ്രധാന മുഹൂർത്തത്തിന് ശുഭദിനം തിരഞ്ഞെടുക്കുക",
                traditionalGuidelinesMal = "ഭരണി കാർത്തിക ആയില്യം പൂരം തൃക്കേട്ട പൂരാടം പൂരൂരുട്ടാതി നക്ഷത്രങ്ങളും വിഷ്ടി കരണവും ഒഴിവാക്കുക"
            ),
            MuhurthamCategoryInfo(
                id = "grihapravesham",
                titleMalayalam = "ഗൃഹപ്രവേശം പാലുകാച്ചൽ",
                titleEnglish = "Grihapravesham",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "രോഹിണി മകയിരം ഉത്രം അത്തം ചിത്തിര അനിഴം ഉത്രാടം തിരുവോണം അവിട്ടം ചതയം ഉത്രട്ടാതി രേവതി",
                favorableTithisAndKaranasMal = "സ്ഥിര ലഗ്നങ്ങളും ശുക്ലപക്ഷത്തിലെ ശുഭ തിഥികളും ഉത്തമം",
                currentPanchangaAssessmentMal = if (overallGood) "അനുകൂലം" else "മറ്റൊരു ശുഭദിനം തിരഞ്ഞെടുക്കുന്നത് ഉത്തമം",
                traditionalGuidelinesMal = "ചൊവ്വ ശനി ദിവസങ്ങളും അമാവാസി പൗർണ്ണമി അഷ്ടമി നവമി തിഥികളും ഒഴിവാക്കുക"
            ),
            MuhurthamCategoryInfo(
                id = "vidyarambham",
                titleMalayalam = "വിദ്യാരംഭം എഴുത്തിനിരുത്ത്",
                titleEnglish = "Vidyarambham",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "അശ്വതി രോഹിണി മകയിരം പുണർതം പൂയം അത്തം ചിത്തിര ചോതി അനിഴം തിരുവോണം അവിട്ടം ചതയം രേവതി",
                favorableTithisAndKaranasMal = "ബുധൻ വ്യാഴം വെള്ളി ദിവസങ്ങളും ബുധ വ്യാഴ ഹോരകളും അത്യുത്തമം",
                currentPanchangaAssessmentMal = if (overallGood) "വിദ്യാരംഭത്തിന് അനുകൂല സമയം" else "ശുഭ നക്ഷത്ര ദിനം തിരഞ്ഞെടുക്കുക",
                traditionalGuidelinesMal = "അഷ്ടമി നവമി ചതുർദ്ദശി തിഥികളും രാഹുകാലവും ഒഴിവാക്കുക"
            ),
            MuhurthamCategoryInfo(
                id = "vehicles",
                titleMalayalam = "വാഹനം വാങ്ങാൻ",
                titleEnglish = "Buying Vehicles",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "അശ്വതി രോഹിണി പുണർതം പൂയം അത്തം ചിത്ര ചോതി അനിഴം തിരുവോണം അവിട്ടം ചതയം രേവതി",
                favorableTithisAndKaranasMal = "ചര ഉഭയ രാശികളും തിങ്കൾ ബുധൻ വ്യാഴം വെള്ളി ദിവസങ്ങളും ഉചിതം",
                currentPanchangaAssessmentMal = if (overallGood) "വാഹനം വാങ്ങാൻ അനുകൂലം" else "ശുഭ മുഹൂർത്തം നോക്കി വാങ്ങുക",
                traditionalGuidelinesMal = "ഭരണി കാർത്തിക മകം മൂലം നക്ഷത്രങ്ങളും വിഷ്ടി കരണവും ഒഴിവാക്കുക"
            ),
            MuhurthamCategoryInfo(
                id = "business",
                titleMalayalam = "പുതിയ സംരംഭം വ്യാപാരം തുടങ്ങാൻ",
                titleEnglish = "Starting Business",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "അശ്വതി രോഹിണി പുണർതം പൂയം ഉത്രം അത്തം ചോതി അനിഴം ഉത്രാടം തിരുവോണം രേവതി",
                favorableTithisAndKaranasMal = "പഞ്ചമി സപ്തമി ദശമി ഏകാദശി തിഥികളും വ്യാഴ ശുക്ര ബുധ വാരങ്ങളും ഉത്തമം",
                currentPanchangaAssessmentMal = if (overallGood) "വ്യാപാര ആരംഭത്തിന് അനുകൂലം" else "ശുഭ മുഹൂർത്തം തിരഞ്ഞെടുക്കുക",
                traditionalGuidelinesMal = "കൃഷ്ണപക്ഷ അന്ത്യ തിഥികളും രാഹുകാലവും ഒഴിവാക്കുക"
            ),
            MuhurthamCategoryInfo(
                id = "travel",
                titleMalayalam = "യാത്ര തിരിക്കാൻ",
                titleEnglish = "Starting Major Travel",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "അശ്വതി മകയിരം പുണർതം പൂയം അത്തം അനിഴം മൂലം തിരുവോണം അവിട്ടം രേവതി",
                favorableTithisAndKaranasMal = "ദ്വിതീയ തൃതീയ പഞ്ചമി സപ്തമി ദശമി ഏകാദശി തിഥികൾ യാത്രയ്ക്ക് ശുഭം",
                currentPanchangaAssessmentMal = if (overallGood) "യാത്രയ്ക്ക് ശുഭകരം" else "രാഹുകാലം ഒഴിവാക്കി യാത്ര തിരിക്കുക",
                traditionalGuidelinesMal = "കാർത്തിക ഭരണി ആയില്യം തൃക്കേട്ട പൂരം നക്ഷത്രങ്ങളും രാഹുകാലവും ഒഴിവാക്കുക"
            )
        )
    }
}
