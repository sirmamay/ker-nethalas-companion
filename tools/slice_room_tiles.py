#!/usr/bin/env python3
"""
Recorta automáticamente las 100 losetas (D100) de p085_img06_1751x2370
hacia app/src/main/assets/map_tiles/tile_001.png .. tile_100.png
y genera una hoja de verificación en tools/map_preview/tiles_grid_check.png.

Uso:
  python tools/slice_room_tiles.py
"""

import json
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw
except ImportError:
    print("Falta Pillow. Instálalo con: pip install pillow")
    sys.exit(1)

PREVIEW_DIR = Path("tools/map_preview")
OUTPUT_DIR = Path("app/src/main/assets/map_tiles")
TILE_SIZE = 160  # px cuadrados para Assets ligeros y nítidos


def close_small_gaps(flags: list[bool], max_gap: int) -> list[bool]:
    res = flags[:]
    n = len(res)
    i = 0
    while i < n:
        if not res[i]:
            j = i
            while j < n and not res[j]:
                j += 1
            if i > 0 and j < n and (j - i) <= max_gap:
                for k in range(i, j):
                    res[k] = True
            i = j
        else:
            i += 1
    return res


def find_spans(flags: list[bool], min_len: int) -> list[tuple[int, int]]:
    spans: list[tuple[int, int]] = []
    start = None
    for idx, val in enumerate(flags):
        if val and start is None:
            start = idx
        elif not val and start is not None:
            if idx - start >= min_len:
                spans.append((start, idx))
            start = None
    if start is not None and len(flags) - start >= min_len:
        spans.append((start, len(flags)))
    return spans


def locate_source_image() -> Path:
    candidates = sorted(PREVIEW_DIR.glob("p085_img06*"))
    if not candidates:
        print(f"No se encontró p085_img06* dentro de {PREVIEW_DIR}")
        sys.exit(1)
    return candidates[0]


def main() -> None:
    src_path = locate_source_image()
    img = Image.open(src_path).convert("RGB")
    gray = img.convert("L")
    w, h = gray.size
    raw = gray.tobytes()

    # 1. Detecta las 13 bandas horizontales de losetas (ignora los números pequeños entre filas)
    row_flags: list[bool] = []
    sample_cols = max(1, w // 2)
    for y in range(h):
        row_slice = raw[y * w : (y + 1) * w : 2]
        bright_ratio = sum(1 for b in row_slice if b > 35) / sample_cols
        row_flags.append(bright_ratio > 0.20)
    row_spans = find_spans(close_small_gaps(row_flags, max_gap=6), min_len=80)

    # 2. Dentro de cada fila, detecta las columnas de cada loseta
    boxes: list[tuple[int, int, int, int]] = []
    for y0, y1 in row_spans:
        ys = range(y0, y1, 2)
        n_ys = len(ys)
        col_flags: list[bool] = []
        for x in range(w):
            bright = sum(1 for y in ys if raw[y * w + x] > 35)
            col_flags.append((bright / n_ys) > 0.35)
        col_spans = find_spans(close_small_gaps(col_flags, max_gap=8), min_len=80)
        for x0, x1 in col_spans:
            boxes.append((x0, y0, x1, y1))

    print(f"Fuente: {src_path.name} ({w}x{h})")
    print(f"Filas detectadas: {len(row_spans)} | Losetas detectadas: {len(boxes)}")

    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    metadata = []

    # Hoja de verificación (10 columnas x 10 filas)
    check_cols = 10
    check_rows = max(1, (len(boxes) + check_cols - 1) // check_cols)
    cell = 96
    sheet = Image.new("RGB", (check_cols * cell, check_rows * cell), (15, 15, 18))
    draw = ImageDraw.Draw(sheet)

    for idx, (x0, y0, x1, y1) in enumerate(boxes, start=1):
        crop = img.crop((x0, y0, x1, y1)).resize(
            (TILE_SIZE, TILE_SIZE), Image.Resampling.LANCZOS
        )
        fname = f"tile_{idx:03d}.png"
        crop.save(OUTPUT_DIR / fname, optimize=True)

        metadata.append({
            "roll": idx,
            "file": f"map_tiles/{fname}",
            "category": "corridor" if idx <= 25 else "room",
        })

        # Miniatura con número en la hoja de verificación
        thumb = crop.resize((cell - 6, cell - 6), Image.Resampling.LANCZOS)
        gx = ((idx - 1) % check_cols) * cell + 3
        gy = ((idx - 1) // check_cols) * cell + 3
        sheet.paste(thumb, (gx, gy))
        draw.rectangle([gx, gy, gx + 28, gy + 14], fill=(0, 0, 0))
        draw.text((gx + 3, gy + 2), f"#{idx}", fill=(255, 220, 120))

    (OUTPUT_DIR / "tiles_index.json").write_text(
        json.dumps({"tiles": metadata}, indent=2), encoding="utf-8"
    )
    check_path = PREVIEW_DIR / "tiles_grid_check.png"
    sheet.save(check_path)

    if len(boxes) == 100:
        print(f"[OK] Se exportaron las 100 losetas en {OUTPUT_DIR}")
    else:
        print(f"[REVISAR] Se esperaban 100 losetas y salieron {len(boxes)}.")
    print(f"Revisa la muestra visual en: {check_path.resolve()}")


if __name__ == "__main__":
    main()