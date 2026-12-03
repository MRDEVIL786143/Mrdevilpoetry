#!/usr/bin/env python3
"""
Builds root poetry.json from public-domain classical Urdu poets in
https://github.com/amir9ume/urdu_ghazals_rekhta.

Usage:
    python3 tools/build_poetry.py [--output poetry.json] [--repo-dir /tmp/rekhta_repo]
"""

from __future__ import annotations

import argparse
import hashlib
import json
import logging
import re
import subprocess
import sys
import tempfile
from datetime import date
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
)
logger = logging.getLogger("build_poetry")

REPO_URL = "https://github.com/amir9ume/urdu_ghazals_rekhta.git"

ALLOWED_AUTHORS: Dict[str, str] = {
    "mirza-ghalib": "Mirza Ghalib",
    "allama-iqbal": "Allama Iqbal",
    "meer-taqi-meer": "Meer Taqi Meer",
    "dagh-dehlvi": "Dagh Dehlvi",
    "bahadur-shah-zafar": "Bahadur Shah Zafar",
    "momin-khan-momin": "Momin Khan Momin",
    "sheikh-ibrahim-zauq": "Sheikh Ibrahim Zauq",
}

URDU_DIACRITICS_RE = re.compile(r"[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
WHITESPACE_RE = re.compile(r"\s+")
PUNCT_RE = re.compile(r"[^\w\u0600-\u06FF\s]")


def normalize_urdu(text: str) -> str:
    cleaned = URDU_DIACRITICS_RE.sub("", text)
    cleaned = (
        cleaned.replace("ك", "ک")
        .replace("ي", "ی")
        .replace("ى", "ی")
        .replace("أ", "ا")
        .replace("إ", "ا")
        .replace("آ", "ا")
        .replace("ة", "ہ")
    )
    cleaned = PUNCT_RE.sub(" ", cleaned)
    return WHITESPACE_RE.sub(" ", cleaned).strip().lower()


def classify_category(urdu: str, roman: str) -> str:
    combined = f"{roman} {urdu}".lower()
    if any(k in combined for k in ("ishq", "mohabbat", "muhabbat", "عشق", "محبت")):
        return "Mohabbat/Romantic"
    if any(k in combined for k in ("judai", "judaai", "firaq", "جدائی", "فراق")):
        return "Judai"
    if any(k in combined for k in ("bewafa", "be-wafa", "بے وفا", "بےوفا")):
        return "Bewafai"
    if any(k in combined for k in ("gham", "dard", "غم", "درد")):
        return "Dard/Udasi"
    if any(k in combined for k in ("dost", "دوست")):
        return "Dosti"
    if any(k in combined for k in ("dua", "khuda", "دعا", "خدا")):
        return "Dua/Islamic"
    if any(k in combined for k in ("intezar", "intizaar", "انتظار")):
        return "Intezar"
    return "Zindagi"


def read_non_empty_lines(path: Path) -> List[str]:
    try:
        raw = path.read_text(encoding="utf-8", errors="replace")
    except Exception as exc:
        logger.warning("Skipping unreadable file %s: %s", path, exc)
        return []

    lines: List[str] = []
    for line in raw.splitlines():
        stripped = line.strip()
        # Skip empty, numeric-only, or broken separator lines
        if not stripped or len(stripped) < 4:
            continue
        if stripped.isdigit() or set(stripped) <= {"-", "_", "*", "=", "."}:
            continue
        lines.append(stripped)
    return lines


def find_author_directories(repo_root: Path) -> Dict[str, Path]:
    found: Dict[str, Path] = {}
    for path in repo_root.rglob("*"):
        if not path.is_dir():
            continue
        slug = path.name.strip().lower()
        if slug in ALLOWED_AUTHORS and slug not in found:
            # Verify it contains language folders like 'ur'
            if (path / "ur").is_dir() or any(p.is_dir() and p.name.lower() == "ur" for p in path.rglob("*")):
                found[slug] = path
    return found


def find_matching_en_file(ur_file: Path, ur_root: Path, en_root: Path) -> Optional[Path]:
    if not en_root.is_dir():
        return None
    try:
        rel = ur_file.relative_to(ur_root)
    except ValueError:
        return None

    direct = en_root / rel
    if direct.is_file():
        return direct

    # Try matching stem regardless of extension
    stem_matches = list((en_root / rel.parent).glob(f"{ur_file.stem}.*")) if (en_root / rel.parent).is_dir() else []
    for match in stem_matches:
        if match.is_file():
            return match

    no_ext = en_root / rel.parent / ur_file.stem
    if no_ext.is_file():
        return no_ext
    return None


def extract_couplets_for_author(
    slug: str,
    author_name: str,
    author_dir: Path,
    seen_normalized: Set[str],
    today_str: str,
) -> List[dict]:
    entries: List[dict] = []

    # Collect all 'ur' directories inside author_dir (supports author/ur/... or author/ghazals/ur/...)
    ur_dirs = [p for p in [author_dir / "ur"] if p.is_dir()]
    if not ur_dirs:
        ur_dirs = [p for p in author_dir.rglob("ur") if p.is_dir()]

    for ur_root in ur_dirs:
        en_root = ur_root.parent / "en"
        for ur_file in sorted(ur_root.rglob("*")):
            if not ur_file.is_file():
                continue
            if ur_file.name.startswith("."):
                continue

            ur_lines = read_non_empty_lines(ur_file)
            if len(ur_lines) < 2:
                continue

            en_file = find_matching_en_file(ur_file, ur_root, en_root)
            en_lines = read_non_empty_lines(en_file) if en_file else []
            has_matching_roman = len(en_lines) == len(ur_lines) and len(en_lines) >= 2

            # Pair lines into 2-line couplets (shers)
            pair_count = len(ur_lines) // 2
            for idx in range(pair_count):
                u1 = ur_lines[idx * 2]
                u2 = ur_lines[idx * 2 + 1]
                if not u1 or not u2:
                    continue

                urdu_couplet = f"{u1}\n{u2}"
                norm = normalize_urdu(urdu_couplet)
                if len(norm) < 8 or norm in seen_normalized:
                    continue
                seen_normalized.add(norm)

                roman_couplet = ""
                if has_matching_roman:
                    r1 = en_lines[idx * 2]
                    r2 = en_lines[idx * 2 + 1]
                    if r1 and r2:
                        roman_couplet = f"{r1}\n{r2}"

                digest = hashlib.sha1(norm.encode("utf-8")).hexdigest()[:10]
                poem_id = f"classic_{slug.replace('-', '_')}_{digest}"
                category = classify_category(urdu_couplet, roman_couplet)

                entries.append(
                    {
                        "id": poem_id,
                        "category": category,
                        "type": "2-line sher",
                        "urdu": urdu_couplet,
                        "roman": roman_couplet,
                        "author": author_name,
                        "dateAdded": today_str,
                        "isFavorite": False,
                        "source": "classic",
                    }
                )

    return entries


def merge_bundled_seed(bundled_path: Path, seen_normalized: Set[str]) -> List[dict]:
    if not bundled_path.is_file():
        return []
    try:
        data = json.loads(bundled_path.read_text(encoding="utf-8"))
        if not isinstance(data, list):
            return []
        kept: List[dict] = []
        for item in data:
            if not isinstance(item, dict):
                continue
            urdu = str(item.get("urdu", "")).strip()
            if not urdu:
                continue
            norm = normalize_urdu(urdu)
            if norm in seen_normalized:
                continue
            seen_normalized.add(norm)
            item.setdefault("source", "classic")
            item.setdefault("isFavorite", False)
            kept.append(item)
        return kept
    except Exception as exc:
        logger.warning("Could not read bundled seed %s: %s", bundled_path, exc)
        return []


def clone_repo(target_dir: Path) -> None:
    logger.info("Cloning %s into %s ...", REPO_URL, target_dir)
    subprocess.run(
        ["git", "clone", "--depth", "1", REPO_URL, str(target_dir)],
        check=True,
    )


def build_library(output_path: Path, repo_dir: Optional[Path] = None, include_bundled: bool = True) -> int:
    seen_normalized: Set[str] = set()
    all_poems: List[dict] = []
    today_str = date.today().isoformat()

    if include_bundled:
        bundled_path = Path("app/src/main/assets/poetry.json")
        bundled_entries = merge_bundled_seed(bundled_path, seen_normalized)
        all_poems.extend(bundled_entries)
        logger.info("Included %d bundled MR DEVIL poems.", len(bundled_entries))

    def process_repo(root: Path) -> None:
        author_dirs = find_author_directories(root)
        if not author_dirs:
            logger.error("No matching public-domain author directories found in %s", root)
            sys.exit(1)

        for slug, author_name in ALLOWED_AUTHORS.items():
            author_dir = author_dirs.get(slug)
            if author_dir is None:
                logger.warning("Author folder '%s' not found; skipping.", slug)
                continue
            poems = extract_couplets_for_author(
                slug=slug,
                author_name=author_name,
                author_dir=author_dir,
                seen_normalized=seen_normalized,
                today_str=today_str,
            )
            logger.info("Kept %-20s : %d couplets", author_name, len(poems))
            all_poems.extend(poems)

    if repo_dir is not None:
        if not repo_dir.exists():
            clone_repo(repo_dir)
        process_repo(repo_dir)
    else:
        with tempfile.TemporaryDirectory(prefix="rekhta_") as tmp_dir:
            cloned = Path(tmp_dir) / "urdu_ghazals_rekhta"
            clone_repo(cloned)
            process_repo(cloned)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(
        json.dumps(all_poems, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    logger.info("Successfully wrote %d total poems to %s", len(all_poems), output_path)
    return len(all_poems)


def main() -> None:
    parser = argparse.ArgumentParser(description="Build public-domain Urdu poetry.json")
    parser.add_argument("--output", default="poetry.json", help="Output JSON path (default: poetry.json)")
    parser.add_argument("--repo-dir", default=None, help="Optional existing local clone directory")
    parser.add_argument("--no-bundled", action="store_true", help="Exclude app/src/main/assets/poetry.json")
    args = parser.parse_args()

    repo_path = Path(args.repo_dir) if args.repo_dir else None
    build_library(
        output_path=Path(args.output),
        repo_dir=repo_path,
        include_bundled=not args.no_bundled,
    )


if __name__ == "__main__":
    main()
