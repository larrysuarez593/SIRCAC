import {
  autenticarDispositivo,
  crearClienteAdmin,
  exigirHttpsYPost,
  leerJsonAcotado,
  responderJson,
  verificarRateLimit,
} from "../_shared/security.ts";
import {
  ENTIDADES_PERMITIDAS,
  esIdSeguro,
  esUuidValido,
  validarYSanitizarDatosEntrada,
} from "../_shared/validation.ts";

const MAX_BODY_BYTES = 256 * 1024;
const MAX_CAMBIOS_LOTE = 100;
const LIMITE_POR_MINUTO = 60;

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
    `push:dev:${dispositivo.id}`,
    LIMITE_POR_MINUTO,
    60,
  );
  if (errRl) return errRl;

  const cuerpo = await leerJsonAcotado(req, MAX_BODY_BYTES);
  if (!cuerpo.ok) return cuerpo.response;

  const cambios = cuerpo.data.cambios;
  if (!Array.isArray(cambios) || cambios.length > MAX_CAMBIOS_LOTE) {
    return responderJson({ error: "Lote inválido o excede límite de 100" }, 400);
  }

  const acuses: Array<{
    cambioId: string;
    aceptado: boolean;
    codigoConflicto: string | null;
  }> = [];

  for (const item of cambios) {
    if (!item || typeof item !== "object" || Array.isArray(item)) {
      acuses.push({ cambioId: "", aceptado: false, codigoConflicto: "FORMATO_INVALIDO" });
      continue;
    }

    const c = item as Record<string, unknown>;
    const cambioId = typeof c.cambioId === "string" ? c.cambioId.trim() : "";
    const entidad = typeof c.entidad === "string" ? c.entidad.trim() : "";
    const entidadId = typeof c.entidadId === "string" ? c.entidadId.trim() : "";
    const versionLocal = c.versionLocal ?? 1;
    const registradoEn = c.registradoEn ?? 0;

    if (
      !esUuidValido(cambioId) ||
      !ENTIDADES_PERMITIDAS.has(entidad) ||
      !esIdSeguro(entidadId) ||
      typeof versionLocal !== "number" ||
      !Number.isSafeInteger(versionLocal) ||
      versionLocal < 1 ||
      typeof registradoEn !== "number" ||
      !Number.isSafeInteger(registradoEn) ||
      registradoEn < 0 ||
      (c.eliminado !== undefined && typeof c.eliminado !== "boolean")
    ) {
      acuses.push({
        cambioId: cambioId.slice(0, 64),
        aceptado: false,
        codigoConflicto: "FORMATO_INVALIDO",
      });
      continue;
    }

    const validacionDatos = validarYSanitizarDatosEntrada(
      entidad,
      c.datos ?? {},
      dispositivo.caja_id,
    );
    if (!validacionDatos.ok) {
      acuses.push({
        cambioId,
        aceptado: false,
        codigoConflicto: validacionDatos.codigo,
      });
      continue;
    }

    const { error } = await supabase.from("eventos_sync").upsert(
      {
        caja_id: dispositivo.caja_id,
        dispositivo_id: dispositivo.id,
        cambio_id: cambioId,
        entidad,
        entidad_id: entidadId,
        version_local: versionLocal,
        registrado_en: registradoEn,
        eliminado: c.eliminado === true,
        datos: validacionDatos.datos,
      },
      { onConflict: "caja_id,dispositivo_id,cambio_id", ignoreDuplicates: true },
    );

    acuses.push({
      cambioId,
      aceptado: !error,
      codigoConflicto: error ? "ERROR_PERSISTENCIA" : null,
    });
  }

  return responderJson({ acuses }, 200);
});
