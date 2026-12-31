// transfer-notify — automatic WhatsApp alert for a new transfer receipt.
//
// Called (fire-and-forget) by the ZAll app/web right after a transfer row is
// inserted. Looks up the RECIPIENT profile and messages their WhatsApp that
// a new transfer arrived — with amount, sender, and a MATCH WARNING when the
// receipt data does not match the recipient's configured bank details.
//
// Delivery strategy (Meta rules):
//   1. Free-form TEXT message — works only inside the 24h customer-service
//      window (recipient must have messaged the business number recently).
//   2. If Meta rejects the text (typically error 131047: outside the
//      window), fall back to an approved TEMPLATE message which Meta
//      allows proactively, any time.
//
// Project secrets (Settings -> Edge Functions):
//   WHATSAPP_ACCESS_TOKEN      Meta WhatsApp Cloud API access token
//                              (use a PERMANENT system-user token in
//                              production; the dev/setup token expires
//                              after 24 hours)
//   WHATSAPP_PHONE_NUMBER_ID   Meta WhatsApp sender phone-number id
//   WHATSAPP_TEMPLATE_NAME     optional, default "new_transfer_alert"
//   WHATSAPP_TEMPLATE_LANG     optional, default "ar"
//
// One-time Meta setup for the template (WhatsApp -> Message templates):
//   Name: new_transfer_alert | Category: Utility | Language: Arabic
//   Body: مرحباً {{1}}، وصلك إشعار تحويل جديد في ZAll بمبلغ {{2}} من {{3}}.
//         حالة البيانات: {{4}}. افتح التطبيق — قسم «التحويلات» — لعرض
//         صورة الإشعار وتأكيده.
//   Example values: {{1}}=أحمد {{2}}=150,000 {{3}}=محمد {{4}}=مطابقة لبيانات حسابك
// NOTE: with Meta TEST numbers, every recipient number must be added in
// the dashboard (WhatsApp -> API Setup -> step 3) or sends are rejected.
//
// SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY are injected automatically.
// Deploy: supabase functions deploy transfer-notify --no-verify-jwt

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const WA_TOKEN = Deno.env.get("WHATSAPP_ACCESS_TOKEN") ?? "";
const WA_PHONE_ID = Deno.env.get("WHATSAPP_PHONE_NUMBER_ID") ?? "";
const WA_TEMPLATE = Deno.env.get("WHATSAPP_TEMPLATE_NAME") ?? "new_transfer_alert";
const WA_TEMPLATE_LANG = Deno.env.get("WHATSAPP_TEMPLATE_LANG") ?? "ar";

/** Meta wants international digits only: 249 + national number for Sudan. */
function normalizePhone(raw: string): string {
  let d = (raw ?? "").replace(/[^0-9]/g, "");
  if (d.startsWith("00")) d = d.slice(2);
  if (d.startsWith("0")) d = "249" + d.slice(1);
  else if (d.length === 9) d = "249" + d;
  return d;
}

async function waPost(
  payload: Record<string, unknown>,
): Promise<{ ok: boolean; status: number; meta: string }> {
  const res = await fetch(`https://graph.facebook.com/v21.0/${WA_PHONE_ID}/messages`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${WA_TOKEN}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
  });
  const meta = (await res.text().catch(() => "")).slice(0, 300);
  return { ok: res.ok, status: res.status, meta };
}

Deno.serve(async (req: Request) => {
  try {
    const { transfer_id } = await req.json().catch(() => ({}));
    if (!transfer_id) {
      return Response.json({ ok: false, error: "transfer_id required" }, { status: 400 });
    }
    if (!WA_TOKEN || !WA_PHONE_ID) {
      return Response.json({ ok: true, whatsapp: "not_configured" });
    }
    const headers = {
      apikey: SERVICE_KEY,
      Authorization: `Bearer ${SERVICE_KEY}`,
    };
    const trRes = await fetch(
      `${SUPABASE_URL}/rest/v1/transfer_receipts?id=eq.${transfer_id}&select=*`,
      { headers },
    );
    const transfers = await trRes.json();
    const tr = Array.isArray(transfers) ? transfers[0] : null;
    if (!tr) return Response.json({ ok: false, reason: "transfer_not_found" });

    const pRes = await fetch(
      `${SUPABASE_URL}/rest/v1/profiles?id=eq.${tr.profile_id}&select=whatsapp,display_name,username`,
      { headers },
    );
    const profs = await pRes.json();
    const prof = Array.isArray(profs) ? profs[0] : null;
    const phone = normalizePhone(prof?.whatsapp ?? "");
    if (!phone) return Response.json({ ok: true, whatsapp: "no_number" });

    const name = prof?.display_name || prof?.username || "";
    const statusLine =
      tr.match_status === "unmatched"
        ? "غير مطابقة — تحقق من الإشعار قبل التأكيد"
        : tr.match_status === "matched"
          ? "مطابقة لبيانات حسابك"
          : "جديد";

    let text =
      `تحويل جديد في ZAll\n\nمرحباً ${name}،\n` +
      `وصلك إشعار تحويل بمبلغ: ${tr.amount}\nمن: ${tr.sender_name}\n` +
      `صورة الإشعار وتفاصيله في انتظارك داخل تطبيق ZAll — قسم «التحويلات».`;
    if (tr.match_status === "unmatched") {
      text +=
        `\n\nتنبيه أمان: بيانات الإشعار لا تطابق بيانات حسابك المضبوطة في ZAll — ` +
        `قد لا يكون الإشعار صحيحاً، تحقق جيداً قبل تأكيد الاستلام.`;
    } else if (tr.match_status === "matched") {
      text += `\n\nبيانات الإشعار مطابقة لحسابك المضبوط في ZAll.`;
    }

    const base = {
      messaging_product: "whatsapp",
      recipient_type: "individual",
      to: phone,
    };

    // 1) Free-form text (only inside the 24h window).
    const textRes = await waPost({ ...base, type: "text", text: { body: text } });
    if (textRes.ok) return Response.json({ ok: true, whatsapp: "sent_text" });

    // 2) Approved template (proactive, works any time).
    const tplRes = await waPost({
      ...base,
      type: "template",
      template: {
        name: WA_TEMPLATE,
        language: { policy: "deterministic", code: WA_TEMPLATE_LANG },
        components: [
          {
            type: "body",
            parameters: [
              { type: "text", text: String(name || "مستخدم") },
              { type: "text", text: String(tr.amount ?? "") },
              { type: "text", text: String(tr.sender_name ?? "") },
              { type: "text", text: statusLine },
            ],
          },
        ],
      },
    });
    if (tplRes.ok) {
      return Response.json({ ok: true, whatsapp: "sent_template", text_error: textRes.meta });
    }
    return Response.json({
      ok: true,
      whatsapp: "send_failed",
      text_error: textRes.meta,
      template_error: tplRes.meta,
    });
  } catch (e) {
    return Response.json({ ok: false, error: String(e) }, { status: 500 });
  }
});
