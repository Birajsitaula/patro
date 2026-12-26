"""Refresh offline station metadata from Hamro Patro and Niguro public directories.
Run from repository root with python3 tools/import_radio.py. No audio requests.
"""
import json
import re

from pathlib import Path
from urllib.parse import urlsplit
from urllib.request import urlopen

BASE = "https://www.hamropatro.com"
TARGET = Path("app/src/main/assets/nepal_radio.tsv")


def normalized(value):
    return re.sub("[^a-z0-9]", "", value.lower())


def compact(value):
    return " ".join(value.split())


def extract(html, directory):
    data = json.loads(re.search(r'<script id="hp-bootstrap"[^>]*>(.*?)</script>', html, re.S)[1])
    provinces = data["data"]["categories"]
    if len(provinces) != 7:
        raise ValueError("Check province order")
    alternates = json.loads(re.search(r'id="radio-data">(.*?)</script>', directory, re.S)[1])
    stations = [(i, row) for i, province in enumerate(provinces, 1) for row in province["radios"]]
    lines = []
    for province, row in stations:
        name = compact(row["name"])
        freq = re.search(r"[0-9]+(?:[.][0-9]+)?", row.get("frequency", ""))
        matches = [x for x in alternates if freq and not x.get("disabled")
                   and normalized(x["name"]) == normalized(name)
                   and str(x["frequency"]) == f"{float(freq[0]):g}"]
        urls = [x["streamUrl"] for x in matches] if len(matches) == 1 else []
        urls += [row.get("nepalStreamUrl"), row["streamUrl"]]
        urls = list(dict.fromkeys(u.strip() for u in urls if u))
        secure = [u for u in urls if u.startswith("https://")]
        urls = secure or [row["streamUrl"]]
        place = re.split(r"\||@|https?:|www\.|\+977|mobile|phone|contact|email|tel:|\d{5}", row.get("address", ""), flags=re.I)[0]
        if "@" in row.get("address", "") and "," not in place:
            place = ""
        place = re.sub(r"[,\s]+Nepal$", "", compact(place).strip(" ,:-"), flags=re.I)
        if len(place) > 58:
            place = place[-58:].partition(" ")[2]
        lines.append("\t".join([row["id"], str(province), name, compact(row.get("frequency", "")), place, *urls]))
    return "\n".join(lines) + "\n"


def write(html, directory):
    text = extract(html, directory)
    extra = TARGET.with_name("radio_extra.tsv").read_text()
    hosts = set()
    for line in (text + extra).splitlines():
        for value in line.split("\t"):
            if value.startswith("http://"):
                host = urlsplit(value).hostname
                if not re.fullmatch("[a-zA-Z0-9.-]+", host):
                    raise ValueError(host)
                hosts.add(host)
    domains = "\n".join(f"        <domain includeSubdomains=\"false\">{host}</domain>" for host in sorted(hosts))
    xml = f"""<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
{domains}
    </domain-config>
</network-security-config>
"""
    TARGET.write_text(text, encoding="utf-8")
    (TARGET.parents[1] / "res/xml/radio_network.xml").write_text(xml)


if __name__ == "__main__":
    with urlopen(BASE + "/en/radio", timeout=30) as directory, urlopen("https://www.niguro.com/radio", timeout=30) as other:
        write(directory.read().decode(), other.read().decode())
