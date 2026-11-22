const express = require("express");
const cors = require("cors");
const helmet = require("helmet");
const config = require("./config");
const { createAuthMiddleware, initFirebaseAdminIfConfigured } = require("./middleware/auth");
const { AstraDataStore } = require("./services/dataStore");
const { ReportQueueService } = require("./services/reportQueueService");
const { createPaymentRouter } = require("./routes/paymentRoutes");
const { createReportRouter } = require("./routes/reportRoutes");
const { sendReportEmail } = require("./services/emailService");

function createApp(options = {}) {
  const app = express();
  const store = options.store || new AstraDataStore();
  const emailSender = options.emailSender || sendReportEmail;
  const queueService =
    options.queueService || new ReportQueueService({ store, emailSender });
  const requireAuth =
    options.requireAuth || createAuthMiddleware({ verifyIdTokenImpl: options.verifyIdTokenImpl });

  app.use(helmet());
  app.use(cors());

  // CRITICAL: Razorpay Webhook MUST receive exact raw Buffer BEFORE express.json() parses bodies
  app.use("/api/payment/webhook", express.raw({ type: "application/json", limit: "1mb" }));
  app.use(express.json({ limit: "2mb" }));

  app.get("/health", (_req, res) => {
    res.json({
      status: "ok",
      service: "astra-astrology-malayalam-backend",
      pricePaise: config.PRICE_PAISE,
      currency: config.CURRENCY,
      malayalamFontAvailable: Boolean(config.MALAYALAM_FONT_PATH),
      testMode: config.TEST_MODE,
    });
  });

  app.use(
    "/api/payment",
    createPaymentRouter({
      store,
      queueService,
      requireAuth,
      razorpayClient: options.razorpayClient || null,
    })
  );
  app.use(
    "/api/report",
    createReportRouter({
      store,
      queueService,
      requireAuth,
      emailSender,
    })
  );

  return { app, store, queueService };
}

if (require.main === module) {
  initFirebaseAdminIfConfigured();
  const { app } = createApp();
  app.listen(config.PORT, () => {
    console.log(
      `[astra-backend] Listening on port ${config.PORT} (TEST_MODE=${config.TEST_MODE}, Font=${Boolean(
        config.MALAYALAM_FONT_PATH
      )})`
    );
  });
}

module.exports = { createApp };
