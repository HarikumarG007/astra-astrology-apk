const fs = require("fs");
const PDFDocument = require("pdfkit");
const config = require("../config");

function drawKeralaChart(doc, x, y, size, title, lagnaIndex, planetsByRashi) {
  const cell = size / 4;
  doc.save();
  doc.lineWidth(1).strokeColor("#7A4E0D").rect(x, y, size, size).stroke();

  const coords = [
    [0, 1], [0, 2], [0, 3],
    [1, 3], [2, 3], [3, 3],
    [3, 2], [3, 1], [3, 0],
    [2, 0], [1, 0], [0, 0],
  ];

  coords.forEach(([r, c], rashiIdx) => {
    const cx = x + c * cell;
    const cy = y + r * cell;
    doc.rect(cx, cy, cell, cell).stroke("#B8860B");

    const occupants = [];
    if (lagnaIndex === rashiIdx) occupants.push("ല");
    const list = planetsByRashi[rashiIdx] || [];
    occupants.push(...list);

    if (occupants.length > 0) {
      doc
        .fontSize(7.5)
        .fillColor("#1C1812")
        .text(occupants.join(" "), cx + 3, cy + cell / 2 - 8, {
          width: cell - 6,
          align: "center",
        });
    }
  });

  doc
    .fontSize(9)
    .fillColor("#1E3A63")
    .text(title, x + cell + 4, y + size / 2 - 10, {
      width: cell * 2 - 8,
      align: "center",
    });
  doc.restore();
}

function drawSectionHeading(doc, text) {
  if (doc.y > 720) doc.addPage();
  doc.moveDown(0.5);
  const startY = doc.y;
  doc.save();
  doc.roundedRect(40, startY, 515, 24, 4).fill("#FEF1D2");
  doc.restore();
  doc
    .fontSize(11.5)
    .fillColor("#7A4E0D")
    .text(text, 48, startY + 6, { width: 499 });
  doc.y = startY + 30;
  doc.fillColor("#1C1812").fontSize(9.5);
}

/**
 * Generates an A4 Portrait 14-section Malayalam Astrology PDF buffer from verified calculated horoscope data.
 */
