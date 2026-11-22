const crypto = require("crypto");
const config = require("../config");
const { generateMalayalamHoroscopePdf } = require("./malayalamPdfService");
const {
  savePrivatePdf,
  readPrivatePdf,
  createTemporaryDownloadToken,
} = require("./storageService");
const { sendReportEmail } = require("./emailService");

/**
 * Automated 10-step idempotent job queue with retry & exponential backoff:
 * STEP 1: Payment confirmed
 * STEP 2: Payment verified
 * STEP 3: Amount === 9900 paise (INR 99) checked
 * STEP 4: Firebase UID verified
 * STEP 5: Horoscope data retrieved
 * STEP 6: 14-section Malayalam PDF generated
 * STEP 7: Saved privately
 * STEP 8: Metadata stored in Firestore/dataStore
 * STEP 9: Brevo email sent with PDF or signed link
 * STEP 10: Unlocked in My Reports dashboard
 */
class ReportQueueService {
  constructor({ store, emailSender = sendReportEmail, pdfGenerator = generateMalayalamHoroscopePdf }) {
    this.store = store;
    this.emailSender = emailSender;
    this.pdfGenerator = pdfGenerator;
    this.inFlightOrders = new Map();
  }

  async _withRetry(label, fn, maxAttempts = 3, baseDelayMs = 150) {
    let lastError = null;
    for (let attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        return await fn();
      } catch (err) {
        lastError = err;
        if (attempt < maxAttempts) {
          await new Promise((r) => setTimeout(r, baseDelayMs * Math.pow(2, attempt - 1)));
        }
      }
    }
    throw new Error(`${label} failed after ${maxAttempts} attempts: ${lastError?.message || lastError}`);
  }

  async enqueueAndProcessVerifiedOrder({
    orderId,
    payment,
    horoscope,
    userEmail,
    userName,
  }) {
    // Deduplicate concurrent triggers (e.g. client /verify + Razorpay webhook)
    if (this.inFlightOrders.has(orderId)) {
      return this.inFlightOrders.get(orderId);
    }

    const jobPromise = this._executePipeline({
      orderId,
      payment,
      horoscope,
      userEmail,
      userName,
    }).finally(() => {
      this.inFlightOrders.delete(orderId);
    });

    this.inFlightOrders.set(orderId, jobPromise);
    return jobPromise;
  }

  async _executePipeline({ orderId, payment, horoscope, userEmail, userName }) {
    // STEP 2 & 3: Strict payment status, amount & currency validation
    if (!payment || payment.paymentStatus !== "VERIFIED") {
      throw new Error("Payment is not verified yet.");
    }
    if (payment.amountPaise !== config.PRICE_PAISE || payment.currency !== config.CURRENCY) {
      throw new Error(`Invalid payment amount/currency: expected ${config.PRICE_PAISE} ${config.CURRENCY}.`);
    }

    const uid = payment.userId;
    if (!uid) {
      throw new Error("Missing Firebase UID for verified order.");
    }

    // STEP 5: Retrieve user's horoscope data (from arg or stored snapshot)
    const resolvedHoroscope = horoscope || (await this.store.getHoroscopeForOrder(orderId));
    if (!resolvedHoroscope) {
      throw new Error("Horoscope payload not found for order.");
    }

    // Idempotency check: if already READY and PDF exists on disk, return existing unlocked report
    let existingReport = await this.store.getReportByOrderId(orderId);
    if (existingReport && existingReport.generationStatus === "READY") {
      const existingBytes = await readPrivatePdf(uid, existingReport.reportId);
      if (existingBytes) {
        return existingReport;
      }
    }

    const reportId =
      existingReport?.reportId ||
      `RPT_${Date.now()}_${crypto.randomBytes(3).toString("hex").toUpperCase()}`;

    const initialMeta = {
      userId: uid,
      reportId,
      orderId,
      reportName: `പൂർണ്ണ ജാതക റിപ്പോർട്ട് — ${resolvedHoroscope.ownerName || userName || "User"}`,
      userName: userName || resolvedHoroscope.ownerName || "Astra User",
      horoscopeOwnerName: resolvedHoroscope.ownerName || userName || "Astra User",
      birthDateFormatted: resolvedHoroscope.birthDateFormatted || "",
      birthTimeFormatted: resolvedHoroscope.birthTimeFormatted || "",
      birthPlaceMalayalam: resolvedHoroscope.birthPlaceMalayalam || "",
      recipientEmail: userEmail || existingReport?.recipientEmail || "",
      amountPaise: config.PRICE_PAISE,
      currency: config.CURRENCY,
      paymentStatus: "VERIFIED",
      generationStatus: "PROCESSING",
      emailStatus: existingReport?.emailStatus || "PENDING",
      storageKey: "",
      pageCount: 0,
    };

    await this.store.saveReport(initialMeta);

    try {
      // STEP 6: Generate complete 14-section Malayalam PDF with retry
      const { buffer, pageCount } = await this._withRetry("Malayalam PDF generation", () =>
        this.pdfGenerator(resolvedHoroscope, {
          reportId,
          recipientEmail: initialMeta.recipientEmail,
          userName: initialMeta.userName,
        })
      );

      // STEP 7: Save PDF securely in private cloud/local storage
      const saved = await savePrivatePdf(uid, reportId, buffer);

      // STEP 8: Save metadata in database
      const readyReport = await this.store.saveReport({
        ...initialMeta,
        generationStatus: "READY",
        storageKey: saved.storageKey,
        pageCount,
      });

      // STEP 9: Dispatch transactional email via Brevo with attachment or signed fallback URL
      let emailStatus = "FAILED";
      if (initialMeta.recipientEmail) {
        const { url: signedUrl } = createTemporaryDownloadToken(uid, reportId, 3600 * 24);
        try {
          const mailResult = await this._withRetry("Brevo email delivery", () =>
            this.emailSender({
              recipientEmail: initialMeta.recipientEmail,
              userName: initialMeta.userName,
              reportId,
              pdfBuffer: buffer,
              signedDownloadUrl: signedUrl,
            })
          );
          emailStatus = mailResult.emailStatus || "SENT";
        } catch (emailErr) {
          console.error(`[queue] Email dispatch failed for ${reportId}:`, emailErr.message);
          emailStatus = "FAILED";
        }
      }

      // STEP 10: Unlock final status in My Reports dashboard
      return await this.store.saveReport({
        ...readyReport,
        emailStatus,
      });
    } catch (err) {
      await this.store.saveReport({
        ...initialMeta,
        generationStatus: "FAILED",
      });
      throw err;
    }
  }
}

module.exports = { ReportQueueService };
