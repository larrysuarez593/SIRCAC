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

  const { cursor } = await req.json().catch(() => ({ cursor: "0" }));
  const cursorNum = Number(cursor ?? 0) || 0;

  const { data: eventos, error } = await supabase
    .from("eventos_sync")
    .select("cursor, cambio_id, entidad, entidad_id, version_local, registrado_en, eliminado, datos")
    .eq("caja_id", dispositivo.caja_id)
    .gt("cursor", cursorNum)
    .order("cursor", { ascending: true })
    .limit(100);

  if (error) {
    return new Response(JSON.stringify({ error: "Error al consultar eventos" }), { status: 500 });
  }

  const lista = (eventos ?? []).map((e) => ({
    cambioId: e.cambio_id,
    entidad: e.entidad,
    entidadId: e.entidad_id,
    versionLocal: e.version_local,
    registradoEn: e.registrado_en,
    eliminado: e.eliminado,
    datos: e.datos,
  }));

  const nuevoCursor = eventos && eventos.length > 0
    ? String(eventos[eventos.length - 1].cursor)
    : String(cursorNum);

  return new Response(JSON.stringify({ nuevoCursor, cambios: lista }), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
});
