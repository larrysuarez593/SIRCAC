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

export interface JwtVerificado {
  uid: string;
  claims: Record<string, unknown>;
}

export interface OpcionesVerificarJwt {
  issuer?: string;
  audience?: string;
  jwtSecret?: string;
  jwks?: { keys?: JsonWebKey[] };
  fetchFn?: typeof fetch;
  ahoraSegundos?: number;
  toleranciaSegundos?: number;
}

const REGEX_UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const REGEX_IP = /^[0-9a-fA-F:.]{2,64}$/;
const MAX_JWT_LENGTH = 4096;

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

export function compararBytesTiempoConstante(a: Uint8Array, b: Uint8Array): boolean {
  const maxLen = Math.max(a.byteLength, b.byteLength);
  let diff = a.byteLength ^ b.byteLength;
  for (let i = 0; i < maxLen; i++) {
    const ba = i < a.byteLength ? a[i] : 0;
    const bb = i < b.byteLength ? b[i] : 0;
    diff |= ba ^ bb;
  }
  return diff === 0;
}

export function compararTiempoConstante(a: string, b: string): boolean {
  const enc = new TextEncoder();
  return compararBytesTiempoConstante(enc.encode(a), enc.encode(b));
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

  let texto = "";
  try {
    const bytes = new Uint8Array(await req.arrayBuffer());
    if (bytes.byteLength > maxBytes) {
      return { ok: false, response: responderJson({ error: "Cuerpo demasiado grande" }, 413) };
    }
    texto = new TextDecoder("utf-8", { fatal: true }).decode(bytes);
  } catch {
    return { ok: false, response: responderJson({ error: "Codificación inválida" }, 400) };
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

/**
 * Obtiene la IP únicamente de encabezados establecidos por el proxy de borde confiable.
 * No usa el primer valor de `x-forwarded-for`, ya que el cliente puede falsificarlo.
 */
export function obtenerIpConfiable(req: Request): string {
  const cfIp = (req.headers.get("cf-connecting-ip") ?? "").trim();
  if (REGEX_IP.test(cfIp)) {
    return cfIp;
  }
  const realIp = (req.headers.get("x-real-ip") ?? "").trim();
  if (REGEX_IP.test(realIp)) {
    return realIp;
  }
  return "desconocida";
}

export async function obtenerHashIp(
  req: Request,
  secretoOverride?: string,
): Promise<string> {
  const secreto = secretoOverride ?? Deno.env.get("PAIR_IP_HMAC_SECRET") ?? "";
  if (secreto.length < 32) {
    throw new Error("PAIR_IP_HMAC_SECRET debe tener al menos 32 caracteres");
  }
  const ipRaw = obtenerIpConfiable(req);
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secreto),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const mac = await crypto.subtle.sign("HMAC", key, enc.encode("ip:" + ipRaw));
  return Array.from(new Uint8Array(mac)).map((b) => b.toString(16).padStart(2, "0")).join("");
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
  if (fila.permitido !== true) {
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

  const ip = obtenerIpConfiable(req);
  const form = new URLSearchParams({
    secret,
    response: token.trim(),
  });
  if (ip !== "desconocida") {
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

function decodificarBase64Url(input: string): Uint8Array | null {
  if (!/^[A-Za-z0-9\-_]+$/.test(input)) return null;
  const pad = input.length % 4 === 0 ? "" : "=".repeat(4 - (input.length % 4));
  const b64 = input.replaceAll("-", "+").replaceAll("_", "/") + pad;
  try {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) {
      out[i] = bin.charCodeAt(i);
    }
    return out;
  } catch {
    return null;
  }
}

function parsearObjetoBase64Url(segmento: string): Record<string, unknown> | null {
  const bytes = decodificarBase64Url(segmento);
  if (!bytes) return null;
  try {
    const json = JSON.parse(new TextDecoder("utf-8", { fatal: true }).decode(bytes));
    if (!json || typeof json !== "object" || Array.isArray(json)) return null;
    return json as Record<string, unknown>;
  } catch {
    return null;
  }
}

function audienciaCoincide(aud: unknown, esperada: string): boolean {
  if (typeof aud === "string") {
    return compararTiempoConstante(aud, esperada);
  }
  if (Array.isArray(aud)) {
    let coincide = false;
    for (const item of aud) {
      if (typeof item === "string" && compararTiempoConstante(item, esperada)) {
        coincide = true;
      }
    }
    return coincide;
  }
  return false;
}

async function verificarFirmaAsimetrica(
  alg: "ES256" | "RS256",
  kid: string | undefined,
  issuer: string,
  datosFirma: Uint8Array<ArrayBuffer>,
  firma: Uint8Array<ArrayBuffer>,
  opciones: OpcionesVerificarJwt,
): Promise<"ok" | "invalida" | "error_config"> {
  let jwks = opciones.jwks;
  if (!jwks) {
    try {
      const urlJwks = issuer.replace(/\/+$/, "") + "/.well-known/jwks.json";
      const fetchFn = opciones.fetchFn ?? fetch;
      const resp = await fetchFn(urlJwks, { headers: { Accept: "application/json" } });
      if (!resp.ok) return "error_config";
      jwks = (await resp.json()) as { keys?: JsonWebKey[] };
    } catch {
      return "error_config";
    }
  }

  const keys = Array.isArray(jwks.keys) ? jwks.keys : [];
  if (keys.length === 0) return "error_config";

  const candidatas = kid
    ? keys.filter((k) => {
      const keyKid = (k as { kid?: unknown }).kid;
      return typeof keyKid === "string" && compararTiempoConstante(keyKid, kid);
    })
    : keys;

  if (candidatas.length === 0) return "invalida";

  const importAlg: EcKeyImportParams | RsaHashedImportParams = alg === "ES256"
    ? { name: "ECDSA", namedCurve: "P-256" }
    : { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" };
  const verifyAlg: EcdsaParams | AlgorithmIdentifier = alg === "ES256"
    ? { name: "ECDSA", hash: "SHA-256" }
    : "RSASSA-PKCS1-v1_5";

  for (const jwk of candidatas) {
    try {
      const key = await crypto.subtle.importKey("jwk", jwk, importAlg, false, ["verify"]);
      const valida = await crypto.subtle.verify(verifyAlg, key, firma, datosFirma);
      if (valida) return "ok";
    } catch {
      // Ignorar claves incompatibles en el conjunto JWKS.
    }
  }
  return "invalida";
}

/**
 * Verifica criptográficamente un JWT de Supabase Auth:
 * firma (HS256 en tiempo constante, ES256 o RS256 por JWKS), `exp`, `nbf`, `aud`, `iss` y `sub` (UUID).
 */
export async function verificarJwtSupabase(
  req: Request,
  opciones: OpcionesVerificarJwt = {},
): Promise<{ ok: true; jwt: JwtVerificado } | { ok: false; response: Response }> {
  const auth = req.headers.get("Authorization") ?? "";
  if (!auth.startsWith("Bearer ")) {
    return { ok: false, response: responderJson({ error: "Token de sesión requerido" }, 401) };
  }
  const token = auth.slice(7).trim();
  if (token.length === 0 || token.length > MAX_JWT_LENGTH) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }

  const partes = token.split(".");
  if (partes.length !== 3) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }
  const [headerB64, payloadB64, firmaB64] = partes;
  const header = parsearObjetoBase64Url(headerB64);
  const payload = parsearObjetoBase64Url(payloadB64);
  const firmaRaw = decodificarBase64Url(firmaB64);
  if (!header || !payload || !firmaRaw) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }

  const supabaseUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace(/\/+$/, "");
  const issuerEsperado = (
    opciones.issuer ??
      Deno.env.get("SUPABASE_JWT_ISSUER") ??
      (supabaseUrl ? `${supabaseUrl}/auth/v1` : "")
  ).replace(/\/+$/, "");
  const audienceEsperada = opciones.audience ?? Deno.env.get("SUPABASE_JWT_AUDIENCE") ?? "authenticated";
  if (!issuerEsperado) {
    return { ok: false, response: responderJson({ error: "Configuración de autenticación incompleta" }, 503) };
  }

  const alg = header.alg;
  const datosFirma = new TextEncoder().encode(`${headerB64}.${payloadB64}`);
  const firma = new Uint8Array(firmaRaw);

  if (alg === "HS256") {
    const secret = opciones.jwtSecret ?? Deno.env.get("SUPABASE_JWT_SECRET") ?? "";
    if (secret.length < 32) {
      return { ok: false, response: responderJson({ error: "Configuración de autenticación incompleta" }, 503) };
    }
    const key = await crypto.subtle.importKey(
      "raw",
      new TextEncoder().encode(secret),
      { name: "HMAC", hash: "SHA-256" },
      false,
      ["sign"],
    );
    const esperada = new Uint8Array(await crypto.subtle.sign("HMAC", key, datosFirma));
    if (!compararBytesTiempoConstante(firma, esperada)) {
      return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
    }
  } else if (alg === "ES256" || alg === "RS256") {
    const kid = typeof header.kid === "string" ? header.kid : undefined;
    const resFirma = await verificarFirmaAsimetrica(alg, kid, issuerEsperado, datosFirma, firma, opciones);
    if (resFirma === "error_config") {
      return { ok: false, response: responderJson({ error: "No se pudo verificar la sesión" }, 503) };
    }
    if (resFirma !== "ok") {
      return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
    }
  } else {
    return { ok: false, response: responderJson({ error: "Algoritmo de token no permitido" }, 401) };
  }

  const ahora = opciones.ahoraSegundos ?? Math.floor(Date.now() / 1000);
  const tolerancia = opciones.toleranciaSegundos ?? 0;

  const iss = typeof payload.iss === "string" ? payload.iss.replace(/\/+$/, "") : "";
  if (!iss || !compararTiempoConstante(iss, issuerEsperado)) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }

  if (!audienciaCoincide(payload.aud, audienceEsperada)) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }

  const exp = payload.exp;
  if (typeof exp !== "number" || !Number.isFinite(exp) || exp <= ahora - tolerancia) {
    return { ok: false, response: responderJson({ error: "Sesión vencida" }, 401) };
  }

  if (payload.nbf !== undefined) {
    const nbf = payload.nbf;
    if (typeof nbf !== "number" || !Number.isFinite(nbf) || nbf > ahora + tolerancia) {
      return { ok: false, response: responderJson({ error: "Token de sesión aún no válido" }, 401) };
    }
  }

  const sub = typeof payload.sub === "string" ? payload.sub.trim() : "";
  if (!REGEX_UUID.test(sub)) {
    return { ok: false, response: responderJson({ error: "Token de sesión inválido" }, 401) };
  }

  return { ok: true, jwt: { uid: sub, claims: payload } };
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
    .select("id, caja_id, token_hash, activo, revocado_en")
    .eq("token_hash", tokenHash)
    .maybeSingle();

  if (
    error ||
    !dispositivo ||
    typeof dispositivo.token_hash !== "string" ||
    !compararTiempoConstante(tokenHash, dispositivo.token_hash) ||
    dispositivo.activo !== true ||
    dispositivo.revocado_en !== null
  ) {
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
