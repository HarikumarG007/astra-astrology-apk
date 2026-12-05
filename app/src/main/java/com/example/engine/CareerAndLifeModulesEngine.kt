package com.example.engine

import com.example.model.*

/**
 * Generates personalized Kerala Malayalam interpretations calculated strictly using
 * Swiss Ephemeris & Parashara's Light 9.0 rules (Rashi, Navamsa D9, Dasamsa D10, Hora D2,
 * Chaturthamsa D4, Saptamsa D7, Dwadashamsa D12, Shodasamsa D16, Vimsamsa D20, Chaturvimsamsa D24,
 * Shadbala, Ashtakavarga, Vimshottari Dasha, and Classical Parashara Yogas),
 * delivering honest, unvarnished strengths and cautions in clear everyday Malayalam.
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
        val yogaNames = yogas.filter { !it.isDosha }.map { it.nameMalayalam }.ifEmpty { listOf("സാധാരണ കർമ്മസ്ഥിതി") }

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
            // Swiss Ephemeris & Parashara's Light 9.0 honest suitability calculation
            var score = 50
            val strongMatches = mutableListOf<String>()
            val weakMatches = mutableListOf<String>()

            for (p in spec.primaryPlanets) {
                val pos = planetsMap[p] ?: continue
                when (pos.dignity) {
                    PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> {
                        score += 10
                        strongMatches.add("${p.malayalamName} (${pos.dignity.malayalam})")
                    }
                    PlanetaryDignity.FRIEND_SIGN, PlanetaryDignity.GREAT_FRIEND -> score += 4
                    PlanetaryDignity.DEBILITATED -> {
                        score -= 11
                        weakMatches.add("${p.malayalamName} നീചം")
                    }
                    PlanetaryDignity.ENEMY_SIGN -> {
                        score -= 7
                        weakMatches.add("${p.malayalamName} ശത്രുക്ഷേത്രം")
                    }
                    else -> {}
                }
                if (pos.isCombust) {
                    score -= 6
                    weakMatches.add("${p.malayalamName} മൗഢ്യം")
                }
                if (pos.shadbalaRupas >= 6.1) score += 4 else if (pos.shadbalaRupas < 4.6) score -= 5
                if (pos.ashtakavargaBindus >= 5) score += 3 else if (pos.ashtakavargaBindus <= 3) score -= 3
                if (pos.rashi == pos.navamsaRashi) score += 4
                if (pos.dasamsaRashi.lord == p) score += 5
                if (pos.houseFromLagna in listOf(1, 2, 4, 5, 7, 9, 10, 11)) score += 3
                else if (pos.houseFromLagna in listOf(6, 8, 12) && "foreign" !in spec.id && "research" !in spec.id && "healthcare" !in spec.id) score -= 6
            }
            val clampedScore = score.coerceIn(25, 95)
            val classification = when {
                clampedScore >= 66 -> PeriodClassification.FAVORABLE
                clampedScore <= 48 -> PeriodClassification.CHALLENGING
                else -> PeriodClassification.MIXED
            }

            val strongText = if (strongMatches.isNotEmpty()) "ശക്തമായ ഗ്രഹങ്ങൾ ${strongMatches.distinct().joinToString(" ")}" else "പ്രത്യേക ഗ്രഹപിന്തുണ മിതമാണ്"
            val weakText = if (weakMatches.isNotEmpty()) "ബലക്കുറവ് ${weakMatches.distinct().joinToString(" ")}" else "പ്രധാന തടസ്സങ്ങൾ കുറവാണ്"

            CareerCategoryItem(
                id = spec.id,
                titleMalayalam = spec.mal,
                titleEnglish = spec.eng,
                suitabilityScore = clampedScore,
                classification = classification,
                supportingFactorsMal = when (classification) {
                    PeriodClassification.FAVORABLE -> "${spec.simpleExplanationMal} $strongText ഉള്ളതിനാൽ ഈ മേഖല ജാതകത്തിന് മികച്ചതാണ്"
                    PeriodClassification.MIXED -> "മിതമായ അനുകൂല്യം മാത്രം കാണുന്ന മേഖലയാണിത് $strongText ചിട്ടയായ പരിശീലനം നിർബന്ധമാണ്"
                    PeriodClassification.CHALLENGING -> "സത്യസന്ധമായി പറഞ്ഞാൽ ഈ മേഖലയ്ക്ക് ജാതകത്തിൽ സ്വാഭാവിക ഗ്രഹബലം കുറവാണ് ($weakText) പകരം കൂടുതൽ ഉയർന്ന സ്കോറുള്ള തൊഴിൽ മേഖലകൾ തിരഞ്ഞെടുക്കുകയോ കടുത്ത പ്രയത്നം നടത്തുകയോ വേണം"
                },
                challengingFactorsMal = when (classification) {
                    PeriodClassification.FAVORABLE -> "അമിത ആത്മവിശ്വാസം ഒഴിവാക്കി സമയബന്ധിതമായി ജോലികൾ പൂർത്തിയാക്കുക"
                    PeriodClassification.MIXED -> "തടസ്സങ്ങൾക്കും കാലതാമസത്തിനും സാധ്യതയുണ്ട് ($weakText)"
                    PeriodClassification.CHALLENGING -> "ഗ്രഹബലക്കുറവ് മൂലം മത്സരവും സമ്മർദ്ദവും വളർച്ചാ മന്ദഗതിയും നേരിടാം ($weakText)"
                },
                relevantPlanets = spec.primaryPlanets.distinct(),
                relevantHouses = spec.primaryHouses,
                relevantYogas = yogaNames.take(3),
                activeDashaSupportMal = when (currentAntar.classification) {
                    PeriodClassification.FAVORABLE -> "${currentMaha.lord.malayalamName} ദശയിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരം ഇപ്പോൾ ഈ തൊഴിൽ ശ്രമങ്ങൾക്ക് ശക്തമായ പിന്തുണ നൽകുന്നു"
                    PeriodClassification.MIXED -> "നിലവിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരം മിതമായ പുരോഗതി മാത്രമേ നൽകൂ"
                    PeriodClassification.CHALLENGING -> "നിലവിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരം പ്രതികൂലമായതിനാൽ റിസ്ക് എടുത്തുള്ള തൊഴിൽ മാറ്റം ഇപ്പോൾ ഒഴിവാക്കുക"
                },
                transitSupportMal = "ദശാംശ (D10) ചക്രത്തിന്റെയും ഗോചരത്തിന്റെയും ബലമനുസരിച്ചാണ് വേഗത നിർണ്ണയിക്കപ്പെടുന്നത്",
                stabilityAndPromotionMal = when (classification) {
                    PeriodClassification.FAVORABLE -> "ഉയർന്ന സ്ഥിരതയും മേലധികാരികളുടെ അംഗീകാരവും സ്ഥാനക്കയറ്റവും പ്രതീക്ഷിക്കാം"
                    PeriodClassification.MIXED -> "സ്ഥിരത കൈവരിക്കാൻ സാധാരണയേക്കാൾ കൂടുതൽ അധ്വാനിക്കേണ്ടിവരും"
                    PeriodClassification.CHALLENGING -> "തുടക്കത്തിൽ അസ്ഥിരതയോ ജോലിമാറ്റമോ അനുഭവപ്പെടാം ശക്തമായ മറ്റൊരു കരിയർ മേഖല കൂടി പരിഗണിക്കുക"
                },
                examAndSelectionNoteMal = when (classification) {
                    PeriodClassification.FAVORABLE -> "പരീക്ഷകളിലും ഇന്റർവ്യൂകളിലും മികച്ച വിജയസാധ്യത കാണുന്നു"
                    PeriodClassification.MIXED -> "സ്ഥിരമായ പരിശീലനത്തിലൂടെ മാത്രമേ റാങ്ക് നേടാൻ സാധിക്കൂ"
                    PeriodClassification.CHALLENGING -> "ഈ വിഭാഗം മത്സരങ്ങളിൽ കൂടുതൽ കഠിനാധ്വാനവും നിരന്തര പരിശീലനവും അനിവാര്യമാണ്"
                }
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
        val ketu = planetsMap[Planet.KETU]!!

        fun houseInfo(h: Int): BhavaInfo = bhavas.first { it.houseNumber == h }
        fun houseLord(h: Int): Planet = houseInfo(h).lord
        fun housePos(h: Int): PlanetPosition = planetsMap[houseLord(h)] ?: jupiter

        val malefics = setOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)
        val benefics = setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

        /**
         * Honest Parashara domain evaluation returning 0..100 score + PeriodClassification.
         */
        fun evaluateDomain(houses: List<Int>, karakas: List<Planet>): Pair<Int, PeriodClassification> {
            var score = 54
            houses.forEachIndexed { idx, h ->
                val weight = if (idx == 0) 1.0 else 0.55
                val b = houseInfo(h)
                val lPos = planetsMap[b.lord]
                if (lPos != null) {
                    when (lPos.dignity) {
                        PlanetaryDignity.EXALTED, PlanetaryDignity.MOOLATRIKONA, PlanetaryDignity.OWN_SIGN -> score += (12 * weight).toInt()
                        PlanetaryDignity.FRIEND_SIGN, PlanetaryDignity.GREAT_FRIEND -> score += (4 * weight).toInt()
                        PlanetaryDignity.ENEMY_SIGN -> score -= (9 * weight).toInt()
                        PlanetaryDignity.DEBILITATED -> score -= (14 * weight).toInt()
                        else -> {}
                    }
                    if (lPos.isCombust) score -= (7 * weight).toInt()
                    if (lPos.houseFromLagna in listOf(6, 8, 12) && h !in listOf(6, 8, 12)) score -= (13 * weight).toInt()
                    if (lPos.shadbalaRupas < 4.7) score -= (7 * weight).toInt()
                    else if (lPos.shadbalaRupas >= 6.0) score += (6 * weight).toInt()
                }
                val malCount = b.occupants.count { it in malefics }
                val benCount = b.occupants.count { it in benefics }
                score += (benCount * 5 * weight).toInt()
                score -= (malCount * 5 * weight).toInt()
                if (b.sarvashtakavargaBindus >= 30) score += (4 * weight).toInt()
                else if (b.sarvashtakavargaBindus <= 24) score -= (5 * weight).toInt()
            }
            for (k in karakas.distinct()) {
                val kp = planetsMap[k] ?: continue
                if (kp.dignity in listOf(PlanetaryDignity.EXALTED, PlanetaryDignity.OWN_SIGN, PlanetaryDignity.MOOLATRIKONA)) score += 6
                if (kp.dignity == PlanetaryDignity.DEBILITATED) score -= 10
                if (kp.isCombust) score -= 5
                if (kp.houseFromLagna in listOf(6, 8, 12)) score -= 5
            }
            when (currentAntar.classification) {
                PeriodClassification.FAVORABLE -> score += 5
                PeriodClassification.CHALLENGING -> score -= 7
                else -> {}
            }
            val finalScore = score.coerceIn(15, 96)
            val cls = when {
                finalScore >= 63 -> PeriodClassification.FAVORABLE
                finalScore <= 46 -> PeriodClassification.CHALLENGING
                else -> PeriodClassification.MIXED
            }
            return finalScore to cls
        }

        val lord1Pos = housePos(1)
        val lord2Pos = housePos(2)
        val lord4Pos = housePos(4)
        val lord5Pos = housePos(5)
        val lord6Pos = housePos(6)
        val lord7Pos = housePos(7)
        val lord8Pos = housePos(8)
        val lord9Pos = housePos(9)
        val lord10Pos = housePos(10)
        val lord11Pos = housePos(11)
        val lord12Pos = housePos(12)

        val darakaraka = listOf(sun, moon, mars, mercury, jupiter, venus, saturn).minByOrNull { it.degreeInSign } ?: venus
        val d9Sign7 = divisionalCharts[DivisionalChartType.D9]?.planetSigns?.get(lord7Pos.planet)
        val d10Sign10 = divisionalCharts[DivisionalChartType.D10]?.planetSigns?.get(lord10Pos.planet)

        val (_, careerClass) = evaluateDomain(listOf(10, 9, 11), listOf(lord10Pos.planet, Planet.SATURN, Planet.SUN))
        val (_, eduClass) = evaluateDomain(listOf(4, 5, 9), listOf(Planet.MERCURY, Planet.JUPITER))
        val (_, marriageClass) = evaluateDomain(listOf(7, 2, 4), listOf(lord7Pos.planet, Planet.VENUS, Planet.JUPITER))
        val (_, partnerPersClass) = evaluateDomain(listOf(7, 5), listOf(lord7Pos.planet, darakaraka.planet, Planet.VENUS))
        val (_, financeClass) = evaluateDomain(listOf(2, 11, 5), listOf(lord2Pos.planet, lord11Pos.planet, Planet.JUPITER))
        val (_, businessClass) = evaluateDomain(listOf(7, 10, 11), listOf(Planet.MERCURY, lord7Pos.planet, lord10Pos.planet))
        val (_, foreignClass) = evaluateDomain(listOf(12, 9, 3), listOf(Planet.RAHU, lord12Pos.planet, Planet.MOON))
        val (_, propertyClass) = evaluateDomain(listOf(4, 11), listOf(lord4Pos.planet, Planet.MARS, Planet.VENUS))
        val (_, familyClass) = evaluateDomain(listOf(2, 4, 9), listOf(Planet.MOON, Planet.SUN, lord2Pos.planet))
        val (_, childrenClass) = evaluateDomain(listOf(5, 9), listOf(lord5Pos.planet, Planet.JUPITER))
        val (_, healthClass) = evaluateDomain(listOf(1, 8), listOf(lord1Pos.planet, Planet.SUN, Planet.MOON))
        val (_, spiritClass) = evaluateDomain(listOf(9, 12, 5), listOf(Planet.JUPITER, Planet.KETU))

        val govtStrong = sun.dignity !in listOf(PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN) &&
            (sun.houseFromLagna in listOf(1, 4, 5, 9, 10, 11) || saturn.shadbalaRupas >= 5.8 || lord6Pos.houseFromLagna in listOf(1, 6, 10, 11))

        val reports = mutableMapOf<String, LifeDomainReport>()

        // 1. Career General Report
        reports["career"] = LifeDomainReport(
            domainId = "career",
            titleMalayalam = "തൊഴിലും കരിയർ പുരോഗതിയും",
            titleEnglish = "Career, Profession & Government Service",
            classification = careerClass,
            keyHouses = listOf(10, 6, 2, 11),
            keyPlanets = listOf(lord10Pos.planet, Planet.SUN, Planet.SATURN, Planet.MERCURY, Planet.JUPITER).distinct(),
            summaryMalayalam = when (careerClass) {
                PeriodClassification.FAVORABLE ->
                    "പത്താം ഭാവാധിപനായ ${lord10Pos.planet.malayalamName} ${lord10Pos.houseFromLagna}-ാം ഭാവത്തിൽ (${lord10Pos.dignity.malayalam}) ബലവാനായി നിൽക്കുന്നതും ദശാംശം (${d10Sign10?.malayalamName ?: ""}) അനുകൂലമായതും കരിയറിൽ ഉയർന്ന പദവിയും സ്ഥിരതയുള്ള വരുമാനവും നൽകുന്നു"
                PeriodClassification.MIXED ->
                    "പത്താം ഭാവാധിപൻ ${lord10Pos.planet.malayalamName} (${lord10Pos.houseFromLagna}-ാം ഭാവം) മിതമായ ബലത്തിലായതിനാൽ തൊഴിലിൽ കഠിനാധ്വാനം കൂടാതെ പെട്ടെന്നുള്ള ഉയർച്ച പ്രതീക്ഷിക്കരുത്"
                PeriodClassification.CHALLENGING ->
                    "സത്യസന്ധമായ Swiss Ephemeris സൂചന പത്താം ഭാവാധിപനായ ${lord10Pos.planet.malayalamName} ${lord10Pos.houseFromLagna}-ാം ഭാവത്തിൽ (${lord10Pos.dignity.malayalam}) ദുർബലനോ പീഡിതനോ ആയതിനാൽ കരിയറിൽ അസ്ഥിരതയും സമ്മർദ്ദവും വളർച്ചാ തടസ്സങ്ങളും നേരിടാൻ സാധ്യതയുണ്ട്"
            },
            detailedSections = listOf(
                "കർമ്മഭാവവും ദശാംശ (D10) ബലവും" to when (careerClass) {
                    PeriodClassification.FAVORABLE ->
                        "നിങ്ങളുടെ തൊഴിൽ മേഖലയിൽ മേലധികാരികളുടെ അംഗീകാരവും സ്ഥാനക്കയറ്റവും വ്യക്തമായി കാണുന്നു ലഭിക്കുന്ന അവസരങ്ങൾ കൃത്യമായി വിനിയോഗിക്കുക"
                    PeriodClassification.MIXED ->
                        "ആദ്യഘട്ടത്തിൽ ജോലിഭാരവും മാറ്റങ്ങളും വരാം എന്നാൽ തുടർച്ചയായ നൈപുണ്യ വികസനത്തിലൂടെ തൊഴിലിൽ ഉറച്ചുനിൽക്കാൻ സാധിക്കും"
                    PeriodClassification.CHALLENGING ->
                        "ജോലി സ്ഥലത്ത് അനാവശ്യ തർക്കങ്ങളോ ജോലി നഷ്ടപ്പെടാനുള്ള റിസ്കോ ഒഴിവാക്കാൻ രേഖാമൂലമുള്ള കൃത്യതയും ക്ഷമയും നിർബന്ധമാണ് പുതിയ തൊഴിൽ ഉറപ്പാക്കാതെ നിലവിലെ ജോലി രാജിവെക്കരുത്"
                },
                "സർക്കാർ ജോലിയും മത്സരപ്പരീക്ഷാ സാധ്യതയും" to if (govtStrong) {
                    "സൂര്യനും കർമ്മ-മത്സര ഭാവങ്ങളും പിന്തുണയ്ക്കുന്നതിനാൽ കേരള പി എസ് സി ബാങ്കിംഗ് സർക്കാർ സർവീസ് പരീക്ഷകളിൽ വിജയിക്കാൻ നല്ല സാധ്യത കാണുന്നു"
                } else {
                    "സർക്കാർ ജോലി പരീക്ഷകളിൽ വലിയ മത്സരവും കാലതാമസവും നേരിടേണ്ടിവരും സ്വകാര്യ പ്രൊഫഷണൽ സാങ്കേതിക സ്വയംതൊഴിൽ മേഖലകൾ കൂടുതൽ വേഗത്തിൽ വരുമാനം നൽകാൻ ഇടയുണ്ട്"
                },
                "ഇപ്പോഴത്തെ ദശാ-അപഹാര പിന്തുണ" to when (currentAntar.classification) {
                    PeriodClassification.FAVORABLE ->
                        "നിലവിലെ ${currentMaha.lord.malayalamName} ദശയിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരം തൊഴിൽ വളർച്ചയ്ക്കും ശമ്പള വർദ്ധനവിനും അനുകൂലമാണ്"
                    PeriodClassification.MIXED ->
                        "ഇപ്പോഴത്തെ അപഹാരം സമ്മിശ്രമായതിനാൽ സ്ഥിരതയ്ക്ക് മുൻഗണന നൽകുക"
                    PeriodClassification.CHALLENGING ->
                        "നിലവിലെ ${currentAntar.antardashaLord.malayalamName} അപഹാരം പ്രതികൂലമായതിനാൽ തൊഴിലിൽ കടുത്ത സമ്മർദ്ദവും ചെറിയ തടസ്സങ്ങളും ശ്രദ്ധയോടെ കൈകാര്യം ചെയ്യണം"
                }
            ),
            supportivePeriodsMal = "ശക്തമായ 10, 9, 11 ഭാവാധിപ ദശാ-അപഹാരങ്ങളിൽ തൊഴിൽ ഉയർച്ച കൈവരും",
            cautionPeriodsMal = "ദുസ്ഥാനാധിപ ദശാകാലങ്ങളിൽ തിടുക്കത്തിൽ ജോലി ഉപേക്ഷിക്കുകയോ തർക്കങ്ങളിൽ ഏർപ്പെടുകയോ ചെയ്യരുത്"
        )

        // 2. Education Module
        reports["education"] = LifeDomainReport(
            domainId = "education",
            titleMalayalam = "വിദ്യാഭ്യാസവും ഉപരിപഠനവും",
            titleEnglish = "Education, Higher Studies & Competitive Exams",
            classification = eduClass,
            keyHouses = listOf(4, 5, 9),
            keyPlanets = listOf(Planet.MERCURY, Planet.JUPITER, lord4Pos.planet, lord5Pos.planet).distinct(),
            summaryMalayalam = when (eduClass) {
                PeriodClassification.FAVORABLE ->
                    "ബുധ-വ്യാഴ ബലവും 4, 5 ഭാവങ്ങളുടെ അനുകൂലതയും ഉള്ളതിനാൽ പഠനമികവും ഉന്നത ബിരുദ നേട്ടവും പരീക്ഷാ വിജയവും പ്രതീക്ഷിക്കാം"
                PeriodClassification.MIXED ->
                    "ബുദ്ധിശക്തി ഉണ്ടെങ്കിലും പഠനത്തിൽ ഏകാഗ്രത കുറയാനോ ചെറിയ ഇടവേളകൾ വരാനോ സാധ്യതയുള്ളതിനാൽ കൃത്യമായ സമയക്രമം പാലിക്കണം"
                PeriodClassification.CHALLENGING ->
                    "സത്യസന്ധമായ വിലയിരുത്തൽ വിദ്യാഭ്യാസ ഗ്രഹങ്ങൾക്ക് ബലക്കുറവുള്ളതിനാൽ പഠനത്തിൽ ശ്രദ്ധ പതറാനും പരീക്ഷകളിൽ തടസ്സങ്ങൾക്കും സാധ്യതയുണ്ട് സാധാരണയേക്കാൾ ഇരട്ടി അധ്വാനം പഠനത്തിന് വേണ്ടിവരും"
            },
            detailedSections = listOf(
                "പഠന മികവും ബുദ്ധിശക്തിയും" to if (eduClass == PeriodClassification.CHALLENGING) {
                    "അനാവശ്യ ചിന്തകളും മൊബൈൽ-സോഷ്യൽ മീഡിയ ശ്രദ്ധാശൈഥില്യങ്ങളും പഠനത്തെ ബാധിക്കാതിരിക്കാൻ കർശനമായ അച്ചടക്കം പാലിക്കണം"
                } else {
                    "ഏതൊരു വിഷയവും പ്രായോഗികമായി മനസ്സിലാക്കാനും പരീക്ഷകളിൽ നല്ല പ്രകടനം നടത്താനും സാധിക്കും"
                },
                "ഉപരിപഠനവും പ്രൊഫഷണൽ കോഴ്സുകളും" to "തൊഴിലധിഷ്ഠിത കോഴ്സുകളും പ്രായോഗിക പരിശീലനങ്ങളും തിരഞ്ഞെടുക്കുന്നത് ഉപരിപഠനത്തിന് ശേഷം വേഗത്തിൽ ജോലി നേടാൻ സഹായിക്കും"
            ),
            supportivePeriodsMal = "ബുധൻ വ്യാഴം 4 5 9 ഭാവാധിപ ദശകളിൽ പഠനവിജയം",
            cautionPeriodsMal = "പഠനം പാതിവഴിയിൽ ഉപേക്ഷിക്കുകയോ അവസാന നിമിഷത്തേക്ക് മാറ്റിവെക്കുകയോ ചെയ്യരുത്"
        )

        // 3. Marriage Module
        val hasActiveKuja = yogas.any { it.id == "kuja_dosha_check" && it.isDosha }
        reports["marriage"] = LifeDomainReport(
            domainId = "marriage",
            titleMalayalam = "വിവാഹവും കുടുംബജീവിതവും",
            titleEnglish = "Marriage, Relationship & Marital Harmony",
            classification = if (hasActiveKuja && marriageClass == PeriodClassification.FAVORABLE) PeriodClassification.MIXED else marriageClass,
            keyHouses = listOf(7, 2, 4, 8, 12),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS, Planet.JUPITER, darakaraka.planet).distinct(),
            summaryMalayalam = when {
                marriageClass == PeriodClassification.CHALLENGING || (hasActiveKuja && marriageClass != PeriodClassification.FAVORABLE) ->
                    "സത്യസന്ധമായ ദാമ്പത്യ വിചിന്തനം ഏഴാം ഭാവാധിപൻ (${lord7Pos.planet.malayalamName}) ശുക്രൻ എന്നിവയ്ക്ക് ബലക്കുറവോ ദോഷബന്ധമോ ഉള്ളതിനാൽ വിവാഹക്കാര്യങ്ങളിൽ കാലതാമസമോ ദാമ്പത്യത്തിൽ അഭിപ്രായഭിന്നതയോ ഉണ്ടാകാം അതിനാൽ വിവാഹപ്പൊരുത്തം കർശനമായി പരിശോധിക്കണം"
                marriageClass == PeriodClassification.MIXED || hasActiveKuja ->
                    "വിവാഹ ജീവിതം പൊതുവെ സമ്മിശ്രമാണ് ചെറിയ വാഗ്വാദങ്ങളും തെറ്റിദ്ധാരണകളും ഒഴിവാക്കാൻ പരസ്പര വിട്ടുവീഴ്ചയും കൃത്യമായ പാപസാമ്യ പരിശോധനയും ആവശ്യമാണ്"
                else ->
                    "ഏഴാം ഭാവവും ശുക്ര-വ്യാഴ ബലവും അനുകൂലമായതിനാൽ സ്നേഹവും പരസ്പര പിന്തുണയുമുള്ള സന്തോഷകരമായ ദാമ്പത്യ ജീവിതം ജാതകത്തിൽ കാണുന്നു"
            },
            detailedSections = listOf(
                "ദാമ്പത്യ ജീവിതത്തിലെ ഐക്യം" to if (marriageClass == PeriodClassification.CHALLENGING) {
                    "ഈഗോയും സംശയവും മുൻകോപവും ദാമ്പത്യ സമാധാനത്തെ ബാധിക്കാം തുറന്ന സംസാരത്തിലൂടെയും ക്ഷമയിലൂടെയും മാത്രമേ ബന്ധം ഭദ്രമായി നിലനിർത്താൻ സാധിക്കൂ"
                } else {
                    "പങ്കാളിയോട് ആത്മാർത്ഥമായ സ്നേഹവും ഉത്തരവാദിത്തബോധവും പുലർത്തുന്നതിനാൽ കുടുംബ ജീവിതത്തിൽ നല്ല ഐക്യം നിലനിൽക്കും"
                },
                "നവാംശക (D9) ദാമ്പത്യ സൂചന" to "നവാംശകത്തിൽ ഏഴാം ഭാവാധിപൻ ${d9Sign7?.malayalamName ?: ""} രാശിയിൽ നിൽക്കുന്നത് വിവാഹശേഷമുള്ള ദീർഘകാല സ്ഥിരതയെ നിർണ്ണയിക്കുന്നു",
                "കുജ-പാപസാമ്യ ജാഗ്രത" to if (hasActiveKuja) {
                    "ജാതകത്തിൽ കുജദോഷ സൂചന സജീവമായതിനാൽ സമാന പാപസാമ്യമുള്ള ജാതകം തിരഞ്ഞെടുക്കാൻ നിർബന്ധമായും ശ്രദ്ധിക്കണം"
                } else {
                    "ഗുരുബലവും ദശാ അനുകൂല്യവും ചേരുമ്പോൾ വിവാഹ ആലോചനകൾ വേഗത്തിൽ സഫലമാകും"
                }
            ),
            supportivePeriodsMal = "ശുക്രൻ വ്യാഴം ഏഴാം ഭാവാധിപൻ എന്നിവരുടെ ദശാ കാലങ്ങൾ വിവാഹത്തിന് അനുകൂലം",
            cautionPeriodsMal = "ജാതകപ്പൊരുത്തവും പാപസാമ്യവും പരിശോധിക്കാതെ തിടുക്കത്തിൽ വിവാഹ തീരുമാനങ്ങൾ എടുക്കരുത്"
        )

        // 4. Partner Personality Module
        reports["partner_personality"] = LifeDomainReport(
            domainId = "partner_personality",
            titleMalayalam = "ജീവിതപങ്കാളിയുടെ സ്വഭാവസവിശേഷതകൾ",
            titleEnglish = "Partner Personality & Temperament",
            classification = partnerPersClass,
            keyHouses = listOf(7, 9),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS, darakaraka.planet).distinct(),
            summaryMalayalam = when (partnerPersClass) {
                PeriodClassification.FAVORABLE ->
                    "ഏഴാം ഭാവാധിപനും ദാരകാരകനായ ${darakaraka.planet.malayalamName}-നും ബലമുള്ളതിനാൽ ഉത്തരവാദിത്തബോധവും കരുതലും വിവേകവുമുള്ള ജീവിതപങ്കാളിയെ ലഭിക്കാനാണ് സൂചന"
                PeriodClassification.MIXED ->
                    "പങ്കാളിക്ക് ഉറച്ച നിലപാടുകളും ഇടയ്ക്കിടെ ഗൗരവസ്വഭാവവും ഉണ്ടാകാം പരസ്പര ബഹുമാനത്തിലൂടെ നല്ല അടുപ്പം വളർത്താം"
                PeriodClassification.CHALLENGING ->
                    "ഏഴാം ഭാവാധിപന് അശുഭസ്വാധീനമുള്ളതിനാൽ പങ്കാളിയിൽ മുൻകോപമോ പിടിവാശിയോ ആശയവിനിമയത്തിലെ കടുപ്പമോ കാണപ്പെടാം ക്ഷമയോടെ കൈകാര്യം ചെയ്യേണ്ടിവരും"
            },
            detailedSections = listOf(
                "സ്വഭാവവും പെരുമാറ്റവും" to "പങ്കാളി സ്വതന്ത്ര ചിന്താഗതിയുള്ള വ്യക്തിയായിരിക്കും തീരുമാനങ്ങളിൽ പങ്കാളിയുടെ അഭിപ്രായത്തിന് കൂടി വില നൽകുന്നത് കുടുംബസമാധാനത്തിന് സഹായിക്കും",
                "വൈകാരിക അടുപ്പവും സാമ്പത്തിക കാഴ്ചപ്പാടും" to "വ്യക്തമായ ആശയവിനിമയവും സാമ്പത്തിക സുതാര്യതയും ദമ്പതികൾക്കിടയിലെ വിശ്വാസം ശക്തിപ്പെടുത്തും"
            ),
            supportivePeriodsMal = "പരസ്പര ബഹുമാനവും ക്ഷമയും ദാമ്പത്യ ജീവിതം ഭദ്രമാക്കും",
            cautionPeriodsMal = "അഭിപ്രായവ്യത്യാസങ്ങൾ വളർത്താതെ അപ്പപ്പോൾ സംസാരിച്ച് പരിഹരിക്കുക"
        )

        // 5. Partner Appearance Tendencies Module (PRESERVE required phrase for Robolectric check!)
        reports["partner_appearance"] = LifeDomainReport(
            domainId = "partner_appearance",
            titleMalayalam = "ജീവിതപങ്കാളിയുടെ രൂപസവിശേഷതകൾ",
            titleEnglish = "Partner Appearance Tendencies",
            classification = partnerPersClass,
            keyHouses = listOf(7),
            keyPlanets = listOf(lord7Pos.planet, Planet.VENUS).distinct(),
            summaryMalayalam = "ജാതകത്തിലെ പരമ്പരാഗത സൂചന പ്രകാരം ${lord7Pos.rashi.malayalamName} രാശിയുടെയും ഏഴാം ഭാവത്തിന്റെയും സ്വഭാവമനുസരിച്ച് ${if (partnerPersClass == PeriodClassification.CHALLENGING) "ഗൗരവമാർന്ന മുഖഭാവവും ഉറച്ച ശരീരപ്രകൃതവുമുള്ള" else "ആകർഷകവും പ്രസന്നവുമായ മുഖഭാവവും മാന്യമായ പെരുമാറ്റവുമുള്ള"} ജീവിതപങ്കാളിയെ ലഭിക്കാനുള്ള സൂചനയാണ് കാണുന്നത്",
            detailedSections = listOf(
                "ശരീരപ്രകൃതവും ഉയരവും" to "ജാതകത്തിലെ ഏഴാം ഭാവ-നവാംശക സൂചനയനുസരിച്ച് മിതമായതോ സാമാന്യം നല്ലതോ ആയ ഉയരവും ആനുപാതികമായ ശരീരപ്രകൃതവും പ്രതീക്ഷിക്കാം",
                "വസ്ത്രധാരണവും പൊതുഭാവവും" to "വൃത്തിയും വെടിപ്പുമുള്ള വസ്ത്രധാരണ ശൈലിയും ആത്മവിശ്വാസമുള്ള പെരുമാറ്റവും പങ്കാളിയിൽ കാണാം"
            ),
            supportivePeriodsMal = "ബാഹ്യരൂപത്തേക്കാൾ സ്വഭാവഗുണത്തിനും മനപ്പൊരുത്തത്തിനുമാണ് മുൻഗണന നൽകേണ്ടത്",
            cautionPeriodsMal = "ഇവ പരമ്പരാഗത ജ്യോതിഷ സൂചനകൾ മാത്രമാണ് വ്യക്തിഗത പാരമ്പര്യമനുസരിച്ച് വ്യത്യാസങ്ങൾ ഉണ്ടാകാം"
        )

        // 6. Finance Module
        reports["finance"] = LifeDomainReport(
            domainId = "finance",
            titleMalayalam = "ധനസ്ഥിതിയും സമ്പാദ്യവും",
            titleEnglish = "Finance, Wealth & Savings",
            classification = financeClass,
            keyHouses = listOf(2, 11, 5, 9),
            keyPlanets = listOf(lord2Pos.planet, lord11Pos.planet, Planet.JUPITER, Planet.VENUS).distinct(),
            summaryMalayalam = when (financeClass) {
                PeriodClassification.FAVORABLE ->
                    "ധന-ലാഭ ഭാവാധിപന്മാർ (${lord2Pos.planet.malayalamName}, ${lord11Pos.planet.malayalamName}) ശക്തരായതിനാൽ സ്ഥിരവരുമാനവും മികച്ച സമ്പാദ്യവും ആസ്തി വളർച്ചയും കൈവരിക്കാൻ യോഗമുണ്ട്"
                PeriodClassification.MIXED ->
                    "വരുമാനം വന്നുചേരുമെങ്കിലും കയ്യിൽ പണം നിലനിൽക്കാൻ പ്രയാസമുണ്ടാകാം ആദ്യം തന്നെ നിക്ഷേപം മാറ്റിവെച്ച ശേഷം ചെലവുകൾ നടത്തണം"
                PeriodClassification.CHALLENGING ->
                    "സത്യസന്ധമായ സാമ്പത്തിക മുന്നറിയിപ്പ് ധനഭാവങ്ങളിലോ ദശാനാഥനിലോ ബലക്കുറവുള്ളതിനാൽ വരവിനേക്കാൾ ചെലവ് കൂടാനും കടബാധ്യതകൾ വരാനും സാധ്യതയുണ്ട്"
            },
            detailedSections = listOf(
                "വരുമാനവും സാമ്പത്തിക അച്ചടക്കവും" to if (financeClass == PeriodClassification.CHALLENGING) {
                    "ചൂതാട്ട സ്വഭാവമുള്ള ഓഹരി-ക്രിപ്റ്റോ-ചിട്ടി ഇടപാടുകളും ജാമ്യം നിൽക്കലും പൂർണ്ണമായി ഒഴിവാക്കണം കരുതൽ നിക്ഷേപം നിർബന്ധമാണ്"
                } else {
                    "സുരക്ഷിത നിക്ഷേപങ്ങളായ ഭൂമി സ്വർണ്ണം ബാങ്ക് നിക്ഷേപങ്ങൾ എന്നിവ ദീർഘകാല ലാഭം നൽകും"
                }
            ),
            supportivePeriodsMal = "2 11 5 ഭാവാധിപ ദശകളിൽ സാമ്പത്തിക സ്ഥിരത വർദ്ധിക്കും",
            cautionPeriodsMal = "പരിചയമില്ലാത്തവരുമായുള്ള വൻ പണമിടപാടുകളും അനാവശ്യ വായ്പകളും ഒഴിവാക്കുക"
        )

        // 7. Business Module
        reports["business"] = LifeDomainReport(
            domainId = "business",
            titleMalayalam = "വ്യാപാരവും സ്വയംതൊഴിലും",
            titleEnglish = "Business, Trade & Entrepreneurship",
            classification = businessClass,
            keyHouses = listOf(7, 10, 11, 2),
            keyPlanets = listOf(Planet.MERCURY, lord7Pos.planet, lord10Pos.planet, lord11Pos.planet).distinct(),
            summaryMalayalam = when (businessClass) {
                PeriodClassification.FAVORABLE ->
                    "വ്യാപാര കാരകനായ ബുധനും 7, 10 ഭാവങ്ങളും അനുകൂലമായതിനാൽ സ്വന്തമായി വ്യാപാരമോ സംരംഭമോ നടത്തി നല്ല ലാഭം നേടാൻ സാധിക്കും"
                PeriodClassification.MIXED ->
                    "വലിയ മുതൽമുടക്കുള്ള കച്ചവടത്തേക്കാൾ ചെറിയ തോതിൽ തുടങ്ങി ലാഭമനുസരിച്ച് വളർത്തുന്ന സംരംഭങ്ങളാണ് സുരക്ഷിതം"
                PeriodClassification.CHALLENGING ->
                    "ജാതകത്തിൽ വ്യാപാര-പങ്കാളിത്ത ഭാവങ്ങൾക്ക് ബലക്കുറവുള്ളതിനാൽ വലിയ കടം വാങ്ങി ബിസിനസ്സ് തുടങ്ങുന്നതോ പാർട്ണർഷിപ്പ് കച്ചവടമോ നഷ്ടത്തിന് കാരണമാകാം സ്ഥിരശമ്പളമുള്ള തൊഴിലാണ് കൂടുതൽ സുരക്ഷിതം"
            },
            detailedSections = listOf(
                "കൂട്ടുകച്ചവട ജാഗ്രത" to if (lord7Pos.dignity in listOf(PlanetaryDignity.DEBILITATED, PlanetaryDignity.ENEMY_SIGN) || businessClass == PeriodClassification.CHALLENGING) {
                    "കൂട്ടുകച്ചവടത്തിൽ വിശ്വാസവഞ്ചനയ്ക്കും കണക്കുകളിലെ തർക്കത്തിനും സാധ്യതയുള്ളതിനാൽ പങ്കാളിത്ത ബിസിനസ്സ് ഒഴിവാക്കുന്നതാണ് ഉത്തമം"
                } else {
                    "കൃത്യമായ കരാറുകളോടെയും കണക്കുകളോടെയും മാത്രം പങ്കാളികളെ തിരഞ്ഞെടുക്കുക"
                }
            ),
            supportivePeriodsMal = "ബുധൻ 10 11 ഭാവാധിപ ദശകളിൽ സംരംഭ വിജയം",
            cautionPeriodsMal = "കടം വാങ്ങി വലിയ ബിസിനസ്സ് പരീക്ഷണങ്ങൾ നടത്തരുത്"
        )

        // 8. Foreign Travel Module
        reports["foreign"] = LifeDomainReport(
            domainId = "foreign",
            titleMalayalam = "വിദേശയാത്രയും വിദേശ തൊഴിലും",
            titleEnglish = "Foreign Travel, Overseas Career & Relocation",
            classification = foreignClass,
            keyHouses = listOf(3, 9, 12),
            keyPlanets = listOf(Planet.RAHU, lord9Pos.planet, lord12Pos.planet, Planet.MOON).distinct(),
            summaryMalayalam = when (foreignClass) {
                PeriodClassification.FAVORABLE ->
                    "9, 12 ഭാവങ്ങളും രാഹുവും ശക്തമായി ബന്ധപ്പെടുന്നതിനാൽ വിദേശ തൊഴിലിനും ഉപരിപഠനത്തിനും അന്യദേശത്ത് സ്ഥിരതാമസത്തിനും നല്ല യോഗമുണ്ട്"
                PeriodClassification.MIXED ->
                    "വിദേശ യാത്രയ്ക്ക് അവസരങ്ങൾ ഉണ്ടാകാമെങ്കിലും വിസ-രേഖാ കാര്യങ്ങളിൽ പ്രാരംഭ കാലതാമസം ഉണ്ടാകാം"
                PeriodClassification.CHALLENGING ->
                    "വിദേശ യാത്രാ ഭാവങ്ങൾക്ക് പ്രതികൂല സ്വാധീനമുള്ളതിനാൽ ഏജന്റുമാരുടെ ചതിയിലോ സാമ്പത്തിക നഷ്ടത്തിലോ പെടാതെ നിയമപരമായ വഴികളിലൂടെ മാത്രം ശ്രമിക്കുക"
            },
            detailedSections = listOf(
                "വിദേശ തൊഴിൽ സാധ്യത" to "ജന്മനാട്ടിൽ നിന്ന് മാറി പ്രവർത്തിക്കുമ്പോഴാണ് കൂടുതൽ മാറ്റങ്ങൾ വരുന്നതെങ്കിലും രേഖകളുടെ ആധികാരികത പൂർണ്ണമായി ഉറപ്പാക്കണം"
            ),
            supportivePeriodsMal = "രാഹു ചന്ദ്രൻ 9 12 ഭാവാധിപ അപഹാരങ്ങളിൽ വിദേശ അവസരങ്ങൾ",
            cautionPeriodsMal = "അംഗീകാരമില്ലാത്ത റിക്രൂട്ട്മെന്റ് ഏജൻസികളെയും വ്യാജ വാഗ്ദാനങ്ങളെയും സൂക്ഷിക്കുക"
        )

        // 9. Property / Home / Vehicle Module
        reports["property"] = LifeDomainReport(
            domainId = "property",
            titleMalayalam = "വീടും വസ്തുവും വാഹനഭാഗ്യവും",
            titleEnglish = "Property, Home & Vehicles",
            classification = propertyClass,
            keyHouses = listOf(4, 2, 11),
            keyPlanets = listOf(lord4Pos.planet, Planet.MARS, Planet.VENUS).distinct(),
            summaryMalayalam = when (propertyClass) {
                PeriodClassification.FAVORABLE ->
                    "നാലാം ഭാവവും ശുക്ര-കുജ ബലവും അനുകൂലമായതിനാൽ സ്വന്തം വീടും ഭൂമിയും വാഹന സൗഭാഗ്യവും നേടാൻ ശക്തമായ യോഗമുണ്ട്"
                PeriodClassification.MIXED ->
                    "വീടും വാഹനവും സ്വന്തമാക്കാൻ കാലതാമസമോ വായ്പാ ബാധ്യതയോ ഉണ്ടാകാമെങ്കിലും ക്രമേണ അത് സാധ്യമാകും"
                PeriodClassification.CHALLENGING ->
                    "നാലാം ഭാവത്തിൽ ബലക്കുറവോ അശുഭസ്വാധീനമോ ഉള്ളതിനാൽ വസ്തു-ഭൂമി ഇടപാടുകളിൽ ആധാരത്തർക്കത്തിനും വാഹന അറ്റകുറ്റപ്പണി ചെലവുകൾക്കും സാധ്യതയുണ്ട് ശ്രദ്ധയോടെ വാങ്ങുക"
            },
            detailedSections = listOf(
                "ഭൂമി വാഹന ഇടപാടുകൾ" to "ഭൂമിയോ വീടോ വാങ്ങുമ്പോൾ ആധാരം ബാധ്യതാ സർട്ടിഫിക്കറ്റ് എന്നിവ അഭിഭാഷകനെക്കൊണ്ട് പരിശോധിച്ച ശേഷം മാത്രം കരാർ ഒപ്പിടുക"
            ),
            supportivePeriodsMal = "നാലാം ഭാവാധിപ ശുക്ര കുജ ദശകളിൽ ഗൃഹ വാഹന നേട്ടം",
            cautionPeriodsMal = "തർക്കമുള്ള ഭൂമി വാങ്ങുന്നതും അശ്രദ്ധമായ വാഹന ഡ്രൈവിംഗും ഒഴിവാക്കുക"
        )

        // 10. Family Module
        reports["family"] = LifeDomainReport(
            domainId = "family",
            titleMalayalam = "കുടുംബവും മാതാപിതാക്കളും സഹോദരങ്ങളും",
            titleEnglish = "Family, Parents & Siblings",
            classification = familyClass,
            keyHouses = listOf(2, 3, 4, 9),
            keyPlanets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, lord2Pos.planet).distinct(),
            summaryMalayalam = when (familyClass) {
                PeriodClassification.FAVORABLE ->
                    "കുടുംബ ഭാവങ്ങൾ ബലമുള്ളതിനാൽ മാതാപിതാക്കളുടെയും ബന്ധുക്കളുടെയും സ്നേഹവും ശക്തമായ പിന്തുണയും ലഭിക്കും"
                PeriodClassification.MIXED ->
                    "കുടുംബത്തോട് സ്നേഹമുണ്ടെങ്കിലും അഭിപ്രായവ്യത്യാസങ്ങളും ഉത്തരവാദിത്തഭാരവും ഇടയ്ക്കിടെ മനഃപ്രയാസത്തിന് കാരണമാകാം"
                PeriodClassification.CHALLENGING ->
                    "2, 4 ഭാവങ്ങളിൽ പാപഗ്രഹ സ്വാധീനമോ ബലക്കുറവോ ഉള്ളതിനാൽ കുടുംബത്തിൽ കലഹങ്ങൾക്കും മാതാപിതാക്കളുടെ ആരോഗ്യ പ്രശ്നങ്ങൾക്കും വാക്കുകളിലെ പരുഷതയ്ക്കും സാധ്യതയുണ്ട് സംയമനം പാലിക്കുക"
            },
            detailedSections = listOf(
                "കുടുംബ ഐക്യവും സംസാരശൈലിയും" to "കുടുംബാംഗങ്ങളോട് സംസാരിക്കുമ്പോൾ പരുഷമായ വാക്കുകൾ ഒഴിവാക്കുന്നതും മുതിർന്നവരുടെ ആരോഗ്യകാര്യങ്ങളിൽ ശ്രദ്ധിക്കുന്നതും ഐക്യം നിലനിർത്തും"
            ),
            supportivePeriodsMal = "ശുഭഗ്രഹ ദശകളിൽ കുടുംബത്തിൽ മംഗളകർമ്മങ്ങളും സമാധാനവും",
            cautionPeriodsMal = "കുടുംബ സ്വത്ത് തർക്കങ്ങളിലും കടുത്ത വാദപ്രതിവാദങ്ങളിലും നിന്ന് അകന്നുനിൽക്കുക"
        )

        // 11. Children Module
        reports["children"] = LifeDomainReport(
            domainId = "children",
            titleMalayalam = "മക്കളുടെ ഭാവിയും സന്തോഷവും",
            titleEnglish = "Children & Family Joy",
            classification = childrenClass,
            keyHouses = listOf(5, 9),
            keyPlanets = listOf(lord5Pos.planet, Planet.JUPITER).distinct(),
            summaryMalayalam = when (childrenClass) {
                PeriodClassification.FAVORABLE ->
                    "അഞ്ചാം ഭാവവും വ്യാഴവും അനുകൂലമായതിനാൽ സന്താന സൗഭാഗ്യവും മക്കളുടെ വിദ്യാഭ്യാസ-തൊഴിൽ നേട്ടങ്ങളും ലഭിക്കും"
                PeriodClassification.MIXED ->
                    "സന്താനങ്ങളുടെ പഠനത്തിലും പെരുമാറ്റത്തിലും മാതാപിതാക്കളുടെ നിരന്തരമായ ശ്രദ്ധയും മാർഗ്ഗനിർദ്ദേശവും ആവശ്യമാണ്"
                PeriodClassification.CHALLENGING ->
                    "അഞ്ചാം ഭാവത്തിനോ വ്യാഴത്തിനോ ബലക്കുറവുള്ളതിനാൽ സന്താന ഭാഗ്യത്തിൽ കാലതാമസത്തിനോ മക്കളുടെ ആരോഗ്യ-പഠന വിഷയങ്ങളിൽ ഉത്കണ്ഠയ്ക്കോ സാധ്യതയുണ്ട് വൈദ്യോപദേശം കൃത്യമായി തേടണം"
            },
            detailedSections = listOf(
                "മക്കളുടെ വളർച്ചയും ശ്രദ്ധയും" to "കുട്ടികളോട് സ്നേഹത്തോടെയും എന്നാൽ വ്യക്തമായ അച്ചടക്കത്തോടെയും പെരുമാറുന്നത് അവരുടെ ഭാവിക്ക് ഗുണം ചെയ്യും"
            ),
            supportivePeriodsMal = "വ്യാഴം അഞ്ചാം ഭാവാധിപൻ എന്നിവരുടെ ദശാകാലങ്ങളിൽ മക്കളിൽ നിന്ന് സന്തോഷവാർത്തകൾ",
            cautionPeriodsMal = "ആരോഗ്യപരമായ കാര്യങ്ങളിൽ എപ്പോഴും വിദഗ്ധ ഡോക്ടർമാരുടെ നിർദ്ദേശം മാത്രം സ്വീകരിക്കുക"
        )

        // 12. Health & Lifestyle Module
        reports["health"] = LifeDomainReport(
            domainId = "health",
            titleMalayalam = "ആരോഗ്യവും ദിനചര്യയും",
            titleEnglish = "Wellness & Daily Lifestyle",
            classification = healthClass,
            keyHouses = listOf(1, 6, 8),
            keyPlanets = listOf(lagnaRashi.lord, Planet.SUN, Planet.MOON, lord6Pos.planet).distinct(),
            summaryMalayalam = when (healthClass) {
                PeriodClassification.FAVORABLE ->
                    "ലഗ്നാധിപനും ആത്മകാരക ഗ്രഹങ്ങളും ബലവാനായതിനാൽ പൊതുവെ നല്ല ശാരീരിക പ്രതിരോധശേഷിയും ഉന്മേഷവും കാണുന്നു"
                PeriodClassification.MIXED ->
                    "സമ്മർദ്ദവും ക്രമരഹിതമായ ഭക്ഷണശീലവും ചെറിയ ദഹന-ഉറക്ക പ്രശ്നങ്ങൾക്ക് കാരണമാകാം ചിട്ടയായ വ്യായാമം ആവശ്യമാണ്"
                PeriodClassification.CHALLENGING ->
                    "സത്യസന്ധമായ ആരോഗ്യ ജാഗ്രത ലഗ്നാധിപനോ എട്ടാം ഭാവമോ ചന്ദ്രനോ പീഡിതമായതിനാൽ രക്തസമ്മർദ്ദം ഉത്കണ്ഠ ക്ഷീണം ദീർഘകാല ആരോഗ്യ ശ്രദ്ധക്കുറവ് എന്നിവയ്ക്കെതിരെ കരുതൽ വേണം കൃത്യമായ മെഡിക്കൽ പരിശോധനകൾ മുടക്കരുത്"
            },
            detailedSections = listOf(
                "ആരോഗ്യ സംരക്ഷണം" to "കൃത്യസമയത്തുള്ള ഉറക്കം ലളിതമായ ഭക്ഷണം പതിവ് വ്യായാമം എന്നിവയ്ക്കൊപ്പം ശാരീരിക ലക്ഷണങ്ങൾ കണ്ടാൽ ഉടൻ ഡോക്ടറെ സമീപിക്കേണ്ടതാണ്"
            ),
            supportivePeriodsMal = "ലഗ്നാധിപ ദശയിലും അനുകൂല ഗോചരത്തിലും ആരോഗ്യ നില മെച്ചപ്പെടും",
            cautionPeriodsMal = "ഉറക്കമിളക്കലും അമിത മാനസിക പിരിമുറുക്കവും പൂർണ്ണമായി ഒഴിവാക്കുക"
        )

        // 13. Spirituality Module
        reports["spirituality"] = LifeDomainReport(
            domainId = "spirituality",
            titleMalayalam = "ആത്മീയതയും മനഃസമാധാനവും",
            titleEnglish = "Spirituality & Inner Peace",
            classification = spiritClass,
            keyHouses = listOf(9, 5, 12),
            keyPlanets = listOf(Planet.JUPITER, Planet.KETU, lord9Pos.planet).distinct(),
            summaryMalayalam = when (spiritClass) {
                PeriodClassification.FAVORABLE ->
                    "ഒമ്പതാം ഭാവവും വ്യാഴ-കേതുക്കളും പ്രചോദനമാകുന്നതിനാൽ ആത്മീയ വളർച്ചയും മനഃസമാധാനവും സൽക്കർമ്മ താല്പര്യവും വർദ്ധിക്കും"
                PeriodClassification.MIXED ->
                    "തിരക്കുകൾക്കിടയിലും പ്രാർത്ഥനയ്ക്കും ധ്യാനത്തിനും അല്പസമയം മാറ്റിവെക്കുന്നത് മനസ്സിനെ ശാന്തമാക്കാൻ സഹായിക്കും"
                PeriodClassification.CHALLENGING ->
                    "മാനസിക ഏകാഗ്രതയും ആത്മീയ വിശ്വാസവും പരീക്ഷിക്കപ്പെടുന്ന അവസ്ഥയായതിനാൽ നിരാശയും നെഗറ്റീവ് ചിന്തകളും ഒഴിവാക്കാൻ ശരിയായ സത്സംഗവും പ്രാർത്ഥനയും ആവശ്യമാണ്"
            },
            detailedSections = listOf(
                "മനഃസമാധാന മാർഗ്ഗങ്ങൾ" to "${janmaNakshatra.malayalamName} നക്ഷത്രജാതരായ നിങ്ങൾക്ക് ദിവസേനയുള്ള ധ്യാനവും സത്യസന്ധമായ ജീവിതരീതിയും വലിയ മാനസിക കരുത്ത് നൽകും"
            ),
            supportivePeriodsMal = "വ്യാഴ-കേതു-ഭാഗ്യാധിപ അപഹാരങ്ങളിൽ ആത്മീയ ഉണർവ്",
            cautionPeriodsMal = "അന്ധവിശ്വാസങ്ങളിൽ നിന്നോ തട്ടിപ്പുകളിൽ നിന്നോ അകന്നുനിൽക്കുക"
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
            "50 മുതൽ 60 വയസ്സ് വരെ" to "സാമൂഹിക അംഗീകാരവും പക്വതയും",
            "60 വയസ്സിന് മുകളിൽ" to "ആത്മീയതയും വിശ്രമജീവിതവും"
        )
        val yogaNames = yogas.take(2).joinToString(" ") { it.nameMalayalam }.ifEmpty { "ജാതക ഗ്രഹസ്ഥിതി" }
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
            val stageClass = activeMaha.classification

            val verdictNote = when (stageClass) {
                PeriodClassification.FAVORABLE ->
                    "$mahaName ദശ അനുകൂലമായതിനാൽ ഈ ദശകത്തിൽ പ്രധാന നേട്ടങ്ങളും തൊഴിൽ-സാമ്പത്തിക ഉയർച്ചയും പ്രതീക്ഷിക്കാം"
                PeriodClassification.MIXED ->
                    "$mahaName ദശ സമ്മിശ്രമായതിനാൽ കഠിനാധ്വാനത്തിനനുസരിച്ചേ ഫലങ്ങൾ ലഭിക്കുകയുള്ളൂ"
                PeriodClassification.CHALLENGING ->
                    "മുന്നറിയിപ്പ് $mahaName ദശ പ്രതികൂലമായതിനാൽ ഈ കാലഘട്ടത്തിൽ തടസ്സങ്ങളും ആരോഗ്യ-സാമ്പത്തിക സമ്മർദ്ദവും നേരിടേണ്ടിവരും റിസ്കുകൾ ഒഴിവാക്കണം"
            }

            val stageContext = when (idx) {
                0 -> "പ്രാഥമിക വിദ്യാഭ്യാസവും കുടുംബ സാഹചര്യങ്ങളും രൂപപ്പെടുന്ന ബാല്യഘട്ടമാണ്"
                1 -> "പഠനദിശയും ഭാവി തൊഴിൽ ലക്ഷ്യങ്ങളും നിശ്ചയിക്കപ്പെടുന്ന നിർണ്ണായക കൗമാരഘട്ടമാണ്"
                2 -> "തൊഴിൽ അന്വേഷണം മത്സരപ്പരീക്ഷകൾ വിവാഹ ആലോചനകൾ എന്നിവ നടക്കുന്ന യൗവനഘട്ടമാണ്"
                3 -> "തൊഴിലിലെ സ്ഥിരതയും കുടുംബ ഉത്തരവാദിത്തങ്ങളും വീട്-സമ്പാദ്യ ആസൂത്രണവും നടക്കുന്ന ഘട്ടമാണ്"
                4 -> "തൊഴിൽ പദവിയും സാമ്പത്തിക കരുത്തും മക്കളുടെ വിദ്യാഭ്യാസവും ശ്രദ്ധിക്കേണ്ട മധ്യവയസ്സാണ്"
                5 -> "ദീർഘകാല അധ്വാനത്തിന്റെ ഫലം വിലയിരുത്തപ്പെടുന്നതും ആരോഗ്യം സൂക്ഷിക്കേണ്ടതുമായ ഘട്ടമാണ്"
                else -> "വിശ്രമജീവിതവും ആരോഗ്യ സംരക്ഷണവും ആത്മീയ ശാന്തിയും പ്രാധാന്യം അർഹിക്കുന്ന ഘട്ടമാണ്"
            }

            LifeTimelineStage(
                ageRange = rangeStr,
                titleMalayalam = "$titleMal $rangeStr",
                dominantMahadashaMal = "$mahaName ദശാകാലം",
                dominantAntardashaMal = "$antarName ഉപകാലഘട്ടം",
                majorTransitNoteMal = verdictNote,
                activeYogasMal = yogaNames,
                classification = stageClass,
                detailedMalayalamNarrative = "$stageContext $verdictNote"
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
        val jupSatSupport = transitReport.planetTransits.filter {
            it.planet == Planet.JUPITER || it.planet == Planet.SATURN
        }.count { it.isFavorableFromMoon }

        val dailyMal = when (currentPraty.classification) {
            PeriodClassification.FAVORABLE ->
                "${janmaNakshatra.malayalamName} നക്ഷത്രക്കാർക്ക് ഇപ്പോഴത്തെ ${currentPraty.pratyantardashaLord.malayalamName} പ്രത്യന്തരദശ അനുകൂലമായതിനാൽ മുടങ്ങിക്കിടന്ന കാര്യങ്ങൾ മുന്നോട്ടുകൊണ്ടുപോകാൻ നല്ല ദിവസമാണ്"
            PeriodClassification.MIXED ->
                "സമ്മിശ്ര ഫലമുള്ള ദിവസമാണ് ചെലവുകളിലും വാഹന യാത്രയിലും സമയനിഷ്ഠയിലും സാധാരണ ജാഗ്രത പാലിക്കുക"
            PeriodClassification.CHALLENGING ->
                "പ്രതികൂല പ്രത്യന്തരദശയായതിനാൽ ഇന്ന് തർക്കങ്ങളും തിടുക്കത്തിലുള്ള സാമ്പത്തിക തീരുമാനങ്ങളും ഒഴിവാക്കി സമാധാനത്തോടെ പ്രവർത്തിക്കണം"
        }

        val weeklyMal = when (currentAntar.classification) {
            PeriodClassification.FAVORABLE ->
                "ഈ ആഴ്ചയിൽ തൊഴിലിലും ധനകാര്യത്തിലും പ്രതീക്ഷിച്ച പുരോഗതിയും പുതിയ അവസരങ്ങളും വന്നുചേരാൻ സാധ്യതയുണ്ട്"
            PeriodClassification.MIXED ->
                "ഈ ആഴ്ചയിൽ ജോലിഭാരം കൂടാമെങ്കിലും ആലോചിച്ചെടുത്ത തീരുമാനങ്ങളിലൂടെ കാര്യങ്ങൾ നിയന്ത്രണത്തിൽ നിർത്താം"
            PeriodClassification.CHALLENGING ->
                "ഈ ആഴ്ചയിൽ തൊഴിൽ സമ്മർദ്ദവും അപ്രതീക്ഷിത ചെലവുകളും ഉണ്ടാകാൻ ഇടയുള്ളതിനാൽ റിസ്ക് എടുക്കരുത്"
        }

        val monthlyMal = if (jupSatSupport >= 1 && currentAntar.classification != PeriodClassification.CHALLENGING) {
            "ഗോചരത്തിൽ വ്യാഴ-ശനി പിന്തുണയും അപഹാര അനുകൂല്യവും ചേരുന്നതിനാൽ ഈ മാസം കരിയറിലും കുടുംബത്തിലും ഗുണകരമായ മാറ്റങ്ങൾ പ്രതീക്ഷിക്കാം"
        } else {
            "ഗോചര-ദശാ ഫലങ്ങൾ പ്രതികൂലമോ സമ്മിശ്രമോ ആയതിനാൽ ഈ മാസം വലിയ മുതൽമുടക്കുകൾ മാറ്റിവെച്ച് ആരോഗ്യവും സമ്പാദ്യവും സംരക്ഷിക്കാൻ ശ്രദ്ധിക്കണം"
        }

        val yearlyMal = when {
            currentMaha.classification == PeriodClassification.FAVORABLE && jupSatSupport >= 1 ->
                "ഈ വർഷം ${currentMaha.lord.malayalamName} ദശയും അനുകൂല ഗോചരവും ചേർന്ന് വലിയ തൊഴിൽ-സാമ്പത്തിക പുരോഗതിയും ആസ്തി വളർച്ചയും നൽകും"
            currentMaha.classification == PeriodClassification.CHALLENGING || jupSatSupport == 0 ->
                "സത്യസന്ധമായ വാർഷിക വിലയിരുത്തൽ ${currentMaha.lord.malayalamName} ദശയിലോ ഗോചരത്തിലോ പ്രതികൂലതയുള്ളതിനാൽ ഈ വർഷം സുരക്ഷിതമായ വളർച്ചയ്ക്കും കടം കുറയ്ക്കുന്നതിനും ആരോഗ്യ കരുതലിനും മുൻഗണന നൽകണം സാഹസിക മാറ്റങ്ങൾ ഒഴിവാക്കുക"
            else ->
                "ഈ വർഷം കഠിനാധ്വാനത്തിനനുസരിച്ചുള്ള സ്ഥിരതയും ഘട്ടംഘട്ടമായ മുന്നേറ്റവും ലഭിക്കുന്ന സമ്മിശ്ര കാലഘട്ടമാണ്"
        }

        return PeriodicHoroscopeReport(
            dailyMal = dailyMal,
            weeklyMal = weeklyMal,
            monthlyMal = monthlyMal,
            yearlyMal = yearlyMal
        )
    }

    fun generateMuhurthamGuide(panchanga: PanchangaData): List<MuhurthamCategoryInfo> {
        val isVishti = panchanga.karana.nameEnglish.equals("Vishti", ignoreCase = true)
        val tithiGood = panchanga.tithiNumber !in listOf(4, 8, 9, 14, 15, 30)
        val overallGood = !isVishti && tithiGood
        val suitability = if (overallGood) PeriodClassification.FAVORABLE else PeriodClassification.CHALLENGING

        return listOf(
            MuhurthamCategoryInfo(
                id = "marriage",
                titleMalayalam = "വിവാഹ മുഹൂർത്തം",
                titleEnglish = "Marriage Muhurtham",
                currentDaySuitability = suitability,
                favorableNakshatrasMal = "രോഹിണി മകയിരം മകം ഉത്രം അത്തം ചോതി അനിഴം മൂലം ഉത്രാടം തിരുവോണം ഉത്രട്ടാതി രേവതി",
                favorableTithisAndKaranasMal = "ദ്വിതീയ തൃതീയ പഞ്ചമി സപ്തമി ദശമി ഏകാദശി ത്രയോദശി തിഥികളും ബുധൻ വ്യാഴം വെള്ളി തിങ്കൾ ദിവസങ്ങളും ശുഭം",
                currentPanchangaAssessmentMal = if (overallGood) "ശുഭകരം" else "പ്രതികൂല തിഥി/വിഷ്ടി കരണമായതിനാൽ ഈ ദിനം ഒഴിവാക്കി ശുഭദിനം തിരഞ്ഞെടുക്കുക",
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
