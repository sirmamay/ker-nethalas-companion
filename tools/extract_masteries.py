#!/usr/bin/env python3
"""
Extrae las 20 Masteries y sus habilidades desde KNeth.pdf (págs. 19-60)
hacia app/src/main/assets/masteries.json.

Uso:
  python tools/extract_masteries.py "C:/ruta/a/KNeth.pdf" --pages 19-60
"""

import argparse
import json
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

OUTPUT_JSON = Path("app/src/main/assets/masteries.json")

MASTERY_NAMES = [
    "Abyssal Reaver",
    "Arcanist",
    "Brawler",
    "Bulwark",
    "Duskblade",
    "Emissary",
    "Flamecaster",
    "Frostweaver",
    "Gravecaller",
    "Hexmancer",
    "Icon Caller",
    "Mindbinder",
    "Ritualist",
    "Stormbrand",
    "Tracker",
    "Umber Phantom",
    "Weapon Master",
    "Wraith",
    "Wrath-spawn",
    "Zealot",
]

ABILITY_HDR_RE = re.compile(r"^\s*T@\d\?\s*(\d+)\s*-\s*(.+?)\s*$")
COST_RE = re.compile(r"\bCost:\s*(\d+)\s*Aether(\s*\(sustained\))?", re.I)


def clean_mastery_text(text: str) -> str:
    text = re.sub(r'(?<=[A-Za-z])["E](?=[il])', "f", text)
    text = re.sub(r'(?<!\w)"(?=[il][a-z])', "f", text)
    text = re.sub(r"\bto\s+Eight\b", "to fight", text)
    text = re.sub(r"/\s*[^\w\s]+", "/level", text)
    text = text.replace("\u00a0", " ")
    return re.sub(r"[ \t]+", " ", text)


def build_name_pattern(name: str) -> re.Pattern:
    tokens = [re.escape(tok) for tok in re.split(r"[\s\-]+", name.strip()) if tok]
    joined = r"[^\w]+".join(tokens)
    return re.compile(rf"(?<!\w){joined}(?!\w)", re.I)


def parse_mastery_block(name: str, raw_text: str, page_start: int, page_end: int) -> dict:
    cleaned = clean_mastery_text(raw_text)
    lines = [ln.strip() for ln in cleaned.splitlines() if ln.strip()]
    name_re = build_name_pattern(name)

    filtered_lines: list[str] = []
    for ln in lines:
        if ln.lower() in ("ker nethalas", "creating your survivor") or re.match(r"^\d{1,3}$", ln):
            continue
        if name_re.fullmatch(ln):
            continue
        filtered_lines.append(ln)

    abilities: list[dict] = []
    current_ab: dict | None = None
    intro_lines: list[str] = []

    for ln in filtered_lines:
        m_ab = ABILITY_HDR_RE.match(ln)
        if m_ab:
            if current_ab:
                abilities.append(current_ab)
            rank = int(m_ab.group(1))
            ab_name = m_ab.group(2).strip()
            current_ab = {
                "rank": rank,
                "name": ab_name,
                "aetherCost": 0,
                "sustained": False,
                "description": "",
            }
            continue

        if current_ab is not None:
            current_ab["description"] = f"{current_ab['description']} {ln}".strip()
        else:
            intro_lines.append(ln)

    if current_ab:
        abilities.append(current_ab)

    for ab in abilities:
        desc = ab["description"]
        m_cost = COST_RE.search(desc)
        if m_cost:
            ab["aetherCost"] = int(m_cost.group(1))
            ab["sustained"] = bool(m_cost.group(2))

    intro_joined = " ".join(intro_lines).strip()
    mastery_id = re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")

    return {
        "id": mastery_id,
        "name": name,
        "summary": intro_joined,
        "pageRef": f"PDF p. {page_start}-{page_end}",
        "abilities": abilities,
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Extractor de Masteries de KNeth.pdf")
    parser.add_argument("pdf", type=Path)
    parser.add_argument("--pages", default="19-60")
    args = parser.parse_args()

    doc = fitz.open(args.pdf)
    start_p, end_p = map(int, args.pages.split("-", 1))
    start_idx = max(0, start_p - 1)
    end_idx = min(len(doc), end_p)

    page_chunks: list[tuple[int, str]] = []
    for idx in range(start_idx, end_idx):
        pno = idx + 1
        page_chunks.append((pno, doc[idx].get_text("text")))

    masteries: list[dict] = []
    for name in MASTERY_NAMES:
        pattern = build_name_pattern(name)
        found_pages = [
            (pno, txt)
            for pno, txt in page_chunks
            if pattern.search(txt)
        ]
        if not found_pages:
            if name.lower() == "umber phantom":
                fallback_pat = build_name_pattern("Umbra Phantom")
                found_pages = [
                    (pno, txt)
                    for pno, txt in page_chunks
                    if fallback_pat.search(txt)
                ]
                if found_pages:
                    p_first = found_pages[0][0]
                    combined_text = "\n".join(
                        txt for pno, txt in page_chunks if p_first <= pno <= p_first + 1
                    )
                    masteries.append(parse_mastery_block("Umbra Phantom", combined_text, p_first, p_first + 1))
                    continue

            print(f"[AVISO] No se encontró '{name}' en págs. {args.pages}")
            continue
        
        p_first = found_pages[0][0]
        combined_text = "\n".join(
            txt for pno, txt in page_chunks if p_first <= pno <= p_first + 1
        )
        masteries.append(parse_mastery_block(name, combined_text, p_first, p_first + 1))

    OUTPUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_JSON.write_text(
        json.dumps({"masteries": masteries}, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )

    print(f"Extraídas {len(masteries)} / {len(MASTERY_NAMES)} Masterías en {OUTPUT_JSON}")
    for m in masteries:
        print(f"  - {m['name']} ({m['pageRef']}): {len(m['abilities'])} habilidades")


if __name__ == "__main__":
    main()