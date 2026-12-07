#!/usr/bin/env bash
# Regenerates src/main, src/headers and libs from an Iris tree, relocated so it can load next to stock Iris.
# src/forward is hand-written and left alone. The optional second argument is the subproject to write (default: this one).
set -euo pipefail

iris=$(cd "${1:?usage: sync.sh <iris-tree> [subproject-dir]}" && pwd)
here=$(cd "${2:-$(dirname "$0")}" && pwd)

rm -rf "$here/src/main" "$here/src/headers" "$here/libs"

python3 - "$iris" "$here" <<'PY'
import json, os, re, shutil, sys

iris, here = sys.argv[1], sys.argv[2]
MOD_ID = "polydium-iris-vulkan"
NS = "polydium_iris"
PKG = "org.polyfrost.polydium.iris"
SHADOW = PKG + ".shadow"
GATE = "org.polyfrost.polydium.irisvk"

# The API package stays net.irisshaders.iris.api: stock Iris ships it, so mods that use it get our impl through
# the forwarding mixins, and their IrisItemLightProvider items still match our instanceof checks.
PACKAGE = re.compile(r"(?<![\w.$/])(?:net([./])irisshaders\1iris(?!\1api\1)|kroppeb(?=([./]))|de([./])odysseus(?=\3))")


def relocate_package(m):
    text = m.group(0)
    sep = m.group(1) or m.group(2) or m.group(3)
    if text.startswith("net"):
        return PKG.replace(".", sep)
    return (SHADOW + "." + text.replace(sep, ".")).replace(".", sep)


RESOURCE_RULES = [
    (re.compile(r"(?<![\w])assets/iris/"), f"assets/{NS}/"),
    (re.compile(r'"/(centerDepth\.[fv]sh|colorSpace\.[cv]sh)"'), rf'"/{NS}/\1"'),
    (re.compile(r'fromNamespaceAndPath\("iris",'), f'fromNamespaceAndPath("{NS}",'),
    (re.compile(r'getNamespace\(\)\.equals\("iris"\)'), f'getNamespace().equals("{NS}")'),
    (re.compile(r'"iris:'), f'"{NS}:'),
    (re.compile(r'getModContainer\("iris"\)'), f'getModContainer("{MOD_ID}")'),
    (re.compile(r'"iris\.keybind\.'), f'"{NS}.keybind.'),
    (re.compile(r'"key\.category\.iris\.keybinds"'), f'"key.category.{NS}.keybinds"'),
    (re.compile(r'"(iris(?:-fabric)?)\.refmap\.json"'), r'"polydium-\1.refmap.json"'),
]


def relocate_text(text):
    text = PACKAGE.sub(relocate_package, text)
    for pattern, repl in RESOURCE_RULES:
        text = pattern.sub(repl, text)
    return text


def relocate_path(rel):
    head, _, name = rel.rpartition("/")
    rel = PACKAGE.sub(relocate_package, rel) if head != "META-INF/services" else head + "/" + PACKAGE.sub(relocate_package, name)
    rel = re.sub(r"^assets/iris/", f"assets/{NS}/", rel)
    rel = re.sub(r"^(centerDepth\.[fv]sh|colorSpace\.[cv]sh)$", rf"{NS}/\1", rel)
    rel = re.sub(r"^mixins\.iris\.json$", "polydium-iris.json", rel)
    rel = re.sub(r"^mixins\.iris\.(.+\.json)$", r"polydium-iris.\1", rel)
    rel = re.sub(r"^iris\.accesswidener$", "polydium-iris.accesswidener", rel)
    return rel


TEXT = (".java", ".json", ".accesswidener")
SKIP = {"META-INF/MANIFEST.MF", "fabric.mod.json", "mixins.iris.devenvironment.json"}
# Trees whose renderer dropped the particle mixins still ship this config; only the 1.21.11 one lists it.
with open(os.path.join(iris, "common/src/main/resources/fabric.mod.json"), encoding="utf-8") as f:
    if "mixins.iris.fantastic.json" not in json.load(f)["mixins"]:
        SKIP.add("mixins.iris.fantastic.json")


