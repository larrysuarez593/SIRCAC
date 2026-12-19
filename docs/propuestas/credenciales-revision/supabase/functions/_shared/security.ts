import { createClient, type SupabaseClient } from "https://esm.sh/@supabase/supabase-js@2";

export const HEADERS_SEGURIDAD: Record<string, string> = {
  "Content-Type": "application/json; charset=utf-8",
  "X-Content-Type-Options": "nosniff",
  "X-Frame-Options": "DENY",
  "Referrer-Policy": "no-referrer",
  "Cache-Control": "no-store, no-cache, must-revalidate",
  "Pragma": "no-cache",
  "Strict-Transport-Security": "max-age=63072000; includeSubDomains; preload",
  "Content-Security-Policy": "default-src 'none'; frame-ancestors 'none'",
  "Permissions-Policy": "camera=(), microphone=(), geolocation=()",
};

export interface DispositivoAutenticado {
  id: string;
  caja_id: string;
}

export function responderJson(
  cuerpo: Record<string, unknown>,
  status: number,
  headersExtra?: Record<string, string>,
): Response {
  return new Response(JSON.stringify(cuerpo), {
    status,
    headers: { ...HEADERS_SEGURIDAD, ...(headersExtra ?? {}) },
  });
}

export async function sha256Hex(texto: string): Promise<string> {
  const bytes = new TextEncoder().encode(texto);
  const hash = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(hash))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

export function crearClienteAdmin(): SupabaseClient | null {
  const url = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  if (!url || !serviceKey) {
    return null;
  }
  return createClient(url, serviceKey, {
    auth: {
      persistSession: false,
      autoRefreshToken: false,
    },
  });
}

export function exigirHttpsYPost(req: Request): Response | null {
  if (req.method !== "POST") {
    return responderJson({ error: "Método no permitido" }, 405, { Allow: "POST" });
  }
  const proto = req.headers.get("x-forwarded-proto");
  const host = (req.headers.get("host") ?? "").toLowerCase();
  const esLocal = host.startsWith("localhost") || host.startsWith("127.0.0.1");
  if (proto === "http" && !esLocal) {
    return responderJson({ error: "Se requiere HTTPS" }, 403);
  }
  const contentType = (req.headers.get("content-type") ?? "").toLowerCase();
  if (!contentType.includes("application/json")) {
    return responderJson({ error: "Content-Type debe ser application/json" }, 415);
  }
  return null;
}

export async function leerJsonAcotado(
  req: Request,
  maxBytes: number,
): Promise<{ ok: true; data: Record<string, unknown> } | { ok: false; response: Response }> {
  const declaredLen = req.headers.get("content-length");
  if (declaredLen !== null) {
    const parsedLen = Number(declaredLen);
    if (Number.isFinite(parsedLen) && parsedLen > maxBytes) {
      return { ok: false, response: responderJson({ error: "Cuerpo demasiado grande" }, 413) };
    }
  }

  if (!req.body) {
    return { ok: false, response: responderJson({ error: "Cuerpo requerido" }, 400) };
  }

  let texto: string;
  const reader = req.body.getReader();
  const partes: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel().catch(() => {});
        return { ok: false, response: responderJson({ error: "Cuerpo demasiado grande" }, 413) };
      }
      partes.push(value);
    }
    const bytes = new Uint8Array(total);
    let posicion = 0;
    for (const parte of partes) {
      bytes.set(parte, posicion);
      posicion += parte.byteLength;
    }
    texto = new TextDecoder("utf-8", { fatal: true }).decode(bytes);
    bytes.fill(0);
  } catch {
    return { ok: false, response: responderJson({ error: "Codificación inválida" }, 400) };
  } finally {
    reader.releaseLock();
    for (const parte of partes) parte.fill(0);
  }

  try {
    const parsed = JSON.parse(texto);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return { ok: false, response: responderJson({ error: "Se esperaba un objeto JSON" }, 400) };
    }
    return { ok: true, data: parsed as Record<string, unknown> };
  } catch {
    return { ok: false, response: responderJson({ error: "JSON inválido" }, 400) };
  }
}

