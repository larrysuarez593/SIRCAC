import type { SupabaseClient } from "@supabase/supabase-js";
import { crearHandlerSyncPair } from "./index.ts";
import { hashCodigoEmparejamiento, responderJson } from "../_shared/security.ts";

function afirmar(condicion: boolean, mensaje: string): void {
  if (!condicion) throw new Error(`Fallo de aserción: ${mensaje}`);
}

interface LlamadaRpc {
  fn: string;
  args: Record<string, unknown>;
}

function crearMockSupabase(
  onRpc: (fn: string, args: Record<string, unknown>) => { data: unknown; error: unknown },
): SupabaseClient {
  return {
    rpc: (fn: string, args: Record<string, unknown>) => Promise.resolve(onRpc(fn, args)),
  } as unknown as SupabaseClient;
}

function reqPost(body: Record<string, unknown>, headers: Record<string, string> = {}): Request {
  return new Request("https://dev.example.com/functions/v1/sync-pair", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "cf-connecting-ip": "198.51.100.42",
      ...headers,
    },
    body: JSON.stringify(body),
  });
}

const CODE_SECRET = "secreto-hmac-codigo-prueba-largo-1234567890";

Deno.test("sync-pair aplica rate limit ANTES de verificar JWT o código", async () => {
  const orden: string[] = [];
  const handler = crearHandlerSyncPair({
    crearCliente: () =>
      crearMockSupabase((fn) => {
        orden.push(`rpc:${fn}`);
        return { data: [{ permitido: true, reintentar_en_segundos: 0 }], error: null };
      }),
    hashIp: () => Promise.resolve("a".repeat(64)),
    hashCodigo: (c) => hashCodigoEmparejamiento(c, CODE_SECRET),
    verificarRateLimitFn: (_sb, clave) => {
      orden.push(`rl:${clave.split(":").slice(0, 3).join(":")}`);
      return Promise.resolve(responderJson({ error: "Demasiados intentos" }, 429));
    },
    verificarJwtFn: () => {
      orden.push("jwt");
      return Promise.resolve({
        ok: true,
        jwt: { uid: "00000000-0000-4000-8000-000000000001", claims: {} },
      });
    },
    verificarAntiBotFn: () => {
      orden.push("turnstile");
      return Promise.resolve(null);
    },
  });

  const resp = await handler(
    reqPost(
      {
        modo: "sesion",
        idInstalacion: "inst-12345678",
        cajaId: "caja-1",
      },
      {
        Authorization: "Bearer fake.jwt.token",
        "X-Device-Token": "t".repeat(48),
      },
    ),
  );
  afirmar(resp.status === 429, "debe devolver 429 al exceder límite");
  afirmar(orden.length === 1 && orden[0] === "rl:pair:sesion:ip", "rate limit debe ir antes de JWT");
});

Deno.test("sync-pair en modo canje ignora Authorization: Bearer <anon key>", async () => {
  let jwtLlamado = false;
  const llamadas: LlamadaRpc[] = [];
  const codigo = "ABCD1234EFGH";
  const hashEsperado = await hashCodigoEmparejamiento(codigo, CODE_SECRET);

  const handler = crearHandlerSyncPair({
    crearCliente: () =>
      crearMockSupabase((fn, args) => {
        llamadas.push({ fn, args });
        return { data: [{ ok: true, estado: "PENDIENTE" }], error: null };
      }),
    hashIp: () => Promise.resolve("a".repeat(64)),
    hashCodigo: (c) => hashCodigoEmparejamiento(c, CODE_SECRET),
    verificarRateLimitFn: () => Promise.resolve(null),
    verificarAntiBotFn: () => Promise.resolve(null),
    verificarJwtFn: () => {
      jwtLlamado = true;
      return Promise.resolve({ ok: false, response: responderJson({ error: "No debe llamarse" }, 401) });
    },
    generarToken: () => "c".repeat(64),
  });

  const resp = await handler(
    reqPost(
      { codigo, idInstalacion: "inst-12345678" },
      { Authorization: "Bearer anon-key-simulada.payload.sig" },
    ),
  );
  afirmar(resp.status === 200, "canje con Authorization de anon key debe seguir funcionando");
  afirmar(!jwtLlamado, "no debe invocar verificarJwtFn en modo canje");
  afirmar(llamadas.length === 1 && llamadas[0].fn === "canjear_codigo", "debe llamar a canjear_codigo");
  afirmar(llamadas[0].args.p_hash === hashEsperado, "debe enviar HMAC-SHA256 del código");
});

