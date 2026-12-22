import {
  compararBytesTiempoConstante,
  compararTiempoConstante,
  hashCodigoEmparejamiento,
  type JwkConKid,
  limpiarCacheJwks,
  obtenerHashIp,
  obtenerIpConfiable,
  verificarJwtSupabase,
} from "./security.ts";

function afirmar(condicion: boolean, mensaje: string): void {
  if (!condicion) throw new Error(`Fallo de aserción: ${mensaje}`);
}

function b64Url(bytes: Uint8Array): string {
  let bin = "";
  for (const b of bytes) bin += String.fromCharCode(b);
  return btoa(bin).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}

function b64UrlJson(obj: Record<string, unknown>): string {
  return b64Url(new TextEncoder().encode(JSON.stringify(obj)));
}

async function firmarHs256(
  header: Record<string, unknown>,
  payload: Record<string, unknown>,
  secret: string,
): Promise<string> {
  const h = b64UrlJson(header);
  const p = b64UrlJson(payload);
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = new Uint8Array(
    await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(`${h}.${p}`)),
  );
  return `${h}.${p}.${b64Url(sig)}`;
}

async function generarParEs256(kid: string): Promise<{
  privateKey: CryptoKey;
  publicJwk: JwkConKid;
}> {
  const pair = await crypto.subtle.generateKey(
    { name: "ECDSA", namedCurve: "P-256" },
    true,
    ["sign", "verify"],
  );
  const rawPub = await crypto.subtle.exportKey("jwk", pair.publicKey);
  const publicJwk: JwkConKid = {
    ...rawPub,
    kid,
    alg: "ES256",
  };
  return { privateKey: pair.privateKey, publicJwk };
}

async function firmarEs256(
  header: Record<string, unknown>,
  payload: Record<string, unknown>,
  privateKey: CryptoKey,
): Promise<string> {
  const h = b64UrlJson(header);
  const p = b64UrlJson(payload);
  const sig = new Uint8Array(
    await crypto.subtle.sign(
      { name: "ECDSA", hash: "SHA-256" },
      privateKey,
      new TextEncoder().encode(`${h}.${p}`),
    ),
  );
  return `${h}.${p}.${b64Url(sig)}`;
}

const SECRET = "secreto-de-prueba-super-largo-1234567890";
const CODE_SECRET = "secreto-hmac-codigo-prueba-largo-1234567890";
const ISSUER = "https://dev.supabase.co/auth/v1";
const UID = "00000000-0000-4000-8000-000000000001";
const AHORA = 1_800_000_000;

Deno.test("compararTiempoConstante distingue iguales, distintos y distinta longitud", () => {
  afirmar(compararTiempoConstante("abc123", "abc123"), "iguales");
  afirmar(!compararTiempoConstante("abc123", "abc124"), "un carácter distinto");
  afirmar(!compararTiempoConstante("abc", "abcd"), "longitud distinta");
  afirmar(compararTiempoConstante("áéí", "áéí"), "UTF-8 iguales");
  afirmar(!compararTiempoConstante("áéí", "áéó"), "UTF-8 distintos");
  afirmar(
    compararBytesTiempoConstante(new Uint8Array([1, 2, 3]), new Uint8Array([1, 2, 3])),
    "bytes iguales",
  );
  afirmar(
    !compararBytesTiempoConstante(new Uint8Array([1, 2, 3]), new Uint8Array([1, 2, 4])),
    "bytes distintos",
  );
});

Deno.test("obtenerIpConfiable ignora encabezados falsificables y usa encabezado confiable", () => {
  const reqSpoof = new Request("https://example.com", {
    headers: {
      "x-forwarded-for": "1.2.3.4, 5.6.7.8",
      "true-client-ip": "1.1.1.1",
      "x-client-ip": "2.2.2.2",
      "fly-client-ip": "3.3.3.3",
      "cf-connecting-ip": "198.51.100.20",
    },
  });
  afirmar(obtenerIpConfiable(reqSpoof) === "198.51.100.20", "debe preferir cf-connecting-ip");

  const reqSoloSpoofables = new Request("https://example.com", {
    headers: {
      "x-forwarded-for": "1.2.3.4",
      "true-client-ip": "1.1.1.1",
      "x-client-ip": "2.2.2.2",
      "fly-client-ip": "3.3.3.3",
    },
  });
  afirmar(
    obtenerIpConfiable(reqSoloSpoofables) === "desconocida",
    "no debe confiar en encabezados no verificados por el proxy",
  );

  const reqRealIp = new Request("https://example.com", {
    headers: { "x-real-ip": "203.0.113.10" },
  });
  afirmar(obtenerIpConfiable(reqRealIp) === "203.0.113.10", "debe aceptar x-real-ip válido");

  const reqInvalida = new Request("https://example.com", {
    headers: { "cf-connecting-ip": "not-an-ip;drop" },
  });
  afirmar(obtenerIpConfiable(reqInvalida) === "desconocida", "debe rechazar IP malformada");
});

