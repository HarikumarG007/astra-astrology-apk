const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");
const config = require("../config");

let adminApp = null;
let firestoreDb = null;

function initFirebaseAdminIfConfigured() {
  if (adminApp) return { adminApp, firestoreDb };

  try {
    if (admin.apps.length > 0) {
      adminApp = admin.app();
    } else if (process.env.FIREBASE_SERVICE_ACCOUNT_JSON) {
      const credObj = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
      adminApp = admin.initializeApp({
        credential: admin.credential.cert(credObj),
        projectId: config.FIREBASE_PROJECT_ID,
      });
    } else if (process.env.GOOGLE_APPLICATION_CREDENTIALS) {
      adminApp = admin.initializeApp({
        credential: admin.credential.applicationDefault(),
        projectId: config.FIREBASE_PROJECT_ID,
      });
    } else {
      return { adminApp: null, firestoreDb: null };
    }

    firestoreDb = getFirestore(adminApp, config.FIRESTORE_DATABASE_ID);
    return { adminApp, firestoreDb };
  } catch (err) {
    console.warn("[auth] Firebase Admin initialization skipped/failed:", err.message);
    return { adminApp: null, firestoreDb: null };
  }
}

function createAuthMiddleware({ verifyIdTokenImpl } = {}) {
  return async function requireAuth(req, res, next) {
    try {
      const authHeader = req.headers.authorization || "";
      if (!authHeader.startsWith("Bearer ")) {
        return res.status(401).json({ error: "Missing or invalid Authorization Bearer token." });
      }
      const token = authHeader.slice("Bearer ".length).trim();
      if (!token) {
        return res.status(401).json({ error: "Empty Bearer token." });
      }

      if (typeof verifyIdTokenImpl === "function") {
        const decoded = await verifyIdTokenImpl(token);
        if (!decoded || !decoded.uid) {
          return res.status(401).json({ error: "Invalid authentication token." });
        }
        req.user = {
          uid: decoded.uid,
          email: decoded.email || "",
          emailVerified: Boolean(decoded.email_verified ?? decoded.emailVerified),
          name: decoded.name || decoded.email || "Astra User",
        };
        return next();
      }

      const { adminApp: app } = initFirebaseAdminIfConfigured();
      if (app) {
        const decoded = await app.auth().verifyIdToken(token);
        req.user = {
          uid: decoded.uid,
          email: decoded.email || "",
          emailVerified: Boolean(decoded.email_verified),
          name: decoded.name || decoded.email || "Astra User",
        };
        return next();
      }

      // Standalone dev/test token decoding strictly when TEST_MODE=true and no Admin SDK creds configured
      if (config.TEST_MODE && token.startsWith("test-token:")) {
        const [, uid, email = "testuser@astra.local", name = "Test User"] = token.split(":");
        if (!uid) {
          return res.status(401).json({ error: "Invalid test token format." });
        }
        req.user = { uid, email, emailVerified: true, name };
        return next();
      }

      return res.status(503).json({
        error: "Firebase Admin SDK is not configured on backend server.",
      });
    } catch (err) {
      return res.status(401).json({
        error: "Unauthorized: Invalid or expired Firebase ID token.",
        details: err.message,
      });
    }
  };
}

module.exports = {
  initFirebaseAdminIfConfigured,
  createAuthMiddleware,
};
