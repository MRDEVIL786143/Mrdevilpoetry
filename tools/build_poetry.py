#!/usr/bin/env python3
"""
Builds root poetry.json from public-domain classical Urdu poets in
https://github.com/amir9ume/urdu_ghazals_rekhta.

Usage:
    python3 tools/build_poetry.py [--output poetry.json] [--repo-dir /tmp/rekhta_repo]
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import io
import json
import logging
import os
import re
import subprocess
import sys
import tempfile
import zipfile
from datetime import date
from pathlib import Path
from typing import Dict, Iterable, List, Optional, Set, Tuple

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    stream=sys.stdout,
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

AUTHOR_ALIASES: Dict[str, str] = {
    "mirza-ghalib": "mirza-ghalib",
    "ghalib": "mirza-ghalib",
    "mirza-asadullah-khan-ghalib": "mirza-ghalib",
    "allama-iqbal": "allama-iqbal",
    "iqbal": "allama-iqbal",
    "muhammad-iqbal": "allama-iqbal",
    "allama-muhammad-iqbal": "allama-iqbal",
    "meer-taqi-meer": "meer-taqi-meer",
    "mir-taqi-mir": "meer-taqi-meer",
    "mir": "meer-taqi-meer",
    "meer": "meer-taqi-meer",
    "dagh-dehlvi": "dagh-dehlvi",
    "daagh-dehlvi": "dagh-dehlvi",
    "dagh": "dagh-dehlvi",
    "daagh": "dagh-dehlvi",
    "bahadur-shah-zafar": "bahadur-shah-zafar",
    "zafar": "bahadur-shah-zafar",
    "momin-khan-momin": "momin-khan-momin",
    "momin": "momin-khan-momin",
    "sheikh-ibrahim-zauq": "sheikh-ibrahim-zauq",
    "shaikh-ibrahim-zauq": "sheikh-ibrahim-zauq",
    "ibrahim-zauq": "sheikh-ibrahim-zauq",
    "zauq": "sheikh-ibrahim-zauq",
}

SUPPORTED_EXTENSIONS: Set[str] = {"", ".txt", ".json", ".csv"}
LANGUAGE_FOLDER_NAMES: Set[str] = {"ur", "en", "hi"}

URDU_DIACRITICS_RE = re.compile(r"[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
WHITESPACE_RE = re.compile(r"\s+")
PUNCT_RE = re.compile(r"[^\w\u0600-\u06FF\s]")

JSON_METADATA_KEYS: Set[str] = {
    "id",
    "title",
    "name",
    "author",
    "poet",
    "url",
    "link",
    "source",
    "slug",
    "category",
    "type",
    "date",
    "dateadded",
    "lang",
    "language",
    "isfavorite",
    "index",
}
JSON_PREFERRED_TEXT_KEYS: Tuple[str, ...] = (
    "urdu",
    "ur",
    "text",
    "poem",
    "ghazal",
    "nazm",
    "sher",
    "shers",
    "couplets",
    "verses",
    "lines",
    "content",
    "body",
    "roman",
    "en",
    "english",
    "transliteration",
)
CSV_PREFERRED_COLUMNS: Set[str] = {
    "urdu",
    "ur",
    "text",
    "poem",
    "ghazal",
    "nazm",
    "sher",
    "verse",
    "lines",
    "content",
    "body",
    "roman",
    "en",
    "english",
}


def normalize_folder_name(name: str) -> str:
    cleaned = name.strip().lower().replace("_", "-").replace(" ", "-")
    cleaned = re.sub(r"-+", "-", cleaned).strip("-")
    return cleaned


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


def build_folder_tree_lines(root: Path, max_depth: int = 3, max_lines: int = 80) -> List[str]:
    lines: List[str] = [f"{root.name}/"]
    truncated = False

    def walk_level(current: Path, depth: int) -> None:
        nonlocal truncated
        if depth > max_depth or truncated:
            return
        try:
            entries = sorted(
                (p for p in current.iterdir() if p.name != ".git"),
                key=lambda p: (not p.is_dir(), p.name.lower()),
            )
        except OSError:
            return

        for entry in entries:
            if len(lines) >= max_lines - 1:
                truncated = True
                return
            suffix = "/" if entry.is_dir() else ""
            lines.append(f"{'  ' * depth}{entry.name}{suffix}")
            if entry.is_dir() and depth < max_depth:
                walk_level(entry, depth + 1)

    walk_level(root, 1)
    if truncated:
        lines.append("... (tree truncated at 80 lines)")
    return lines[:max_lines]


def log_folder_tree(root: Path) -> List[str]:
    tree_lines = build_folder_tree_lines(root, max_depth=3, max_lines=80)
    logger.info("Repository folder tree (up to 3 levels deep, max 80 lines):")
    for line in tree_lines:
        logger.info("  %s", line)
    return tree_lines


def clean_text_lines(raw_text: str) -> List[str]:
    lines: List[str] = []
    for raw_line in raw_text.splitlines():
        stripped = raw_line.strip()
        if not stripped:
            continue
        if stripped.isdigit() or set(stripped) <= {"-", "_", "*", "=", ".", "~", "#"}:
            continue
        lines.append(stripped)
    return lines


def _extract_lines_from_json_value(value: object) -> List[str]:
    if isinstance(value, str):
        return clean_text_lines(value)
    if isinstance(value, list):
        collected: List[str] = []
        for item in value:
            collected.extend(_extract_lines_from_json_value(item))
        return collected
    if isinstance(value, dict):
        collected = []
        used_preferred = False
        lowered_map = {str(k).strip().lower(): v for k, v in value.items()}
        for key in JSON_PREFERRED_TEXT_KEYS:
            if key in lowered_map:
                used_preferred = True
                collected.extend(_extract_lines_from_json_value(lowered_map[key]))
        if used_preferred:
            return collected
        for k, v in value.items():
            if str(k).strip().lower() in JSON_METADATA_KEYS:
                continue
            if isinstance(v, (str, list, dict)):
                collected.extend(_extract_lines_from_json_value(v))
        return collected
    return []


def read_poem_units_from_file(path: Path) -> List[List[str]]:
    """
    Reads a poetry file (.txt, .json, .csv, or no extension) as UTF-8 (errors='ignore')
    and returns a list of poem line-lists. Returns [] on any parse/IO failure.
    """
    try:
        raw = path.read_text(encoding="utf-8", errors="ignore")
    except Exception as exc:
        logger.warning("Skipping unreadable file %s: %s", path, exc)
        return []

    if not raw.strip():
        return []

    ext = path.suffix.lower()

    if ext == ".json":
        try:
            data = json.loads(raw)
        except Exception as exc:
            logger.warning("Skipping malformed JSON file %s: %s", path, exc)
            return []

        if isinstance(data, list) and any(isinstance(item, dict) for item in data):
            units: List[List[str]] = []
            for item in data:
                lines = _extract_lines_from_json_value(item)
                if len(lines) >= 2:
                    units.append(lines)
            return units

        lines = _extract_lines_from_json_value(data)
        return [lines] if len(lines) >= 2 else []

    if ext == ".csv":
        try:
            reader = csv.reader(io.StringIO(raw))
            rows = list(reader)
        except Exception as exc:
            logger.warning("Skipping malformed CSV file %s: %s", path, exc)
            return []

        if not rows:
            return []

        header = [col.strip().lower() for col in rows[0]]
        preferred_indices = [idx for idx, col in enumerate(header) if col in CSV_PREFERRED_COLUMNS]
        units = []

        if preferred_indices:
            for row in rows[1:]:
                row_lines: List[str] = []
                for idx in preferred_indices:
                    if idx < len(row) and row[idx].strip():
                        row_lines.extend(clean_text_lines(row[idx]))
                if len(row_lines) >= 2:
                    units.append(row_lines)
            if units:
                return units

        for row in rows:
            row_lines = []
            for cell in row:
                stripped = cell.strip()
                if not stripped or stripped.isdigit() or stripped.startswith("http"):
                    continue
                row_lines.extend(clean_text_lines(stripped))
            if len(row_lines) >= 2:
                units.append(row_lines)
        return units

    lines = clean_text_lines(raw)
    return [lines] if len(lines) >= 2 else []


def is_supported_poetry_file(path: Path) -> bool:
    return path.is_file() and not path.name.startswith(".") and path.suffix.lower() in SUPPORTED_EXTENSIONS


def find_author_directories(repo_root: Path) -> Dict[str, List[Path]]:
    """
    Recursively walks repo_root at any depth via os.walk to find folders matching
    the 7 allowed public-domain poets or their short aliases.
    """
    found: Dict[str, List[Path]] = {}
    for dirpath, dirnames, _ in os.walk(repo_root):
        dirnames[:] = sorted(d for d in dirnames if not d.startswith("."))
        remaining_dirs: List[str] = []
        for dirname in dirnames:
            norm = normalize_folder_name(dirname)
            canonical = AUTHOR_ALIASES.get(norm)
            if canonical is not None:
                matched_path = Path(dirpath) / dirname
                found.setdefault(canonical, []).append(matched_path)
            else:
                remaining_dirs.append(dirname)
        dirnames[:] = remaining_dirs
    return found


def find_language_directories(author_dir: Path) -> Dict[str, List[Path]]:
    """
    Recursively finds subfolders named 'en', 'ur', 'hi' (case-insensitive) at any depth
    inside author_dir.
    """
    lang_dirs: Dict[str, List[Path]] = {"ur": [], "en": [], "hi": []}
    for dirpath, dirnames, _ in os.walk(author_dir):
        dirnames[:] = sorted(d for d in dirnames if not d.startswith("."))
        remaining_dirs: List[str] = []
        for dirname in dirnames:
            lowered = dirname.strip().lower()
            if lowered in LANGUAGE_FOLDER_NAMES:
                lang_dirs[lowered].append(Path(dirpath) / dirname)
            else:
                remaining_dirs.append(dirname)
        dirnames[:] = remaining_dirs
    return lang_dirs


def collect_files_in_dir(root_dir: Path) -> List[Path]:
    files: List[Path] = []
    for dirpath, dirnames, filenames in os.walk(root_dir):
        dirnames[:] = sorted(d for d in dirnames if not d.startswith("."))
        for fname in sorted(filenames):
            candidate = Path(dirpath) / fname
            if is_supported_poetry_file(candidate):
                files.append(candidate)
    return files


def index_en_files(en_roots: Iterable[Path]) -> Tuple[Dict[Path, Dict[Path, Path]], Dict[str, Path], Dict[str, Optional[Path]]]:
    by_root: Dict[Path, Dict[Path, Path]] = {}
    by_filename: Dict[str, Path] = {}
    by_stem: Dict[str, Optional[Path]] = {}

    for en_root in en_roots:
        rel_map: Dict[Path, Path] = {}
        for en_file in collect_files_in_dir(en_root):
            try:
                rel = en_file.relative_to(en_root)
                rel_map[rel] = en_file
                rel_stem = rel.with_suffix("")
                rel_map.setdefault(rel_stem, en_file)
            except ValueError:
                pass
            by_filename.setdefault(en_file.name.lower(), en_file)
            stem_key = en_file.stem.lower()
            if stem_key not in by_stem:
                by_stem[stem_key] = en_file
            else:
                by_stem[stem_key] = None  # ambiguous stem across folders
        by_root[en_root] = rel_map

    return by_root, by_filename, by_stem


def find_matching_en_file(
    ur_file: Path,
    ur_root: Path,
    en_roots: List[Path],
    en_by_root: Dict[Path, Dict[Path, Path]],
    en_by_filename: Dict[str, Path],
    en_by_stem: Dict[str, Optional[Path]],
) -> Optional[Path]:
    try:
        rel = ur_file.relative_to(ur_root)
    except ValueError:
        rel = Path(ur_file.name)
    rel_stem = rel.with_suffix("")

    # 1. Prefer sibling 'en' folder next to ur_root (case-insensitive parent check)
    sibling_en = [
        p for p in en_roots if p.parent == ur_root.parent
    ]
    ordered_roots = sibling_en + [p for p in en_roots if p.parent != ur_root.parent]

    for en_root in ordered_roots:
        rel_map = en_by_root.get(en_root, {})
        if rel in rel_map:
            return rel_map[rel]
        if rel_stem in rel_map:
            return rel_map[rel_stem]

    # 2. Fallback to exact filename or unique stem within this author's 'en' folders
    fname_match = en_by_filename.get(ur_file.name.lower())
    if fname_match is not None:
        return fname_match

    stem_match = en_by_stem.get(ur_file.stem.lower())
    if stem_match is not None:
        return stem_match

    # 3. Fallback for files prefixed with 'ur-' or 'ur_' matched against 'en-' / 'en_' or bare stem
    lower_name = ur_file.name.lower()
    lower_stem = ur_file.stem.lower()
    stripped_stem = re.sub(r"^ur[-_]+", "", lower_stem)
    stripped_name = re.sub(r"^ur[-_]+", "", lower_name)
    if stripped_stem != lower_stem:
        for candidate in (f"en-{stripped_name}", f"en_{stripped_name}", stripped_name):
            if candidate in en_by_filename:
                return en_by_filename[candidate]
        for candidate_stem in (f"en-{stripped_stem}", f"en_{stripped_stem}", stripped_stem):
            match = en_by_stem.get(candidate_stem)
            if match is not None:
                return match

    return None


def extract_couplets_for_author(
    slug: str,
    author_name: str,
    author_dirs: List[Path],
    seen_normalized: Set[str],
    today_str: str,
) -> Tuple[List[dict], Dict[str, int]]:
    entries: List[dict] = []
    file_counts = {"ur": 0, "en": 0, "hi": 0, "total": 0}

    for author_dir in author_dirs:
        lang_dirs = find_language_directories(author_dir)
        ur_roots = sorted(lang_dirs["ur"])
        en_roots = sorted(lang_dirs["en"])
        hi_roots = sorted(lang_dirs["hi"])

        # Fallback if the archive uses <lang>/<author> instead of <author>/<lang>
        if not ur_roots and not en_roots and not hi_roots:
            parent_lang = author_dir.parent.name.strip().lower()
            if parent_lang == "ur":
                ur_roots = [author_dir]
                sibling_en_author = author_dir.parent.parent / "en" / author_dir.name
                if sibling_en_author.is_dir():
                    en_roots = [sibling_en_author]
                sibling_hi_author = author_dir.parent.parent / "hi" / author_dir.name
                if sibling_hi_author.is_dir():
                    hi_roots = [sibling_hi_author]
            elif parent_lang in {"en", "hi"}:
                continue

        # Fallback 2: flat ur-*/en-* prefixed files directly inside author_dir
        flat_ur_files: List[Path] = []
        flat_en_by_key: Dict[str, Path] = {}
        if not ur_roots and not en_roots and not hi_roots:
            for candidate in collect_files_in_dir(author_dir):
                lname = candidate.name.lower()
                lstem = candidate.stem.lower()
                if re.match(r"^ur[-_]+", lname):
                    flat_ur_files.append(candidate)
                elif re.match(r"^en[-_]+", lname):
                    key = re.sub(r"^en[-_]+", "", lstem)
                    flat_en_by_key[key] = candidate
                elif re.match(r"^hi[-_]+", lname):
                    read_poem_units_from_file(candidate)
                    file_counts["hi"] += 1
                    file_counts["total"] += 1

        en_files_all: List[Path] = []
        for en_root in en_roots:
            en_files_all.extend(collect_files_in_dir(en_root))

        hi_files_all: List[Path] = []
        for hi_root in hi_roots:
            hi_files_all.extend(collect_files_in_dir(hi_root))

        # Touch/read hi files to ensure UTF-8 readability per spec while keeping Urdu output clean
        for hi_file in hi_files_all:
            read_poem_units_from_file(hi_file)

        en_by_root, en_by_filename, en_by_stem = index_en_files(en_roots)

        ur_files_count = 0
        matched_en_cache: Dict[Path, List[List[str]]] = {}

        ur_sources: List[Tuple[Optional[Path], List[Path]]] = [
            (ur_root, collect_files_in_dir(ur_root)) for ur_root in ur_roots
        ]
        if flat_ur_files:
            ur_sources.append((None, flat_ur_files))
            en_files_all.extend(flat_en_by_key.values())

        for ur_root, ur_files in ur_sources:
            ur_files_count += len(ur_files)

            for ur_file in ur_files:
                ur_units = read_poem_units_from_file(ur_file)
                if not ur_units:
                    continue

                if ur_root is not None:
                    en_file = find_matching_en_file(
                        ur_file=ur_file,
                        ur_root=ur_root,
                        en_roots=en_roots,
                        en_by_root=en_by_root,
                        en_by_filename=en_by_filename,
                        en_by_stem=en_by_stem,
                    )
                else:
                    flat_key = re.sub(r"^ur[-_]+", "", ur_file.stem.lower())
                    en_file = flat_en_by_key.get(flat_key)
                if en_file is not None:
                    if en_file not in matched_en_cache:
                        matched_en_cache[en_file] = read_poem_units_from_file(en_file)
                    en_units = matched_en_cache[en_file]
                else:
                    en_units = []

                for unit_idx, ur_lines in enumerate(ur_units):
                    en_lines = en_units[unit_idx] if len(en_units) == len(ur_units) else []
                    has_matching_roman = len(en_lines) == len(ur_lines) and len(en_lines) >= 2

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

        # Read any uncached en files so all en files are verified readable
        for en_file in en_files_all:
            if en_file not in matched_en_cache:
                read_poem_units_from_file(en_file)

        file_counts["ur"] += ur_files_count
        file_counts["en"] += len(en_files_all)
        file_counts["hi"] += len(hi_files_all)
        file_counts["total"] += ur_files_count + len(en_files_all) + len(hi_files_all)

    return entries, file_counts


def merge_bundled_seed(bundled_path: Path, seen_normalized: Set[str]) -> List[dict]:
    if not bundled_path.is_file():
        return []
    try:
        data = json.loads(bundled_path.read_text(encoding="utf-8", errors="ignore"))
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
            item.setdefault("isFavorite", False)
            item.setdefault("source", "classic")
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


def _find_zip_files(root: Path) -> List[Path]:
    zips: List[Path] = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if not d.startswith("."))
        for fname in sorted(filenames):
            if fname.lower().endswith(".zip") and not fname.startswith("."):
                zips.append(Path(dirpath) / fname)
    return zips


def _safe_extract_zip(zip_path: Path, dest_dir: Path) -> bool:
    dest_dir.mkdir(parents=True, exist_ok=True)
    dest_resolved = dest_dir.resolve()
    try:
        with zipfile.ZipFile(zip_path, "r") as zf:
            for member in zf.infolist():
                target_path = (dest_dir / member.filename).resolve()
                if os.path.commonpath([str(dest_resolved), str(target_path)]) != str(dest_resolved):
                    logger.warning("Skipping unsafe zip entry %s in %s", member.filename, zip_path)
                    continue
                zf.extract(member, dest_dir)
        return True
    except Exception as exc:
        logger.warning("Failed extracting zip %s: %s", zip_path, exc)
        return False


def extract_zip_archives(repo_root: Path, extract_base: Path) -> List[Path]:
    zip_files = _find_zip_files(repo_root)
    if not zip_files:
        return []

    lfs_pulled = False
    extracted_dirs: List[Path] = []

    for idx, zip_path in enumerate(zip_files):
        if not zipfile.is_zipfile(zip_path):
            try:
                head = zip_path.read_text(encoding="utf-8", errors="ignore")[:120]
            except OSError:
                head = ""
            if "git-lfs.github.com" in head and not lfs_pulled:
                logger.info("Detected Git LFS pointer at %s; running git lfs pull ...", zip_path)
                subprocess.run(["git", "-C", str(repo_root), "lfs", "pull"], check=False)
                lfs_pulled = True

        if not zipfile.is_zipfile(zip_path):
            logger.warning("Skipping invalid zip archive %s", zip_path)
            continue

        dest = extract_base / f"archive_{idx}_{zip_path.stem}"
        logger.info("Extracting archive %s -> %s ...", zip_path, dest)
        if _safe_extract_zip(zip_path, dest):
            extracted_dirs.append(dest)
            # Support one level of nested zip archives if present
            for nested_idx, nested_zip in enumerate(_find_zip_files(dest)):
                if zipfile.is_zipfile(nested_zip):
                    nested_dest = dest / f"nested_{nested_idx}_{nested_zip.stem}"
                    logger.info("Extracting nested archive %s -> %s ...", nested_zip, nested_dest)
                    if _safe_extract_zip(nested_zip, nested_dest):
                        extracted_dirs.append(nested_dest)

    return extracted_dirs


def build_library(
    output_path: Path,
    repo_dir: Optional[Path] = None,
    include_bundled: bool = True,
    bundled_path: Path = Path("app/src/main/assets/poetry.json"),
) -> int:
    seen_normalized: Set[str] = set()
    all_poems: List[dict] = []
    today_str = date.today().isoformat()

    if include_bundled:
        bundled_entries = merge_bundled_seed(bundled_path, seen_normalized)
        all_poems.extend(bundled_entries)
        logger.info("Included %d bundled MR DEVIL poems.", len(bundled_entries))

    def process_repo(root: Path) -> None:
        tree_lines = log_folder_tree(root)

        with tempfile.TemporaryDirectory(prefix="rekhta_zip_") as zip_tmp:
            extracted_dirs = extract_zip_archives(root, Path(zip_tmp))
            extracted_trees: List[str] = []
            for extracted_dir in extracted_dirs:
                extracted_trees.extend(log_folder_tree(extracted_dir))

            author_dirs: Dict[str, List[Path]] = {}
            seen_dir_paths: Set[Path] = set()
            for search_root in [root, *extracted_dirs]:
                for slug, dirs_list in find_author_directories(search_root).items():
                    for d in dirs_list:
                        resolved = d.resolve()
                        if resolved not in seen_dir_paths:
                            seen_dir_paths.add(resolved)
                            author_dirs.setdefault(slug, []).append(d)

            if not author_dirs:
                logger.error("No matching public-domain author directories found in %s", root)
                logger.error("Folder tree for debugging:\n%s", "\n".join(tree_lines))
                if extracted_trees:
                    logger.error("Extracted archive tree:\n%s", "\n".join(extracted_trees[:80]))
                sys.exit(1)

            total_classic_shers = 0
            for slug, author_name in ALLOWED_AUTHORS.items():
                matched_dirs = author_dirs.get(slug)
                if not matched_dirs:
                    logger.warning("Author '%s' not found; skipping.", slug)
                    continue

                poems, counts = extract_couplets_for_author(
                    slug=slug,
                    author_name=author_name,
                    author_dirs=matched_dirs,
                    seen_normalized=seen_normalized,
                    today_str=today_str,
                )
                total_classic_shers += len(poems)
                logger.info(
                    "Author %-20s | dirs=%d | files=%d (ur=%d, en=%d, hi=%d) | shers=%d",
                    author_name,
                    len(matched_dirs),
                    counts["total"],
                    counts["ur"],
                    counts["en"],
                    counts["hi"],
                    len(poems),
                )
                all_poems.extend(poems)

            if total_classic_shers == 0:
                logger.error(
                    "Found matching author folders (%s) in %s, but extracted 0 classical shers.",
                    ", ".join(sorted(author_dirs.keys())),
                    root,
                )
                logger.error("Folder tree for debugging:\n%s", "\n".join(tree_lines))
                if extracted_trees:
                    logger.error("Extracted archive tree:\n%s", "\n".join(extracted_trees[:80]))
                sys.exit(1)

            logger.info("Total classical shers extracted: %d", total_classic_shers)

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
