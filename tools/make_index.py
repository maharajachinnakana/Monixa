# Builds packs/index.json (ids, versions, sha256) from packs/*.json. Run after editing any pack.
import hashlib, json, os, glob
d = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "packs")
items = []
for f in sorted(glob.glob(os.path.join(d, "*.json"))):
    n = os.path.basename(f)
    if n == "index.json": continue
    raw = open(f, "rb").read()
    j = json.loads(raw)
    items.append({"id": j["id"], "file": n, "version": j["version"], "sha256": hashlib.sha256(raw).hexdigest()})
json.dump({"packs": items}, open(os.path.join(d, "index.json"), "w"), indent=1)
print(items)
