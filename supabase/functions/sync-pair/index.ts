import {
  crearClienteAdmin,
  exigirHttpsYPost,
  leerJsonAcotado,
  obtenerHashIp,
  responderJson,
  sha256Hex,
  verificarAntiBotTurnstile,
  verificarRateLimit,
} from "../_shared/security.ts";
import { esIdSeguro, validarTexto } from "../_shared/validation.ts";

const MAX_BODY_BYTES = 8 * 1024;
const LIMITE_IP_15_MIN = 5;
const LIMITE_INSTALACION_15_MIN = 10;
const VENTANA_SEGUNDOS = 15 * 60;

Deno.serve(async (req) => {
  const errReq = exigirHttpsYPost(req);
  if (errReq) return errReq;

  const cuerpo = await leerJsonAcotado(req, MAX_BODY_BYTES);
  if (!cuerpo.ok) return cuerpo.response;

  const codigo = validarTexto(cuerpo.data.codigo, 8, 128);
  const idInstalacion = validarTexto(cuerpo.data.idInstalacion, 8, 128);
  if (!codigo || !idInstalacion || !esIdSeguro(idInstalacion)) {
    return responderJson({ error: "codigo e idInstalacion válidos son obligatorios" }, 400);
  }

  const supabase = crearClienteAdmin();
  if (!supabase) {
    return responderJson({ error: "Configuración del servidor incompleta" }, 500);
  }

  // Protección antibot opcional (activa si TURNSTILE_SECRET_KEY está definida en Supabase Secrets)
  const errBot = await verificarAntiBotTurnstile(cuerpo.data.cfTurnstileToken, req);
  if (errBot) return errBot;

  // Límite de intentos persistente por IP (hasheada) y por instalación
  const ipHash = await obtenerHashIp(req);
  const errRlIp = await verificarRateLimit(
    supabase,
    `pair:ip:${ipHash}`,
    LIMITE_IP_15_MIN,
    VENTANA_SEGUNDOS,
  );
  if (errRlIp) return errRlIp;

  const instHash = await sha256Hex(`inst:${idInstalacion}`);
  const errRlInst = await verificarRateLimit(
    supabase,
    `pair:inst:${instHash}`,
    LIMITE_INSTALACION_15_MIN,
    VENTANA_SEGUNDOS,
  );
  if (errRlInst) return errRlInst;

  const codigoHash = await sha256Hex(codigo);
  const tokenPlano = crypto.randomUUID() + "-" + crypto.randomUUID();
  const tokenHash = await sha256Hex(tokenPlano);

  // Consumo atómico del código de un solo uso (evita race condition TOCTOU)
  const { data: resultado, error: errRpc } = await supabase.rpc(
    "consumir_codigo_emparejamiento",
    {
      p_codigo_hash: codigoHash,
      p_id_instalacion: idInstalacion,
      p_token_hash: tokenHash,
    },
  );

  if (errRpc) {
    return responderJson({ error: "No se pudo vincular el dispositivo" }, 500);
  }

  const fila = Array.isArray(resultado) ? resultado[0] : null;
  if (!fila || fila.ok !== true) {
    // Respuesta uniforme para evitar enumeración de códigos válidos/usados/vencidos
    return responderJson({ error: "Código inválido o vencido" }, 401);
  }

  return responderJson({ token: tokenPlano }, 200);
});
