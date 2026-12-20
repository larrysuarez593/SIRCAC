import {
  crearClienteAdmin,
  exigirHttpsYPost,
  leerJsonAcotado,
  obtenerHashIp,
  responderJson,
  sha256Hex,
  verificarAntiBotTurnstile,
} from "../_shared/security.ts";
import { esIdSeguro, validarTexto } from "../_shared/validation.ts";

const MAX_BODY_BYTES = 8 * 1024;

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

  const codigoHash = await sha256Hex(codigo);
  let ipHash: string;
  try {
    ipHash = await obtenerHashIp(req);
  } catch {
    return responderJson({ error: "Servicio temporalmente no disponible" }, 503);
  }
  const { data: limite, error: errorLimite } = await supabase.rpc("controlar_canje_por_codigo", {
    p_ip_hash: ipHash,
    p_id: idInstalacion,
    p_codigo_hash: codigoHash,
  });
  if (errorLimite || !Array.isArray(limite) || limite.length === 0) {
    return responderJson({ error: "Servicio temporalmente no disponible" }, 503);
  }
  if (limite[0].permitido !== true) {
    return responderJson({ error: "Código inválido o vencido" }, 401);
  }

  const tokenBytes = crypto.getRandomValues(new Uint8Array(32));
  const tokenPlano = Array.from(tokenBytes).map((b) => b.toString(16).padStart(2, "0")).join("");
  const tokenHash = await sha256Hex(tokenPlano);

  // Consumo atómico del código de un solo uso (evita race condition TOCTOU)
  const { data: resultado, error: errRpc } = await supabase.rpc(
    "consumir_codigo_emparejamiento",
    { p_hash: codigoHash, p_id: idInstalacion, p_token: tokenHash },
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
