export interface OtpDeliveryInput {
  identifier: string;
  channel: "phone" | "email";
  code: string;
}

export interface OtpDeliveryResult {
  provider: "resend" | "msg91" | "dev";
  delivered: boolean;
}

export async function sendOtpChallenge(input: OtpDeliveryInput): Promise<OtpDeliveryResult> {
  if (input.channel === "email") {
    const apiKey = process.env.RESEND_API_KEY?.trim();
    if (apiKey) {
      const from = process.env.RESEND_FROM_EMAIL?.trim() || "allblue <onboarding@resend.dev>";
      const res = await fetch("https://api.resend.com/emails", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${apiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          from,
          to: [input.identifier],
          subject: `Your allblue verification code: ${input.code}`,
          text: `Your allblue sign-in code is ${input.code}. It expires in 10 minutes.`,
          html: `
            <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;max-width:460px;margin:0 auto;padding:24px;color:#0E2A4A;">
              <p style="font-size:14px;color:#4A5B7A;margin:0 0 8px;">allblue family care</p>
              <h2 style="margin:0 0 16px;font-size:22px;">Your sign-in code</h2>
              <div style="background:#EEF4FC;border:1px solid #E1E8F3;border-radius:14px;padding:18px;text-align:center;font-size:28px;font-weight:700;letter-spacing:6px;font-family:monospace;color:#1A6BBF;">
                ${input.code}
              </div>
              <p style="font-size:14px;color:#4A5B7A;margin:16px 0 0;">This code expires in 10 minutes. If you didn't request it, you can ignore this email.</p>
            </div>
          `,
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
        ? "RESEND_API_KEY is not configured for production email OTP."
        : "MSG91_AUTHKEY and MSG91_TEMPLATE_ID are not configured for production SMS OTP."
    );
  }

  return { provider: "dev", delivered: false };
}
