import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const ENTIDADES_PERMITIDAS = new Set(["socio", "prestamo", "aporte", "movimiento_caja"]);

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

  const auth = req.headers.get("Authorization") ?? "";
  const token = auth.startsWith("Bearer ") ? auth.slice(7).trim() : "";
  if (!token) {
    return new Response(JSON.stringify({ error: "Token requerido" }), { status: 401 });
  }

  const supabase = createClient(
    Deno.env.get("SUPABASE_URL") ?? "",
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "",
  );

  const tokenHash = await sha256Hex(token);
  const { data: dispositivo } = await supabase
    .from("dispositivos")
    .select("id, caja_id, activo")
    .eq("token_hash", tokenHash)
    .maybeSingle();

  if (!dispositivo || !dispositivo.activo) {
    return new Response(JSON.stringify({ error: "Dispositivo no autorizado" }), { status: 401 });
  }

  const { cambios } = await req.json().catch(() => ({ cambios: [] }));
  if (!Array.isArray(cambios) || cambios.length > 100) {
    return new Response(JSON.stringify({ error: "Lote inválido o excede límite de 100" }), { status: 400 });
  }

  const acuses = [];
  for (const c of cambios) {
    if (!c?.cambioId || !ENTIDADES_PERMITIDAS.has(c?.entidad) || !c?.entidadId) {
      acuses.push({ cambioId: c?.cambioId ?? "", aceptado: false, codigoConflicto: "FORMATO_INVALIDO" });
      continue;
    }

    const { error } = await supabase.from("eventos_sync").upsert(
      {
        caja_id: dispositivo.caja_id,
        dispositivo_id: dispositivo.id,
        cambio_id: c.cambioId,
        entidad: c.entidad,
        entidad_id: c.entidadId,
        version_local: c.versionLocal ?? 1,
        registrado_en: c.registradoEn ?? 0,
        eliminado: Boolean(c.eliminado),
        datos: c.datos ?? {},
      },
      { onConflict: "caja_id,dispositivo_id,cambio_id", ignoreDuplicates: true },
    );

    acuses.push({
      cambioId: c.cambioId,
      aceptado: !error,
      codigoConflicto: error ? "ERROR_PERSISTENCIA" : null,
    });
  }

  return new Response(JSON.stringify({ acuses }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
});