def copy_tree(src, dest, relocate):
    src = os.path.join(iris, src)
    for root, dirs, files in os.walk(src):
        dirs.sort()
        for name in sorted(files):
            path = os.path.join(root, name)
            rel = os.path.relpath(path, src).replace(os.sep, "/")
            if relocate and rel in SKIP:
                continue
            out = os.path.join(here, dest, relocate_path(rel) if relocate else rel)
            os.makedirs(os.path.dirname(out), exist_ok=True)
            if relocate and (name.endswith(TEXT) or rel.startswith("META-INF/services/")):
                with open(path, encoding="utf-8") as f:
                    text = relocate_text(f.read())
                with open(out, "w", encoding="utf-8") as f:
                    f.write(text)
            else:
                shutil.copyfile(path, out)


for src in ("common/src/main/java", "common/src/vendored/java", "fabric/src/main/java"):
    copy_tree(src, "src/main/java", True)
for src in ("common/src/main/resources", "fabric/src/main/resources"):
    copy_tree(src, "src/main/resources", True)
for src in ("common/src/api/java", "common/src/headers/java"):
    copy_tree(src, "src/headers/java", False)

res = os.path.join(here, "src/main/resources")


def write_json(path, data):
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


mixin_configs = []
for name in sorted(os.listdir(res)):
    if not (name.startswith("polydium-iris.") and name.endswith(".json")):
        continue
    path = os.path.join(res, name)
    with open(path, encoding="utf-8") as f:
        config = json.load(f)
    config["plugin"] = GATE + (".DhGatePlugin" if "DHMixinConfigPlugin" in config.get("plugin", "") else ".GatePlugin")
    write_json(path, config)
    mixin_configs.append(name)

with open(os.path.join(iris, "common/src/main/resources/fabric.mod.json"), encoding="utf-8") as f:
    meta = json.loads(relocate_text(f.read()))
meta["id"] = MOD_ID
meta["name"] = "Polydium Iris Vulkan"
meta["description"] = "Iris's Vulkan shader renderer, relocated for Polydium. Active only on Vulkan with Iris installed."
meta["entrypoints"] = {
    "modmenu": [GATE + ".ModMenuEntry"],
    "sodium:config_api_user": [GATE + ".SodiumConfigEntry"],
}
meta["mixins"] = [relocate_path(m) for m in meta["mixins"]] + ["polydium-iris.forward.json"]
meta["accessWidener"] = relocate_path(meta["accessWidener"])
# Iris and Sodium stay optional: the nested jar must not stop the game from starting without them.
meta["depends"] = {"fabricloader": meta["depends"]["fabricloader"]}
meta.pop("breaks", None)
# sodium:options would turn Sodium features off even when Iris is absent; stock Iris sets them itself.
meta["custom"].pop("mc-publish", None)
meta["custom"].pop("sodium:options", None)
missing = [m for m in meta["mixins"][:-1] if m not in mixin_configs]
if missing:
    sys.exit(f"fabric.mod.json lists missing mixin configs: {missing}")
write_json(os.path.join(res, "fabric.mod.json"), meta)

build_config = os.path.join(here, "src/main/java", PKG.replace(".", "/"), "BuildConfig.java")
with open(build_config, "w", encoding="utf-8") as f:
    f.write(f"""package {PKG};

public final class BuildConfig {{
\tpublic static final boolean IS_SHARED_BETA = false;
\tpublic static final boolean ACTIVATE_RENDERDOC = false;
\tpublic static final String BETA_TAG = "";
\tpublic static final int BETA_VERSION = 0;

\tprivate BuildConfig() {{
\t}}
}}
""")

shutil.copyfile(os.path.join(iris, "LICENSE"), os.path.join(res, NS, "LICENSE"))
os.makedirs(os.path.join(here, "libs"), exist_ok=True)
shutil.copyfile(os.path.join(iris, "DHApi.jar"), os.path.join(here, "libs/DHApi.jar"))
PY

echo "synced $(find "$here/src/main" -type f | wc -l | tr -d ' ') files from $iris"