export async function obtenerHashIp(req: Request): Promise<string> {
  const forwarded = req.headers.get("x-forwarded-for") ?? "";
  const ipRaw = forwarded.split(",")[0]?.trim() || req.headers.get("cf-connecting-ip")?.trim() || "desconocida";
  // Hash de la IP para no persistir direcciones IP en claro.
  return await sha256Hex("ip:" + ipRaw);
}

export async function verificarRateLimit(
  supabase: SupabaseClient,
  clave: string,
  limite: number,
  ventanaSegundos: number,
): Promise<Response | null> {
  const { data, error } = await supabase.rpc("verificar_rate_limit", {
    p_clave: clave,
    p_limite: limite,
    p_ventana_segundos: ventanaSegundos,
  });

  if (error || !Array.isArray(data) || data.length === 0) {
    // Fallar cerrado ante error del limitador de intentos en endpoints críticos.
    return responderJson({ error: "Servicio temporalmente no disponible" }, 503);
  }

  const fila = data[0] as { permitido?: boolean; reintentar_en_segundos?: number };
  if (!fila.permitido) {
    const retryAfter = String(Math.max(1, Number(fila.reintentar_en_segundos ?? ventanaSegundos)));
    return responderJson(
      { error: "Demasiados intentos. Intenta más tarde." },
      429,
      { "Retry-After": retryAfter },
    );
  }
  return null;
}

export async function verificarAntiBotTurnstile(
  token: unknown,
  req: Request,
): Promise<Response | null> {
  const secret = Deno.env.get("TURNSTILE_SECRET_KEY") ?? "";
  if (!secret) {
    // Opcional: se activa automáticamente al configurar TURNSTILE_SECRET_KEY en Supabase secrets.
    return null;
  }
  if (typeof token !== "string" || token.trim().length === 0 || token.length > 2048) {
    return responderJson({ error: "Verificación antibot requerida" }, 403);
  }

  const ip = (req.headers.get("x-forwarded-for") ?? "").split(",")[0]?.trim() ?? "";
  const form = new URLSearchParams({
    secret,
    response: token.trim(),
  });
  if (ip) {
    form.set("remoteip", ip);
  }

  try {
    const resp = await fetch("https://challenges.cloudflare.com/turnstile/v0/siteverify", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: form.toString(),
    });
    if (!resp.ok) {
      return responderJson({ error: "No se pudo validar la verificación antibot" }, 503);
    }
    const json = (await resp.json()) as { success?: boolean };
    if (!json.success) {
      return responderJson({ error: "Verificación antibot fallida" }, 403);
    }
    return null;
  } catch {
    return responderJson({ error: "No se pudo validar la verificación antibot" }, 503);
  }
}

export async function autenticarDispositivo(
  req: Request,
  supabase: SupabaseClient,
): Promise<{ ok: true; dispositivo: DispositivoAutenticado } | { ok: false; response: Response }> {
  const auth = req.headers.get("Authorization") ?? "";
  if (!auth.startsWith("Bearer ")) {
    return { ok: false, response: responderJson({ error: "Token requerido" }, 401) };
  }
  const token = auth.slice(7).trim();
  if (token.length < 32 || token.length > 256) {
    return { ok: false, response: responderJson({ error: "Token inválido" }, 401) };
  }

  const tokenHash = await sha256Hex(token);
  const { data: dispositivo, error } = await supabase
    .from("dispositivos")
    .select("id, caja_id, activo, revocado_en, aprobado_en")
    .eq("token_hash", tokenHash)
    .maybeSingle();

  if (error || !dispositivo || dispositivo.activo !== true || dispositivo.revocado_en !== null || !dispositivo.aprobado_en) {
    return { ok: false, response: responderJson({ error: "Dispositivo no autorizado" }, 401) };
  }

  return {
    ok: true,
    dispositivo: {
      id: String(dispositivo.id),
      caja_id: String(dispositivo.caja_id),
    },
  };
}
