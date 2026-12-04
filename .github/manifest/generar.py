#!/usr/bin/env python3
"""Genera manifest.json con la última versión publicada de cada mod (una rama por mod)."""
import json, re, subprocess, base64, datetime, sys
REPO = "WhoIsBlanczs/dedsafio-project"
def api(path):
    return json.loads(subprocess.check_output(["gh", "api", "--paginate", "--slurp", path]) )
rels = [r for page in api(f"repos/{REPO}/releases?per_page=100") for r in page]
ultimo = {}
for r in rels:
    m = re.match(r"(.*)-(\d+)$", r["tag_name"])
    if not m or not r["assets"]:
        continue
    rama, n = m.group(1), int(m.group(2))
    if rama not in ultimo or n > ultimo[rama][0]:
        ultimo[rama] = (n, r)
NOMBRES = {"nexo-26.3": "Nexo"}  # ramas cuyo fabric.mod.json no tiene un nombre útil
mods = []
for rama, (n, r) in sorted(ultimo.items()):
    try:
        c = json.loads(subprocess.check_output(["gh", "api", f"repos/{REPO}/contents/src/main/resources/fabric.mod.json?ref={rama}"]))
        fmj = json.loads(base64.b64decode(c["content"]))
    except Exception:
        fmj = {}
    a = r["assets"][0]
    dep = fmj.get("depends", {})
    mods.append({
        "id": fmj.get("id", rama),
        "nombre": NOMBRES.get(rama, fmj.get("name", rama)),
        "descripcion": fmj.get("description", ""),
        "rama": rama,
        "version": f'{fmj.get("version", "1.0.0").replace("${version}", "1.0.0")}+build.{n}',
        "build": n,
        "minecraft": dep.get("minecraft", "~26.3"),
        "loader": "fabric",
        "depende": {k: v for k, v in dep.items() if k not in ("minecraft", "java", "fabricloader")},
        "archivo": a["name"],
        "tamano": a["size"],
        "sha256": (a.get("digest") or "").removeprefix("sha256:"),
        "descarga": a["browser_download_url"],
        "publicado": r["created_at"],
    })
out = {
    "repositorio": REPO,
    "minecraft": "26.3",
    "loader": "fabric",
    "actualizado": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
    "mods": mods,
}
json.dump(out, open(sys.argv[1] if len(sys.argv) > 1 else "manifest.json", "w"), indent=2, ensure_ascii=False)
print(len(mods), "mods")
