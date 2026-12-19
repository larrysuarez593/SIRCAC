import { BLOQUEADAS_SHA256 } from "./bloqueadas_nfc_v1.ts";

export const VERSION_POLITICA = "nfc-v1";
export const ITERACIONES = 600_000;

export function normalizar(valor: unknown): string | null {
  if (typeof valor !== "string" || valor.length > 1024 ||
      /[\uD800-\uDFFF]/u.test(valor)) return null;
  return valor.normalize("NFC");
}

// Se construye la lista una vez por instancia Edge, al primer uso.
let bloqueadasEnMemoria: ReadonlySet<string> | undefined;

function cargarBloqueadas(): ReadonlySet<string> {
  if (!bloqueadasEnMemoria) {
    const entradas = BLOQUEADAS_SHA256.trim().split("\n");
    const lista = new Set(entradas);
    if (lista.size !== 10001 || entradas.some(v => !/^[0-9a-f]{64}$/.test(v))) {
      throw new Error("Catálogo inválido");
    }
    bloqueadasEnMemoria = lista;
  }
  return bloqueadasEnMemoria;
}

export async function validarNueva(valor: string): Promise<boolean> {
  const cantidad = Array.from(valor).length;
  if (cantidad < 15 || cantidad > 256 || /^\s*$/u.test(valor)) return false;
  const bloqueadas = cargarBloqueadas();
  const bytes = new TextEncoder().encode(valor);
  try {
    const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", bytes));
    return !bloqueadas.has(hex(digest));
  } finally {
    bytes.fill(0);
  }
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
