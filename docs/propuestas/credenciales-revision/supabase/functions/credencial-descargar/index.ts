import { autenticarDispositivo, crearClienteAdmin, exigirHttpsYPost,
  leerJsonAcotado, responderJson, verificarRateLimit } from "../_shared/security.ts";

Deno.serve(async (req) => {
  const errorReq = exigirHttpsYPost(req);
  if (errorReq) return errorReq;
  const db = crearClienteAdmin();
  if (!db) return responderJson({ error: "Servicio no disponible" }, 503);
  try {
    const auth = await autenticarDispositivo(req, db);
    if (!auth.ok) return auth.response;
    const bloqueo = await verificarRateLimit(db, `cred-descarga:${auth.dispositivo.id}`, 60, 900);
    if (bloqueo) return bloqueo;
    const cuerpo = await leerJsonAcotado(req, 1024);
    if (!cuerpo.ok) return cuerpo.response;
    const { data, error } = await db.rpc("obtener_credenciales_dispositivo", {
      p_dispositivo: auth.dispositivo.id,
    });
    if (error) return responderJson({ error: "Servicio no disponible" }, 503);
    // El cliente debe tratar esta respuesta como una instantánea completa.
    return responderJson({ credenciales: data ?? [] }, 200);
  } catch {
    return responderJson({ error: "Servicio no disponible" }, 503);
  }
});
