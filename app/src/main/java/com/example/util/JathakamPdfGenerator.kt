package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.engine.AstronomicalEphemerisEngine
import com.example.model.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates an A4 Portrait Kerala-style 14-section Malayalam Horoscope PDF report
 * with embedded Unicode Malayalam font (`noto_sans_malayalam.ttf`), Cover Page,
 * Table of Contents, page headers/footers, page numbers, visual D1 Rashi & D9 Navamsa charts,
 * planetary strength tables, 12-house analysis, validated yogas, Dashas, Career (PSC/KAS),
 * Marriage, Finance, Past-Present-Future transits, Remedies, and Final Summary.
 */
object JathakamPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 36f

    fun generatePdfFile(
        context: Context,
        report: CompleteJathakamReport,
        reportId: String = "ASTRA-${System.currentTimeMillis() / 1000}",
        customerEmail: String = ""
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, "Astra_Jathakam_${reportId}.pdf")

        val malTypeface = try {
            ResourcesCompat.getFont(context, R.font.noto_sans_malayalam) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        val boldTypeface = Typeface.create(malTypeface, Typeface.BOLD)

        val pdfDocument = PdfDocument()

        val coverTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 20f
            color = Color.rgb(122, 78, 13) // Deep Temple Bronze
        }
        val coverSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = malTypeface
            textSize = 11.5f
            color = Color.rgb(30, 58, 99) // Royal Indigo
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 11.5f
            color = Color.rgb(122, 78, 13)
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 9.8f
            color = Color.rgb(30, 58, 99)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = malTypeface
            textSize = 9.2f
            color = Color.rgb(28, 24, 18)
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = 8.2f
            color = Color.WHITE
        }
        val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = malTypeface
            textSize = 8.0f
            color = Color.rgb(28, 24, 18)
        }
        val headerFooterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = malTypeface
            textSize = 7.8f
            color = Color.rgb(100, 92, 78)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.rgb(184, 134, 11)
        }
        val thinRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
            color = Color.rgb(217, 205, 184)
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.rgb(254, 243, 214) // Soft Sandalwood Gold
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.rgb(253, 251, 246)
        }
        val indigoFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.rgb(30, 58, 99)
        }

        val b = report.birthData
        val p = report.panchanga
        val generatedDateStr = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(Date())

        // =========================================================================
        // PAGE 1: DEDICATED KERALA VEDIC COVER PAGE (SECTION 1)
        // =========================================================================
        var pageNumber = 1
        var currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = currentPage.canvas

        // Ornamental double temple frame
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), cardBgPaint)
        canvas.drawRect(22f, 22f, PAGE_WIDTH - 22f, PAGE_HEIGHT - 22f, borderPaint)
        canvas.drawRect(28f, 28f, PAGE_WIDTH - 28f, PAGE_HEIGHT - 28f, thinRulePaint)

        // Top Gold Header Band
        canvas.drawRoundRect(RectF(44f, 48f, PAGE_WIDTH - 44f, 128f), 10f, 10f, headerBgPaint)
        canvas.drawText("Astra Astrology Malayalam", 62f, 84f, coverTitlePaint)
        canvas.drawText("കേരള പാരമ്പര്യ സമ്പൂർണ്ണ വൈദിക ജ്യോതിഷ റിപ്പോർട്ട്", 62f, 108f, coverSubPaint)

        // Emblem Logo on Cover Page
        val logoDrawable = ResourcesCompat.getDrawable(context.resources, R.drawable.img_app_icon, null)
        if (logoDrawable != null) {
            val cx = PAGE_WIDTH / 2
            logoDrawable.setBounds(cx - 72, 160, cx + 72, 304)
            logoDrawable.draw(canvas)
            canvas.drawRect((cx - 76).toFloat(), 156f, (cx + 76).toFloat(), 308f, borderPaint)
        }

        // Cover Identity Card
        canvas.drawRoundRect(RectF(56f, 340f, PAGE_WIDTH - 56f, 640f), 10f, 10f, Paint().apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        })
        canvas.drawRoundRect(RectF(56f, 340f, PAGE_WIDTH - 56f, 640f), 10f, 10f, borderPaint)

        val coverSummaryText = """
            പൂർണ്ണ ജാതക റിപ്പോർട്ട് (Complete Horoscope Dossier)
            
            ജാതകന്റെ / ജാതകയുടെ പേര് : ${b.name} (${b.gender.malayalam})
            ജനന തീയതി : ${b.formattedDate}
            ജനന സമയം : ${b.formattedTimeWithMalayalamPeriod}
            ജനന സ്ഥലം : ${b.placeNameMalayalam} (${b.placeNameEnglish}), ${b.districtMalayalam}
            അക്ഷാംശം / രേഖാംശം : ${String.format(Locale.US, "%.4f° N, %.4f° E", b.latitude, b.longitude)}
            ലഗ്നം : ${report.lagnaRashi.malayalamName} (${AstronomicalEphemerisEngine.formatDegreeDms(report.lagnaDegreeInSign)})
            ജന്മനക്ഷത്രം & കൂറ് : ${report.janmaNakshatra.malayalamName} (പാദം ${report.janmaPada}) • ${report.chandraRashi.malayalamName}
            
            റിപ്പോർട്ട് ഐഡി (Report ID) : $reportId
            തയ്യാറാക്കിയ തീയതി : $generatedDateStr
            ${if (customerEmail.isNotBlank()) "രജിസ്റ്റർ ചെയ്ത ഇമെയിൽ : $customerEmail" else ""}
            ഗണിത സംവിധാനം : ${AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME}
        """.trimIndent()

        val coverLayout = StaticLayout.Builder.obtain(
            coverSummaryText,
            0,
            coverSummaryText.length,
            bodyPaint,
            (PAGE_WIDTH - 148)
        ).setLineSpacing(5f, 1.15f).build()
        canvas.save()
        canvas.translate(74f, 364f)
        coverLayout.draw(canvas)
        canvas.restore()

        canvas.drawText(
            "Astra Astrology Malayalam • Support: harikumarg004@gmail.com • Confidential Horoscope Document",
            56f,
            PAGE_HEIGHT - 44f,
            headerFooterPaint
        )
        pdfDocument.finishPage(currentPage)

        // Helper for Content Pages (Pages 2+) with Header, Footer & Page Number
        var yPos = MARGIN + 22f

        fun startPage(num: Int) {
            currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, num).create())
            canvas = currentPage.canvas
            canvas.drawRect(18f, 18f, PAGE_WIDTH - 18f, PAGE_HEIGHT - 18f, borderPaint)
            // Header
            canvas.drawText(
                "Astra Astrology Malayalam  |  ${b.name}  |  ID: $reportId",
                MARGIN,
                32f,
                headerFooterPaint
            )
            canvas.drawLine(MARGIN, 37f, PAGE_WIDTH - MARGIN, 37f, thinRulePaint)
            yPos = 50f
        }

        fun finishCurrentPage(num: Int) {
            canvas.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, thinRulePaint)
            canvas.drawText(
                "Astra Astrology Malayalam • harikumarg004@gmail.com • ${AstronomicalEphemerisEngine.ENGINE_PUBLIC_NAME}",
                MARGIN,
                PAGE_HEIGHT - 24f,
                headerFooterPaint
            )
            canvas.drawText("Page $num", PAGE_WIDTH - 78f, PAGE_HEIGHT - 24f, headerFooterPaint)
            pdfDocument.finishPage(currentPage)
        }

        fun ensureSpace(requiredHeight: Float) {
            if (yPos + requiredHeight > PAGE_HEIGHT - 48f) {
                finishCurrentPage(pageNumber)
                pageNumber++
                startPage(pageNumber)
            }
        }

        fun drawMultiline(text: String, paint: TextPaint = bodyPaint, spacingAfter: Float = 8f) {
            val contentWidth = (PAGE_WIDTH - 2 * MARGIN).toInt()
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.12f)
                .build()
            ensureSpace(layout.height + spacingAfter)
            canvas.save()
            canvas.translate(MARGIN, yPos)
            layout.draw(canvas)
            canvas.restore()
            yPos += layout.height + spacingAfter
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(44f)
            canvas.drawRoundRect(RectF(MARGIN, yPos, PAGE_WIDTH - MARGIN, yPos + 24f), 5f, 5f, headerBgPaint)
            canvas.drawText(title, MARGIN + 8f, yPos + 16f, sectionPaint)
            yPos += 31f
        }

        // Start Page 2
        pageNumber = 2
        startPage(pageNumber)

        // TABLE OF CONTENTS
        drawSectionHeader("ഉള്ളടക്കം (Table of Contents — 14 അദ്ധ്യായങ്ങൾ)")
        drawMultiline(
            """
            1. കവർ പേജും ജാതക സംഗ്രഹവും (Cover Page)
            2. ജനന വിവരങ്ങളും കേരള പഞ്ചാംഗവും (Birth Details & Panchangam)
            3. രാശിചക്രം D1 — ഗ്രഹസ്ഥിതിയും ഭാവനിലയും (Rasi Chart D1)
            4. നവാംശക ചക്രം D9 — ഗ്രഹബലവും വിവാഹ സംബന്ധവും (Navamsa Chart D9)
            5. നവഗ്രഹ വിശകലന പട്ടിക (Planetary Analysis — Sun to Ketu)
            6. ദ്വാദശ ഭാവ വിശകലനം (Twelve Houses Analysis — Bhavas 1–12)
            7. ജാതകത്തിലെ യോഗങ്ങളും ദോഷവിചിന്തനവും (Validated Astrology Yogas)
            8. വിംശോത്തരി മഹാദശയും അന്തർദശയും (Dasha & Antardasha Timeline)
            9. തൊഴിൽ, വിദ്യാഭ്യാസം, PSC & KAS വിശകലനം (Career Analysis)
            10. വിവാഹവും പങ്കാളി സ്വഭാവ വിശകലനവും (Marriage Analysis)
            11. ധന-വ്യവസായ-വസ്തു വിശകലനം (Financial Analysis)
            12. ഭൂത-വർത്തമാന-ഭാവിക്കാല ഗോചര വിശകലനം (Past, Present & Future Analysis)
            13. പരിഹാര മാർഗ്ഗങ്ങളും വസ്തുതകളും (Remedies — Traditional Beliefs vs Facts)
            14. അന്തിമ സംഗ്രഹവും ജ്യോതിഷ നിരാകരണവും (Final Summary & Disclaimer)
            """.trimIndent(),
            bodyPaint,
            12f
        )

        // SECTION 2: BIRTH DETAILS & PANCHANGAM
        drawSectionHeader("2. ജനന വിവരങ്ങളും പഞ്ചാംഗവും (Birth Details & Kerala Panchangam)")
        drawMultiline(
            """
            പേര്: ${b.name} (${b.gender.malayalam})
            ജനന തീയതി: ${b.formattedDate}  |  ജനന സമയം: ${b.formattedTimeWithMalayalamPeriod}
            ജനന സ്ഥലം: ${b.placeNameMalayalam} (${b.placeNameEnglish}), ജില്ല: ${b.districtMalayalam}
            വാരം (Varam): ${p.varaMalayalam} (${p.varaLord.malayalamName})
            തിഥി (Tithi): ${p.tithiMalayalam} (${p.pakshaMalayalam})
            നക്ഷത്രവും പാദവും: ${p.nakshatra.malayalamName} (പാദം ${p.nakshatraPada}) — അധിപൻ: ${p.nakshatra.lord.malayalamName}
            നിത്യയോഗം (Yogam): ${p.nityaYogaMalayalam}  |  കരണം (Karanam): ${p.karana.nameMalayalam} (${p.karana.nameEnglish})
            ലഗ്നം (Lagna): ${report.lagnaRashi.malayalamName} (${AstronomicalEphemerisEngine.formatDegreeDms(report.lagnaDegreeInSign)}) • ചന്ദ്രരാശി: ${report.chandraRashi.malayalamName}
            മലയാള മാസം & സംവത്സരം: ${p.malayalamMasa} • ${p.samvatsaraMalayalam} (${p.ayanaMalayalam})
            സൂര്യോദയം: ${p.sunriseFormatted}  |  സൂര്യാസ്തമയം: ${p.sunsetFormatted}
            ജനന ദശാ ശിഷ്ടം: ${report.birthDashaBalanceMal}
            """.trimIndent()
        )

        // SECTION 3 & 4: D1 RASI CHART & D9 NAVAMSA CHART
        drawSectionHeader("3. രാശിചക്രം (D1) & 4. നവാംശക ചക്രം (D9)")
        ensureSpace(190f)
        drawKeralaChartOnPdfCanvas(
            canvas = canvas,
            left = MARGIN + 12f,
            top = yPos,
            size = 175f,
            title = "രാശിചക്രം (D1)",
            lagnaRashi = report.lagnaRashi,
            planetSigns = report.planets.associate { it.planet to it.rashi },
            textPaint = tableCellPaint,
            borderPaint = borderPaint
        )
        val d9Chart = report.divisionalCharts[DivisionalChartType.D9]!!
        drawKeralaChartOnPdfCanvas(
            canvas = canvas,
            left = MARGIN + 225f,
            top = yPos,
            size = 175f,
            title = "നവാംശകം (D9)",
            lagnaRashi = d9Chart.lagnaRashi,
            planetSigns = d9Chart.planetSigns,
            textPaint = tableCellPaint,
            borderPaint = borderPaint
        )
        yPos += 186f

        val d9Text = buildString {
            appendLine("നവാംശക ലഗ്നം: ${d9Chart.lagnaRashi.malayalamName}. ${d9Chart.houseSummaryMal}")
            report.planets.forEach { pos ->
                append("• ${pos.planet.malayalamName}: D1 ${pos.rashi.malayalamName} (${pos.houseFromLagna}-ാം ഭാവം) → D9 ${pos.navamsaRashi.malayalamName}  ")
            }
        }
        drawMultiline(d9Text)

        // SECTION 5: PLANETARY ANALYSIS TABLE (SUN TO KETU)
        drawSectionHeader("5. നവഗ്രഹ വിശകലനം (Planetary Analysis — Sun to Ketu)")
        ensureSpace(26f)
        // Table Header Row
        canvas.drawRect(MARGIN, yPos, PAGE_WIDTH - MARGIN, yPos + 20f, indigoFillPaint)
        canvas.drawText("ഗ്രഹം", MARGIN + 4f, yPos + 13f, tableHeaderPaint)
        canvas.drawText("രാശി & ഡിഗ്രി", MARGIN + 92f, yPos + 13f, tableHeaderPaint)
        canvas.drawText("ഭാവം", MARGIN + 215f, yPos + 13f, tableHeaderPaint)
        canvas.drawText("നക്ഷത്രം (പാദം)", MARGIN + 250f, yPos + 13f, tableHeaderPaint)
        canvas.drawText("ബലം & ദൃഷ്ടി", MARGIN + 372f, yPos + 13f, tableHeaderPaint)
        yPos += 22f

        report.planets.forEachIndexed { idx, pos ->
            ensureSpace(22f)
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, yPos - 2f, PAGE_WIDTH - MARGIN, yPos + 17f, headerBgPaint)
            }
            val flags = buildString {
                if (pos.isRetrograde) append("[വ]")
                if (pos.isCombust) append("[മൗ]")
            }
            canvas.drawText("${pos.planet.shortCodeMal} ${pos.planet.englishName} $flags", MARGIN + 4f, yPos + 11f, tableCellPaint)
            canvas.drawText("${pos.rashi.malayalamName} ${pos.formattedDegree}", MARGIN + 92f, yPos + 11f, tableCellPaint)
            canvas.drawText("${pos.houseFromLagna}-ാം ഭാവം", MARGIN + 215f, yPos + 11f, tableCellPaint)
            canvas.drawText("${pos.nakshatra.malayalamName} (${pos.pada})", MARGIN + 250f, yPos + 11f, tableCellPaint)
            val aspectStr = pos.aspectedHouses.joinToString(",") { "$it" }
            canvas.drawText("${pos.shadbalaPercentage}% | ദൃ:$aspectStr", MARGIN + 372f, yPos + 11f, tableCellPaint)
            canvas.drawLine(MARGIN, yPos + 18f, PAGE_WIDTH - MARGIN, yPos + 18f, thinRulePaint)
            yPos += 19f
        }
        yPos += 6f

        val planetDetailLines = report.planets.joinToString("\n") { pos ->
            "• ${pos.planet.malayalamName}: ${pos.rashi.malayalamName} രാശിയിൽ ${pos.houseFromLagna}-ാം ഭാവത്തിൽ (${pos.dignity.malayalam}). ഷഡ്ബലം ${String.format(Locale.US, "%.1f", pos.shadbalaRupas)} രൂപം (${pos.shadbalaPercentage}%), ദൃഷ്ടി: ${pos.aspectedHouses.joinToString(", ") { "${it}-ാം ഭാവം" }}."
        }
        drawMultiline(planetDetailLines)

        // SECTION 6: TWELVE HOUSES ANALYSIS
        drawSectionHeader("6. ദ്വാദശ ഭാവ വിശകലനം (Twelve Houses Analysis)")
        report.bhavas.forEach { bhava ->
            val occupantsStr = if (bhava.occupants.isEmpty()) "ഗ്രഹങ്ങളില്ല" else bhava.occupants.joinToString(", ") { it.malayalamName }
            drawMultiline(
                "${bhava.houseNumber}-ാം ഭാവം (${bhava.rashi.malayalamName} • അധിപൻ: ${bhava.lord.malayalamName} • ബലം: ${bhava.bhavaStrengthScore}%):\nസ്ഥിതി ചെയ്യുന്ന ഗ്രഹങ്ങൾ: $occupantsStr. ${bhava.summaryMal}",
                bodyPaint,
                5f
            )
        }

        // SECTION 7: ASTROLOGY YOGAS
        drawSectionHeader("7. ജാതകത്തിലെ യോഗങ്ങളും ദോഷവിചിന്തനവും (Verified Astrology Yogas)")
        if (report.yogasAndDoshas.isEmpty()) {
            drawMultiline("നിലവിലെ ഗണിത വ്യവസ്ഥകൾ പ്രകാരം പ്രത്യേക രാജയോഗങ്ങളോ കടുത്ത ദോഷങ്ങളോ കണ്ടെത്തിയിട്ടില്ല.")
        } else {
            report.yogasAndDoshas.forEach { yoga ->
                drawMultiline(
                    "★ ${yoga.nameMalayalam} [${yoga.strengthClass.malayalam}]\n   സ്ഥിരീകരിച്ച വ്യവസ്ഥ: ${yoga.conditionsSatisfiedMal}\n   ഫലം: ${yoga.detailedMalayalamExplanation}\n   ദശാ സജീവത: ${yoga.dashaActivationMal}",
                    bodyPaint,
                    6f
                )
            }
        }

        // SECTION 8: DASHA AND ANTARDASHA
        drawSectionHeader("8. വിംശോത്തരി മഹാദശയും അന്തർദശയും (Dasha & Antardasha)")
        val dashaTableText = report.mahadashas.joinToString("\n") { md ->
            val marker = if (md.isCurrent) " [നിലവിലെ മഹാദശ]" else ""
            "• ${md.lord.malayalamName}: ${md.startDateFormatted} മുതൽ ${md.endDateFormatted} വരെ (${String.format(Locale.US, "%.1f", md.durationYears)} വർഷം)$marker"
        }
        drawMultiline(dashaTableText, bodyPaint, 6f)
        drawMultiline(
            "നിലവിലെ മഹാദശ: ${report.currentMahadasha.lord.malayalamName} (${report.currentMahadasha.startDateFormatted} - ${report.currentMahadasha.endDateFormatted})\n${report.currentMahadasha.detailedInterpretationMal}",
            bodyPaint,
            6f
        )
        drawMultiline(
            "നിലവിലെ അപഹാരം (അന്തർദശ): ${report.currentAntardasha.antardashaLord.malayalamName} (${report.currentAntardasha.startDateFormatted} - ${report.currentAntardasha.endDateFormatted})\n${report.currentAntardasha.detailedInterpretationMal}",
            bodyPaint,
            6f
        )
        val upcomingAntardashas = report.currentMahadasha.antardashas.joinToString("\n") { ad ->
            "  - ${ad.antardashaLord.malayalamName} അപഹാരം: ${ad.startDateFormatted} - ${ad.endDateFormatted} [${ad.classification.malayalamLabel}]"
        }
        drawMultiline("നിലവിലെ മഹാദശയിലെ അന്തർദശാ കാലയളവുകൾ:\n$upcomingAntardashas")

        // SECTION 9: CAREER ANALYSIS
        drawSectionHeader("9. തൊഴിൽ, വിദ്യാഭ്യാസം, സർക്കാർ ജോലി, PSC & KAS വിശകലനം")
        drawMultiline(report.educationReport.summaryMalayalam, bodyPaint, 5f)
        drawMultiline(report.careerGeneralReport.summaryMalayalam, bodyPaint, 5f)
        report.careerGeneralReport.detailedSections.forEach { (h, txt) ->
            drawMultiline("• $h: $txt", bodyPaint, 4f)
        }
        val careerCatsText = report.careerCategories.take(8).joinToString("\n") { c ->
            "• ${c.titleMalayalam} [${c.classification.malayalamLabel}]: ${c.supportingFactorsMal} | വെല്ലുവിളി: ${c.challengingFactorsMal}"
        }
        drawMultiline(careerCatsText)

        // SECTION 10: MARRIAGE ANALYSIS
        drawSectionHeader("10. വിവാഹവും പങ്കാളി സ്വഭാവ വിശകലനവും (Marriage Analysis)")
        drawMultiline(report.marriageReport.summaryMalayalam, bodyPaint, 5f)
        report.marriageReport.detailedSections.forEach { (h, txt) ->
            drawMultiline("• $h: $txt", bodyPaint, 4f)
        }
        drawMultiline("പങ്കാളിയുടെ സ്വഭാവം: ${report.partnerPersonalityReport.summaryMalayalam}", bodyPaint, 4f)
        drawMultiline("പരമ്പരാഗത സൂചനകൾ: ${report.partnerAppearanceReport.summaryMalayalam}")

        // SECTION 11: FINANCIAL ANALYSIS
        drawSectionHeader("11. ധന-വരുമാന-സ്വത്ത് വിശകലനം (Financial Analysis)")
        drawMultiline(report.financeReport.summaryMalayalam, bodyPaint, 5f)
        drawMultiline(report.businessReport.summaryMalayalam, bodyPaint, 5f)
        drawMultiline("വസ്തു & വാഹന യോഗം: ${report.propertyVehicleReport.summaryMalayalam}", bodyPaint, 5f)
        drawMultiline("അനുകൂല കാലം: ${report.financeReport.supportivePeriodsMal} | ശ്രദ്ധിക്കേണ്ടത്: ${report.financeReport.cautionPeriodsMal}")

        // SECTION 12: PAST, PRESENT AND FUTURE ANALYSIS & LIVE MUHURTHAM
        drawSectionHeader("12. ഭൂത-വർത്തമാന-ഭാവിക്കാല ഗോചരവും ദിന മുഹൂർത്തവും (Transits & Daily Muhurtham)")
        drawMultiline("${report.transitReport.jupiterTransitDetailedMal}\n\n${report.transitReport.saturnTransitDetailedMal}\n\n${report.transitReport.rahuKetuTransitDetailedMal}\n\n${report.transitReport.dashaTransitCombinedMal}", bodyPaint, 6f)
        report.dailyMuhurtha?.let { m ->
            drawMultiline(
                """
                ഇന്നത്തെ ദിന മുഹൂർത്തം (${m.dateFormatted} • ${m.weekdayMal}):
                • ഇന്നത്തെ നക്ഷത്രം & ചന്ദ്രരാശി: ${m.todayNakshatraMal} (${m.todayChandraRashiMal})
                • താരാബലം (${m.tarabalaNumber}/9): ${m.tarabalaNameMal} — ${m.tarabalaVerdictMal}
                • ചന്ദ്രബലം (${m.chandrabalaHouse}-ാം ഭാവം): ${m.chandrabalaVerdictMal}
                • രാഹുകാലം: ${m.rahuKalam} | യമകണ്ടകാലം: ${m.yamagandam} | ഗുളികകാലം: ${m.gulikaKalam} | അഭിജിത്ത് മുഹൂർത്തം: ${m.abhijitMuhurtham}
                """.trimIndent(),
                bodyPaint,
                6f
            )
        }
        drawMultiline("വാർഷിക ഫലസൂചന: ${report.periodicHoroscope.yearlyMal}", bodyPaint, 6f)
        report.lifeTimeline.forEach { stage ->
            drawMultiline("• ${stage.titleMalayalam} [${stage.classification.malayalamLabel}]: ${stage.dominantMahadashaMal}. ${stage.detailedMalayalamNarrative}", bodyPaint, 4f)
        }

        // SECTION 13: PERSONAL GUIDANCE & REMEDIES (Traditional Beliefs vs Verified Astronomical Facts)
        drawSectionHeader("13. വ്യക്തിഗത മാർഗ്ഗനിർദ്ദേശവും പരിഹാരങ്ങളും (Personal Guidance & Remedies)")
        val guidanceBlock = report.personalGuidance?.let { g ->
            """
            1. അനുകൂല യോഗകാരക ഗ്രഹങ്ങൾ: ${g.beneficialPlanetsMal}
            2. പ്രത്യേക ജാഗ്രത വേണ്ട ഗ്രഹങ്ങൾ: ${g.challengingPlanetsMal}
            3. രത്നധാരണ നിർദ്ദേശം (Ratna Caution): ${g.luckyRatnaMal}
            4. ശുഭ ദിനങ്ങളും നിറങ്ങളും ദിക്കും: ${g.luckyDaysMal} • ${g.luckyColorsMal} • ദിക്ക്: ${g.luckyDirectionMal}
            5. ഇഷ്ടദേവതാ ഉപാസന: ${g.worshipDeityMal}
            6. ആരോഗ്യ-ജീവിതശൈലി ശ്രദ്ധ: ${g.healthCareFocusMal}
            7. ജന്മനക്ഷത്ര (${report.janmaNakshatra.malayalamName}) വൃക്ഷം: '${report.janmaNakshatra.vrikshaMal}' പരിപാലിക്കുന്നതും പ്രാർത്ഥനയും മനഃശാന്തിക്ക് ഉത്തമമായി കരുതുന്നു.
            8. വ്യക്തത: ${g.factualVsTraditionalNoteMal}
            """.trimIndent()
        } ?: """
            1. ജന്മനക്ഷത്ര (${report.janmaNakshatra.malayalamName}) ആചാരങ്ങൾ: നക്ഷത്രവൃക്ഷമായ '${report.janmaNakshatra.vrikshaMal}' പരിപാലിക്കുന്നതും ജന്മനക്ഷത്ര ദിനത്തിൽ സത്കർമ്മങ്ങളും പ്രാർത്ഥനയും നടത്തുന്നതും മനഃശാന്തിക്ക് ഉത്തമമായി കരുതുന്നു.
            2. ദശാനാഥ പ്രീതി (${report.currentMahadasha.lord.malayalamName} മഹാദശ / ${report.currentAntardasha.antardashaLord.malayalamName} അപഹാരം): ബന്ധപ്പെട്ട വാരങ്ങളിലെ വ്രതം, ദാനധർമ്മങ്ങൾ, ധ്യാനം എന്നിവ ആത്മവിശ്വാസം വളർത്താൻ പരമ്പരാഗതമായി പിന്തുടരുന്നു.
            3. പ്രായോഗിക വസ്തുത: കർമ്മരംഗത്തെ ചിട്ടയായ അദ്ധ്വാനം, സാമ്പത്തിക അച്ചടക്കം, ആരോഗ്യപരിപാലനം എന്നിവയാണ് യഥാർത്ഥ ജീവിത വിജയത്തിന് അടിസ്ഥാനം.
        """.trimIndent()
        drawMultiline(guidanceBlock)

        // SECTION 14: HONEST SCORECARD, FINAL SUMMARY & DISCLAIMER
        drawSectionHeader("14. സത്യസന്ധമായ ജാതക ബല സൂചികയും അന്തിമ സംഗ്രഹവും (Scorecard & Disclaimer)")
        if (report.scorecard.isNotEmpty()) {
            val scorecardLines = report.scorecard.joinToString("\n") { s ->
                "• ${s.titleMalayalam}: ${s.scorePercent}% [${s.classification.malayalamLabel}] — ${s.honestVerdictMal}"
            }
            drawMultiline("ജാതക ബല സൂചിക (Swiss Ephemeris Scorecard):\n$scorecardLines", bodyPaint, 6f)
        }
        val positives = report.yogasAndDoshas.filter { !it.isDosha }.take(3).joinToString(", ") { it.nameMalayalam }.ifBlank { "ലഗ്ന-നവാംശക ബലം" }
        val activeDoshas = report.yogasAndDoshas.filter { it.isDosha }.joinToString(", ") { it.nameMalayalam }.ifBlank { "പ്രത്യേക കടുത്ത ദോഷങ്ങൾ കാണുന്നില്ല" }
        drawMultiline(
            """
            • ശുഭയോഗങ്ങൾ & ബലമുള്ള മേഖലകൾ: ലഗ്നം ${report.lagnaRashi.malayalamName}, ചന്ദ്രരാശി ${report.chandraRashi.malayalamName}, ജന്മനക്ഷത്രം ${report.janmaNakshatra.malayalamName}. ശുഭയോഗങ്ങൾ: $positives.
            • ശ്രദ്ധിക്കേണ്ട ദോഷങ്ങളും ജാഗ്രതാ മേഖലകളും: $activeDoshas | ${report.careerGeneralReport.cautionPeriodsMal} | ${report.financeReport.cautionPeriodsMal}
            • നിലവിലെ ദശ-അപഹാരം: ${report.currentMahadasha.lord.malayalamName} മഹാദശയിൽ ${report.currentAntardasha.antardashaLord.malayalamName} അപഹാരം [${report.currentAntardasha.classification.malayalamLabel}] (${report.currentAntardasha.startDateFormatted} - ${report.currentAntardasha.endDateFormatted}).
            • സത്യസന്ധമായ സംഗ്രഹം: കൃത്യമായ ഗണിതശാസ്ത്ര-പരാശര ജ്യോതിഷ കണക്കുകൾ പ്രകാരം അനുകൂല കാലഘട്ടങ്ങൾ പരമാവധി പ്രയോജനപ്പെടുത്തുകയും പ്രതികൂല/സമ്മിശ്ര കാലങ്ങളിൽ ജാഗ്രതയോടെയും അച്ചടക്കത്തോടെയും മുന്നേറുകയും വേണം.
            
            അറിയിപ്പ് (Disclaimer): Astra Astrology Malayalam നൽകുന്ന ജാതക ഗണിതവും ഫലപ്രവചനങ്ങളും പരമ്പരാഗത കേരള-പരാശര വൈദിക ജ്യോതിഷ തത്വങ്ങളെ അടിസ്ഥാനമാക്കിയുള്ള സൂചനകൾ മാത്രമാണ്. വൈദ്യശാസ്ത്രപരമോ നിയമപരമോ സാമ്പത്തികമോ ആയ കാര്യങ്ങൾക്ക് അംഗീകൃത വിദഗ്ദ്ധരുടെ ഉപദേശം തേടേണ്ടതാണ്.
            Report ID: $reportId  |  Contact: harikumarg004@gmail.com
            """.trimIndent()
        )

        finishCurrentPage(pageNumber)

        FileOutputStream(outFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()
        return outFile
    }

    private fun drawKeralaChartOnPdfCanvas(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        title: String,
        lagnaRashi: Rashi,
        planetSigns: Map<Planet, Rashi>,
        textPaint: TextPaint,
        borderPaint: Paint
    ) {
        val cell = size / 4f
        canvas.drawRect(left, top, left + size, top + size, borderPaint)
        val rashiCoords = listOf(
            0 to 1, 0 to 2, 0 to 3,
            1 to 3, 2 to 3, 3 to 3,
            3 to 2, 3 to 1, 3 to 0,
            2 to 0, 1 to 0, 0 to 0
        )
        rashiCoords.forEachIndexed { rashiIdx, (r, c) ->
            val x = left + c * cell
            val y = top + r * cell
            canvas.drawRect(x, y, x + cell, y + cell, borderPaint)
            val rashi = Rashi.fromIndex(rashiIdx)
            val occupants = mutableListOf<String>()
            if (lagnaRashi == rashi) occupants.add("ല")
            planetSigns.forEach { (planet, pRashi) ->
                if (pRashi == rashi) occupants.add(planet.shortCodeMal)
            }
            val label = occupants.joinToString(" ")
            if (label.isNotEmpty()) {
                val lines = label.chunked(9).take(2)
                lines.forEachIndexed { lineIdx, chunk ->
                    canvas.drawText(chunk, x + 3f, y + cell / 2f - 4f + lineIdx * 10f, textPaint)
                }
            }
        }
        canvas.drawText(title, left + cell + 6f, top + size / 2f, textPaint)
    }

    fun renderPdfPagesForPreview(pdfFile: File): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val count = renderer.pageCount
            for (i in 0 until count) {
                val page = renderer.openPage(i)
                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                bitmaps.add(bmp)
            }
            renderer.close()
            pfd.close()
        } catch (_: Exception) {
        }
        return bitmaps
    }

    fun sharePdf(context: Context, pdfFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Astra Astrology Malayalam — സമ്പൂർണ്ണ ജാതക റിപ്പോർട്ട്")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Jathakam PDF Report"))
    }

    fun generateFullHdLogoFile(context: Context): File {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val logoFile = File(outDir, "Astra_Astrology_Malayalam_Logo_FullHD.png")
        val sizePx = 2048
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(11, 15, 25))

        val drawable = ResourcesCompat.getDrawable(context.resources, R.drawable.img_app_icon, null)
        if (drawable != null) {
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
        }

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 20f
            color = Color.rgb(229, 193, 88)
        }
        canvas.drawRect(24f, 24f, sizePx - 24f, sizePx - 24f, ringPaint)

        FileOutputStream(logoFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        return logoFile
    }

    fun shareFullHdLogo(context: Context, logoFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            logoFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Astra Astrology Malayalam — Full HD Logo (2048x2048 PNG)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Full HD Logo PNG"))
    }

    fun exportInstalledApkFile(context: Context): File {
        val outDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val targetApk = File(outDir, "app-debug.apk")
        val sourceApk = File(context.applicationInfo.sourceDir)
        sourceApk.inputStream().use { input ->
            FileOutputStream(targetApk).use { output ->
                input.copyTo(output)
            }
        }
        return targetApk
    }

    fun shareApkFile(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Astra Astrology Malayalam — app-debug.apk")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share APK File"))
    }

    fun uploadFileToLitterbox(file: File, uploadFileName: String): Result<String> {
        return try {
            val boundary = "----AstraBoundary" + System.currentTimeMillis()
            val url = java.net.URL("https://litterbox.catbox.moe/resources/internals/api.php")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                doInput = true
                useCaches = false
                connectTimeout = 45000
                readTimeout = 90000
                setRequestProperty("User-Agent", "AstraAstrologyMalayalam/1.0")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            conn.outputStream.buffered().use { out ->
                fun writeText(text: String) {
                    out.write(text.toByteArray(Charsets.UTF_8))
                }
                writeText("--$boundary\r\n")
                writeText("Content-Disposition: form-data; name=\"reqtype\"\r\n\r\n")
                writeText("fileupload\r\n")
                writeText("--$boundary\r\n")
                writeText("Content-Disposition: form-data; name=\"time\"\r\n\r\n")
                writeText("72h\r\n")
                writeText("--$boundary\r\n")
                writeText("Content-Disposition: form-data; name=\"fileToUpload\"; filename=\"$uploadFileName\"\r\n")
                writeText("Content-Type: application/octet-stream\r\n\r\n")
                file.inputStream().buffered().use { input ->
                    input.copyTo(out)
                }
                writeText("\r\n--$boundary--\r\n")
                out.flush()
            }

            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.readText()
                ?.trim()
                .orEmpty()

            if (code in 200..299 && responseText.startsWith("https://")) {
                Result.success(responseText)
            } else {
                Result.failure(IllegalStateException("HTTP $code: $responseText"))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
