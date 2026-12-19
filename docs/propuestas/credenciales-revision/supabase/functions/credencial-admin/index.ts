import { crearClienteAdmin, exigirHttpsYPost, leerJsonAcotado,
  responderJson, sha256Hex, verificarRateLimit } from "../_shared/security.ts";

const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

Deno.serve(async (req) => {
  const errorReq = exigirHttpsYPost(req);
  if (errorReq) return errorReq;
  const db = crearClienteAdmin();
  if (!db) return responderJson({ error: "Servicio no disponible" }, 503);
  const bearer = req.headers.get("Authorization") ?? "";
  if (!bearer.startsWith("Bearer ")) return responderJson({ error: "No autorizado" }, 401);
  const jwt = bearer.slice(7).trim();
  try {
    const { data: usuario, error: errUsuario } = await db.auth.getUser(jwt);
    if (errUsuario || !usuario.user) return responderJson({ error: "No autorizado" }, 401);
    const { data: aal, error: errAal } = await db.auth.mfa.getAuthenticatorAssuranceLevel(jwt);
    if (errAal || aal?.currentLevel !== "aal2") {
      return responderJson({ error: "Se requiere segundo factor" }, 403);
    }
    const bloqueo = await verificarRateLimit(db, `admin-cred:${usuario.user.id}`, 30, 900);
    if (bloqueo) return bloqueo;
    const cuerpo = await leerJsonAcotado(req, 2048);
    if (!cuerpo.ok) return cuerpo.response;
    const { accion, dispositivoId, socioId, cajaId } = cuerpo.data;
    if (accion === "BAJA_SOCIO") {
      if (typeof cajaId !== "string" || cajaId.length < 1 || cajaId.length > 128 ||
          typeof socioId !== "string" || socioId.length < 1 || socioId.length > 128) {
        return responderJson({ error: "Solicitud inválida" }, 400);
      }
      const { error } = await db.rpc("dar_baja_socio", {
        p_admin: usuario.user.id, p_caja: cajaId, p_socio: socioId,
      });
      if (error) return responderJson({ error: "Operación no autorizada" }, 403);
      return responderJson({ ok: true }, 200);
    }
    if (typeof dispositivoId !== "string" || !uuid.test(dispositivoId)) {
      return responderJson({ error: "Dispositivo inválido" }, 400);
    }
    const socio = typeof socioId === "string" && socioId.length > 0 && socioId.length <= 128
      ? socioId : null;
    const admin = usuario.user.id;
    if (accion === "EMITIR" && socio) {
      const bytes = crypto.getRandomValues(new Uint8Array(32));
      const codigo = btoa(String.fromCharCode(...bytes))
        .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
      bytes.fill(0);
      const hash = await sha256Hex(codigo);
      const { error } = await db.rpc("emitir_codigo_activacion", {
        p_admin: admin, p_dispositivo: dispositivoId, p_socio: socio, p_codigo_hash: hash,
      });
      if (error) return responderJson({ error: "Operación no autorizada" }, 403);
      return responderJson({ codigo, expiraEnSegundos: 900 }, 200);
    }
    if (accion === "APROBAR") {
      const { error } = await db.rpc("aprobar_dispositivo", {
        p_admin: admin, p_dispositivo: dispositivoId,
      });
      if (error) return responderJson({ error: "Operación no autorizada" }, 403);
      return responderJson({ ok: true }, 200);
    }
    if ((accion === "REVOCAR" && socio === null) ||
        ((accion === "ASIGNAR" || accion === "DESASIGNAR") && socio)) {
      const { error } = await db.rpc("gestionar_dispositivo", {
        p_admin: admin, p_dispositivo: dispositivoId, p_accion: accion, p_socio: socio,
      });
      if (error) return responderJson({ error: "Operación no autorizada" }, 403);
      return responderJson({ ok: true }, 200);
    }
    return responderJson({ error: "Solicitud inválida" }, 400);
  } catch {
    return responderJson({ error: "Servicio no disponible" }, 503);
  }
});
