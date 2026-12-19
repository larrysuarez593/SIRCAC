# Catálogo NFC v1

Fuente pública [SecLists](https://github.com/danielmiessler/SecLists/blob/913b327317496d062bcc7cace524aaad8a693be2/Passwords/Common-Credentials/10k-most-common.txt), revisión 913b327317496d062bcc7cace524aaad8a693be2.
Licencia incluida en LICENSE-SecLists.txt.

SHA-256 del archivo de origen: 68782d6a4a19a4768d5f15dd66bd534e7a33055cc755411e33f16d18c50fdcce.
Entradas únicas después de NFC: 10001.

Se distribuyen los SHA-256 hexadecimales de las contraseñas completas normalizadas a NFC, ordenados y separados por salto de línea. El recurso Android y el módulo Edge contienen el mismo catálogo. Los hashes de este catálogo son públicos y sirven únicamente para detectar contraseñas bloqueadas.

Para regenerar los recursos, descarga la revisión fijada y ejecuta
python3 catalogo/generar.py /ruta/10k-most-common.txt.
El generador comprueba el SHA-256 del origen.
