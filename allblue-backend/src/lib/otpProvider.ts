export interface OtpDeliveryInput {
  identifier: string;
  channel: "phone" | "email";
  code: string;
}

export interface OtpDeliveryResult {
  provider: "brevo" | "resend" | "msg91" | "dev";
  delivered: boolean;
}

function buildOtpEmailContent(code: string) {
  return {
    subject: `Your allblue verification code: ${code}`,
    text: `Your allblue sign-in code is ${code}. It expires in 10 minutes.`,
    html: `
      <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;max-width:460px;margin:0 auto;padding:24px;color:#0E2A4A;">
        <p style="font-size:14px;color:#4A5B7A;margin:0 0 8px;">allblue family care</p>
        <h2 style="margin:0 0 16px;font-size:22px;">Your sign-in code</h2>
        <div style="background:#EEF4FC;border:1px solid #E1E8F3;border-radius:14px;padding:18px;text-align:center;font-size:28px;font-weight:700;letter-spacing:6px;font-family:monospace;color:#1A6BBF;">
          ${code}
        </div>
        <p style="font-size:14px;color:#4A5B7A;margin:16px 0 0;">This code expires in 10 minutes. If you didn't request it, you can ignore this email.</p>
      </div>
    `,
  };
}

export async function sendOtpChallenge(input: OtpDeliveryInput): Promise<OtpDeliveryResult> {
  if (input.channel === "email") {
    const emailContent = buildOtpEmailContent(input.code);

    const brevoKey = process.env.BREVO_API_KEY?.trim();
    if (brevoKey) {
      const senderEmail = process.env.BREVO_SENDER_EMAIL?.trim();
      if (!senderEmail) {
        throw new Error(
          "BREVO_SENDER_EMAIL is not set. Add your Brevo-verified sender email in Render Environment."
        );
      }
      const senderName = process.env.BREVO_SENDER_NAME?.trim() || "allblue";
      const res = await fetch("https://api.brevo.com/v3/smtp/email", {
        method: "POST",
        headers: {
          "api-key": brevoKey,
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          sender: { name: senderName, email: senderEmail },
          to: [{ email: input.identifier }],
          subject: emailContent.subject,
          textContent: emailContent.text,
          htmlContent: emailContent.html,
        }),
      });
      if (!res.ok) {
        const errBody = await res.text().catch(() => "");
        throw new Error(`Brevo email delivery failed (${res.status}): ${errBody || res.statusText}`);
      }
      return { provider: "brevo", delivered: true };
    }

    const resendKey = process.env.RESEND_API_KEY?.trim();
    if (resendKey) {
      const from = process.env.RESEND_FROM_EMAIL?.trim() || "allblue <onboarding@resend.dev>";
      const res = await fetch("https://api.resend.com/emails", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${resendKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          from,
          to: [input.identifier],
          subject: emailContent.subject,
          text: emailContent.text,
          html: emailContent.html,
        }),
      });
      if (!res.ok) {
        const errBody = await res.text().catch(() => "");
        throw new Error(`Resend email delivery failed (${res.status}): ${errBody || res.statusText}`);
      }
      return { provider: "resend", delivered: true };
    }
  }

  if (input.channel === "phone") {
    const authKey = process.env.MSG91_AUTHKEY?.trim();
    const templateId = process.env.MSG91_TEMPLATE_ID?.trim();
    if (authKey && templateId) {
      const mobile = input.identifier.replace(/^\+/, "");
      const res = await fetch("https://control.msg91.com/api/v5/otp", {
        method: "POST",
        headers: {
          authkey: authKey,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          template_id: templateId,
          mobile,
          otp: input.code,
          otp_expiry: 10,
        }),
      });
      const json = (await res.json().catch(() => null)) as { type?: string; message?: string } | null;
      if (!res.ok || json?.type === "error") {
        throw new Error(`MSG91 SMS delivery failed: ${json?.message || res.statusText}`);
      }
      return { provider: "msg91", delivered: true };
    }
  }

  if (process.env.NODE_ENV === "production") {
    throw new Error(
      input.channel === "email"
        ? "BREVO_API_KEY (+ BREVO_SENDER_EMAIL) or RESEND_API_KEY is not configured for production email OTP."
        : "MSG91_AUTHKEY and MSG91_TEMPLATE_ID are not configured for production SMS OTP."
    );
  }

  return { provider: "dev", delivered: false };
}
