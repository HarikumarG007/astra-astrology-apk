const path = require("path");
const fs = require("fs");
require("dotenv").config();

function resolveMalayalamFontPath() {
  const candidates = [
    path.resolve(__dirname, "../../app/src/main/res/font/noto_sans_malayalam.ttf"),
    path.resolve(__dirname, "../fonts/noto_sans_malayalam.ttf"),
  ];
  for (const candidate of candidates) {
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  return null;
}

module.exports = {
  PORT: parseInt(process.env.PORT || "8080", 10),
  TEST_MODE: process.env.TEST_MODE !== "false",
  PUBLIC_BASE_URL: (process.env.PUBLIC_BASE_URL || "http://localhost:8080").replace(/\/$/, ""),
  PRICE_PAISE: 9900,
  CURRENCY: "INR",
  FIREBASE_PROJECT_ID: process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0981646901",
  FIRESTORE_DATABASE_ID:
    process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-astraast-bea089be-2c1f-414a-a73e-0007613f402d",
  RAZORPAY_KEY_ID: process.env.RAZORPAY_KEY_ID || "",
  RAZORPAY_KEY_SECRET: process.env.RAZORPAY_KEY_SECRET || "",
  RAZORPAY_WEBHOOK_SECRET: process.env.RAZORPAY_WEBHOOK_SECRET || "",
  BREVO_API_KEY: process.env.BREVO_API_KEY || "",
  BREVO_SENDER_EMAIL: process.env.BREVO_SENDER_EMAIL || "noreply@astraastrology.in",
  BREVO_SENDER_NAME: process.env.BREVO_SENDER_NAME || "Astra Astrology Malayalam",
  PDF_STORAGE_DIR: path.resolve(process.env.PDF_STORAGE_DIR || path.resolve(__dirname, "../storage/reports")),
  SIGNED_URL_SECRET: process.env.SIGNED_URL_SECRET || "astra_dev_signed_url_secret_change_in_prod",
  MALAYALAM_FONT_PATH: resolveMalayalamFontPath(),
};
