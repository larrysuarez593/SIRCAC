export const VERSION_POLITICA = "nfc-v1";
export const ITERACIONES = 600_000;

export function normalizar(valor: unknown): string | null {
  if (typeof valor !== "string" || valor.length > 1024 ||
      /[\uD800-\uDFFF]/u.test(valor)) return null;
  return valor.normalize("NFC");
}

// El catálogo se provisiona como secreto del backend y como recurso local
// de Android desde el mismo origen versionado. Sin catálogo, se rechaza el alta.
export function cargarBloqueadas(json: string | undefined): Set<string> {
  if (!json) throw new Error("Catálogo no configurado");
  const datos = JSON.parse(json);
  if (datos.version !== VERSION_POLITICA || !Array.isArray(datos.entradas) ||
      !datos.entradas.every((v: unknown) => typeof v === "string")) {
    throw new Error("Catálogo inválido");
  }
  const lista = new Set<string>(datos.entradas.map((v: string) => v.normalize("NFC")));
  if (lista.size < 10_000) throw new Error("Catálogo incompleto");
  return lista;
}

export function validarNueva(valor: string, bloqueadas: Set<string>): boolean {
  const cantidad = Array.from(valor).length;
  return cantidad >= 15 && cantidad <= 256 &&
    !/^\s*$/u.test(valor) && !bloqueadas.has(valor);
}

function hex(bytes: Uint8Array): string {
  return Array.from(bytes, b => b.toString(16).padStart(2, "0")).join("");
}

export async function derivar(valorNfc: string): Promise<string> {
  const bytes = new TextEncoder().encode(valorNfc);
  const sal = crypto.getRandomValues(new Uint8Array(16));
  let resultado: Uint8Array | undefined;
  try {
    const clave = await crypto.subtle.importKey("raw", bytes, "PBKDF2", false, ["deriveBits"]);
    resultado = new Uint8Array(await crypto.subtle.deriveBits(
      { name: "PBKDF2", hash: "SHA-256", salt: sal, iterations: ITERACIONES }, clave, 256,
    ));
    return `v3$pbkdf2-sha256$${ITERACIONES}$${hex(sal)}$${hex(resultado)}`;
  } finally {
    bytes.fill(0);
    sal.fill(0);
    resultado?.fill(0);
  }
}
