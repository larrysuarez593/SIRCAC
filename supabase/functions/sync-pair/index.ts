import {
  crearClienteAdmin,
  exigirHttpsYPost,
  hashCodigoEmparejamiento,
  leerJsonAcotado,
  obtenerHashIp,
  type OpcionesVerificarJwt,
  responderJson,
  sha256Hex,
  verificarAntiBotTurnstile,
  verificarJwtSupabase,
  verificarRateLimit,
} from "../_shared/security.ts";
import { esIdSeguro, validarTexto } from "../_shared/validation.ts";

const MAX_BODY_BYTES = 8 * 1024;
const LIMITE_IP_15_MIN = 5;
const LIMITE_INSTALACION_15_MIN = 10;
const VENTANA_SEGUNDOS = 15 * 60;

export interface DependenciasSyncPair {
  crearCliente: typeof crearClienteAdmin;
  hashIp: (req: Request) => Promise<string>;
  hashCodigo: (codigo: string) => Promise<string>;
  verificarRateLimitFn: typeof verificarRateLimit;
  verificarAntiBotFn: typeof verificarAntiBotTurnstile;
  verificarJwtFn: (
    req: Request,
    opciones?: OpcionesVerificarJwt,
  ) => ReturnType<typeof verificarJwtSupabase>;
  generarToken: () => string;
}

function generarTokenHex256Bits(): string {
  const tokenBytes = crypto.getRandomValues(new Uint8Array(32));
  return Array.from(tokenBytes).map((b) => b.toString(16).padStart(2, "0")).join("");
}

const DEPENDENCIAS_DEFECTO: DependenciasSyncPair = {
  crearCliente: crearClienteAdmin,
  hashIp: (req) => obtenerHashIp(req),
  hashCodigo: (codigo) => hashCodigoEmparejamiento(codigo),
  verificarRateLimitFn: verificarRateLimit,
  verificarAntiBotFn: verificarAntiBotTurnstile,
  verificarJwtFn: verificarJwtSupabase,
  generarToken: generarTokenHex256Bits,
};