Deno.test("obtenerHashIp produce HMAC-SHA-256 estable y falla con secreto corto", async () => {
  const reqA = new Request("https://example.com", {
    headers: { "cf-connecting-ip": "198.51.100.20", "x-forwarded-for": "1.1.1.1" },
  });
  const reqB = new Request("https://example.com", {
    headers: { "cf-connecting-ip": "198.51.100.20", "x-forwarded-for": "2.2.2.2" },
  });
  const hA = await obtenerHashIp(reqA, SECRET);
  const hB = await obtenerHashIp(reqB, SECRET);
  afirmar(/^[0-9a-f]{64}$/.test(hA), "debe devolver hex SHA-256");
  afirmar(compararTiempoConstante(hA, hB), "spoofing de x-forwarded-for no debe cambiar el hash");

  let lanzo = false;
  try {
    await obtenerHashIp(reqA, "corto");
  } catch {
    lanzo = true;
  }
  afirmar(lanzo, "debe fallar si el secreto es menor a 32 caracteres");
});

Deno.test("hashCodigoEmparejamiento usa HMAC-SHA-256 con PAIR_CODE_HMAC_SECRET", async () => {
  const h1 = await hashCodigoEmparejamiento("ABCD1234", CODE_SECRET);
  const h2 = await hashCodigoEmparejamiento("ABCD1234", CODE_SECRET);
  const hOtroSecreto = await hashCodigoEmparejamiento("ABCD1234", SECRET);
  const hOtroCodigo = await hashCodigoEmparejamiento("ABCD1235", CODE_SECRET);

  afirmar(/^[0-9a-f]{64}$/.test(h1), "debe devolver HMAC-SHA-256 hex de 64 chars");
  afirmar(compararTiempoConstante(h1, h2), "debe ser determinista para emitir y canjear");
  afirmar(!compararTiempoConstante(h1, hOtroSecreto), "debe depender del secreto");
  afirmar(!compararTiempoConstante(h1, hOtroCodigo), "debe distinguir códigos");

  let lanzo = false;
  try {
    await hashCodigoEmparejamiento("ABCD1234", "corto");
  } catch {
    lanzo = true;
  }
  afirmar(lanzo, "debe fallar si PAIR_CODE_HMAC_SECRET < 32 chars");
});

Deno.test("verificarJwtSupabase valida HS256 (firma, exp, nbf, aud, iss, sub, role, is_anonymous)", async () => {
  const valido = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    {
      iss: ISSUER,
      aud: "authenticated",
      sub: UID,
      role: "authenticated",
      is_anonymous: false,
      exp: AHORA + 60,
      nbf: AHORA - 10,
    },
    SECRET,
  );
  const ok = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${valido}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(ok.ok && ok.jwt.uid === UID, "JWT válido debe devolver sub");

  const audArray = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: ["anon", "authenticated"], sub: UID, role: "authenticated", exp: AHORA + 60 },
    SECRET,
  );
  const okAudArr = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${audArray}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(okAudArr.ok, "aud en arreglo debe aceptarse si contiene la audiencia esperada");

  const sinAlgConfigurado = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${valido}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(
    !sinAlgConfigurado.ok && sinAlgConfigurado.response.status === 503,
    "sin SUPABASE_JWT_ALG debe fallar cerrado con 503",
  );

  const algDistintoAlConfigurado = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${valido}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(
    !algDistintoAlConfigurado.ok && algDistintoAlConfigurado.response.status === 401,
    "debe rechazar HS256 si el proyecto solo acepta ES256",
  );

  const rolAnon = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "authenticated", sub: UID, role: "anon", exp: AHORA + 60 },
    SECRET,
  );
  const rRol = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${rolAnon}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rRol.ok && rRol.response.status === 401, "role !== authenticated debe dar 401");

  const sinRol = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "authenticated", sub: UID, exp: AHORA + 60 },
    SECRET,
  );
  const rSinRol = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${sinRol}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rSinRol.ok && rSinRol.response.status === 401, "role ausente debe dar 401");

  const anonimo = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    {
      iss: ISSUER,
      aud: "authenticated",
      sub: UID,
      role: "authenticated",
      is_anonymous: true,
      exp: AHORA + 60,
    },
    SECRET,
  );
  const rAnon = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${anonimo}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rAnon.ok && rAnon.response.status === 401, "is_anonymous=true debe dar 401");

  const firmaMala = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "authenticated", sub: UID, role: "authenticated", exp: AHORA + 60 },
    "otro-secreto-completamente-diferente-123456",
  );
  const rFirma = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${firmaMala}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rFirma.ok && rFirma.response.status === 401, "firma inválida debe dar 401");

  const algNone = `${b64UrlJson({ alg: "none", typ: "JWT" })}.${b64UrlJson({
    iss: ISSUER,
    aud: "authenticated",
    sub: UID,
    role: "authenticated",
    exp: AHORA + 60,
  })}.sig`;
  const rNone = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${algNone}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rNone.ok && rNone.response.status === 401, "alg=none debe rechazarse");

  const vencido = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "authenticated", sub: UID, role: "authenticated", exp: AHORA - 1 },
    SECRET,
  );
  const rExp = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${vencido}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rExp.ok && rExp.response.status === 401, "token vencido debe dar 401");

  const nbfFuturo = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    {
      iss: ISSUER,
      aud: "authenticated",
      sub: UID,
      role: "authenticated",
      exp: AHORA + 60,
      nbf: AHORA + 30,
    },
    SECRET,
  );
  const rNbf = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${nbfFuturo}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rNbf.ok && rNbf.response.status === 401, "nbf futuro debe dar 401");

  const malAud = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "otra-audiencia", sub: UID, role: "authenticated", exp: AHORA + 60 },
    SECRET,
  );
  const rAud = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${malAud}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rAud.ok && rAud.response.status === 401, "aud inválido debe dar 401");

  const malIss = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    {
      iss: "https://otro.supabase.co/auth/v1",
      aud: "authenticated",
      sub: UID,
      role: "authenticated",
      exp: AHORA + 60,
    },
    SECRET,
  );
  const rIss = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${malIss}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rIss.ok && rIss.response.status === 401, "iss inválido debe dar 401");

  const malSub = await firmarHs256(
    { alg: "HS256", typ: "JWT" },
    { iss: ISSUER, aud: "authenticated", sub: "no-es-uuid", role: "authenticated", exp: AHORA + 60 },
    SECRET,
  );
  const rSub = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${malSub}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "HS256",
      jwtSecret: SECRET,
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!rSub.ok && rSub.response.status === 401, "sub no UUID debe dar 401");
});

