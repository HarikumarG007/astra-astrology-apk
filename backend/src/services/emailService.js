const config = require("../config");

const EMAIL_SUBJECT = "Your Complete Malayalam Astrology Report – Astra Astrology";
const EMAIL_TEXT_BODY = [
  "Thank you for choosing Astra Astrology Malayalam.",
  "",
  "Your complete Malayalam horoscope report is ready.",
  "",
  "You can download your report from your registered account.",
].join("\n");

const MAX_ATTACHMENT_BYTES = 8 * 1024 * 1024; // 8 MB safe limit under Brevo transactional caps

function buildEmailHtml({ userName, reportId, downloadUrl, hasAttachment }) {
  const linkSection = !hasAttachment && downloadUrl
    ? `<p style="margin-top:16px;"><a href="${downloadUrl}" style="background:#7A4E0D;color:#ffffff;padding:12px 20px;border-radius:8px;text-decoration:none;font-weight:bold;">Download Your Malayalam Horoscope PDF</a></p>
       <p style="font-size:12px;color:#555;">This secure authenticated download link expires shortly. You can also access all reports anytime in <strong>My Reports (എന്റെ റിപ്പോർട്ടുകൾ)</strong>.</p>`
    : `<p style="margin-top:12px;">Your complete 14-section Malayalam PDF report (<strong>${reportId}</strong>) is attached directly to this email and saved in your <strong>My Reports</strong> dashboard.</p>`;

  return `
    <div style="font-family:Arial,Helvetica,sans-serif;max-width:600px;margin:0 auto;border:1px solid #d9cdb8;border-radius:12px;overflow:hidden;background:#fdfbf6;">
      <div style="background:#7a4e0d;color:#ffffff;padding:20px 24px;">
        <h2 style="margin:0;font-size:20px;">Astra Astrology Malayalam</h2>
        <p style="margin:4px 0 0;font-size:13px;opacity:0.9;">കേരള പാരമ്പര്യ സമ്പൂർണ്ണ ജാതക റിപ്പോർട്ട്</p>
      </div>
      <div style="padding:24px;color:#1c1812;line-height:1.6;">
        <p>Dear ${userName || "Valued User"},</p>
        <p>Thank you for choosing Astra Astrology Malayalam.</p>
        <p>Your complete Malayalam horoscope report is ready.</p>
        <p>You can download your report from your registered account.</p>
        ${linkSection}
        <hr style="border:none;border-top:1px solid #e5d9c3;margin:20px 0;"/>
        <p style="font-size:12px;color:#666;">Report ID: ${reportId} • Support: harikumarg004@gmail.com</p>
      </div>
    </div>
  `;
}

async function sendReportEmail({
  recipientEmail,
  userName,
  reportId,
  pdfBuffer,
  signedDownloadUrl,
  fetchImpl = fetch,
}) {
  if (!recipientEmail) {
    return { sent: false, emailStatus: "FAILED", message: "Recipient email is missing." };
  }

  const attachPdf = pdfBuffer && pdfBuffer.length <= MAX_ATTACHMENT_BYTES;
  const emailStatusOnSuccess = attachPdf ? "SENT" : "LINK_SENT";

  const payload = {
    sender: {
      name: config.BREVO_SENDER_NAME,
      email: config.BREVO_SENDER_EMAIL,
    },
    to: [{ email: recipientEmail, name: userName || recipientEmail }],
    subject: EMAIL_SUBJECT,
    textContent:
      attachPdf || !signedDownloadUrl
        ? EMAIL_TEXT_BODY
        : `${EMAIL_TEXT_BODY}\n\nSecure Download Link (temporary): ${signedDownloadUrl}`,
    htmlContent: buildEmailHtml({
      userName,
      reportId,
      downloadUrl: signedDownloadUrl,
      hasAttachment: Boolean(attachPdf),
    }),
  };

  if (attachPdf) {
    payload.attachment = [
      {
        name: `Astra_Malayalam_Horoscope_${reportId}.pdf`,
        content: pdfBuffer.toString("base64"),
      },
    ];
  }

  // Test mode or unconfigured Brevo key: return deterministic simulated dispatch result for test verification
  if (!config.BREVO_API_KEY) {
    if (config.TEST_MODE) {
      return {
        sent: true,
        emailStatus: emailStatusOnSuccess,
        simulated: true,
        subject: EMAIL_SUBJECT,
        hasAttachment: Boolean(attachPdf),
        message: "Test mode: Brevo API key not configured; email payload verified.",
      };
    }
    return {
      sent: false,
      emailStatus: "FAILED",
      message: "BREVO_API_KEY is not configured on the server.",
    };
  }

  const resp = await fetchImpl("https://api.brevo.com/v3/smtp/email", {
    method: "POST",
    headers: {
      "api-key": config.BREVO_API_KEY,
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify(payload),
  });

  if (!resp.ok) {
    const errText = await resp.text();
    throw new Error(`Brevo API error (${resp.status}): ${errText}`);
  }

  return {
    sent: true,
    emailStatus: emailStatusOnSuccess,
    simulated: false,
    subject: EMAIL_SUBJECT,
    hasAttachment: Boolean(attachPdf),
    message: attachPdf
      ? "Complete Malayalam PDF report emailed as attachment."
      : "Secure authenticated download link emailed.",
  };
}

module.exports = {
  EMAIL_SUBJECT,
  EMAIL_TEXT_BODY,
  MAX_ATTACHMENT_BYTES,
  sendReportEmail,
};
