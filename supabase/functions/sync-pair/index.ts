import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

async function sha256Hex(texto: string): Promise<string> {
  const bytes = new TextEncoder().encode(texto);
  const hash = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(hash))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Método no permitido" }), { status: 405 });
  }

  const { codigo, idInstalacion } = await req.json().catch(() => ({}));
  if (!codigo || !idInstalacion) {
    return new Response(JSON.stringify({ error: "codigo e idInstalacion son obligatorios" }), { status: 400 });
  }

  const supabase = createClient(
    Deno.env.get("SUPABASE_URL") ?? "",
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
  );

  const codigoHash = await sha256Hex(String(codigo).trim());
  const { data: registro, error: errCodigo } = await supabase
    .from("codigos_emparejamiento")
    .select("id, caja_id, expira_en, usado_en")
    .eq("codigo_hash", codigoHash)
    .maybeSingle();

  if (errCodigo || !registro) {
    return new Response(JSON.stringify({ error: "Código inválido" }), { status: 401 });
  }
  if (registro.usado_en || new Date(registro.expira_en).getTime() < Date.now()) {
    return new Response(JSON.stringify({ error: "Código usado o vencido" }), { status: 401 });
  }

  const tokenPlano = crypto.randomUUID() + "-" + crypto.randomUUID();
  const tokenHash = await sha256Hex(tokenPlano);

  const { error: errDisp } = await supabase.from("dispositivos").upsert(
    {
      caja_id: registro.caja_id,
      id_instalacion: String(idInstalacion).trim(),
      token_hash: tokenHash,
      activo: true,
      revocado_en: null,
    },
    { onConflict: "caja_id,id_instalacion" },
  );

  if (errDisp) {
    return new Response(JSON.stringify({ error: "No se pudo vincular el dispositivo" }), { status: 500 });
  }

  await supabase
    .from("codigos_emparejamiento")
    .update({ usado_en: new Date().toISOString() })
    .eq("id", registro.id);

  return new Response(JSON.stringify({ token: tokenPlano }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
});