Deno.test("verificarJwtSupabase valida ES256 con JWKS, kid, caché 10 min y timeout 3 s", async () => {
  limpiarCacheJwks();
  const { privateKey, publicJwk } = await generarParEs256("kid-1");
  const token = await firmarEs256(
    { alg: "ES256", typ: "JWT", kid: "kid-1" },
    { iss: ISSUER, aud: "authenticated", sub: UID, role: "authenticated", exp: AHORA + 120 },
    privateKey,
  );

  const res = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      jwks: { keys: [publicJwk] },
      ahoraSegundos: AHORA,
    },
  );
  afirmar(res.ok && res.jwt.uid === UID, "ES256 válido debe aceptarse");

  const otroJwk: JwkConKid = { ...publicJwk, kid: "otro-kid" };
  const resKidMalo = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      jwks: { keys: [otroJwk] },
      ahoraSegundos: AHORA,
    },
  );
  afirmar(!resKidMalo.ok && resKidMalo.response.status === 401, "kid distinto debe dar 401");

  // Caché JWKS de 10 minutos y presencia de AbortSignal en fetch
  let llamadasFetch = 0;
  let recibioSignal = false;
  const mockFetch: typeof fetch = (_input, init) => {
    llamadasFetch++;
    recibioSignal = init?.signal instanceof AbortSignal;
    return Promise.resolve(
      new Response(JSON.stringify({ keys: [publicJwk] }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }),
    );
  };

  const t0 = 1_800_000_000_000;
  const r1 = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      fetchFn: mockFetch,
      ahoraSegundos: AHORA,
      ahoraMs: t0,
    },
  );
  afirmar(r1.ok && llamadasFetch === 1 && recibioSignal, "primer fetch debe pasar AbortSignal");

  const r2 = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      fetchFn: mockFetch,
      ahoraSegundos: AHORA,
      ahoraMs: t0 + 9 * 60 * 1000,
    },
  );
  afirmar(r2.ok && llamadasFetch === 1, "debe reutilizar caché JWKS dentro de 10 min");

  const r3 = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      fetchFn: mockFetch,
      ahoraSegundos: AHORA,
      ahoraMs: t0 + 10 * 60 * 1000 + 1,
    },
  );
  afirmar(r3.ok && llamadasFetch === 2, "debe refrescar JWKS tras 10 min");

  // Timeout/error al consultar JWKS devuelve 503
  limpiarCacheJwks();
  const mockTimeout: typeof fetch = () => Promise.reject(new DOMException("Timeout", "TimeoutError"));
  const rTimeout = await verificarJwtSupabase(
    new Request("https://example.com", { headers: { Authorization: `Bearer ${token}` } }),
    {
      issuer: ISSUER,
      audience: "authenticated",
      allowedAlg: "ES256",
      fetchFn: mockTimeout,
      ahoraSegundos: AHORA,
      ahoraMs: t0,
    },
  );
  afirmar(!rTimeout.ok && rTimeout.response.status === 503, "timeout de JWKS debe devolver 503");
});