export function crearHandlerSyncPair(
  deps: Partial<DependenciasSyncPair> = {},
): (req: Request) => Promise<Response> {
  const d: DependenciasSyncPair = { ...DEPENDENCIAS_DEFECTO, ...deps };

  return async (req: Request): Promise<Response> => {
    const errReq = exigirHttpsYPost(req);
    if (errReq) return errReq;

    const cuerpo = await leerJsonAcotado(req, MAX_BODY_BYTES);
    if (!cuerpo.ok) return cuerpo.response;

    const idInstalacion = validarTexto(cuerpo.data.idInstalacion, 8, 128);
    if (!idInstalacion || !esIdSeguro(idInstalacion)) {
      return responderJson({ error: "idInstalacion válido es obligatorio" }, 400);
    }

    const supabase = d.crearCliente();
    if (!supabase) {
      return responderJson({ error: "Configuración del servidor incompleta" }, 500);
    }

    let ipHash: string;
    try {
      ipHash = await d.hashIp(req);
    } catch {
      return responderJson({ error: "Servicio temporalmente no disponible" }, 503);
    }

    // El modo sesión se decide EXCLUSIVAMENTE por cuerpo.modo === "sesion".
    // En modo canje se ignora el encabezado Authorization (ej. anon key).
    const esModoSesion = cuerpo.data.modo === "sesion";
    const prefijo = esModoSesion ? "pair:sesion" : "pair:canje";

    // Rate limit obligatorio ANTES de verificar JWT, Turnstile o código.
    const errRlIp = await d.verificarRateLimitFn(
      supabase,
      `${prefijo}:ip:${ipHash}`,
      LIMITE_IP_15_MIN,
      VENTANA_SEGUNDOS,
    );
    if (errRlIp) return errRlIp;

    const instHash = await sha256Hex(`inst:${idInstalacion}`);
    const errRlInst = await d.verificarRateLimitFn(
      supabase,
      `${prefijo}:inst:${instHash}`,
      LIMITE_INSTALACION_15_MIN,
      VENTANA_SEGUNDOS,
    );
    if (errRlInst) return errRlInst;

    if (esModoSesion) {
      // El uid se toma EXCLUSIVAMENTE del JWT verificado (se ignora cualquier uid del cuerpo).
      const authJwt = await d.verificarJwtFn(req);
      if (!authJwt.ok) return authJwt.response;

      const cajaId = validarTexto(cuerpo.data.cajaId, 1, 128);
      // El token del dispositivo autorizante viaja exclusivamente por encabezado X-Device-Token.
      const tokenAutorizante = validarTexto(req.headers.get("X-Device-Token"), 32, 256);
      if (!cajaId || !esIdSeguro(cajaId) || !tokenAutorizante) {
        return responderJson(
          { error: "cajaId válido y encabezado X-Device-Token son obligatorios" },
          400,
        );
      }

      const errBot = await d.verificarAntiBotFn(cuerpo.data.cfTurnstileToken, req);
      if (errBot) return errBot;

      const autorizanteHash = await sha256Hex(tokenAutorizante);
      const tokenPlano = d.generarToken();
      const tokenHash = await sha256Hex(tokenPlano);

      const { data: dispositivoId, error: errRpc } = await supabase.rpc(
        "solicitar_vinculacion_sesion",
        {
          p_uid: authJwt.jwt.uid,
          p_caja: cajaId,
          p_autorizante: autorizanteHash,
          p_id: idInstalacion,
          p_token: tokenHash,
        },
      );

      if (errRpc) {
        return responderJson({ error: "No se pudo solicitar la vinculación" }, 500);
      }
      if (!dispositivoId) {
        return responderJson({ error: "No se pudo autorizar la vinculación" }, 401);
      }

      return responderJson(
        { token: tokenPlano, dispositivoId: String(dispositivoId), estado: "PENDIENTE" },
        200,
      );
    }

    const codigo = validarTexto(cuerpo.data.codigo, 8, 128);
    if (!codigo) {
      return responderJson({ error: "codigo e idInstalacion válidos son obligatorios" }, 400);
    }

    // Protección antibot opcional (activa si TURNSTILE_SECRET_KEY está definida en Supabase Secrets).
    const errBot = await d.verificarAntiBotFn(cuerpo.data.cfTurnstileToken, req);
    if (errBot) return errBot;

    let codigoHash: string;
    try {
      codigoHash = await d.hashCodigo(codigo);
    } catch {
      return responderJson({ error: "Servicio temporalmente no disponible" }, 503);
    }

    const tokenPlano = d.generarToken();
    const tokenHash = await sha256Hex(tokenPlano);

    // Función SQL única: resuelve caja, aplica límites, registra todo fallo (incluidos inexistentes)
    // en el bucket global suave y devuelve siempre la misma forma de respuesta (ok, estado).
    const { data: resultado, error: errRpc } = await supabase.rpc(
      "canjear_codigo",
      {
        p_ip_hash: ipHash,
        p_id: idInstalacion,
        p_hash: codigoHash,
        p_token: tokenHash,
      },
    );

    if (errRpc) {
      return responderJson({ error: "No se pudo vincular el dispositivo" }, 500);
    }

    const fila = Array.isArray(resultado) ? resultado[0] : null;
    if (!fila || fila.ok !== true) {
      // Respuesta uniforme para evitar enumeración de códigos válidos/usados/vencidos/inexistentes.
      return responderJson({ error: "Código inválido o vencido" }, 401);
    }

    return responderJson({ token: tokenPlano, estado: String(fila.estado ?? "PENDIENTE") }, 200);
  };
}

if (import.meta.main) {
  Deno.serve(crearHandlerSyncPair());
}
