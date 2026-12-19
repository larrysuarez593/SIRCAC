import {
  autenticarDispositivo, crearClienteAdmin, exigirHttpsYPost, leerJsonAcotado,
  obtenerHashIp, responderJson, sha256Hex, verificarRateLimit,
} from "../_shared/security.ts";
import { cargarBloqueadas, derivar, normalizar, validarNueva } from "../_shared/contrasena.ts";

Deno.serve(async (req) => {
  const errorReq = exigirHttpsYPost(req);
  if (errorReq) return errorReq;
  const db = crearClienteAdmin();
  if (!db) return responderJson({ error: "Servicio no disponible" }, 503);

  try {
    const ip = await obtenerHashIp(req);
    const limiteIp = await verificarRateLimit(db, `activar:ip:${ip}`, 30, 900);
    if (limiteIp) return limiteIp;
    const auth = await autenticarDispositivo(req, db);
    if (!auth.ok) return auth.response;

    const cuerpo = await leerJsonAcotado(req, 4096);
    if (!cuerpo.ok) return cuerpo.response;
    const { socioId, codigo, contrasena } = cuerpo.data;
    if (typeof socioId !== "string" || socioId.length < 1 || socioId.length > 128 ||
        typeof codigo !== "string" || !/^[A-Za-z0-9_-]{43}$/.test(codigo)) {
      return responderJson({ error: "Activación no válida" }, 400);
    }

    const { data: dispositivo, error: errDev } = await db.from("dispositivos")
      .select("aprobado_en").eq("id", auth.dispositivo.id).maybeSingle();
    if (errDev || !dispositivo?.aprobado_en) {
      return responderJson({ error: "Dispositivo no autorizado" }, 403);
    }

    const claveSocio = await sha256Hex(`${auth.dispositivo.caja_id}:${socioId}`);
    for (const [clave, limite] of [
      [`activar:dev:${auth.dispositivo.id}`, 20],
      [`activar:socio:${claveSocio}`, 10],
    ] as const) {
      const bloqueo = await verificarRateLimit(db, clave, limite, 900);
      if (bloqueo) return bloqueo;
    }

    const codigoHash = await sha256Hex(codigo);
    const { data: valido, error: errCodigo } = await db.rpc("codigo_activacion_valido", {
      p_dispositivo: auth.dispositivo.id, p_socio: socioId, p_codigo_hash: codigoHash,
    });
    if (errCodigo) return responderJson({ error: "Servicio no disponible" }, 503);
    if (valido !== true) return responderJson({ error: "Activación no válida" }, 403);

    const bloqueadas = cargarBloqueadas(Deno.env.get("PASSWORD_BLOCKLIST_JSON"));
    const nueva = normalizar(contrasena);
    if (nueva === null || !validarNueva(nueva, bloqueadas)) {
      return responderJson({ error: "La contraseña no cumple la política" }, 400);
    }

    const hash = await derivar(nueva);
    const { data: version, error } = await db.rpc("cambiar_credencial", {
      p_dispositivo: auth.dispositivo.id, p_socio: socioId,
      p_codigo_hash: codigoHash, p_hash: hash,
    });
    if (error) return responderJson({ error: "No se pudo completar la activación" }, 409);
    // El cliente descarga el verificador mediante la ruta autorizada.
    return responderJson({ version }, 200);
  } catch {
    // No registrar el cuerpo, contraseña, código ni errores SQL.
    return responderJson({ error: "Servicio no disponible" }, 503);
  }
});
