export const ENTIDADES_PERMITIDAS = new Set([
  "socio",
  "prestamo",
  "aporte",
  "movimiento_caja",
]);

export const MAX_BYTES_DATOS_EVENTO = 16 * 1024;

const REGEX_UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const REGEX_ID_SEGURO = /^[a-zA-Z0-9._:-]{1,128}$/;
const REGEX_MONTO = /^-?\d{1,12}(\.\d{1,2})?$/;
const REGEX_ENTERO_NO_NEG = /^\d{1,18}$/;

// Campos explícitamente permitidos por entidad (bloquea manipulación de campos / mass assignment).
const CAMPOS_PERMITIDOS: Record<string, Set<string>> = {
  socio: new Set([
    "id",
    "nombreCaja",
    "dni",
    "nombre",
    "telefono",
    "cargo",
    "activo",
  ]),
  aporte: new Set([
    "id",
    "socio_id",
    "nombre_caja",
    "monto",
    "tipo",
    "observaciones",
    "registrado_por",
    "fecha",
  ]),
  prestamo: new Set([
    "id",
    "socio_id",
    "nombre_caja",
    "monto_solicitado",
    "monto_base",
    "plazo_meses",
    "estado",
    "saldo_pendiente",
    "fecha_solicitud",
    "actualizado_en",
  ]),
  movimiento_caja: new Set([
    "id",
    "socio_id",
    "nombre_caja",
    "monto",
    "tipo",
    "referencia_id",
    "prestamo_id",
    "registrado_por",
    "fecha",
  ]),
};

const CAMPOS_SENSIBLES_PROHIBIDOS = new Set([
  "pin",
  "pinhash",
  "pin_hash",
  "password",
  "contrasena",
  "token",
  "token_hash",
  "secret",
  "service_role",
  "apikey",
  "caja_id",
  "dispositivo_id",
]);

export function esUuidValido(valor: unknown): valor is string {
  return typeof valor === "string" && REGEX_UUID.test(valor.trim());
}

export function esIdSeguro(valor: unknown): valor is string {
  return typeof valor === "string" && REGEX_ID_SEGURO.test(valor.trim());
}

export function validarTexto(valor: unknown, min: number, max: number): string | null {
  if (typeof valor !== "string") {
    return null;
  }
  const limpio = valor.trim();
  if (limpio.length < min || limpio.length > max) {
    return null;
  }
  // Rechazar caracteres de control peligrosos (permite saltos de línea solo si son observaciones, aquí los evitamos).
  // deno-lint-ignore no-control-regex
  if (/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/.test(limpio)) {
    return null;
  }
  return limpio;
}

export function validarCursor(valor: unknown): number | null {
  if (valor === undefined || valor === null || valor === "") {
    return 0;
  }
  const texto = String(valor).trim();
  if (!REGEX_ENTERO_NO_NEG.test(texto)) {
    return null;
  }
  const num = Number(texto);
  if (!Number.isSafeInteger(num) || num < 0) {
    return null;
  }
  return num;
}

export function sanitizarDatosSalida(datos: unknown): Record<string, unknown> {
  if (!datos || typeof datos !== "object" || Array.isArray(datos)) {
    return {};
  }
  const salida: Record<string, unknown> = {};
  for (const [clave, valor] of Object.entries(datos as Record<string, unknown>)) {
    if (CAMPOS_SENSIBLES_PROHIBIDOS.has(clave.toLowerCase())) {
      continue;
    }
    salida[clave] = valor;
  }
  return salida;
}

export function validarYSanitizarDatosEntrada(
  entidad: string,
  datos: unknown,
  cajaIdDispositivo: string,
): { ok: true; datos: Record<string, unknown> } | { ok: false; codigo: string } {
  const permitidos = CAMPOS_PERMITIDOS[entidad];
  if (!permitidos) {
    return { ok: false, codigo: "ENTIDAD_NO_PERMITIDA" };
  }
  if (!datos || typeof datos !== "object" || Array.isArray(datos)) {
    return { ok: false, codigo: "DATOS_INVALIDOS" };
  }

  const entrada = datos as Record<string, unknown>;
  const limpio: Record<string, unknown> = {};

  for (const [clave, valor] of Object.entries(entrada)) {
    if (CAMPOS_SENSIBLES_PROHIBIDOS.has(clave.toLowerCase())) {
      return { ok: false, codigo: "CAMPO_PROHIBIDO" };
    }
    if (!permitidos.has(clave)) {
      return { ok: false, codigo: "CAMPO_NO_PERMITIDO" };
    }
    if (!esValorEscalarSeguro(valor)) {
      return { ok: false, codigo: "VALOR_INVALIDO" };
    }
    if (clave === "monto" || clave === "monto_solicitado" || clave === "monto_base" || clave === "saldo_pendiente") {
      if (typeof valor !== "string" || !REGEX_MONTO.test(valor.trim())) {
        return { ok: false, codigo: "MONTO_INVALIDO" };
      }
      limpio[clave] = valor.trim();
      continue;
    }
    if ((clave === "nombreCaja" || clave === "nombre_caja") && valor !== null) {
      if (typeof valor !== "string" || valor.trim().toLowerCase() !== cajaIdDispositivo.trim().toLowerCase()) {
        return { ok: false, codigo: "CAJA_NO_COINCIDE" };
      }
      limpio[clave] = valor.trim();
      continue;
    }
    if (typeof valor === "string") {
      const texto = validarTexto(valor, 0, 500);
      if (texto === null) {
        return { ok: false, codigo: "TEXTO_INVALIDO" };
      }
      limpio[clave] = texto;
      continue;
    }
    limpio[clave] = valor;
  }

  const bytes = new TextEncoder().encode(JSON.stringify(limpio)).byteLength;
  if (bytes > MAX_BYTES_DATOS_EVENTO) {
    return { ok: false, codigo: "PAYLOAD_EXCEDE_LIMITE" };
  }

  return { ok: true, datos: limpio };
}

function esValorEscalarSeguro(valor: unknown): boolean {
  if (valor === null) return true;
  if (typeof valor === "boolean") return true;
  if (typeof valor === "string") return true;
  if (typeof valor === "number") return Number.isFinite(valor) && Number.isSafeInteger(valor);
  return false;
}
