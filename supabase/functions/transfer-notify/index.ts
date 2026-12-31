// transfer-notify — automatic WhatsApp alert for a new transfer receipt.
//
// Called (fire-and-forget) by the ZAll app/web right after a transfer row is
// inserted. Looks up the RECIPIENT profile, then messages their WhatsApp
// (when a number is configured) that a new transfer arrived — with amount,
// sender, and a MATCH WARNING when the receipt data does not match the
// recipient's configured bank details (possible fake receipt).
//
// Requires project secrets (same names):
//   WHATSAPP_ACCESS_TOKEN      Meta WhatsApp Cloud API access token
//   WHATSAPP_PHONE_NUMBER_ID   Meta WhatsApp sender phone-number id
// SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY are injected automatically.
// Without the WhatsApp secrets the function returns { whatsapp: "not_configured" }
// and delivery still happens in-app (transfers section + badge).
// Deploy: supabase functions deploy transfer-notify --no-verify-jwt
// (this repo copy is the source of truth; see docs/SETUP.md).

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const WA_TOKEN = Deno.env.get("WHATSAPP_ACCESS_TOKEN") ?? "";
const WA_PHONE_ID = Deno.env.get("WHATSAPP_PHONE_NUMBER_ID") ?? "";

async function waSend(to: string, text: string): Promise<boolean> {
  const res = await fetch(`https://graph.facebook.com/v21.0/${WA_PHONE_ID}/messages`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${WA_TOKEN}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      messaging_product: "whatsapp",
      recipient_type: "individual",
      to,
      type: "text",
      text: { body: text },
    }),
  });
  return res.ok;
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
    const phone = (prof?.whatsapp ?? "").replace(/[^0-9]/g, "").replace(/^00/, "");
    if (!phone) return Response.json({ ok: true, whatsapp: "no_number" });

    const name = prof?.display_name || prof?.username || "";
    let text =
      `🔔 تحويل جديد في ZAll\n\nمرحباً ${name}،\n` +
      `وصلك إشعار تحويل بمبلغ: ${tr.amount}\nمن: ${tr.sender_name}\n` +
      `صورة الإشعار وتفاصيله في انتظارك داخل تطبيق ZAll — قسم «التحويلات».`;
    if (tr.match_status === "unmatched") {
      text +=
        `\n\n⚠️ تنبيه أمان: بيانات الإشعار (رقم الحساب/الهاتف/الاسم) لا تطابق ` +
        `بيانات حسابك المضبوطة في ZAll. تحقق من الإشعار جيداً قبل تأكيد ` +
        `الاستلام — قد لا يكون الإشعار صحيحاً.`;
    } else if (tr.match_status === "matched") {
      text += `\n\n✅ بيانات الإشعار مطابقة لحسابك المضبوط في ZAll.`;
    }

    const ok = await waSend(phone, text);
    return Response.json({ ok: true, whatsapp: ok ? "sent" : "send_failed" });
  } catch (e) {
    return Response.json({ ok: false, error: String(e) }, { status: 500 });
  }
});
