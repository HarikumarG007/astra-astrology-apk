const { test, describe, before, after } = require("node:test");
const assert = require("node:assert/strict");
const crypto = require("node:crypto");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");

// Configure isolated temp storage and deterministic test secrets BEFORE requiring app modules
const tempStorageDir = fs.mkdtempSync(path.join(os.tmpdir(), "astra-pdf-test-"));
process.env.TEST_MODE = "true";
process.env.PDF_STORAGE_DIR = tempStorageDir;
process.env.RAZORPAY_KEY_SECRET = "test_razorpay_secret_key";
process.env.RAZORPAY_WEBHOOK_SECRET = "test_razorpay_webhook_secret";
process.env.SIGNED_URL_SECRET = "test_signed_url_secret_12345";

const config = require("../src/config");
const { createApp } = require("../src/server");
const { createTemporaryDownloadToken } = require("../src/services/storageService");
const { EMAIL_SUBJECT, EMAIL_TEXT_BODY, sendReportEmail } = require("../src/services/emailService");

function sampleHoroscopePayload(name = "അരുൺ കുമാർ") {
  return {
    reportTitleMal: "പൂർണ്ണ ജാതക റിപ്പോർട്ട്",
    ownerName: name,
    genderMal: "പുരുഷൻ",
    birthDateFormatted: "15/08/1995",
    birthTimeFormatted: "07:30 AM (രാവിലെ)",
    birthPlaceMalayalam: "തിരുവനന്തപുരം",
    birthPlaceEnglish: "Thiruvananthapuram",
    districtMalayalam: "തിരുവനന്തപുരം",
    latitude: 8.5241,
    longitude: 76.9366,
    varaMal: "ചൊവ്വാഴ്ച",
    tithiMal: "പഞ്ചമി (കൃഷ്ണപക്ഷം)",
    pakshaMal: "കൃഷ്ണപക്ഷം",
    nakshatraMal: "രേവതി (പാദം 2)",
    pada: 2,
    nityaYogaMal: "ശൂലം",
    karanaMal: "തൈതില (Taitila)",
    malayalamMasa: "കർക്കടകം",
    samvatsaraMal: "യുവ",
    sunriseFormatted: "06:12 AM",
    sunsetFormatted: "06:34 PM",
    lagnaRashiIndex: 4,
    lagnaRashiMal: "ചിങ്ങം",
    lagnaDegreeFormatted: "14° 22' 10\"",
    chandraRashiMal: "മീനം",
    birthDashaBalanceMal: "ബുധ മഹാദശ - 10 വർഷം 4 മാസം",
    d9LagnaRashiIndex: 4,
    d9LagnaRashiMal: "ചിങ്ങം",
    d9PlanetSigns: { "സൂ": 4, "ച": 11, "കു": 5 },
    d9SummaryMal: "നവാംശക ലഗ്നം ചിങ്ങത്തിൽ ബലവാനാണ്.",
    planets: [
      {
        planetMal: "സൂര്യൻ",
        planetEng: "Sun",
        shortCodeMal: "സൂ",
        rashiIndex: 3,
        rashiMal: "കർക്കടകം",
        degreeFormatted: "28° 15'",
        houseFromLagna: 12,
        nakshatraMal: "ആയില്യം",
        pada: 4,
        shadbalaRupas: 6.4,
        shadbalaPercentage: 112,
        dignityMal: "മിത്രം",
        isRetrograde: false,
        isCombust: false,
        aspectsMal: "6-ാം ഭാവം",
      },
      {
        planetMal: "ചന്ദ്രൻ",
        planetEng: "Moon",
        shortCodeMal: "ച",
        rashiIndex: 11,
        rashiMal: "മീനം",
        degreeFormatted: "21° 05'",
        houseFromLagna: 8,
        nakshatraMal: "രേവതി",
        pada: 2,
        shadbalaRupas: 5.9,
        shadbalaPercentage: 104,
        dignityMal: "സമം",
        isRetrograde: false,
        isCombust: false,
        aspectsMal: "2-ാം ഭാവം",
      },
    ],
    bhavas: Array.from({ length: 12 }, (_, idx) => ({
      houseNumber: idx + 1,
      rashiMal: "ചിങ്ങം",
      lordMal: "സൂര്യൻ",
      occupantsMal: idx === 0 ? "ലഗ്നം" : "ഗ്രഹങ്ങളില്ല",
      aspectingMal: "വ്യാഴം",
      bindus: 28,
      score: 76,
      summaryMal: `${idx + 1}-ാം ഭാവം അനുകൂല ഫലങ്ങൾ നൽകുന്നു.`,
    })),
    yogas: [
      {
        nameMal: "ബുധാദിത്യ യോഗം",
        categoryMal: "രാജയോഗം",
        strengthMal: "ശക്തം",
        isDosha: false,
        conditionsMal: "സൂര്യനും ബുധനും കർക്കടകത്തിൽ യോഗം ചെയ്യുന്നു.",
        explanationMal: "ബുദ്ധിശക്തിയും ആശയവിനിമയ മികവും നൽകുന്നു.",
        dashaActivationMal: "ബുധ-സൂര്യ ദശാകാലങ്ങളിൽ ഫലപ്രദം.",
      },
    ],
    mahadashas: [
      {
        lordMal: "ബുധൻ",
        startDate: "15/08/1995",
        endDate: "15/12/2005",
        durationYears: 10.33,
        isCurrent: false,
        interpretationMal: "വിദ്യാഭ്യാസ പുരോഗതി.",
      },
      {
        lordMal: "ശുക്രൻ",
        startDate: "15/12/2012",
        endDate: "15/12/2032",
        durationYears: 20,
        isCurrent: true,
        interpretationMal: "തൊഴിൽ-കുടുംബ പുരോഗതി.",
      },
    ],
    currentMahadashaMal: "ശുക്രൻ (15/12/2012 - 15/12/2032)",
    currentAntardashaMal: "വ്യാഴം (10/01/2025 - 10/09/2027)",
    currentAntardashaInterpretationMal: "അനുകൂല ഉദ്യോഗ-ധന വളർച്ച.",
    careerSummaryMal: "PSC, KAS, അധ്യാപന, എഞ്ചിനീയറിംഗ് മേഖലകളിൽ മികച്ച സാധ്യത.",
    educationSummaryMal: "ഉന്നത വിദ്യാഭ്യാസത്തിന് ഉത്തമ യോഗം.",
    marriageSummaryMal: "ഏഴാം ഭാവാധിപ ബലം നല്ല ദാമ്പത്യ ഐക്യം സൂചിപ്പിക്കുന്നു.",
    financeSummaryMal: "രണ്ടാം ഭാവവും പതിനൊന്നാം ഭാവവും സ്ഥിരമായ വരുമാനം നൽകുന്നു.",
    propertySummaryMal: "നാലാം ഭാവ ബലം ഭൂമി-വാഹന യോഗം നൽകുന്നു.",
    transitSummaryMal: "വ്യാഴ-ശനി ഗോചര ഫലങ്ങൾ അനുകൂലം.",
    lifeTimelineSummaryMal: "2026-2028 കാലഘട്ടം പുരോഗതിയുടെ സമയമാണ്.",
    remediesSummaryMal: "പരമ്പരാഗത വിശ്വാസം: ജന്മനക്ഷത്ര ദിന പ്രാർത്ഥന. വസ്തുത: പരിശ്രമവും ആരോഗ്യപാലനവും.",
    finalSummaryMal: "ആകെത്തുകയിൽ സന്തുലിതവും പുരോഗമനപരവുമായ ജാതകം.",
  };
}