Deno.test("sync-pair en modo sesión usa X-Device-Token y toma uid solo del JWT", async () => {
  const llamadas: LlamadaRpc[] = [];
  const uidReal = "11111111-1111-4111-8111-111111111111";
  const uidFalso = "99999999-9999-4999-8999-999999999999";

  const handler = crearHandlerSyncPair({
    crearCliente: () =>
      crearMockSupabase((fn, args) => {
        llamadas.push({ fn, args });
        if (fn === "solicitar_vinculacion_sesion") {
          return { data: "22222222-2222-4222-8222-222222222222", error: null };
        }
        return { data: null, error: null };
      }),
    hashIp: () => Promise.resolve("b".repeat(64)),
    hashCodigo: (c) => hashCodigoEmparejamiento(c, CODE_SECRET),
    verificarRateLimitFn: () => Promise.resolve(null),
    verificarAntiBotFn: () => Promise.resolve(null),
    verificarJwtFn: () =>
      Promise.resolve({ ok: true, jwt: { uid: uidReal, claims: { sub: uidReal } } }),
    generarToken: () => "c".repeat(64),
  });

  // Si viene solo en el cuerpo y falta X-Device-Token, debe rechazarse con 400
  const respSinHeader = await handler(
    reqPost(
      {
        modo: "sesion",
        idInstalacion: "inst-12345678",
        cajaId: "caja-1",
        tokenDispositivoAutorizante: "d".repeat(64),
      },
      { Authorization: "Bearer header.payload.sig" },
    ),
  );
  afirmar(respSinHeader.status === 400, "debe exigir encabezado X-Device-Token");

  // Con encabezado X-Device-Token funciona y usa solo uid del JWT
  const respOk = await handler(
    reqPost(
      {
        modo: "sesion",
        idInstalacion: "inst-12345678",
        cajaId: "caja-1",
        uid: uidFalso,
        userId: uidFalso,
      },
      {
        Authorization: "Bearer header.payload.sig",
        "X-Device-Token": "d".repeat(64),
      },
    ),
  );
  afirmar(respOk.status === 200, "modo sesión válido debe responder 200");
  const json = await respOk.json();
  afirmar(json.token === "c".repeat(64) && json.estado === "PENDIENTE", "respuesta esperada");
  afirmar(llamadas.length === 1 && llamadas[0].fn === "solicitar_vinculacion_sesion", "RPC llamada");
  afirmar(llamadas[0].args.p_uid === uidReal, "p_uid debe provenir solo del JWT");
});

Deno.test("sync-pair canjea via canjear_codigo, responde uniforme ante fallo y no registra secretos", async () => {
  const logs: string[] = [];
  const origLog = console.log;
  const origErr = console.error;
  const origWarn = console.warn;
  console.log = (...a: unknown[]) => logs.push(a.join(" "));
  console.error = (...a: unknown[]) => logs.push(a.join(" "));
  console.warn = (...a: unknown[]) => logs.push(a.join(" "));

  try {
    const codigoSecreto = "ABCD1234EFGH";
    const tokenGenerado = "e".repeat(64);
    const orden: string[] = [];

    const handlerOk = crearHandlerSyncPair({
      crearCliente: () =>
        crearMockSupabase((fn) => {
          orden.push(`rpc:${fn}`);
          if (fn === "canjear_codigo") {
            return { data: [{ ok: true, estado: "PENDIENTE" }], error: null };
          }
          return { data: null, error: null };
        }),
      hashIp: () => Promise.resolve("f".repeat(64)),
      hashCodigo: (c) => hashCodigoEmparejamiento(c, CODE_SECRET),
      verificarRateLimitFn: (_sb, clave) => {
        orden.push(`rl:${clave.split(":")[2]}`);
        return Promise.resolve(null);
      },
      verificarAntiBotFn: () => {
        orden.push("turnstile");
        return Promise.resolve(null);
      },
      generarToken: () => tokenGenerado,
    });

    const respOk = await handlerOk(reqPost({ codigo: codigoSecreto, idInstalacion: "inst-12345678" }));
    afirmar(respOk.status === 200, "canje válido debe responder 200");
    const bodyOk = await respOk.json();
    afirmar(bodyOk.token === tokenGenerado && bodyOk.estado === "PENDIENTE", "token y estado esperados");
    afirmar(
      orden[0] === "rl:ip" && orden[1] === "rl:inst" && orden[2] === "turnstile" &&
        orden[3] === "rpc:canjear_codigo",
      `orden inesperado: ${orden.join(",")}`,
    );

    const handlerFail = crearHandlerSyncPair({
      crearCliente: () =>
        crearMockSupabase(() => ({ data: [{ ok: false, estado: null }], error: null })),
      hashIp: () => Promise.resolve("f".repeat(64)),
      hashCodigo: (c) => hashCodigoEmparejamiento(c, CODE_SECRET),
      verificarRateLimitFn: () => Promise.resolve(null),
      verificarAntiBotFn: () => Promise.resolve(null),
    });

    const respFail = await handlerFail(
      reqPost({ codigo: codigoSecreto, idInstalacion: "inst-12345678" }),
    );
    afirmar(respFail.status === 401, "canje inválido debe responder 401");
    const bodyFail = await respFail.json();
    afirmar(bodyFail.error === "Código inválido o vencido", "respuesta uniforme esperada");

    const todoLog = logs.join("\n");
    afirmar(!todoLog.includes(codigoSecreto), "no debe registrar códigos");
    afirmar(!todoLog.includes(tokenGenerado), "no debe registrar tokens");
  } finally {
    console.log = origLog;
    console.error = origErr;
    console.warn = origWarn;
  }
});
