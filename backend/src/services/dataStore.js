const { FieldValue } = require("firebase-admin/firestore");
const { initFirebaseAdminIfConfigured } = require("../middleware/auth");

/**
 * Dual-backed persistence store:
 * Uses Firebase Admin Firestore (named DB) when Admin SDK is configured,
 * and seamlessly uses deterministic in-memory store for isolated tests/dev mode.
 */
class AstraDataStore {
  constructor({ firestore = null } = {}) {
    this._customFirestore = firestore;
    this.payments = new Map(); // orderId -> paymentRecord
    this.reports = new Map(); // reportId -> reportRecord
    this.horoscopes = new Map(); // orderId -> horoscopePayload
    this.orderToReport = new Map(); // orderId -> reportId
  }

  _db() {
    if (this._customFirestore) return this._customFirestore;
    const { firestoreDb } = initFirebaseAdminIfConfigured();
    return firestoreDb;
  }

  async savePaymentOrder(payment) {
    const nowIso = new Date().toISOString();
    const record = {
      ...payment,
      updatedAtIso: nowIso,
      createdAtIso: payment.createdAtIso || nowIso,
    };
    this.payments.set(record.orderId, record);

    const db = this._db();
    if (db) {
      await db
        .collection("users")
        .doc(record.userId)
        .collection("payments")
        .doc(record.orderId)
        .set(
          {
            userId: record.userId,
            orderId: record.orderId,
            paymentId: record.paymentId || "",
            amountPaise: record.amountPaise,
            currency: record.currency,
            gateway: record.gateway,
            paymentStatus: record.paymentStatus,
            receipt: record.receipt,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
    }
    return record;
  }

  async getPaymentByOrderId(orderId, userIdHint = null) {
    if (this.payments.has(orderId)) {
      return this.payments.get(orderId);
    }
    const db = this._db();
    if (!db) return null;

    if (userIdHint) {
      const snap = await db
        .collection("users")
        .doc(userIdHint)
        .collection("payments")
        .doc(orderId)
        .get();
      if (snap.exists) {
        const data = snap.data();
        this.payments.set(orderId, data);
        return data;
      }
    }

    // Collection group lookup for asynchronous webhooks lacking Firebase Auth token
    const groupSnap = await db
      .collectionGroup("payments")
      .where("orderId", "==", orderId)
      .limit(1)
      .get();
    if (!groupSnap.empty) {
      const data = groupSnap.docs[0].data();
      this.payments.set(orderId, data);
      return data;
    }
    return null;
  }

  async saveHoroscopeForOrder(orderId, horoscope) {
    this.horoscopes.set(orderId, horoscope);
  }

  async getHoroscopeForOrder(orderId) {
    return this.horoscopes.get(orderId) || null;
  }

  async saveReport(report) {
    const nowIso = new Date().toISOString();
    const record = {
      ...report,
      createdAtIso: report.createdAtIso || nowIso,
      updatedAtIso: nowIso,
    };
    this.reports.set(record.reportId, record);
    if (record.orderId) {
      this.orderToReport.set(record.orderId, record.reportId);
    }

    const db = this._db();
    if (db) {
      await db
        .collection("users")
        .doc(record.userId)
        .collection("reports")
        .doc(record.reportId)
        .set(
          {
            userId: record.userId,
            reportId: record.reportId,
            orderId: record.orderId,
            reportName: record.reportName,
            userName: record.userName,
            horoscopeOwnerName: record.horoscopeOwnerName,
            birthDateFormatted: record.birthDateFormatted,
            birthTimeFormatted: record.birthTimeFormatted,
            birthPlaceMalayalam: record.birthPlaceMalayalam,
            recipientEmail: record.recipientEmail,
            amountPaise: record.amountPaise,
            currency: record.currency,
            paymentStatus: record.paymentStatus,
            generationStatus: record.generationStatus,
            emailStatus: record.emailStatus,
            storageKey: record.storageKey || "",
            pageCount: record.pageCount || 0,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
    }
    return record;
  }

  async getReportByOrderId(orderId) {
    const existingId = this.orderToReport.get(orderId);
    if (existingId && this.reports.has(existingId)) {
      return this.reports.get(existingId);
    }
    for (const rep of this.reports.values()) {
      if (rep.orderId === orderId) {
        return rep;
      }
    }
    const db = this._db();
    if (db) {
      const snap = await db
        .collectionGroup("reports")
        .where("orderId", "==", orderId)
        .limit(1)
        .get();
      if (!snap.empty) {
        const data = snap.docs[0].data();
        this.reports.set(data.reportId, data);
        this.orderToReport.set(orderId, data.reportId);
        return data;
      }
    }
    return null;
  }

  async getReportById(reportId, userIdHint = null) {
    if (this.reports.has(reportId)) {
      return this.reports.get(reportId);
    }
    const db = this._db();
    if (!db) return null;

    if (userIdHint) {
      const snap = await db
        .collection("users")
        .doc(userIdHint)
        .collection("reports")
        .doc(reportId)
        .get();
      if (snap.exists) {
        const data = snap.data();
        this.reports.set(reportId, data);
        return data;
      }
    }

    const snap = await db
      .collectionGroup("reports")
      .where("reportId", "==", reportId)
      .limit(1)
      .get();
    if (!snap.empty) {
      const data = snap.docs[0].data();
      this.reports.set(reportId, data);
      return data;
    }
    return null;
  }

  async listReportsForUser(userId) {
    const db = this._db();
    if (db) {
      const snap = await db
        .collection("users")
        .doc(userId)
        .collection("reports")
        .orderBy("createdAt", "desc")
        .get();
      const items = snap.docs.map((doc) => {
        const d = doc.data();
        return {
          ...d,
          createdAtIso: d.createdAt?.toDate ? d.createdAt.toDate().toISOString() : d.createdAtIso || "",
        };
      });
      items.forEach((it) => this.reports.set(it.reportId, it));
      return items;
    }

    return Array.from(this.reports.values())
      .filter((r) => r.userId === userId)
      .sort((a, b) => String(b.createdAtIso).localeCompare(String(a.createdAtIso)));
  }
}

module.exports = { AstraDataStore };