async function generateMalayalamHoroscopePdfInternal(horoscope, metadata = {}) {
  const reportId = metadata.reportId || `ASTRA-${Date.now()}`;
  const recipientEmail = metadata.recipientEmail || "";
  const userName = metadata.userName || horoscope.ownerName || "User";
  const generatedAt = new Date().toLocaleString("en-IN", { timeZone: "Asia/Kolkata" });

  return new Promise((resolve, reject) => {
    try {
      const doc = new PDFDocument({
        size: "A4",
        margin: 40,
        bufferPages: true,
        info: {
          Title: `Astra Astrology Malayalam - ${horoscope.ownerName || userName}`,
          Author: "Astra Astrology Malayalam",
          Subject: "Complete 14-Section Vedic Horoscope Report",
        },
      });

      const chunks = [];
      let finalPageCount = 1;
      doc.on("data", (chunk) => chunks.push(chunk));
      doc.on("end", () => resolve({ buffer: Buffer.concat(chunks), pageCount: finalPageCount }));
      doc.on("error", reject);

      // Embed Unicode Malayalam font cleanly
      const fontPath = config.MALAYALAM_FONT_PATH;
      if (fontPath && fs.existsSync(fontPath)) {
        doc.registerFont("NotoMalayalam", fontPath);
        doc.font("NotoMalayalam");
      }

      // 1. COVER PAGE
      doc.rect(20, 20, 555, 802).strokeColor("#B8860B").lineWidth(1.5).stroke();
      doc.rect(26, 26, 543, 790).strokeColor("#D9CDB8").lineWidth(0.7).stroke();

      doc.roundedRect(46, 54, 503, 92, 8).fill("#FEF1D2");
      doc.fontSize(20).fillColor("#7A4E0D").text("Astra Astrology Malayalam", 64, 74);
      doc.fontSize(12).fillColor("#1E3A63").text("കേരള പാരമ്പര്യ സമ്പൂർണ്ണ വൈദിക ജാതക റിപ്പോർട്ട്", 64, 104);

      doc.roundedRect(54, 180, 487, 360, 8).strokeColor("#B8860B").lineWidth(1).stroke();
      doc.fontSize(13).fillColor("#7A4E0D").text("പൂർണ്ണ ജാതക റിപ്പോർട്ട് (14-Section Horoscope Dossier)", 72, 202);
      doc.fontSize(10.5).fillColor("#1C1812").text(
        [
          `ജാതകന്റെ / ജാതകയുടെ പേര്: ${horoscope.ownerName || userName} (${horoscope.genderMal || ""})`,
          `ജനന തീയതി: ${horoscope.birthDateFormatted || ""}`,
          `ജനന സമയം: ${horoscope.birthTimeFormatted || ""}`,
          `ജനന സ്ഥലം: ${horoscope.birthPlaceMalayalam || ""} (${horoscope.birthPlaceEnglish || ""})`,
          `ലഗ്നം: ${horoscope.lagnaRashiMal || ""} (${horoscope.lagnaDegreeFormatted || ""})`,
          `ചന്ദ്രരാശി & ജന്മനക്ഷത്രം: ${horoscope.chandraRashiMal || ""} • ${horoscope.nakshatraMal || ""}`,
          "",
          `റിപ്പോർട്ട് ഐഡി (Report ID): ${reportId}`,
          `തയ്യാറാക്കിയ തീയതി: ${generatedAt}`,
          recipientEmail ? `രജിസ്റ്റർ ചെയ്ത ഇമെയിൽ: ${recipientEmail}` : "",
          "ഗണിത സംവിധാനം: Swiss Ephemeris & Parashara Light 9.0 Method",
        ]
          .filter(Boolean)
          .join("\n\n"),
        72,
        235,
        { width: 450, lineGap: 3 }
      );

      doc.fontSize(8.5).fillColor("#555555").text(
        "Astra Astrology Malayalam • Support: harikumarg004@gmail.com",
        54,
        782,
        { width: 487, align: "center" }
      );

      // PAGE 2+: TABLE OF CONTENTS & ALL 14 SECTIONS
      doc.addPage();
      drawSectionHeading(doc, "ഉള്ളടക്കം (Table of Contents)");
      doc.text(
        [
          "1. കവർ പേജ് (Cover Page)",
          "2. ജനന വിവരങ്ങളും കേരള പഞ്ചാംഗവും (Birth Details & Panchangam)",
          "3. രാശിചക്രം D1 (Rasi Chart)",
          "4. നവാംശക ചക്രം D9 (Navamsa Chart)",
          "5. നവഗ്രഹ വിശകലനം (Planetary Analysis — Sun to Ketu)",
          "6. ദ്വാദശ ഭാവ വിശകലനം (Twelve Houses Analysis)",
          "7. ജാതകത്തിലെ യോഗങ്ങൾ (Astrology Yogas)",
          "8. വിംശോത്തരി മഹാദശയും അന്തർദശയും (Dasha & Antardasha)",
          "9. തൊഴിൽ, വിദ്യാഭ്യാസം, PSC & KAS വിശകലനം (Career Analysis)",
          "10. വിവാഹ വിശകലനം (Marriage Analysis)",
          "11. സാമ്പത്തിക വിശകലനം (Financial Analysis)",
          "12. ഭൂത-വർത്തമാന-ഭാവിക്കാല വിശകലനം (Past, Present & Future)",
          "13. പരിഹാര മാർഗ്ഗങ്ങൾ (Remedies — Beliefs vs Facts)",
          "14. അന്തിമ സംഗ്രഹം (Final Summary)",
        ].join("\n"),
        { lineGap: 2 }
      );

      // Section 2
      drawSectionHeading(doc, "2. ജനന വിവരങ്ങളും പഞ്ചാംഗവും (Birth Details & Panchangam)");
      doc.text(
        [
          `പേര്: ${horoscope.ownerName} (${horoscope.genderMal || ""})`,
          `ജനന തീയതി: ${horoscope.birthDateFormatted} | സമയം: ${horoscope.birthTimeFormatted}`,
          `ജനന സ്ഥലം: ${horoscope.birthPlaceMalayalam} (${horoscope.birthPlaceEnglish})`,
          `വാരം: ${horoscope.varaMal} | തിഥി: ${horoscope.tithiMal}`,
          `നക്ഷത്രം: ${horoscope.nakshatraMal} | യോഗം: ${horoscope.nityaYogaMal} | കരണം: ${horoscope.karanaMal}`,
          `ലഗ്നം: ${horoscope.lagnaRashiMal} (${horoscope.lagnaDegreeFormatted}) | ചന്ദ്രരാശി: ${horoscope.chandraRashiMal}`,
          `മലയാള മാസം: ${horoscope.malayalamMasa} | സൂര്യോദയം: ${horoscope.sunriseFormatted} | അസ്തമയം: ${horoscope.sunsetFormatted}`,
          `ജനന ദശാ ശിഷ്ടം: ${horoscope.birthDashaBalanceMal || ""}`,
        ].join("\n"),
        { lineGap: 2 }
      );

      // Section 3 & 4: D1 and D9 Visual Charts
      drawSectionHeading(doc, "3. രാശിചക്രം (D1) & 4. നവാംശക ചക്രം (D9)");
      if (doc.y > 570) doc.addPage();
      const chartY = doc.y + 6;
      const d1ByRashi = {};
      (horoscope.planets || []).forEach((p) => {
        if (!d1ByRashi[p.rashiIndex]) d1ByRashi[p.rashiIndex] = [];
        d1ByRashi[p.rashiIndex].push(p.shortCodeMal);
      });
      const d9ByRashi = {};
      Object.entries(horoscope.d9PlanetSigns || {}).forEach(([code, signIdx]) => {
        if (!d9ByRashi[signIdx]) d9ByRashi[signIdx] = [];
        d9ByRashi[signIdx].push(code);
      });

      drawKeralaChart(doc, 54, chartY, 190, "രാശിചക്രം (D1)", horoscope.lagnaRashiIndex || 0, d1ByRashi);
      drawKeralaChart(doc, 290, chartY, 190, "നവാംശകം (D9)", horoscope.d9LagnaRashiIndex || 0, d9ByRashi);
      doc.y = chartY + 204;
      doc.text(
        `നവാംശക ലഗ്നം: ${horoscope.d9LagnaRashiMal || ""}. ${horoscope.d9SummaryMal || ""}`,
        40,
        doc.y,
        { width: 515 }
      );

      // Section 5: Planetary Analysis
      drawSectionHeading(doc, "5. നവഗ്രഹ വിശകലനം (Planetary Analysis)");
      (horoscope.planets || []).forEach((pl) => {
        if (doc.y > 740) doc.addPage();
        doc.text(
          `• ${pl.planetMal}: ${pl.rashiMal} (${pl.degreeFormatted}) | ഭാവം: ${pl.houseFromLagna} | നക്ഷത്രം: ${pl.nakshatraMal} (${pl.pada}) | ${pl.dignityMal} | ഷഡ്ബലം: ${pl.shadbalaPercentage}% | ദൃഷ്ടി: ${pl.aspectsMal}`,
          { lineGap: 2 }
        );
      });

      // Section 6: Twelve Houses
      drawSectionHeading(doc, "6. ദ്വാദശ ഭാവ വിശകലനം (Twelve Houses Analysis)");
      (horoscope.bhavas || []).forEach((bh) => {
        if (doc.y > 730) doc.addPage();
        doc.text(
          `${bh.houseNumber}-ാം ഭാവം (${bh.rashiMal} • അധിപൻ: ${bh.lordMal} • ബലം: ${bh.score}%): ഗ്രഹങ്ങൾ: ${bh.occupantsMal}. ${bh.summaryMal}`,
          { lineGap: 2 }
        );
      });

      // Section 7: Yogas
      drawSectionHeading(doc, "7. ജാതകത്തിലെ യോഗങ്ങൾ (Astrology Yogas)");
      if (!horoscope.yogas || horoscope.yogas.length === 0) {
        doc.text("വ്യവസ്ഥകൾ തൃപ്തിപ്പെടുത്തുന്ന പ്രത്യേക യോഗങ്ങളൊന്നും കണ്ടെത്തിയിട്ടില്ല.");
      } else {
        horoscope.yogas.forEach((y) => {
          if (doc.y > 710) doc.addPage();
          doc.text(
            `★ ${y.nameMal} [${y.strengthMal}]\n  വ്യവസ്ഥ: ${y.conditionsMal}\n  ഫലം: ${y.explanationMal}\n  ദശാ സജീവത: ${y.dashaActivationMal}`,
            { lineGap: 2 }
          );
          doc.moveDown(0.3);
        });
      }

      // Section 8: Dasha & Antardasha
      drawSectionHeading(doc, "8. വിംശോത്തരി മഹാദശയും അന്തർദശയും (Dasha & Antardasha)");
      (horoscope.mahadashas || []).forEach((md) => {
        if (doc.y > 740) doc.addPage();
        doc.text(
          `• ${md.lordMal}: ${md.startDate} - ${md.endDate} (${md.durationYears} വർഷം)${md.isCurrent ? " [നിലവിലെ മഹാദശ]" : ""}`
        );
      });
      doc.moveDown(0.3);
      doc.text(
        `നിലവിലെ മഹാദശ: ${horoscope.currentMahadashaMal || ""}\nനിലവിലെ അപഹാരം: ${horoscope.currentAntardashaMal || ""}\n${horoscope.currentAntardashaInterpretationMal || ""}`,
        { lineGap: 2 }
      );

      // Section 9: Career Analysis
      drawSectionHeading(doc, "9. തൊഴിൽ, വിദ്യാഭ്യാസം, PSC & KAS വിശകലനം (Career Analysis)");
      doc.text(`${horoscope.educationSummaryMal || ""}\n\n${horoscope.careerSummaryMal || ""}`, { lineGap: 2 });

      // Section 10: Marriage Analysis
      drawSectionHeading(doc, "10. വിവാഹ വിശകലനം (Marriage Analysis)");
      doc.text(horoscope.marriageSummaryMal || "", { lineGap: 2 });

      // Section 11: Financial Analysis
      drawSectionHeading(doc, "11. സാമ്പത്തികവും സ്വത്ത് വിശകലനവും (Financial Analysis)");
      doc.text(`${horoscope.financeSummaryMal || ""}\n\n${horoscope.propertySummaryMal || ""}`, { lineGap: 2 });

      // Section 12: Past, Present and Future
      drawSectionHeading(doc, "12. ഭൂത-വർത്തമാന-ഭാവിക്കാല വിശകലനം (Past, Present & Future)");
      doc.text(`${horoscope.transitSummaryMal || ""}\n\n${horoscope.lifeTimelineSummaryMal || ""}`, { lineGap: 2 });

      // Section 13: Remedies
      drawSectionHeading(doc, "13. പരിഹാര മാർഗ്ഗങ്ങൾ (Remedies — Beliefs vs Facts)");
      doc.text(horoscope.remediesSummaryMal || "", { lineGap: 2 });

      // Section 14: Final Summary
      drawSectionHeading(doc, "14. അന്തിമ സംഗ്രഹം (Final Summary & Disclaimer)");
      doc.text(
        `${horoscope.finalSummaryMal || ""}\n\nഅറിയിപ്പ്: ഈ ജാതക റിപ്പോർട്ട് പരമ്പരാഗത കേരള-പരാശര തത്വങ്ങളെ അടിസ്ഥാനമാക്കിയുള്ള സൂചനകൾ മാത്രമാണ്. Report ID: ${reportId}`,
        { lineGap: 2 }
      );

      // Add Page Numbers, Headers, and Footers across all content pages (page index >= 1)
      const range = doc.bufferedPageRange();
      const totalPages = range.count;
      for (let i = 1; i < totalPages; i++) {
        doc.switchToPage(i);
        doc.save();
        doc.rect(18, 18, 559, 806).strokeColor("#B8860B").lineWidth(0.9).stroke();
        doc.fontSize(8).fillColor("#645C4E").text(
          `Astra Astrology Malayalam  |  ${horoscope.ownerName || userName}  |  ID: ${reportId}`,
          40,
          24,
          { width: 515, align: "left" }
        );
        doc.text(
          "Astra Astrology Malayalam • harikumarg004@gmail.com",
          40,
          808,
          { width: 380, align: "left" }
        );
        doc.text(
          `Page ${i + 1} of ${totalPages}`,
          420,
          808,
          { width: 135, align: "right" }
        );
        doc.restore();
      }

      finalPageCount = totalPages;
      doc.end();
    } catch (err) {
      reject(err);
    }
  });
}

async function generateMalayalamHoroscopePdf(horoscope, metadata = {}) {
  return generateMalayalamHoroscopePdfInternal(horoscope, metadata);
}

async function generateMalayalamHoroscopePdfBuffer(horoscope, metadata = {}) {
  const { buffer } = await generateMalayalamHoroscopePdfInternal(horoscope, metadata);
  return buffer;
}

module.exports = {
  generateMalayalamHoroscopePdf,
  generateMalayalamHoroscopePdfBuffer,
};
