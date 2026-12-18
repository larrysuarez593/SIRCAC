import {
  autenticarDispositivo,
  crearClienteAdmin,
  exigirHttpsYPost,
  leerJsonAcotado,
  responderJson,
  verificarRateLimit,
} from "../_shared/security.ts";
import { sanitizarDatosSalida, validarCursor } from "../_shared/validation.ts";

const MAX_BODY_BYTES = 4 * 1024;
const LIMITE_POR_MINUTO = 60;
const LIMITE_EVENTOS = 100;

Deno.serve(async (req) => {
  const errReq = exigirHttpsYPost(req);
  if (errReq) return errReq;

  const supabase = crearClienteAdmin();
  if (!supabase) {
    return responderJson({ error: "Configuración del servidor incompleta" }, 500);
  }

  const auth = await autenticarDispositivo(req, supabase);
  if (!auth.ok) return auth.response;
  const dispositivo = auth.dispositivo;

  const errRl = await verificarRateLimit(
    supabase,
    `pull:dev:${dispositivo.id}`,
    LIMITE_POR_MINUTO,
    60,
  );
  if (errRl) return errRl;

  const cuerpo = await leerJsonAcotado(req, MAX_BODY_BYTES);
  if (!cuerpo.ok) return cuerpo.response;

  const cursorNum = validarCursor(cuerpo.data.cursor);
  if (cursorNum === null) {
    return responderJson({ error: "Cursor inválido" }, 400);
  }

  const { data: eventos, error } = await supabase
    .from("eventos_sync")
    .select("cursor, cambio_id, entidad, entidad_id, version_local, registrado_en, eliminado, datos")
    .eq("caja_id", dispositivo.caja_id)
    .gt("cursor", cursorNum)
    .order("cursor", { ascending: true })
    .limit(LIMITE_EVENTOS);

  if (error) {
    return responderJson({ error: "Error al consultar eventos" }, 500);
  }

  const lista = (eventos ?? []).map((e) => ({
    cambioId: e.cambio_id,
    entidad: e.entidad,
    entidadId: e.entidad_id,
    versionLocal: e.version_local,
    registradoEn: e.registrado_en,
    eliminado: e.eliminado,
    datos: sanitizarDatosSalida(e.datos),
  }));

  const nuevoCursor = eventos && eventos.length > 0
    ? String(eventos[eventos.length - 1].cursor)
    : String(cursorNum);

  return responderJson({ nuevoCursor, cambios: lista }, 200);
});
