#!/usr/bin/env python3
"""
Inspecciona y extrae imágenes candidatas de mapas/cuartos desde KNeth.pdf.
Uso:
  python tools/extract_maps.py "ruta/a/KNeth.pdf" --pages 84-90,223-226
"""

import argparse
import re
import sys
from pathlib import Path

try:
    import pymupdf as fitz
except ImportError:
    try:
        import fitz
    except ImportError:
        print("Falta PyMuPDF. Instálalo con: pip install pymupdf")
        sys.exit(1)

PREVIEW_DIR = Path("tools/map_preview")


def parse_pages(spec: str, total: int) -> list[int]:
    pages: list[int] = []
    for part in spec.split(","):
        part = part.strip()
        if "-" in part:
            start, end = map(int, part.split("-", 1))
            pages.extend(range(max(1, start) - 1, min(total, end)))
        else:
            p = int(part)
            if 1 <= p <= total:
                pages.append(p - 1)
    return sorted(set(pages))


def page_heading(text: str) -> str:
    clean_lines = []
    for ln in text.splitlines():
        s = re.sub(r"\s+", " ", ln).strip()
        if not s or s.lower() == "ker nethalas" or s.isdigit():
            continue
        clean_lines.append(s)
        if len(clean_lines) == 2:
            break
    return " | ".join(clean_lines)[:90]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("pdf", type=Path)
    parser.add_argument("--pages", default="84-90,223-226")
    args = parser.parse_args()

    doc = fitz.open(args.pdf)
    PREVIEW_DIR.mkdir(parents=True, exist_ok=True)
    page_indices = parse_pages(args.pages, len(doc))

    for idx in page_indices:
        pno = idx + 1
        page = doc[idx]
        imgs = page.get_images(full=True)
        drawings = page.get_drawings()
        print(f"P.{pno:03d} | imgs={len(imgs)} drawings={len(drawings)} | {page_heading(page.get_text('text'))}")

        seen_xrefs = set()
        for n, info in enumerate(imgs, start=1):
            xref = info[0]
            if xref in seen_xrefs:
                continue
            seen_xrefs.add(xref)
            raw = doc.extract_image(xref)
            w, h, ext = raw["width"], raw["height"], raw["ext"]
            fname = f"p{pno:03d}_img{n:02d}_{w}x{h}.{ext}"
            (PREVIEW_DIR / fname).write_bytes(raw["image"])
            print(f"    -> {fname}")

    print(f"\nImágenes guardadas en: {PREVIEW_DIR.resolve()}")


if __name__ == "__main__":
    main()