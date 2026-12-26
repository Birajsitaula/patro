"""Refresh offline station metadata from Hamro Patro's public directory and sitemap.
Run from repository root with python3 tools/import_radio.py. No audio requests.
"""
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path
from urllib.parse import unquote
from urllib.request import urlopen

BASE = "https://www.hamropatro.com"
TARGET = Path("app/src/main/assets/nepal_radio.tsv")


def normalized(value):
    return re.sub("[^a-z0-9]", "", unquote(value).lower())


def compact(value):
    return " ".join(value.split())


def extract(html, sitemap):
    data = json.loads(re.search(r'<script id="hp-bootstrap"[^>]*>(.*?)</script>', html, re.S)[1])
    provinces = data["data"]["categories"]
    pages = [e.text.split("/radio/", 1)[1] for e in ET.fromstring(sitemap).iterfind(".//{*}loc")
             if e.text.startswith(BASE + "/radio/")]
    stations = [(i, row) for i, province in enumerate(provinces, 1) for row in province["radios"]]
    if len(provinces) != 7 or len(pages) != len(stations) or len(set(pages)) != len(pages):
        raise ValueError("Directory changed. Check province order and station pages.")
    lines = []
    for (province, row), page in zip(stations, pages):
        name = compact(row["name"])
        if not normalized(page).startswith(normalized(name)) or not re.fullmatch(r"[A-Za-z0-9._%()-]+", page):
            raise ValueError(f"Check station match: {name} / {page}")
        place = re.split(r"\||@|https?:|www\.|\+977|mobile|phone|contact|email|tel:|\d{5}", row.get("address", ""), flags=re.I)[0]
        if "@" in row.get("address", "") and "," not in place:
            place = ""
        place = re.sub(r"[,\s]+Nepal$", "", compact(place).strip(" ,:-"), flags=re.I)
        if len(place) > 58:
            place = place[-58:].partition(" ")[2]
        lines.append("\t".join([row["id"], str(province), name, compact(row.get("frequency", "")), place, page]))
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    with urlopen(BASE + "/en/radio", timeout=30) as directory, urlopen(BASE + "/sitemap.xml", timeout=30) as sitemap:
        TARGET.write_text(extract(directory.read().decode(), sitemap.read()), encoding="utf-8")
