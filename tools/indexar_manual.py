import json
from pathlib import Path
from pypdf import PdfReader

PDF_PATH = r"C:\Users\mario\OneDrive\Documentos\KerNathalas\KNeth.pdf"  # <-- Cambia esta ruta
OUT_PATH = Path(r"C:\Users\mario\AndroidStudioProjects\KerNethalasCompanion\app\src\main\assets\manual_chunks.json")

reader = PdfReader(PDF_PATH)
chunks = []
for idx, page in enumerate(reader.pages, start=1):
    text = (page.extract_text() or "").strip()
    if not text:
        continue
    # Divide páginas largas en bloques de ~1200 caracteres para búsquedas precisas
    step = 1200
    for i in range(0, len(text), step):
        piece = text[i:i + step].strip()
        if len(piece) > 40:
            chunks.append({"page": idx, "text": piece})

OUT_PATH.write_text(json.dumps(chunks, ensure_ascii=False), encoding="utf-8")
print(f"Listo: {len(chunks)} fragmentos guardados en {OUT_PATH}")