const fs = require("fs");
const path = require("path");
const crypto = require("crypto");
const config = require("../config");

function ensureStorageDir(dirPath) {
  if (!fs.existsSync(dirPath)) {
    fs.mkdirSync(dirPath, { recursive: true });
  }
}

function sanitizeSegment(seg) {
  return String(seg || "").replace(/[^a-zA-Z0-9_-]/g, "_");
}

function getPrivateReportPath(userId, reportId) {
  const safeUid = sanitizeSegment(userId);
  const safeRep = sanitizeSegment(reportId);
  return path.join(config.PDF_STORAGE_DIR, "users", safeUid, `${safeRep}.pdf`);
}

async function savePrivatePdf(userId, reportId, pdfBuffer) {
  const targetPath = getPrivateReportPath(userId, reportId);
  ensureStorageDir(path.dirname(targetPath));
  await fs.promises.writeFile(targetPath, pdfBuffer);
  const storageKey = `users/${sanitizeSegment(userId)}/${sanitizeSegment(reportId)}.pdf`;
  return {
    storageKey,
    absolutePath: targetPath,
    sizeBytes: pdfBuffer.length,
  };
}

async function readPrivatePdf(userId, reportId) {
  const targetPath = getPrivateReportPath(userId, reportId);
  if (!fs.existsSync(targetPath)) {
    return null;
  }
  return fs.promises.readFile(targetPath);
}

function createTemporaryDownloadToken(userId, reportId, ttlSeconds = 3600) {
  const expiresAt = Date.now() + ttlSeconds * 1000;
  const payload = `${userId}:${reportId}:${expiresAt}`;
  const sig = crypto
    .createHmac("sha256", config.SIGNED_URL_SECRET)
    .update(payload)
    .digest("hex");
  return {
    expiresAt,
    token: sig,
    url: `${config.PUBLIC_BASE_URL}/api/report/download?reportId=${encodeURIComponent(
      reportId
    )}&uid=${encodeURIComponent(userId)}&exp=${expiresAt}&token=${sig}`,
  };
}

function verifyTemporaryDownloadToken(userId, reportId, expStr, token) {
  const expiresAt = Number(expStr);
  if (!Number.isFinite(expiresAt) || expiresAt < Date.now()) {
    return false;
  }
  if (typeof token !== "string" || !/^[0-9a-f]{64}$/i.test(token)) {
    return false;
  }
  const expected = crypto
    .createHmac("sha256", config.SIGNED_URL_SECRET)
    .update(`${userId}:${reportId}:${expiresAt}`)
    .digest("hex");
  return crypto.timingSafeEqual(Buffer.from(token, "hex"), Buffer.from(expected, "hex"));
}

module.exports = {
  savePrivatePdf,
  readPrivatePdf,
  getPrivateReportPath,
  createTemporaryDownloadToken,
  verifyTemporaryDownloadToken,
};
