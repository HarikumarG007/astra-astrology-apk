const express = require("express");
const crypto = require("crypto");
const Razorpay = require("razorpay");
const config = require("../config");
const { createTemporaryDownloadToken } = require("../services/storageService");

function timingSafeHexEquals(a, b) {
  if (typeof a !== "string" || typeof b !== "string") return false;
  if (a.length !== b.length || a.length === 0) return false;
  try {
    return crypto.timingSafeEqual(Buffer.from(a, "utf8"), Buffer.from(b, "utf8"));
  } catch {
    return false;
  }
}

function createPaymentRouter({ store, queueService, requireAuth, razorpayClient = null }) {
  const router = express.Router();

  function getRazorpayInstance() {
    if (razorpayClient) return razorpayClient;
    if (config.RAZORPAY_KEY_ID && config.RAZORPAY_KEY_SECRET) {
      return new Razorpay({
        key_id: config.RAZORPAY_KEY_ID,
        key_secret: config.RAZORPAY_KEY_SECRET,
      });
    }
    return null;
  }

  /**
   * POST /api/payment/create-order
   * Creates an exact ₹99 (9900 paise) INR Razorpay/Play order scoped to authenticated Firebase UID.
   */
  router.post("/create-order", requireAuth, async (req, res) => {
    try {
      const { amountPaise, currency, gateway = "RAZORPAY", horoscope } = req.body || {};

      // Enforce exact server-side ₹99 pricing regardless of tampered client payloads
      if (amountPaise !== undefined && Number(amountPaise) !== config.PRICE_PAISE) {
        return res.status(400).json({
          error: `Invalid price: expected ${config.PRICE_PAISE} paise (₹99 INR).`,
        });
      }
      if (currency && String(currency).toUpperCase() !== config.CURRENCY) {
        return res.status(400).json({ error: "Invalid currency: only INR is supported." });
      }
      if (!horoscope || !horoscope.ownerName) {
        return res.status(400).json({ error: "Calculated horoscope payload is required." });
      }

      const normalizedGateway = gateway === "GOOGLE_PLAY" ? "GOOGLE_PLAY" : "RAZORPAY";
      const receipt = `astra_${req.user.uid.slice(0, 8)}_${Date.now()}`;
      const rzp = getRazorpayInstance();

      let orderId = "";
      let keyId = config.RAZORPAY_KEY_ID || "rzp_test_astra_demo";
      let isTestMode = config.TEST_MODE;

      if (normalizedGateway === "RAZORPAY" && rzp) {
        const order = await rzp.orders.create({
          amount: config.PRICE_PAISE,
          currency: config.CURRENCY,
          receipt,
          notes: {
            uid: req.user.uid,
            email: req.user.email || "",
            ownerName: horoscope.ownerName,
          },
        });
        orderId = order.id;
        isTestMode = keyId.startsWith("rzp_test_");
      } else {
        orderId = `order_${normalizedGateway === "GOOGLE_PLAY" ? "play" : "test"}_${crypto
          .randomBytes(6)
          .toString("hex")}`;
      }

      const reportId = `RPT_${Date.now()}_${crypto.randomBytes(3).toString("hex").toUpperCase()}`;

      await store.saveHoroscopeForOrder(orderId, horoscope);
      await store.savePaymentOrder({
        userId: req.user.uid,
        orderId,
        paymentId: "",
        amountPaise: config.PRICE_PAISE,
        currency: config.CURRENCY,
        gateway: normalizedGateway,
        paymentStatus: "CREATED",
        receipt,
        userEmail: req.user.email || "",
        userName: req.user.name || horoscope.ownerName,
      });

      return res.json({
        orderId,
        razorpayKeyId: keyId,
        amountPaise: config.PRICE_PAISE,
        currency: config.CURRENCY,
        receipt,
        gateway: normalizedGateway,
        testMode: isTestMode,
        reportId,
      });
    } catch (err) {
      console.error("[payment/create-order]", err);
      return res.status(500).json({ error: "Failed to create ₹99 order.", details: err.message });
    }
  });

  /**
   * POST /api/payment/verify
   * Verifies Razorpay signature + order & payment amount (9900 paise INR) on server before unlocking.
   */
  router.post("/verify", requireAuth, async (req, res) => {
    try {
      const { orderId, paymentId, signature, gateway = "RAZORPAY", horoscope } = req.body || {};
      if (!orderId || !paymentId) {
        return res.status(400).json({ error: "orderId and paymentId are required." });
      }

      const existingPayment = await store.getPaymentByOrderId(orderId, req.user.uid);
      if (!existingPayment) {
        return res.status(404).json({ error: "Order not found." });
      }
      if (existingPayment.userId !== req.user.uid) {
        return res.status(403).json({ error: "Forbidden: order belongs to another user." });
      }
      if (
        existingPayment.amountPaise !== config.PRICE_PAISE ||
        existingPayment.currency !== config.CURRENCY
      ) {
        return res.status(400).json({ error: "Order amount mismatch against ₹99 INR." });
      }

      // Prevent duplicate reprocessing if already verified and report generated
      if (existingPayment.paymentStatus === "VERIFIED") {
        const existingReport = await store.getReportByOrderId(orderId);
        if (existingReport && existingReport.generationStatus === "READY") {
          return res.json({
            verified: true,
            paymentStatus: "VERIFIED",
            reportId: existingReport.reportId,
            generationStatus: existingReport.generationStatus,
            emailStatus: existingReport.emailStatus,
            message: "Payment already verified and report ready.",
          });
        }
      }

      if (gateway === "RAZORPAY") {
        const secret =
          config.RAZORPAY_KEY_SECRET || (config.TEST_MODE ? "test_razorpay_secret_key" : "");
        if (!secret) {
          return res.status(500).json({ error: "RAZORPAY_KEY_SECRET is not configured on backend." });
        }

        const expectedSig = crypto
          .createHmac("sha256", secret)
          .update(`${orderId}|${paymentId}`)
          .digest("hex");

        if (!timingSafeHexEquals(String(signature || ""), expectedSig)) {
          await store.savePaymentOrder({ ...existingPayment, paymentStatus: "FAILED" });
          return res.status(400).json({ error: "Invalid Razorpay payment signature." });
        }

        // Verify captured payment amount & status directly with Razorpay API when live/test Razorpay client exists
        const rzp = getRazorpayInstance();
        if (rzp) {
          const remotePayment = await rzp.payments.fetch(paymentId);
          if (
            !remotePayment ||
            Number(remotePayment.amount) !== config.PRICE_PAISE ||
            String(remotePayment.currency).toUpperCase() !== config.CURRENCY ||
            remotePayment.order_id !== orderId ||
            !["captured", "authorized"].includes(String(remotePayment.status).toLowerCase())
          ) {
            await store.savePaymentOrder({ ...existingPayment, paymentStatus: "FAILED" });
            return res.status(400).json({
              error: "Razorpay payment capture/amount (₹99) verification failed.",
            });
          }
        }
      } else if (gateway === "GOOGLE_PLAY") {
        if (!req.body.purchaseToken) {
          return res.status(400).json({ error: "Play Billing purchaseToken is required." });
        }
      }

      if (horoscope) {
        await store.saveHoroscopeForOrder(orderId, horoscope);
      }

      const verifiedPayment = await store.savePaymentOrder({
        ...existingPayment,
        paymentId,
        paymentStatus: "VERIFIED",
      });

      const report = await queueService.enqueueAndProcessVerifiedOrder({
        orderId,
        payment: verifiedPayment,
        horoscope: horoscope || (await store.getHoroscopeForOrder(orderId)),
        userEmail: req.user.email || existingPayment.userEmail,
        userName: req.user.name || existingPayment.userName,
      });

      return res.json({
        verified: true,
        paymentStatus: "VERIFIED",
        reportId: report.reportId,
        generationStatus: report.generationStatus,
        emailStatus: report.emailStatus,
        message: "Payment verified and Malayalam horoscope PDF generated.",
      });
    } catch (err) {
      console.error("[payment/verify]", err);
      return res.status(500).json({ error: "Payment verification failed.", details: err.message });
    }
  });

  /**
   * POST /api/payment/webhook
   * Mounted BEFORE express.json() in server.js using express.raw({ type: "application/json" }).
   * Verifies Razorpay HMAC signature against raw request body Buffer.
   */
  router.post("/webhook", async (req, res) => {
    try {
      const signature = req.headers["x-razorpay-signature"];
      const webhookSecret =
        config.RAZORPAY_WEBHOOK_SECRET || (config.TEST_MODE ? "test_razorpay_webhook_secret" : "");

      if (!webhookSecret) {
        return res.status(500).json({ error: "RAZORPAY_WEBHOOK_SECRET not configured." });
      }
      if (!Buffer.isBuffer(req.body)) {
        return res.status(400).json({ error: "Raw request body buffer is required for webhook signature." });
      }

      const expectedSig = crypto
        .createHmac("sha256", webhookSecret)
        .update(req.body)
        .digest("hex");

      if (!timingSafeHexEquals(String(signature || ""), expectedSig)) {
        return res.status(400).json({ error: "Invalid webhook signature." });
      }

      const event = JSON.parse(req.body.toString("utf8"));
      const eventType = event.event || "";
      const paymentEntity = event?.payload?.payment?.entity;

      if (!["payment.captured", "order.paid"].includes(eventType) || !paymentEntity) {
        return res.json({ received: true, ignored: true });
      }

      const orderId = paymentEntity.order_id;
      const paymentId = paymentEntity.id;
      const amount = Number(paymentEntity.amount);
      const currency = String(paymentEntity.currency || "").toUpperCase();

      if (amount !== config.PRICE_PAISE || currency !== config.CURRENCY) {
        return res.status(400).json({ error: "Webhook payment amount mismatch (expected ₹99)." });
      }

      const existingPayment = await store.getPaymentByOrderId(orderId);
      if (!existingPayment) {
        return res.json({ received: true, orderKnown: false });
      }

      // Idempotent guard
      if (existingPayment.paymentStatus === "VERIFIED") {
        const existingReport = await store.getReportByOrderId(orderId);
        if (existingReport && existingReport.generationStatus === "READY") {
          return res.json({
            received: true,
            idempotent: true,
            reportId: existingReport.reportId,
          });
        }
      }

      const verifiedPayment = await store.savePaymentOrder({
        ...existingPayment,
        paymentId,
        paymentStatus: "VERIFIED",
      });

      const report = await queueService.enqueueAndProcessVerifiedOrder({
        orderId,
        payment: verifiedPayment,
        horoscope: await store.getHoroscopeForOrder(orderId),
        userEmail: existingPayment.userEmail || paymentEntity.email || "",
        userName: existingPayment.userName || "",
      });

      const { url } = createTemporaryDownloadToken(report.userId, report.reportId, 3600);
      return res.json({
        received: true,
        verified: true,
        reportId: report.reportId,
        downloadUrl: url,
      });
    } catch (err) {
      console.error("[payment/webhook]", err);
      return res.status(500).json({ error: "Webhook processing failed.", details: err.message });
    }
  });

  return router;
}

module.exports = { createPaymentRouter };
