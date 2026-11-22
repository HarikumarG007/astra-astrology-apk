const express = require("express");
const {
  readPrivatePdf,
  createTemporaryDownloadToken,
  verifyTemporaryDownloadToken,
} = require("../services/storageService");
const { sendReportEmail } = require("../services/emailService");

function createReportRouter({ store, queueService, requireAuth, emailSender = sendReportEmail }) {
  const router = express.Router();

  /**
   * POST /api/report/generate
   * Allows retry/regeneration strictly for a VERIFIED ₹99 order owned by the authenticated user.
   */
  router.post("/generate", requireAuth, async (req, res) => {
    try {
      const { orderId, horoscope } = req.body || {};
      if (!orderId) {
        return res.status(400).json({ error: "orderId is required." });
      }
      const payment = await store.getPaymentByOrderId(orderId, req.user.uid);
      if (!payment || payment.userId !== req.user.uid) {
        return res.status(403).json({ error: "Unauthorized order access." });
      }
      if (payment.paymentStatus !== "VERIFIED") {
        return res.status(402).json({ error: "Payment must be verified before report generation." });
      }

      if (horoscope) {
        await store.saveHoroscopeForOrder(orderId, horoscope);
      }

      const report = await queueService.enqueueAndProcessVerifiedOrder({
        orderId,
        payment,
        horoscope: horoscope || (await store.getHoroscopeForOrder(orderId)),
        userEmail: req.user.email || payment.userEmail,
        userName: req.user.name || payment.userName,
      });

      const { url } = createTemporaryDownloadToken(req.user.uid, report.reportId, 3600);
      return res.json({ ...report, downloadUrl: url });
    } catch (err) {
      console.error("[report/generate]", err);
      return res.status(500).json({ error: "Report generation failed.", details: err.message });
    }
  });

  /**
   * GET /api/report/my-reports
   * Lists all purchased reports strictly isolated to the authenticated Firebase UID.
   */
  router.get("/my-reports", requireAuth, async (req, res) => {
    try {
      const items = await store.listReportsForUser(req.user.uid);
      const enriched = items.map((r) => ({
        reportId: r.reportId,
        orderId: r.orderId,
        reportName: r.reportName,
        userName: r.userName,
        horoscopeOwnerName: r.horoscopeOwnerName,
        birthDateFormatted: r.birthDateFormatted,
        birthTimeFormatted: r.birthTimeFormatted,
        birthPlaceMalayalam: r.birthPlaceMalayalam,
        recipientEmail: r.recipientEmail,
        amountPaise: r.amountPaise,
        currency: r.currency,
        paymentStatus: r.paymentStatus,
        generationStatus: r.generationStatus,
        emailStatus: r.emailStatus,
        pageCount: r.pageCount || 0,
        createdAtIso: r.createdAtIso || "",
        downloadUrl: createTemporaryDownloadToken(req.user.uid, r.reportId, 3600).url,
      }));
      return res.json({ reports: enriched });
    } catch (err) {
      console.error("[report/my-reports]", err);
      return res.status(500).json({ error: "Failed to load user reports.", details: err.message });
    }
  });

  /**
   * GET /api/report/download
   * Supports either:
   *  1) Authenticated Firebase Bearer token + ?reportId=...
   *  2) Valid non-expired HMAC temporary download link (?reportId=...&uid=...&exp=...&token=...)
   */
  router.get("/download", async (req, res, next) => {
    const { reportId, uid, exp, token } = req.query || {};
    if (!reportId) {
      return res.status(400).json({ error: "reportId query parameter is required." });
    }

    // Path A: Signed temporary authenticated URL (used for oversized email links)
    if (uid && exp && token) {
      if (!verifyTemporaryDownloadToken(String(uid), String(reportId), String(exp), String(token))) {
        return res.status(403).json({ error: "Invalid or expired download link." });
      }
      req.user = { uid: String(uid) };
      return servePdf(req, res);
    }

    // Path B: Require Firebase Bearer auth
    return requireAuth(req, res, () => servePdf(req, res));
  });

  async function servePdf(req, res) {
    try {
      const reportId = String(req.query.reportId);
      const report = await store.getReportById(reportId, req.user.uid);
      if (!report || report.userId !== req.user.uid) {
        return res.status(403).json({ error: "Access denied: report does not belong to this user." });
      }
      if (report.paymentStatus !== "VERIFIED") {
        return res.status(402).json({ error: "Payment is not verified for this report." });
      }
      const pdfBytes = await readPrivatePdf(req.user.uid, reportId);
      if (!pdfBytes) {
        return res.status(404).json({ error: "PDF file not found in private storage." });
      }
      res.setHeader("Content-Type", "application/pdf");
      res.setHeader("Content-Disposition", `inline; filename="Astra_Malayalam_${reportId}.pdf"`);
      res.setHeader("Cache-Control", "private, no-store");
      return res.send(pdfBytes);
    } catch (err) {
      console.error("[report/download]", err);
      return res.status(500).json({ error: "Failed to stream PDF report.", details: err.message });
    }
  }

  /**
   * POST /api/report/resend-email
   * Resends an already purchased & generated PDF report to the owner's email.
   */
  router.post("/resend-email", requireAuth, async (req, res) => {
    try {
      const { reportId } = req.body || {};
      if (!reportId) {
        return res.status(400).json({ error: "reportId is required." });
      }
      const report = await store.getReportById(reportId, req.user.uid);
      if (!report || report.userId !== req.user.uid) {
        return res.status(403).json({ error: "Access denied: report belongs to another user." });
      }
      if (report.paymentStatus !== "VERIFIED" || report.generationStatus !== "READY") {
        return res.status(409).json({ error: "Report is not ready for email dispatch yet." });
      }

      const pdfBytes = await readPrivatePdf(req.user.uid, reportId);
      if (!pdfBytes) {
        return res.status(404).json({ error: "Private PDF file not found." });
      }

      const targetEmail = report.recipientEmail || req.user.email;
      const { url: signedUrl } = createTemporaryDownloadToken(req.user.uid, reportId, 3600 * 24);
      const mailResult = await emailSender({
        recipientEmail: targetEmail,
        userName: report.userName || req.user.name,
        reportId,
        pdfBuffer: pdfBytes,
        signedDownloadUrl: signedUrl,
      });

      await store.saveReport({
        ...report,
        emailStatus: mailResult.emailStatus || "SENT",
      });

      return res.json({
        sent: Boolean(mailResult.sent),
        emailStatus: mailResult.emailStatus || "SENT",
        message: mailResult.message || "Email resent.",
      });
    } catch (err) {
      console.error("[report/resend-email]", err);
      return res.status(500).json({ error: "Failed to resend report email.", details: err.message });
    }
  });

  return router;
}

module.exports = { createReportRouter };
