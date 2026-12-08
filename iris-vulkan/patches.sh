#!/usr/bin/env bash
set -euo pipefail

cmd=${1:?usage: patches.sh apply|rebuild <project-dir>}
proj=$(cd "${2:?usage: patches.sh apply|rebuild <project-dir>}" && pwd)
here=$(cd "$(dirname "$0")" && pwd)
base=$(basename "$proj")
ver=${base#iris-vulkan-}
[[ $ver == "$base" ]] && ver=26.2
patchroot=$here/patches
sha=$(tr -d '[:space:]' < "$proj/iris-commit")
work=$proj/build/iris-work
marker=$proj/build/iris-applied
dirs=(src/main src/headers libs)

hash_files() {
    find "$@" -type f -print0 2>/dev/null | LC_ALL=C sort -z | xargs -0 shasum 2>/dev/null | shasum | cut -c1-40
}
groups() {
    local g
    for g in "$patchroot"/*/; do
        if [[ -d $g && "+$(basename "$g")+" == *"+$ver+"* ]]; then echo "${g%/}"; fi
    done
}
inputs_hash() { (echo "$sha" && groups | while read -r g; do echo "$g" && hash_files "$g"; done && shasum "$here/sync.sh" "$here/patches.sh" | cut -c1-40) | shasum | cut -c1-40; }
tree_hash() { (cd "$proj" && hash_files "${dirs[@]}"); }

pristine() {
    if [[ ! -d $work/.git || "$(git -C "$work" log -1 --format=%s)" != "iris $sha" ]]; then
        rm -rf "$work"
        local src=$proj/build/iris-$sha
        if [[ ! -d $src ]]; then
            rm -rf "$src.tmp" && mkdir -p "$src.tmp"
            curl -fsSL "https://codeload.github.com/IrisShaders/Iris/tar.gz/$sha" | tar -xz -C "$src.tmp" --strip-components=1
            mv "$src.tmp" "$src"
        fi
        mkdir -p "$work"
        bash "$here/sync.sh" "$src" "$work" >/dev/null
        git -C "$work" init -q
        git -C "$work" add -A
        git -C "$work" -c user.name=iris -c user.email=iris@localhost -c commit.gpgsign=false commit -qm "iris $sha"
    fi
    git -C "$work" reset -q --hard
    git -C "$work" clean -qfdx
}

case $cmd in
apply)
    [[ -f $marker && "$(sed -n 1p "$marker")" == "$(inputs_hash)" ]] && exit 0
    if [[ -f $marker && "$(sed -n 2p "$marker")" != "$(tree_hash)" ]] || [[ ! -f $marker && -d $proj/src/main ]]; then
        echo "$proj has edits in ${dirs[*]} that are not in $patchroot. Run 'patches.sh rebuild $proj' to keep them, or delete those directories." >&2
        exit 1
    fi
    pristine
    groups | while read -r g; do
        if [[ -f $g/deleted.txt ]]; then (cd "$work" && tr '\n' '\0' < "$g/deleted.txt" | xargs -0 rm -f --); fi
        if [[ -n "$(find "$g" -name '*.patch' | head -1)" ]]; then
            (cd "$g" && find . -name '*.patch' -print0 | LC_ALL=C sort -z | xargs -0 cat) | git -C "$work" apply --whitespace=nowarn
        fi
    done
    find "$work" -type d -empty -not -path "$work/.git*" -delete
    for d in "${dirs[@]}"; do
        rm -rf "${proj:?}/$d"
        mkdir -p "$(dirname "$proj/$d")"
        cp -R "$work/$d" "$proj/$d"
    done
    ;;
rebuild)
    pristine
    for d in "${dirs[@]}"; do
        rm -rf "${work:?}/$d"
        cp -R "$proj/$d" "$work/$d"
    done
    git -C "$work" add -A
    fresh=$proj/build/iris-patches
    rm -rf "$fresh" && mkdir -p "$fresh"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=D > "$fresh/deleted.txt"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=d -z | while IFS= read -r -d '' f; do
        mkdir -p "$(dirname "$fresh/$f")"
        git -C "$work" diff --cached --binary --no-renames -- "$f" > "$fresh/$f.patch"
    done
    git -C "$work" reset -q --hard
    python3 - "$patchroot" "$ver" "$fresh" <<'PY'
import collections, os, re, shutil, sys

root, ver, fresh = sys.argv[1:]
ORDER = ["26.2", "26.1", "1.21.11"]
patches = collections.defaultdict(dict)
deleted = collections.defaultdict(set)


def load(d, versions):
    for r, _, files in os.walk(d):
        for name in files:
            path = os.path.join(r, name)
            rel = os.path.relpath(path, d)
            data = open(path, "rb").read()
            if rel == "deleted.txt":
                for v in versions:
                    deleted[v].update(l for l in data.decode().splitlines() if l)
            elif name.endswith(".patch"):
                if b"GIT binary patch" in data:
                    header, hunks = data, []
                else:
                    data = re.sub(rb"(?m)^index [0-9a-f]+\.\.[0-9a-f]+.*\n", b"", data)
                    header, *hunks = re.split(rb"(?m)^(?=@@ )", data)
                for v in versions:
                    entry = patches[v].setdefault(rel, [header, []])
                    entry[1].extend(hunks)


if os.path.isdir(root):
    for group in os.listdir(root):
        versions = [v for v in group.split("+") if v != ver]
        if versions and os.path.isdir(os.path.join(root, group)):
            load(os.path.join(root, group), versions)
load(fresh, [ver])
shutil.rmtree(root, ignore_errors=True)


def version_key(v):
    return ORDER.index(v) if v in ORDER else len(ORDER), v


def group_dir(versions):
    return os.path.join(root, "+".join(sorted(versions, key=version_key)))


def body(hunk):
    return re.sub(rb"^@@ [^@]*@@", b"@@", hunk)


def old_start(hunk):
    return int(re.match(rb"@@ -(\d+)", hunk).group(1))


shared = collections.defaultdict(list)
for v, files in patches.items():
    for rel, (header, hunks) in files.items():
        if not hunks:
            shared[(rel, header, None, 0)].append(v)
        seen = collections.Counter()
        for hunk in hunks:
            seen[body(hunk)] += 1
            shared[(rel, None, body(hunk), seen[body(hunk)])].append(v)

out_files = collections.defaultdict(list)
for (rel, binary, hunk_body, n), versions in shared.items():
    rep = min(versions, key=version_key)
    if binary is not None:
        out_files[(group_dir(versions), rel, rep)].append((0, binary))
        continue
    matches = [h for h in patches[rep][rel][1] if body(h) == hunk_body]
    hunk = matches[n - 1]
    out_files[(group_dir(versions), rel, rep)].append((old_start(hunk), hunk))
for (d, rel, rep), hunks in out_files.items():
    header, own = patches[rep][rel]
    out = os.path.join(d, rel)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    data = header + b"".join(h for _, h in sorted(hunks, key=lambda x: x[0])) if own else hunks[0][1]
    open(out, "wb").write(data)

lists = collections.defaultdict(list)
by_path = collections.defaultdict(list)
for v, paths in deleted.items():
    for p in paths:
        by_path[p].append(v)
for p, versions in by_path.items():
    lists[group_dir(versions)].append(p)
for d, paths in lists.items():
    os.makedirs(d, exist_ok=True)
    open(os.path.join(d, "deleted.txt"), "w").write("".join(p + "\n" for p in sorted(paths)))
PY
    echo "wrote $(find "$patchroot" -name '*.patch' | wc -l | tr -d ' ') patches in $patchroot"
    ;;
*)
    echo "unknown command: $cmd" >&2
    exit 1
    ;;
esac

mkdir -p "$(dirname "$marker")"
printf '%s\n%s\n' "$(inputs_hash)" "$(tree_hash)" > "$marker"
