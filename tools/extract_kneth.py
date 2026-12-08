#!/usr/bin/env python3
"""
Extractor de tablas y bestiario desde KNeth.pdf hacia app/src/main/assets/
Uso:
  python tools/extract_kneth.py inspect "ruta/a/KNeth.pdf"
  python tools/extract_kneth.py tables  "ruta/a/KNeth.pdf" --id growing_darkness --name "Growing Darkness" --die D100 --pages 106-108
  python tools/extract_kneth.py bestiary "ruta/a/KNeth.pdf" --pages 120-190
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

ASSETS_DIR = Path("app/src/main/assets")
TABLES_JSON = ASSETS_DIR / "tables.json"
BESTIARY_JSON = ASSETS_DIR / "bestiary.json"

KEYWORDS_TO_FIND = [
    "GROWING DARKNESS",
    "POTION AGING",
    "ROOM",
    "CORRIDOR",
    "DOOR",
    "TRAP",
    "EVENT",
    "SCAVENGING",
    "SPOILS",
    "COMBAT ENCOUNTER",
    "OVERSEER",
    "HIT LOCATION",
]

ROLL_RANGE_RE = re.compile(r"^\s*(\d{1,3})\s*[-–—]\s*(\d{1,3})\s*(.*)$")
ROLL_SINGLE_RE = re.compile(r"^\s*(\d{1,3})\s+(.*)$")
PURE_NUM_RE = re.compile(r"^\s*(\d{1,3})\s*$")
RUNNING_HEADER_RE = re.compile(
    r"^(Ker\s+Nethalas|Exploring(\s+Ker\s+Nethalas)?|Combat\s+Encounters|"
    r"Loot\s*&\s*Spoils|Spoils\s*&\s*Loot|The\s+Rules|Stepping\s+Into\s+Darkness)$",
    re.I,
)
DIE_HEADER_RE = re.compile(r"^(D4|D6|D8|D10|D12|D20|D100|\|)$", re.I)

# Patrones para fichas de bestiario
STATS1_HDR_RE = re.compile(
    r"\bTYPE\s+NUMBER\s+AWARENESS\s+ENDURANCE\s+ATHLETICS\s+HEALTH\b", re.I
)
STATS2_HDR_RE = re.compile(
    r"\bHIT\s+LOCATION\s+ARMOR\s+COMBAT\s+SKILL\s+MAGIC\s+RESISTANCE\s+SPOILS\b", re.I
)
TRAIT_HDR_RE = re.compile(r"(?:^|\n)\s*TRAITS?\s*(?:\n|$)", re.I)
LEVEL_HDR_RE = re.compile(r"(?:^|\n)\s*LEVEL\s+ADAPTATION\s*(?:\n|$)", re.I)
ACTIONS_HDR_RE = re.compile(r"(?:^|\n)\s*D6\s+ACTIONS\s*(?:\n|$)", re.I)

STATS1_ROW_RE = re.compile(
    r"^(?P<type>.+?)\s+"
    r"(?P<number>Unique|\d*[dD]\d+(?:\s*[+-]\s*\d+)?|\d+(?:[-–—]\d+)?|[-–—])\s+"
    r"(?P<aw>\d+|[-–—])\s+"
    r"(?P<en>\d+|[-–—])\s+"
    r"(?P<at>\d+|[-–—])\s+"
    r"(?P<hp>\d+|[-–—])$",
    re.I,
)
STAT_VAL_RE = re.compile(r"^(?:\d{1,3}|[-–—]|N/A)$", re.I)
ARMOR_START_RE = re.compile(r"^(?:\d+\b|None\b|No\b|[-–—]$|N/A$)", re.I)
ACTION_ROLL_RE = re.compile(r"^\s*(\d)(?:\s*[-–—]\s*(\d))?\s*(.*)$")
ACTION_TITLE_RE = re.compile(
    r"^(?P<name>[^:(]{2,70}?)\s*(?:\((?P<kind>[^)]{2,30})\))?\s*:\s*(?P<desc>.+)$"
)
PAGE_HEADER_PREFIXES = ("combat encounters", "ker nethalas", "bestiary", "overseers")


def parse_page_range(spec: str, total_pages: int) -> list[int]:
    pages: list[int] = []
    for part in spec.split(","):
        part = part.strip()
        if "-" in part:
            start, end = map(int, part.split("-", 1))
            pages.extend(range(max(1, start) - 1, min(total_pages, end)))
        else:
            p = int(part)
            if 1 <= p <= total_pages:
                pages.append(p - 1)
    return sorted(set(pages))


def clean_field(val: str) -> str:
    # Corrige ligaduras fi/fl rotas donde el PDF reemplaza solo la 'f' por '"' o 'E'
    val = re.sub(r'(?<=[A-Za-z])["E](?=[il])', "f", val)
    val = re.sub(r'(?<!\w)"(?=[il][a-z])', "f", val)
    val = re.sub(r"\bto\s+Eight\b", "to fight", val)
    val = re.sub(
        r"\b(?!Either\b|Eight\b|Elder|Eldritch|Element|Elixir|Elf\b|Elves\b|Elven|Elite|Electric|Eliminat|Elevat)E(?=[il][a-z])",
        "f",
        val,
    )
    # Normaliza símbolo de nivel (+1 Health/⅃ -> +1 Health/level)
    val = re.sub(r"/\s*[^\w\s]+", "/level", val)
    # Limpia espacios internos en paréntesis: "( Head)" -> "(Head)"
    val = re.sub(r"\(\s+", "(", val)
    val = re.sub(r"\s+\)", ")", val)
    return re.sub(r"\s+", " ", val).replace("\u00a0", " ").strip()


def parse_int_or_zero(val: str) -> int:
    m = re.search(r"\d+", val)
    return int(m.group(0)) if m else 0


def is_header_only_prefix(prefix_text: str) -> bool:
    for raw_ln in prefix_text.splitlines():
        ln = clean_field(raw_ln)
        if not ln:
            continue
        if ln.lower().startswith(PAGE_HEADER_PREFIXES) or re.match(r"^\d+$", ln):
            continue
        return False
    return True


def extract_intro_title(text: str) -> str | None:
    """Detecta páginas de título + lore de un Overseer (sin bloque de stats ni acciones)."""
    for raw_ln in text.splitlines():
        ln = clean_field(raw_ln)
        if not ln:
            continue
        if ln.lower().startswith(PAGE_HEADER_PREFIXES) or re.match(r"^\d+$", ln):
            continue
        if re.match(r"^[A-Z][A-Z0-9\s'\-]{2,60}$", ln):
            return ln
        return None
    return None


def cmd_inspect(pdf_path: Path) -> None:
    doc = fitz.open(pdf_path)
    total = len(doc)
    sample_indices = [i for i in range(0, total, max(1, total // 20))]
    char_counts = [len(doc[i].get_text("text").strip()) for i in sample_indices]
    avg_chars = sum(char_counts) / max(1, len(char_counts))

    print(f"Archivo: {pdf_path.name} | Páginas: {total}")
    print(f"Promedio de caracteres detectados (muestra): {avg_chars:.0f} chars/página")

    if avg_chars < 30:
        print("\n[AVISO] Este PDF local parece NO tener capa de texto OCR embebida.")
        return

    print("\nCapa de texto OCR detectada. Buscando secciones y tablas clave...\n")
    hits: dict[str, list[int]] = {kw: [] for kw in KEYWORDS_TO_FIND}

    for idx in range(total):
        upper = doc[idx].get_text("text").upper()
        for kw in KEYWORDS_TO_FIND:
            if kw in upper:
                hits[kw].append(idx + 1)

    for kw, found_pages in hits.items():
        if found_pages:
            preview = ", ".join(map(str, found_pages[:12]))
            suffix = f" ... (+{len(found_pages) - 12})" if len(found_pages) > 12 else ""
            print(f"  {kw:<18} -> págs PDF: {preview}{suffix}")


def extract_table_entries(
        doc: fitz.Document,
        page_indices: list[int],
        max_roll: int,
        start_marker: str | None = None,
        end_marker: str | None = None,
) -> list[dict]:
    lines: list[str] = []
    for idx in page_indices:
        pno_str = str(idx + 1)
        page_lines = [
            re.sub(r"\s+", " ", raw_line).strip()
            for raw_line in doc[idx].get_text("text").splitlines()
        ]
        page_lines = [ln for ln in page_lines if ln]

        for pos, clean in enumerate(page_lines):
            # Ignora encabezado superior y número de página al inicio de cada hoja
            if pos < 4 and (clean == pno_str or RUNNING_HEADER_RE.match(clean)):
                continue
            if DIE_HEADER_RE.match(clean) or re.search(r"\(CONT\.\)$", clean, re.I):
                continue
            lines.append(clean)

    # Recorte opcional por marcadores para páginas con múltiples tablas
    if start_marker or end_marker:
        joined = "\n".join(lines)
        if start_marker:
            m_start = re.search(re.escape(start_marker), joined, re.I)
            if m_start:
                joined = joined[m_start.end() :]
        if end_marker:
            m_end = re.search(re.escape(end_marker), joined, re.I)
            if m_end:
                joined = joined[: m_end.start()]
        lines = [ln for ln in joined.splitlines() if ln.strip()]

    def norm_roll(n: int) -> int:
        return 100 if (n == 0 and max_roll == 100) else n

    max_jump = 10 if max_roll >= 50 else 5
    entries: list[dict] = []
    current: dict | None = None
    pending_range: tuple[int, int] | None = None

    for line in lines:
        expected_next = (current["max"] + 1) if current else 1

        m_range = ROLL_RANGE_RE.match(line)
        m_pure = PURE_NUM_RE.match(line)
        m_single = ROLL_SINGLE_RE.match(line) if (not m_range and not m_pure) else None

        if m_range:
            lo = norm_roll(int(m_range.group(1)))
            hi = norm_roll(int(m_range.group(2)))
            rest = m_range.group(3).strip()
            valid_seq = (
                    (current is None and pending_range is None and lo == 1)
                    or (
                            current is not None
                            and bool(current["effect"])
                            and expected_next <= lo <= expected_next + max_jump
                    )
            )
            valid_rest = (not rest) or (not rest[0].islower())
            if 1 <= lo <= hi <= max_roll and valid_seq and valid_rest:
                if rest:
                    if current:
                        entries.append(current)
                    current = {"min": lo, "max": hi, "title": "", "effect": rest}
                    pending_range = None
                else:
                    if current and current["effect"]:
                        entries.append(current)
                        current = None
                    pending_range = (lo, hi)
                continue

        elif m_pure and pending_range is None:
            val = norm_roll(int(m_pure.group(1)))
            valid_seq = (
                    (current is None and val == 1)
                    or (
                            current is not None
                            and bool(current["effect"])
                            and expected_next <= val <= expected_next + max_jump
                    )
            )
            if 1 <= val <= max_roll and valid_seq:
                if current:
                    entries.append(current)
                    current = None
                pending_range = (val, val)
                continue

        elif m_single and pending_range is None:
            val = norm_roll(int(m_single.group(1)))
            rest = m_single.group(2).strip()
            valid_seq = (
                    (current is None and val == 1)
                    or (
                            current is not None
                            and bool(current["effect"])
                            and expected_next <= val <= expected_next + max_jump
                    )
            )
            if 1 <= val <= max_roll and len(rest) >= 2 and not rest[0].islower() and valid_seq:
                if current:
                    entries.append(current)
                current = {"min": val, "max": val, "title": "", "effect": rest}
                pending_range = None
                continue

        if pending_range is not None:
            lo, hi = pending_range
            current = {"min": lo, "max": hi, "title": "", "effect": line}
            pending_range = None
        elif current is not None:
            current["effect"] = (current["effect"] + " " + line).strip()

    if current:
        entries.append(current)

    for e in entries:
        e["effect"] = clean_field(e["effect"])
    return entries


def cmd_tables(args: argparse.Namespace) -> None:
    doc = fitz.open(args.pdf)
    max_roll = int(re.sub(r"\D", "", args.die))
    page_indices = parse_page_range(args.pages, len(doc))
    entries = extract_table_entries(
        doc,
        page_indices,
        max_roll,
        start_marker=args.start_marker,
        end_marker=args.end_marker,
    )

    if not entries:
        print("No se detectaron filas de tabla en esas páginas.")
        return

    if TABLES_JSON.exists():
        db = json.loads(TABLES_JSON.read_text(encoding="utf-8"))
    else:
        db = {"tables": [], "creatureTraits": []}

    existing_table = next((t for t in db["tables"] if t["id"] == args.id), None)
    existing_actions = {}
    if existing_table:
        for e in existing_table.get("entries", []):
            if e.get("quickAction"):
                existing_actions[(e["min"], e["max"])] = (e.get("title", ""), e["quickAction"])

    for e in entries:
        key = (e["min"], e["max"])
        if key in existing_actions:
            title, action = existing_actions[key]
            if title:
                e["title"] = title
            e["quickAction"] = action

    new_table = {
        "id": args.id,
        "name": args.name,
        "dieType": args.die.upper(),
        "maxRoll": max_roll,
        "pageRef": f"PDF p. {args.pages}",
        "entries": entries,
    }

    db["tables"] = [t for t in db["tables"] if t["id"] != args.id] + [new_table]
    TABLES_JSON.parent.mkdir(parents=True, exist_ok=True)
    TABLES_JSON.write_text(json.dumps(db, indent=2, ensure_ascii=False), encoding="utf-8")

    covered = set()
    for e in entries:
        covered.update(range(e["min"], e["max"] + 1))
    missing = sorted(set(range(1, max_roll + 1)) - covered)

    print(f"Guardado '{args.name}' ({len(entries)} entradas) en {TABLES_JSON}")
    if missing:
        print(f"[REVISAR] Números faltantes en 1..{max_roll}: {missing[:25]}{'...' if len(missing) > 25 else ''}")
    else:
        print(f"[OK] Cobertura completa del 1 al {max_roll}.")


def parse_actions_block(block: str) -> list[dict]:
    raw_lines = [ln.strip() for ln in block.splitlines() if ln.strip()]
    grouped: list[dict] = []
    current: dict | None = None

    for ln in raw_lines:
        m = ACTION_ROLL_RE.match(ln)
        if m:
            lo = int(m.group(1))
            hi = int(m.group(2)) if m.group(2) else lo
            rest = m.group(3).strip()
            is_valid_start = (
                    (m.group(2) is not None)
                    or (not rest)
                    or bool(ACTION_TITLE_RE.match(rest))
            )
            if is_valid_start and 1 <= lo <= hi <= 6 and (not current or lo > current["max"]):
                if current:
                    grouped.append(current)
                roll_str = f"{lo}-{hi}" if lo != hi else str(lo)
                current = {"roll": roll_str, "min": lo, "max": hi, "raw": rest}
                continue
        if current is not None:
            current["raw"] = f"{current['raw']} {ln}".strip()

    if current:
        grouped.append(current)

    actions: list[dict] = []
    for item in grouped:
        raw_clean = clean_field(item["raw"])
        m_title = ACTION_TITLE_RE.match(raw_clean)
        if m_title:
            actions.append({
                "roll": item["roll"],
                "min": item["min"],
                "max": item["max"],
                "name": m_title.group("name").strip(),
                "kind": (m_title.group("kind") or "").strip(),
                "description": m_title.group("desc").strip(),
            })
        else:
            actions.append({
                "roll": item["roll"],
                "min": item["min"],
                "max": item["max"],
                "name": f"Action {item['roll']}",
                "kind": "",
                "description": raw_clean,
            })
    return actions


def parse_stats2_block(block: str) -> tuple[str, str, int, int, str]:
    lines = [ln.strip() for ln in block.splitlines() if ln.strip()]
    if not lines:
        return "Humanoid", "0", 0, 0, ""

    cs_idx = -1
    mr_idx = -1
    for i in range(len(lines) - 1, 0, -1):
        if STAT_VAL_RE.match(lines[i]) and STAT_VAL_RE.match(lines[i - 1]):
            if i < len(lines) - 1 or cs_idx == -1:
                cs_idx, mr_idx = i - 1, i
                if i < len(lines) - 1:
                    break

    if cs_idx == -1:
        return clean_field(" ".join(lines)), "0", 0, 0, ""

    combat_skill = parse_int_or_zero(lines[cs_idx])
    magic_resistance = parse_int_or_zero(lines[mr_idx])
    spoils = clean_field(" ".join(lines[mr_idx + 1 :]))
    prefix = lines[:cs_idx]

    armor_idx = -1
    for i in range(len(prefix) - 1, 0, -1):
        if ARMOR_START_RE.match(prefix[i]):
            armor_idx = i
            break

    if armor_idx != -1:
        hit_location = clean_field(" ".join(prefix[:armor_idx]))
        armor = clean_field(" ".join(prefix[armor_idx:]))
    elif len(prefix) >= 2:
        hit_location = clean_field(" ".join(prefix[:-1]))
        armor = clean_field(prefix[-1])
    else:
        hit_location = clean_field(" ".join(prefix)) or "Humanoid"
        armor = "0"

    return hit_location, armor, combat_skill, magic_resistance, spoils


def parse_creature_page(
        text: str,
        page_num: int,
        is_minion_block: bool = False,
        forced_name: str | None = None,
        page_ref: str | None = None,
        id_page_num: int | None = None,
) -> dict | None:
    m_s1 = STATS1_HDR_RE.search(text)
    if not m_s1:
        return None

    m_s2 = STATS2_HDR_RE.search(text, m_s1.end())
    m_tr = TRAIT_HDR_RE.search(text, m_s2.end() if m_s2 else m_s1.end())
    m_lv = LEVEL_HDR_RE.search(text, m_tr.end() if m_tr else (m_s2.end() if m_s2 else m_s1.end()))
    m_ac = ACTIONS_HDR_RE.search(text)

    name_candidate = forced_name or ""
    if not name_candidate and not is_minion_block:
        skip_prefixes = PAGE_HEADER_PREFIXES + ("d6", "actions", "type ")
        for raw_ln in text[: m_s1.start()].splitlines():
            ln = clean_field(raw_ln)
            if not ln:
                continue
            low = ln.lower()
            if len(ln) >= 3 and not low.startswith(skip_prefixes) and not re.match(r"^[\d\s\-/]+$", ln):
                name_candidate = ln
                break

    s1_end = m_s2.start() if m_s2 else (m_tr.start() if m_tr else len(text))
    s1_flat = clean_field(text[m_s1.end() : s1_end])
    m_row1 = STATS1_ROW_RE.match(s1_flat)

    if m_row1:
        ctype = m_row1.group("type").strip()
        number = m_row1.group("number").strip()
        awareness = parse_int_or_zero(m_row1.group("aw"))
        endurance = parse_int_or_zero(m_row1.group("en"))
        athletics = parse_int_or_zero(m_row1.group("at"))
        health = parse_int_or_zero(m_row1.group("hp"))
    else:
        ctype, number = "Unknown", "1"
        awareness = endurance = athletics = health = 0

    if m_s2:
        s2_end = m_tr.start() if m_tr else (m_lv.start() if m_lv else len(text))
        hit_location, armor, combat_skill, magic_resistance, spoils = parse_stats2_block(
            text[m_s2.end() : s2_end]
        )
    else:
        hit_location, armor, combat_skill, magic_resistance, spoils = "Humanoid", "0", 0, 0, ""

    traits: list[str] = []
    if m_tr:
        tr_end = m_lv.start() if m_lv else len(text)
        tr_raw = clean_field(text[m_tr.end() : tr_end])
        if tr_raw and tr_raw.lower() not in ("none", "-", "–", "—", "n/a"):
            traits = [t.strip() for t in re.split(r"[,;]", tr_raw) if t.strip()]

    level_adapt = ""
    hp_per_lvl = 0
    if m_lv:
        lv_lines = [ln.strip() for ln in text[m_lv.end() :].splitlines() if ln.strip()]
        if not name_candidate and lv_lines and re.match(r"^[A-Z][A-Z0-9\s'\-]{2,}$", lv_lines[-1]):
            name_candidate = clean_field(lv_lines.pop())
        level_adapt = clean_field(" ".join(lv_lines))
        m_hp_lvl = re.search(r"\+(\d+)\s*Health\s*(?:/\s*level|per\s+level)", level_adapt, re.I)
        if m_hp_lvl:
            hp_per_lvl = int(m_hp_lvl.group(1))

    if not name_candidate:
        name_candidate = f"Creature_p{page_num}"

    actions: list[dict] = []
    if m_ac:
        ac_end = m_s1.start() if m_ac.end() < m_s1.start() else len(text)
        actions = parse_actions_block(text[m_ac.end() : ac_end])

    ref_page = id_page_num if id_page_num is not None else page_num
    cid = re.sub(r"[^a-z0-9]+", "_", f"{name_candidate}_p{ref_page}".lower()).strip("_")

    return {
        "id": cid,
        "name": name_candidate,
        "type": ctype,
        "health": health,
        "combatSkill": combat_skill,
        "awareness": awareness,
        "athletics": athletics,
        "endurance": endurance,
        "magicResistance": magic_resistance,
        "number": number,
        "hitLocation": hit_location,
        "armor": armor,
        "traits": traits,
        "spoils": spoils,
        "levelAdaptationRaw": level_adapt,
        "hpPerLevel": hp_per_lvl,
        "actions": actions,
        "pageRef": page_ref or f"PDF p. {page_num}",
    }


def cmd_bestiary(args: argparse.Namespace) -> None:
    doc = fitz.open(args.pdf)
    page_indices = parse_page_range(args.pages, len(doc))

    creatures: list[dict] = []
    meta: list[dict] = []
    pending_intro: tuple[int, str] | None = None

    for idx in page_indices:
        page_num = idx + 1
        text = doc[idx].get_text("text")
        m_ac = ACTIONS_HDR_RE.search(text)
        s1_matches = list(STATS1_HDR_RE.finditer(text))
        m_s1 = s1_matches[0] if s1_matches else None

        if not m_s1 and not m_ac:
            intro_title = extract_intro_title(text)
            pending_intro = (page_num, intro_title) if intro_title else None
            continue

        first_block_pos = min([m.start() for m in (m_ac, m_s1) if m is not None])
        starts_without_title = is_header_only_prefix(text[:first_block_pos])

        if starts_without_title and pending_intro and pending_intro[0] == page_num - 1 and m_s1:
            intro_page, intro_name = pending_intro
            main_end = s1_matches[1].start() if len(s1_matches) > 1 else len(text)
            boss = parse_creature_page(
                text[:main_end],
                page_num,
                forced_name=intro_name,
                page_ref=f"PDF p. {intro_page}-{page_num}",
                id_page_num=intro_page,
            )
            if boss:
                creatures.append(boss)
                meta.append({"last_page": page_num, "is_minion": False})
            if len(s1_matches) > 1:
                minion = parse_creature_page(text[s1_matches[1].start() :], page_num, is_minion_block=True)
                if minion:
                    creatures.append(minion)
                    meta.append({"last_page": page_num, "is_minion": True})
            pending_intro = None
            continue

        if (
                m_ac
                and starts_without_title
                and creatures
                and not meta[-1]["is_minion"]
                and meta[-1]["last_page"] == page_num - 1
                and not creatures[-1]["actions"]
        ):
            ac_end = m_s1.start() if (m_s1 and m_ac.end() < m_s1.start()) else len(text)
            creatures[-1]["actions"] = parse_actions_block(text[m_ac.end() : ac_end])
            creatures[-1]["pageRef"] = f"{creatures[-1]['pageRef']}-{page_num}"
            meta[-1]["last_page"] = page_num

            if m_s1 and m_s1.start() > m_ac.end():
                minion = parse_creature_page(text[m_s1.start() :], page_num, is_minion_block=True)
                if minion:
                    creatures.append(minion)
                    meta.append({"last_page": page_num, "is_minion": True})
            pending_intro = None
            continue

        creature = parse_creature_page(text, page_num)
        if creature:
            creatures.append(creature)
            meta.append({"last_page": page_num, "is_minion": False})
        pending_intro = None

    BESTIARY_JSON.parent.mkdir(parents=True, exist_ok=True)
    BESTIARY_JSON.write_text(
        json.dumps({"creatures": creatures}, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )

    bad_stats = [c["id"] for c in creatures if c["health"] == 0 or c["combatSkill"] == 0]
    bad_names = [c["id"] for c in creatures if c["name"].startswith("Creature_p")]
    no_actions = [c["id"] for c in creatures if not c["actions"]]

    print(f"Extraídas {len(creatures)} fichas en {BESTIARY_JSON}")
    if bad_stats:
        print(f"[REVISAR STATS] {len(bad_stats)} fichas: {bad_stats[:12]}")
    else:
        print("[OK] Todas las fichas tienen stats base completos.")
    if bad_names:
        print(f"[REVISAR NOMBRES] {len(bad_names)} fichas: {bad_names}")
    if no_actions:
        print(f"[INFO] {len(no_actions)} fichas sin tabla D6 (invocaciones/esbirros): {no_actions}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Extractor de KNeth.pdf para Ker Nethalas Companion")
    sub = parser.add_subparsers(dest="cmd", required=True)

    p_ins = sub.add_parser("inspect", help="Verifica capa OCR y ubica páginas de tablas")
    p_ins.add_argument("pdf", type=Path)

    p_tab = sub.add_parser("tables", help="Extrae una tabla de tiradas hacia assets/tables.json")
    p_tab.add_argument("pdf", type=Path)
    p_tab.add_argument("--id", required=True)
    p_tab.add_argument("--name", required=True)
    p_tab.add_argument("--die", required=True)
    p_tab.add_argument("--pages", required=True)
    p_tab.add_argument("--start-marker", default=None)
    p_tab.add_argument("--end-marker", default=None)

    p_best = sub.add_parser("bestiary", help="Extrae bloques de criaturas hacia assets/bestiary.json")
    p_best.add_argument("pdf", type=Path)
    p_best.add_argument("--pages", required=True)

    args = parser.parse_args()
    if args.cmd == "inspect":
        cmd_inspect(args.pdf)
    elif args.cmd == "tables":
        cmd_tables(args)
    elif args.cmd == "bestiary":
        cmd_bestiary(args)


if __name__ == "__main__":
    main()