describe("Astra Astrology Malayalam Backend Suite", () => {
  let server;
  let baseUrl;
  const dispatchedEmails = [];

  before(async () => {
    const fakeEmailSender = async (opts) => {
      dispatchedEmails.push(opts);
      const hasAttachment = opts.pdfBuffer && opts.pdfBuffer.length <= 8 * 1024 * 1024;
      return {
        sent: true,
        emailStatus: hasAttachment ? "SENT" : "LINK_SENT",
        hasAttachment: Boolean(hasAttachment),
        subject: EMAIL_SUBJECT,
      };
    };

    const { app } = createApp({
      emailSender: fakeEmailSender,
      verifyIdTokenImpl: async (token) => {
        if (token === "valid-user-a") {
          return { uid: "uid_user_a", email: "usera@example.com", email_verified: true, name: "Arun A" };
        }
        if (token === "valid-user-b") {
          return { uid: "uid_user_b", email: "userb@example.com", email_verified: true, name: "Meera B" };
        }
        throw new Error("Invalid mock Firebase ID token");
      },
    });

    await new Promise((resolve) => {
      server = app.listen(0, "127.0.0.1", () => {
        const addr = server.address();
        baseUrl = `http://127.0.0.1:${addr.port}`;
        resolve();
      });
    });
  });

  after(async () => {
    if (server) {
      await new Promise((resolve) => server.close(resolve));
    }
    fs.rmSync(tempStorageDir, { recursive: true, force: true });
  });

  test("1. Health check reports ₹99 pricing and bundled Malayalam font", async () => {
    const resp = await fetch(`${baseUrl}/health`);
    assert.equal(resp.status, 200);
    const body = await resp.json();
    assert.equal(body.pricePaise, 9900);
    assert.equal(body.currency, "INR");
    assert.equal(body.malayalamFontAvailable, true);
  });

  test("2. Unauthenticated requests are strictly rejected with 401", async () => {
    const resp = await fetch(`${baseUrl}/api/report/my-reports`);
    assert.equal(resp.status, 401);

    const orderResp = await fetch(`${baseUrl}/api/payment/create-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ amountPaise: 9900, currency: "INR", horoscope: sampleHoroscopePayload() }),
    });
    assert.equal(orderResp.status, 401);
  });

  test("3. Create order rejects tampered price != 9900 paise", async () => {
    const resp = await fetch(`${baseUrl}/api/payment/create-order`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-a",
      },
      body: JSON.stringify({ amountPaise: 100, currency: "INR", horoscope: sampleHoroscopePayload() }),
    });
    assert.equal(resp.status, 400);
  });

  test("4. Full ₹99 order -> verify signature -> 14-section PDF -> email -> My Reports -> UID isolation", async () => {
    const horoscope = sampleHoroscopePayload("അരുൺ കുമാർ");
    const orderResp = await fetch(`${baseUrl}/api/payment/create-order`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-a",
      },
      body: JSON.stringify({ amountPaise: 9900, currency: "INR", gateway: "RAZORPAY", horoscope }),
    });
    assert.equal(orderResp.status, 200);
    const orderData = await orderResp.json();
    assert.equal(orderData.amountPaise, 9900);
    assert.ok(orderData.orderId);

    // Forged signature MUST be rejected
    const badVerify = await fetch(`${baseUrl}/api/payment/verify`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-a",
      },
      body: JSON.stringify({
        orderId: orderData.orderId,
        paymentId: "pay_test_001",
        signature: "0".repeat(64),
        gateway: "RAZORPAY",
        horoscope,
      }),
    });
    assert.equal(badVerify.status, 400);

    // Valid HMAC-SHA256 signature unlocks report & dispatches email
    const validSig = crypto
      .createHmac("sha256", config.RAZORPAY_KEY_SECRET)
      .update(`${orderData.orderId}|pay_test_001`)
      .digest("hex");

    const okVerify = await fetch(`${baseUrl}/api/payment/verify`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-a",
      },
      body: JSON.stringify({
        orderId: orderData.orderId,
        paymentId: "pay_test_001",
        signature: validSig,
        gateway: "RAZORPAY",
        horoscope,
      }),
    });
    assert.equal(okVerify.status, 200);
    const verifyData = await okVerify.json();
    assert.equal(verifyData.verified, true);
    assert.equal(verifyData.paymentStatus, "VERIFIED");
    assert.equal(verifyData.generationStatus, "READY");
    assert.equal(verifyData.emailStatus, "SENT");
    assert.ok(verifyData.reportId);

    // Email verification
    const sentMail = dispatchedEmails.find((m) => m.reportId === verifyData.reportId);
    assert.ok(sentMail);
    assert.equal(sentMail.recipientEmail, "usera@example.com");
    assert.ok(sentMail.pdfBuffer.subarray(0, 5).toString("utf8") === "%PDF-");

    // User A sees report in My Reports
    const myReportsA = await fetch(`${baseUrl}/api/report/my-reports`, {
      headers: { Authorization: "Bearer valid-user-a" },
    });
    assert.equal(myReportsA.status, 200);
    const reportsJsonA = await myReportsA.json();
    assert.equal(reportsJsonA.reports.length, 1);
    assert.equal(reportsJsonA.reports[0].reportId, verifyData.reportId);
    assert.equal(reportsJsonA.reports[0].amountPaise, 9900);

    // User B does NOT see User A's report and cannot download or resend it
    const myReportsB = await fetch(`${baseUrl}/api/report/my-reports`, {
      headers: { Authorization: "Bearer valid-user-b" },
    });
    const reportsJsonB = await myReportsB.json();
    assert.equal(reportsJsonB.reports.length, 0);

    const forbiddenDownload = await fetch(
      `${baseUrl}/api/report/download?reportId=${encodeURIComponent(verifyData.reportId)}`,
      { headers: { Authorization: "Bearer valid-user-b" } }
    );
    assert.equal(forbiddenDownload.status, 403);

    // User A CAN download valid PDF bytes
    const downloadA = await fetch(
      `${baseUrl}/api/report/download?reportId=${encodeURIComponent(verifyData.reportId)}`,
      { headers: { Authorization: "Bearer valid-user-a" } }
    );
    assert.equal(downloadA.status, 200);
    assert.equal(downloadA.headers.get("content-type"), "application/pdf");
    const pdfBytes = Buffer.from(await downloadA.arrayBuffer());
    assert.equal(pdfBytes.subarray(0, 5).toString("utf8"), "%PDF-");
    assert.ok(pdfBytes.length > 5000);

    // Resend Email works for owner
    const resendResp = await fetch(`${baseUrl}/api/report/resend-email`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-a",
      },
      body: JSON.stringify({ reportId: verifyData.reportId }),
    });
    assert.equal(resendResp.status, 200);
    const resendData = await resendResp.json();
    assert.equal(resendData.sent, true);
  });

  test("5. Webhook verifies raw Buffer HMAC signature, rejects tampering, and enforces idempotency", async () => {
    const horoscope = sampleHoroscopePayload("മീര നായർ");
    const orderResp = await fetch(`${baseUrl}/api/payment/create-order`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer valid-user-b",
      },
      body: JSON.stringify({ amountPaise: 9900, currency: "INR", horoscope }),
    });
    const orderData = await orderResp.json();

    const webhookPayload = JSON.stringify({
      event: "payment.captured",
      payload: {
        payment: {
          entity: {
            id: "pay_webhook_99",
            order_id: orderData.orderId,
            amount: 9900,
            currency: "INR",
            status: "captured",
            email: "userb@example.com",
          },
        },
      },
    });

    // Reject invalid webhook signature
    const badWebhook = await fetch(`${baseUrl}/api/payment/webhook`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-razorpay-signature": "bad_sig",
      },
      body: webhookPayload,
    });
    assert.equal(badWebhook.status, 400);

    // Accept valid HMAC raw webhook
    const validWebhookSig = crypto
      .createHmac("sha256", config.RAZORPAY_WEBHOOK_SECRET)
      .update(Buffer.from(webhookPayload, "utf8"))
      .digest("hex");

    const okWebhook = await fetch(`${baseUrl}/api/payment/webhook`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-razorpay-signature": validWebhookSig,
      },
      body: webhookPayload,
    });
    assert.equal(okWebhook.status, 200);
    const okJson = await okWebhook.json();
    assert.equal(okJson.verified, true);
    assert.ok(okJson.reportId);

    // Duplicate webhook triggers idempotent response without duplicating report
    const dupWebhook = await fetch(`${baseUrl}/api/payment/webhook`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-razorpay-signature": validWebhookSig,
      },
      body: webhookPayload,
    });
    const dupJson = await dupWebhook.json();
    assert.equal(dupJson.idempotent, true);
    assert.equal(dupJson.reportId, okJson.reportId);

    // Temporary signed URL download works cleanly
    const signedUrlObj = new URL(okJson.downloadUrl);
    const tempDownload = await fetch(`${baseUrl}${signedUrlObj.pathname}${signedUrlObj.search}`);
    assert.equal(tempDownload.status, 200);
    const tempBytes = Buffer.from(await tempDownload.arrayBuffer());
    assert.equal(tempBytes.subarray(0, 5).toString("utf8"), "%PDF-");

    // Expired temporary URL is rejected
    const expired = createTemporaryDownloadToken("uid_user_b", okJson.reportId, -10);
    const expObj = new URL(expired.url);
    const expiredDownload = await fetch(`${baseUrl}${expObj.pathname}${expObj.search}`);
    assert.equal(expiredDownload.status, 403);
  });

  test("6. Email service falls back to authenticated link when PDF > 8MB & preserves exact copy", async () => {
    assert.equal(EMAIL_SUBJECT, "Your Complete Malayalam Astrology Report – Astra Astrology");
    assert.ok(EMAIL_TEXT_BODY.includes("Thank you for choosing Astra Astrology Malayalam."));
    assert.ok(EMAIL_TEXT_BODY.includes("Your complete Malayalam horoscope report is ready."));

    const oversizedBuffer = Buffer.alloc(9 * 1024 * 1024, 0x25);
    const linkResult = await sendReportEmail({
      recipientEmail: "bigpdf@example.com",
      userName: "Test User",
      reportId: "RPT_BIG_001",
      pdfBuffer: oversizedBuffer,
      signedDownloadUrl: "https://example.com/api/report/download?token=abc",
    });
    assert.equal(linkResult.sent, true);
    assert.equal(linkResult.emailStatus, "LINK_SENT");
    assert.equal(linkResult.hasAttachment, false);
  });
});
