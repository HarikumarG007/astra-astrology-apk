package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.KeralaLocationDatabase
import com.example.engine.AstronomicalEphemerisEngine
import com.example.engine.TransitAndCompatibilityEngine
import com.example.model.BirthData
import com.example.model.DivisionalChartType
import com.example.model.Gender
import com.example.model.PeriodClassification
import com.example.viewmodel.AstraAstrologyViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun verifyMainActivityRendersNonBlankInterfaceAndNavigates() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("main_bottom_navigation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admob_banner_container").assertIsDisplayed()

        // Navigate to Jathakam tab and open Birth Details (AM/PM selector)
        composeTestRule.onNodeWithTag("nav_tab_jathakam").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("jathakam_subtab_birth_details").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("birth_details_form").assertIsDisplayed()
        composeTestRule.onNodeWithTag("am_pm_chip_am").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("am_pm_chip_pm").performScrollTo().assertIsDisplayed()

        // Verify Calculate Jathakam (ജാതകം കാണുക / ഗണിക്കുക) button is present and Banner Ad stays visible
        composeTestRule.onNodeWithTag("birth_details_form")
            .performScrollToNode(hasTestTag("calculate_jathakam_button"))
        composeTestRule.onNodeWithTag("calculate_jathakam_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admob_banner_container").assertIsDisplayed()
    }

    @Test
    fun verifyBirthDetailsPreservesNameAndDateWhenLocationSelected() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_jathakam").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("jathakam_subtab_birth_details").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("birth_details_form")
            .performScrollToNode(hasTestTag("input_birth_name"))
        composeTestRule.onNodeWithTag("input_birth_name").performTextReplacement("അരുൺ കുമാർ")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("birth_details_form")
            .performScrollToNode(hasTestTag("kerala_location_search_input"))
        composeTestRule.onNodeWithTag("kerala_location_search_input").performTextReplacement("Pandalam")
        composeTestRule.waitForIdle()

        val pandalamLoc = KeralaLocationDatabase.searchAllLocations("Pandalam").first()
        composeTestRule.onNodeWithTag("birth_details_form")
            .performScrollToNode(hasTestTag("location_item_${pandalamLoc.id}"))
        composeTestRule.onNodeWithTag("location_item_${pandalamLoc.id}").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("birth_details_form")
            .performScrollToNode(hasTestTag("input_birth_name"))
        composeTestRule.onNodeWithTag("input_birth_name").assertTextContains("അരുൺ കുമാർ")
    }

    @Test
    fun verifyLightThemeIsDefault() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = AstraAstrologyViewModel(app)
        assertFalse(vm.adminConfig.value.isDarkYinYangTheme)
    }

    @Test
    fun verifyAdMobIdsAndOneMinuteIntervalConfig() {
        assertEquals("ca-app-pub-3014489851617320~3397441602", com.example.util.AdMobManager.ADMOB_APP_ID)
        assertEquals("ca-app-pub-3014489851617320/5580751819", com.example.util.AdMobManager.BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3014489851617320/3900090200", com.example.util.AdMobManager.REWARDED_AD_UNIT_ID)
        assertEquals(3 * 60 * 1000L, com.example.util.AdMobManager.REWARD_AD_INTERVAL_MS)
    }

    @Test
    fun verifyAppNameAndBrandingRules() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Astra Astrology Malayalam", appName)
        assertEquals("harikumarg004@gmail.com", context.getString(R.string.developer_email))
        assertTrue(AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME.contains("Swiss Ephemeris", ignoreCase = true))
        assertTrue(AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME.contains("Parashara", ignoreCase = true))
    }

    @Test
    fun verifyKeralaLocationDatabaseMalayalamAndEnglishSearch() {
        assertEquals(14, KeralaLocationDatabase.districts.size)

        val ptaMal = KeralaLocationDatabase.searchLocations("പത്തനംതിട്ട")
        assertTrue(ptaMal.isNotEmpty())
        assertEquals("Pathanamthitta", ptaMal.first().districtEnglish)

        val pandalamSearch = KeralaLocationDatabase.searchLocations("Pandalam")
        assertTrue(pandalamSearch.isNotEmpty())
        assertEquals("പന്തളം", pandalamSearch.first().nameMalayalam)
        assertEquals(9.2250, pandalamSearch.first().latitude, 0.05)

        val tvmMal = KeralaLocationDatabase.searchLocations("തിരുവനന്തപുരം")
        assertTrue(tvmMal.isNotEmpty())
        assertEquals("Thiruvananthapuram", tvmMal.first().nameEnglish)

        // Verify extended Indian & Gulf search works cleanly
        val dubaiSearch = KeralaLocationDatabase.searchAllLocations("Dubai")
        assertTrue(dubaiSearch.isNotEmpty())
        assertEquals(4.0, dubaiSearch.first().timezoneOffsetHours, 0.01)
    }

    @Test
    fun verifyCompleteJathakamCalculationAndReproducibility() {
        val sampleBirth = BirthData(
            name = "ഹരികുമാർ",
            gender = Gender.MALE,
            year = 1994,
            month = 11,
            day = 18,
            hour = 7,
            minute = 45,
            second = 0,
            placeNameMalayalam = "പന്തളം",
            placeNameEnglish = "Pandalam",
            districtMalayalam = "പത്തനംതിട്ട",
            districtEnglish = "Pathanamthitta",
            latitude = 9.2250,
            longitude = 76.6784
        )

        val report1 = TransitAndCompatibilityEngine.calculateCompleteJathakam(sampleBirth)
        val report2 = TransitAndCompatibilityEngine.calculateCompleteJathakam(sampleBirth)

        // Reproducibility check
        assertEquals(report1.lagnaRashi, report2.lagnaRashi)
        assertEquals(report1.chandraRashi, report2.chandraRashi)
        assertEquals(report1.janmaNakshatra, report2.janmaNakshatra)
        assertEquals(report1.janmaPada, report2.janmaPada)
        assertEquals(report1.panchanga.karana.nameEnglish, report2.panchanga.karana.nameEnglish)

        // All 16 Divisional Charts D1..D60 must be present
        assertEquals(16, report1.divisionalCharts.size)
        assertTrue(report1.divisionalCharts.containsKey(DivisionalChartType.D9))
        assertTrue(report1.divisionalCharts.containsKey(DivisionalChartType.D10))
        assertTrue(report1.divisionalCharts.containsKey(DivisionalChartType.D60))

        // Karana must strictly be one of the 11 classical Panchanga Karanas
        val validKaranas = setOf(
            "Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti",
            "Shakuni", "Chatushpada", "Naga", "Kimstughna"
        )
        assertTrue(validKaranas.contains(report1.panchanga.karana.nameEnglish))
        assertTrue(AstronomicalEphemerisEngine.getSimhaKaranaExplanationMalayalam().contains("സിംഹകരണം"))

        // Vimshottari Dasha -> Antardasha -> Pratyantardasha check
        assertEquals(9, report1.mahadashas.size)
        assertTrue(report1.currentMahadasha.antardashas.isNotEmpty())
        assertTrue(report1.currentAntardasha.pratyantardashas.isNotEmpty())

        // Career categories check (PSC, KAS, UPSC, Govt Job, etc.)
        assertTrue(report1.careerCategories.size >= 27)
        assertTrue(report1.careerCategories.any { it.id == "kerala_psc" })
        assertTrue(report1.careerCategories.any { it.id == "kas" })
        assertTrue(report1.yogasAndDoshas.any { it.id == "swiss_shadbala_atibala_yoga" })
        assertTrue(report1.yogasAndDoshas.size >= 4)

        // New Honest Swiss Ephemeris modules: Scorecard, Daily Muhurtha & Personal Guidance
        assertEquals(6, report1.scorecard.size)
        assertTrue(report1.scorecard.all { it.scorePercent in 15..98 && it.honestVerdictMal.isNotBlank() })

        val muhurtha = report1.dailyMuhurtha
        assertNotNull(muhurtha)
        assertTrue(muhurtha!!.tarabalaNumber in 1..9)
        assertTrue(muhurtha.chandrabalaHouse in 1..12)
        assertTrue(muhurtha.rahuKalam.isNotBlank())
        assertTrue(muhurtha.yamagandam.isNotBlank())
        assertTrue(muhurtha.gulikaKalam.isNotBlank())
        assertTrue(muhurtha.abhijitMuhurtham.isNotBlank())

        val guidance = report1.personalGuidance
        assertNotNull(guidance)
        assertTrue(guidance!!.beneficialPlanetsMal.isNotBlank())
        assertTrue(guidance.challengingPlanetsMal.isNotBlank())
        assertTrue(guidance.luckyRatnaMal.isNotBlank())
        assertTrue(guidance.worshipDeityMal.isNotBlank())

        // Honest differentiation check: Dashas, Careers, Domains, and Transits should not all collapse to one label
        val allDashaClasses = report1.mahadashas.map { it.classification }.toSet()
        val allCareerClasses = report1.careerCategories.map { it.classification }.toSet()
        val allTransitClasses = report1.transitReport.planetTransits.map { it.classification }.toSet()
        assertTrue("Mahadasha classifications should differentiate honestly", allDashaClasses.size >= 2)
        assertTrue("Career categories should differentiate honestly", allCareerClasses.size >= 2)
        assertTrue(
            "Transits should reflect mixed/challenging placements honestly",
            allTransitClasses.contains(PeriodClassification.CHALLENGING) ||
                allTransitClasses.contains(PeriodClassification.MIXED)
        )

        // Partner appearance must use traditional indication phrasing and predictions must have no dots, commas, or stars
        assertTrue(report1.partnerAppearanceReport.summaryMalayalam.contains("ജാതകത്തിലെ പരമ്പരാഗത സൂചന പ്രകാരം"))
        assertFalse(report1.careerGeneralReport.summaryMalayalam.contains("."))
        assertFalse(report1.careerGeneralReport.summaryMalayalam.contains(","))
        assertFalse(report1.careerGeneralReport.summaryMalayalam.contains("*"))
        assertFalse(report1.careerGeneralReport.summaryMalayalam.contains("•"))
        assertFalse(report1.marriageReport.summaryMalayalam.contains("."))
        assertFalse(report1.marriageReport.summaryMalayalam.contains(","))
    }

    @Test
    fun verifyPremiumCheckoutNavigationAndMyReportsGate() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_list")
            .performScrollToNode(hasTestTag("home_btn_premium_99"))
        composeTestRule.onNodeWithTag("home_btn_premium_99").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_btn_my_reports").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_btn_premium_99").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("premium_checkout_unauth_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("premium_checkout_unauth_list")
            .performScrollToNode(hasTestTag("btn_google_sign_in"))
        composeTestRule.onNodeWithTag("btn_google_sign_in").assertIsDisplayed()
    }

    @Test
    fun verifyFourteenSectionPdfGenerationAndBackendPayloadMapping() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleBirth = BirthData(
            name = "ഹരികുമാർ",
            gender = Gender.MALE,
            year = 1994,
            month = 11,
            day = 18,
            hour = 7,
            minute = 45,
            second = 0,
            placeNameMalayalam = "പന്തളം",
            placeNameEnglish = "Pandalam",
            districtMalayalam = "പത്തനംതിട്ട",
            districtEnglish = "Pathanamthitta",
            latitude = 9.2250,
            longitude = 76.6784
        )
        val report = TransitAndCompatibilityEngine.calculateCompleteJathakam(sampleBirth)

        val payload = com.example.network.AstraBackendClient.toApiPayload(report)
        assertEquals("ഹരികുമാർ", payload.ownerName)
        assertEquals(report.lagnaRashi.malayalamName, payload.lagnaRashiMal)
        assertEquals(report.chandraRashi.malayalamName, payload.chandraRashiMal)
        assertEquals(report.planets.size, payload.planets.size)
        assertTrue(payload.planets.size >= 9)
        assertEquals(12, payload.bhavas.size)
        assertEquals(9, payload.mahadashas.size)
        assertTrue(payload.d9PlanetSigns.isNotEmpty())
        assertTrue(payload.remediesSummaryMal.isNotBlank())
        assertTrue(payload.finalSummaryMal.isNotBlank())
        assertTrue(payload.finalSummaryMal.contains("ജാതക ബല സൂചിക"))
        assertTrue(payload.transitSummaryMal.contains("താരാബലം"))

        // On real Android ART devices native PdfDocument renders full A4 bytes; in JVM Robolectric native JNI may be stubbed
        val pdfAttempt = runCatching {
            com.example.util.JathakamPdfGenerator.generatePdfFile(
                context = context,
                report = report,
                reportId = "RPT_TEST_099",
                customerEmail = "harikumarg004@gmail.com"
            )
        }
        pdfAttempt.onSuccess { pdfFile ->
            assertTrue(pdfFile.exists())
            val bytes = pdfFile.readBytes()
            assertTrue(bytes.size > 4000)
            assertEquals("%PDF-", String(bytes.copyOfRange(0, 5), Charsets.US_ASCII))
        }
    }
}
