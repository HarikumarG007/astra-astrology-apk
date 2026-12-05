package com.example.network

import com.example.BuildConfig
import com.example.engine.AstronomicalEphemerisEngine
import com.example.model.CompleteJathakamReport
import com.example.model.DivisionalChartType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Streaming
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ChartSignDto(
    val planetMal: String,
    val planetEng: String,
    val shortCodeMal: String,
    val rashiIndex: Int,
    val rashiMal: String,
    val degreeFormatted: String,
    val houseFromLagna: Int,
    val nakshatraMal: String,
    val pada: Int,
    val shadbalaRupas: Double,
    val shadbalaPercentage: Int,
    val dignityMal: String,
    val isRetrograde: Boolean,
    val isCombust: Boolean,
    val aspectsMal: String
)

@JsonClass(generateAdapter = true)
data class BhavaDto(
    val houseNumber: Int,
    val rashiMal: String,
    val lordMal: String,
    val occupantsMal: String,
    val aspectingMal: String,
    val bindus: Int,
    val score: Int,
    val summaryMal: String
)

@JsonClass(generateAdapter = true)
data class YogaDto(
    val nameMal: String,
    val categoryMal: String,
    val strengthMal: String,
    val isDosha: Boolean,
    val conditionsMal: String,
    val explanationMal: String,
    val dashaActivationMal: String
)

@JsonClass(generateAdapter = true)
data class DashaRowDto(
    val lordMal: String,
    val startDate: String,
    val endDate: String,
    val durationYears: Double,
    val isCurrent: Boolean,
    val interpretationMal: String
)

@JsonClass(generateAdapter = true)
data class HoroscopeApiPayload(
    val reportTitleMal: String = "പൂർണ്ണ ജാതക റിപ്പോർട്ട്",
    val ownerName: String,
    val genderMal: String,
    val birthDateFormatted: String,
    val birthTimeFormatted: String,
    val birthPlaceMalayalam: String,
    val birthPlaceEnglish: String,
    val districtMalayalam: String,
    val latitude: Double,
    val longitude: Double,
    val varaMal: String,
    val tithiMal: String,
    val pakshaMal: String,
    val nakshatraMal: String,
    val pada: Int,
    val nityaYogaMal: String,
    val karanaMal: String,
    val malayalamMasa: String,
    val samvatsaraMal: String,
    val sunriseFormatted: String,
    val sunsetFormatted: String,
    val lagnaRashiIndex: Int,
    val lagnaRashiMal: String,
    val lagnaDegreeFormatted: String,
    val chandraRashiMal: String,
    val birthDashaBalanceMal: String,
    val d9LagnaRashiIndex: Int,
    val d9LagnaRashiMal: String,
    val d9PlanetSigns: Map<String, Int>,
    val d9SummaryMal: String,
    val planets: List<ChartSignDto>,
    val bhavas: List<BhavaDto>,
    val yogas: List<YogaDto>,
    val mahadashas: List<DashaRowDto>,
    val currentMahadashaMal: String,
    val currentAntardashaMal: String,
    val currentAntardashaInterpretationMal: String,
    val careerSummaryMal: String,
    val educationSummaryMal: String,
    val marriageSummaryMal: String,
    val financeSummaryMal: String,
    val propertySummaryMal: String,
    val transitSummaryMal: String,
    val lifeTimelineSummaryMal: String,
    val remediesSummaryMal: String,
    val finalSummaryMal: String
)

@JsonClass(generateAdapter = true)
data class CreateOrderRequest(
    val amountPaise: Int = 9900,
    val currency: String = "INR",
    val gateway: String = "RAZORPAY",
    val horoscope: HoroscopeApiPayload
)

@JsonClass(generateAdapter = true)
data class CreateOrderResponse(
    val orderId: String,
    val razorpayKeyId: String,
    val amountPaise: Int,
    val currency: String,
    val receipt: String,
    val gateway: String,
    val testMode: Boolean,
    val reportId: String
)

