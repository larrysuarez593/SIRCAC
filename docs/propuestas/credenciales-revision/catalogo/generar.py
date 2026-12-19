"""Regenera el catálogo fijado en ORIGEN.md desde el archivo original de SecLists."""
from pathlib import Path
import hashlib
import sys
import unicodedata

SHA_ORIGEN = "68782d6a4a19a4768d5f15dd66bd534e7a33055cc755411e33f16d18c50fdcce"
if len(sys.argv) != 2:
    raise SystemExit("Uso: python3 catalogo/generar.py /ruta/10k-most-common.txt")
origen = Path(sys.argv[1]).read_bytes()
if hashlib.sha256(origen).hexdigest() != SHA_ORIGEN:
    raise SystemExit("El archivo no coincide con la revisión fijada.")
entradas = origen.decode("utf-8-sig").splitlines()
resumenes = sorted({
    hashlib.sha256(unicodedata.normalize("NFC", entrada).encode("utf-8")).hexdigest()
    for entrada in entradas if entrada
})
if len(resumenes) != 10001:
    raise SystemExit("Cantidad de entradas inesperada.")
raiz = Path(__file__).resolve().parent.parent
contenido = "\n".join(resumenes) + "\n"
modulo = raiz / "supabase/functions/_shared/bloqueadas_nfc_v1.ts"
modulo.write_text(
    "// Generado desde SecLists. Véase catalogo/ORIGEN.md.\n"
    "export const BLOQUEADAS_SHA256 = " + chr(96) + "\n" + contenido + chr(96) + ";\n",
    encoding="utf-8",
)
recurso = raiz / "android/res/raw/password_blocklist_nfc_v1_sha256.txt"
recurso.parent.mkdir(parents=True, exist_ok=True)
recurso.write_text(contenido, encoding="utf-8")