@JsonClass(generateAdapter = true)
data class VerifyPaymentRequest(
    val orderId: String,
    val paymentId: String,
    val signature: String,
    val gateway: String = "RAZORPAY",
    val purchaseToken: String? = null,
    val horoscope: HoroscopeApiPayload
)

@JsonClass(generateAdapter = true)
data class VerifyPaymentResponse(
    val verified: Boolean,
    val paymentStatus: String,
    val reportId: String,
    val generationStatus: String,
    val emailStatus: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class GenerateReportRequest(
    val orderId: String,
    val horoscope: HoroscopeApiPayload
)

@JsonClass(generateAdapter = true)
data class BackendReportSummary(
    val reportId: String,
    val orderId: String,
    val reportName: String,
    val userName: String,
    val horoscopeOwnerName: String,
    val birthDateFormatted: String,
    val birthTimeFormatted: String,
    val birthPlaceMalayalam: String,
    val recipientEmail: String,
    val amountPaise: Int,
    val currency: String,
    val paymentStatus: String,
    val generationStatus: String,
    val emailStatus: String,
    val pageCount: Int = 0,
    val createdAtIso: String = "",
    val downloadUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class MyReportsResponse(
    val reports: List<BackendReportSummary>
)

@JsonClass(generateAdapter = true)
data class ResendEmailRequest(
    val reportId: String
)

@JsonClass(generateAdapter = true)
data class ResendEmailResponse(
    val sent: Boolean,
    val emailStatus: String,
    val message: String
)

interface AstraBackendService {

    @POST("api/payment/create-order")
    suspend fun createOrder(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateOrderRequest
    ): Response<CreateOrderResponse>

    @POST("api/payment/verify")
    suspend fun verifyPayment(
        @Header("Authorization") bearerToken: String,
        @Body request: VerifyPaymentRequest
    ): Response<VerifyPaymentResponse>

    @POST("api/report/generate")
    suspend fun generateReport(
        @Header("Authorization") bearerToken: String,
        @Body request: GenerateReportRequest
    ): Response<BackendReportSummary>

    @GET("api/report/my-reports")
    suspend fun getMyReports(
        @Header("Authorization") bearerToken: String
    ): Response<MyReportsResponse>

    @Streaming
    @GET("api/report/download")
    suspend fun downloadReportPdf(
        @Header("Authorization") bearerToken: String,
        @Query("reportId") reportId: String
    ): Response<ResponseBody>

    @POST("api/report/resend-email")
    suspend fun resendReportEmail(
        @Header("Authorization") bearerToken: String,
        @Body request: ResendEmailRequest
    ): Response<ResendEmailResponse>
}

object AstraBackendClient {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private fun resolveBaseUrl(): String {
        val raw = try {
            BuildConfig.BACKEND_BASE_URL.trim()
        } catch (_: Throwable) {
            ""
        }
        val validUrl = if (raw.startsWith("https://", ignoreCase = true) ||
            raw.startsWith("http://", ignoreCase = true)
        ) {
            raw
        } else {
            "http://10.0.2.2:8080/"
        }
        return if (validUrl.endsWith("/")) validUrl else "$validUrl/"
    }

    val service: AstraBackendService by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()

        Retrofit.Builder()
            .baseUrl(resolveBaseUrl())
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AstraBackendService::class.java)
    }

    fun toApiPayload(report: CompleteJathakamReport): HoroscopeApiPayload {
        val b = report.birthData
        val p = report.panchanga
        val d9 = report.divisionalCharts[DivisionalChartType.D9]

        val careerText = buildString {
            appendLine(report.careerGeneralReport.summaryMalayalam)
            report.careerGeneralReport.detailedSections.forEach { (h, txt) ->
                appendLine("$h: $txt")
            }
            report.careerCategories.take(8).forEach { cat ->
                appendLine("${cat.titleMalayalam} (${cat.classification.malayalamLabel}): ${cat.supportingFactorsMal}")
            }
        }

        val marriageText = buildString {
            appendLine(report.marriageReport.summaryMalayalam)
            report.marriageReport.detailedSections.forEach { (h, txt) -> appendLine("$h: $txt") }
            appendLine(report.partnerPersonalityReport.summaryMalayalam)
            appendLine(report.partnerAppearanceReport.summaryMalayalam)
        }

        val financeText = buildString {
            appendLine(report.financeReport.summaryMalayalam)
            report.financeReport.detailedSections.forEach { (h, txt) -> appendLine("$h: $txt") }
            appendLine(report.businessReport.summaryMalayalam)
        }

        val propertyText = buildString {
            appendLine(report.propertyVehicleReport.summaryMalayalam)
            report.propertyVehicleReport.detailedSections.forEach { (h, txt) -> appendLine("$h: $txt") }
            appendLine(report.foreignTravelReport.summaryMalayalam)
        }

        val transitText = buildString {
            appendLine(report.transitReport.jupiterTransitDetailedMal)
            appendLine(report.transitReport.saturnTransitDetailedMal)
            appendLine(report.transitReport.rahuKetuTransitDetailedMal)
            appendLine(report.transitReport.dashaTransitCombinedMal)
            report.dailyMuhurtha?.let { m ->
                appendLine("ഇന്നത്തെ ദിന മുഹൂർത്തം (${m.dateFormatted} • ${m.weekdayMal}): നക്ഷത്രം ${m.todayNakshatraMal}, താരാബലം ${m.tarabalaNameMal} (${m.tarabalaVerdictMal}), ചന്ദ്രബലം ${m.chandrabalaHouse}-ാം ഭാവം (${m.chandrabalaVerdictMal}). രാഹുകാലം ${m.rahuKalam}, അഭിജിത്ത് ${m.abhijitMuhurtham}.")
            }
        }

        val timelineText = buildString {
            report.lifeTimeline.forEach { stage ->
                appendLine("${stage.titleMalayalam} [${stage.classification.malayalamLabel}]: ${stage.dominantMahadashaMal}. ${stage.detailedMalayalamNarrative}")
            }
            appendLine("വാർഷിക ഫലം: ${report.periodicHoroscope.yearlyMal}")
        }

        val remediesText = buildString {
            val g = report.personalGuidance
            if (g != null) {
                appendLine("അനുകൂല ഗ്രഹങ്ങൾ: ${g.beneficialPlanetsMal}")
                appendLine("ജാഗ്രത വേണ്ട ഗ്രഹങ്ങൾ: ${g.challengingPlanetsMal}")
                appendLine("രത്ന നിർദ്ദേശം: ${g.luckyRatnaMal}")
                appendLine("ശുഭ ദിനങ്ങൾ & നിറങ്ങൾ: ${g.luckyDaysMal} • ${g.luckyColorsMal} • ദിക്ക്: ${g.luckyDirectionMal}")
                appendLine("ഇഷ്ടദേവത & ആരോഗ്യ ശ്രദ്ധ: ${g.worshipDeityMal} • ${g.healthCareFocusMal}")
                appendLine("വ്യക്തത: ${g.factualVsTraditionalNoteMal}")
            } else {
                appendLine("പരമ്പരാഗത വിശ്വാസപരമായ പരിഹാര നിർദ്ദേശങ്ങൾ (ശാസ്ത്രീയ ഗണിത വസ്തുതകളിൽ നിന്ന് വേർതിരിച്ച് മനസ്സിലാക്കുക):")
                appendLine("• ജന്മനക്ഷത്രം (${report.janmaNakshatra.malayalamName}): നക്ഷത്രവൃക്ഷമായ ${report.janmaNakshatra.vrikshaMal} പരിപാലിക്കുന്നതും പ്രാർത്ഥനയും സത്കർമ്മങ്ങളും പരമ്പരാഗതമായി ശുഭകരമായി കരുതുന്നു.")
                appendLine("• നിലവിലെ മഹാദശ (${report.currentMahadasha.lord.malayalamName}) & അപഹാരം (${report.currentAntardasha.antardashaLord.malayalamName}): ദശാനാഥന് പ്രീതികരമായ വ്രതവും ദാനധർമ്മങ്ങളും മനഃശാന്തി നൽകുന്നു.")
            }
        }

        val finalSummaryText = buildString {
            val strongYogas = report.yogasAndDoshas.filter { !it.isDosha }.take(4).joinToString(", ") { it.nameMalayalam }
            val activeDoshas = report.yogasAndDoshas.filter { it.isDosha }.joinToString(", ") { it.nameMalayalam }
            if (report.scorecard.isNotEmpty()) {
                appendLine("ജാതക ബല സൂചിക: " + report.scorecard.joinToString(" | ") { "${it.titleMalayalam} ${it.scorePercent}% (${it.classification.malayalamLabel})" })
            }
            appendLine("അനുകൂല സൂചനകൾ: ലഗ്നം ${report.lagnaRashi.malayalamName}, ചന്ദ്രരാശി ${report.chandraRashi.malayalamName}, ജന്മനക്ഷത്രം ${report.janmaNakshatra.malayalamName}. ശുഭയോഗങ്ങൾ: ${strongYogas.ifBlank { "സാധാരണ ഗ്രഹസ്ഥിതി" }}.")
            appendLine("ശ്രദ്ധിക്കേണ്ട ദോഷങ്ങളും ജാഗ്രതയും: ${activeDoshas.ifBlank { "കടുത്ത ദോഷങ്ങൾ കാണുന്നില്ല" }}. ${report.careerGeneralReport.cautionPeriodsMal} ${report.marriageReport.cautionPeriodsMal}")
            appendLine("നിലവിലെ കാലഘട്ടം: മഹാദശ ${report.currentMahadasha.lord.malayalamName} (${report.currentMahadasha.startDateFormatted} - ${report.currentMahadasha.endDateFormatted}), അപഹാരം ${report.currentAntardasha.antardashaLord.malayalamName} [${report.currentAntardasha.classification.malayalamLabel}].")
            appendLine("സത്യസന്ധമായ സംഗ്രഹം: അനുകൂല മേഖലകളിൽ ആത്മവിശ്വാസത്തോടെയും ദോഷ/ജാഗ്രതാ കാലങ്ങളിൽ വിവേകത്തോടെയും പരിശ്രമിച്ചാൽ സ്ഥിരതയുള്ള പുരോഗതി നേടാം.")
        }

        return HoroscopeApiPayload(
            ownerName = b.name,
            genderMal = b.gender.malayalam,
            birthDateFormatted = b.formattedDate,
            birthTimeFormatted = b.formattedTimeWithMalayalamPeriod,
            birthPlaceMalayalam = b.placeNameMalayalam,
            birthPlaceEnglish = b.placeNameEnglish,
            districtMalayalam = b.districtMalayalam,
            latitude = b.latitude,
            longitude = b.longitude,
            varaMal = p.varaMalayalam,
            tithiMal = "${p.tithiMalayalam} (${p.pakshaMalayalam})",
            pakshaMal = p.pakshaMalayalam,
            nakshatraMal = "${p.nakshatra.malayalamName} (പാദം ${p.nakshatraPada})",
            pada = p.nakshatraPada,
            nityaYogaMal = p.nityaYogaMalayalam,
            karanaMal = "${p.karana.nameMalayalam} (${p.karana.nameEnglish})",
            malayalamMasa = p.malayalamMasa,
            samvatsaraMal = p.samvatsaraMalayalam,
            sunriseFormatted = p.sunriseFormatted,
            sunsetFormatted = p.sunsetFormatted,
            lagnaRashiIndex = report.lagnaRashi.index,
            lagnaRashiMal = report.lagnaRashi.malayalamName,
            lagnaDegreeFormatted = AstronomicalEphemerisEngine.formatDegreeDms(report.lagnaDegreeInSign),
            chandraRashiMal = report.chandraRashi.malayalamName,
            birthDashaBalanceMal = report.birthDashaBalanceMal,
            d9LagnaRashiIndex = d9?.lagnaRashi?.index ?: report.lagnaRashi.index,
            d9LagnaRashiMal = d9?.lagnaRashi?.malayalamName ?: report.lagnaRashi.malayalamName,
            d9PlanetSigns = d9?.planetSigns?.mapKeys { it.key.shortCodeMal }?.mapValues { it.value.index } ?: emptyMap(),
            d9SummaryMal = d9?.houseSummaryMal ?: "നവാംശക ചക്രത്തിൽ ഗ്രഹങ്ങളുടെ അന്തർബലവും വിവാഹ-ധർമ്മ ഭാവങ്ങളുടെ ശക്തിയും വിലയിരുത്തുന്നു.",
            planets = report.planets.map { pos ->
                ChartSignDto(
                    planetMal = pos.planet.malayalamName,
                    planetEng = pos.planet.englishName,
                    shortCodeMal = pos.planet.shortCodeMal,
                    rashiIndex = pos.rashi.index,
                    rashiMal = pos.rashi.malayalamName,
                    degreeFormatted = pos.formattedDegree,
                    houseFromLagna = pos.houseFromLagna,
                    nakshatraMal = pos.nakshatra.malayalamName,
                    pada = pos.pada,
                    shadbalaRupas = String.format(Locale.US, "%.2f", pos.shadbalaRupas).toDouble(),
                    shadbalaPercentage = pos.shadbalaPercentage,
                    dignityMal = pos.dignity.malayalam,
                    isRetrograde = pos.isRetrograde,
                    isCombust = pos.isCombust,
                    aspectsMal = pos.aspectedHouses.joinToString(", ") { "${it}-ാം ഭാവം" }
                )
            },
            bhavas = report.bhavas.map { bh ->
                BhavaDto(
                    houseNumber = bh.houseNumber,
                    rashiMal = bh.rashi.malayalamName,
                    lordMal = bh.lord.malayalamName,
                    occupantsMal = if (bh.occupants.isEmpty()) "ഗ്രഹങ്ങളില്ല" else bh.occupants.joinToString(", ") { it.malayalamName },
                    aspectingMal = if (bh.aspectingPlanets.isEmpty()) "പ്രത്യേക ദൃഷ്ടിയില്ല" else bh.aspectingPlanets.joinToString(", ") { it.malayalamName },
                    bindus = bh.sarvashtakavargaBindus,
                    score = bh.bhavaStrengthScore,
                    summaryMal = bh.summaryMal
                )
            },
            yogas = report.yogasAndDoshas.map { y ->
                YogaDto(
                    nameMal = y.nameMalayalam,
                    categoryMal = y.categoryMal,
                    strengthMal = y.strengthClass.malayalam,
                    isDosha = y.isDosha,
                    conditionsMal = y.conditionsSatisfiedMal,
                    explanationMal = y.detailedMalayalamExplanation,
                    dashaActivationMal = y.dashaActivationMal
                )
            },
            mahadashas = report.mahadashas.map { m ->
                DashaRowDto(
                    lordMal = m.lord.malayalamName,
                    startDate = m.startDateFormatted,
                    endDate = m.endDateFormatted,
                    durationYears = m.durationYears,
                    isCurrent = m.isCurrent,
                    interpretationMal = m.detailedInterpretationMal
                )
            },
            currentMahadashaMal = "${report.currentMahadasha.lord.malayalamName} (${report.currentMahadasha.startDateFormatted} - ${report.currentMahadasha.endDateFormatted})",
            currentAntardashaMal = "${report.currentAntardasha.antardashaLord.malayalamName} (${report.currentAntardasha.startDateFormatted} - ${report.currentAntardasha.endDateFormatted})",
            currentAntardashaInterpretationMal = report.currentAntardasha.detailedInterpretationMal,
            careerSummaryMal = careerText,
            educationSummaryMal = report.educationReport.summaryMalayalam,
            marriageSummaryMal = marriageText,
            financeSummaryMal = financeText,
            propertySummaryMal = propertyText,
            transitSummaryMal = transitText,
            lifeTimelineSummaryMal = timelineText,
            remediesSummaryMal = remediesText,
            finalSummaryMal = finalSummaryText
        )
    }
}
