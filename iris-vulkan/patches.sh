#!/usr/bin/env bash
set -euo pipefail

cmd=${1:?usage: patches.sh apply|rebuild <project-dir>}
proj=$(cd "${2:?usage: patches.sh apply|rebuild <project-dir>}" && pwd)
here=$(cd "$(dirname "$0")" && pwd)
sha=$(tr -d '[:space:]' < "$proj/iris-commit")
work=$proj/build/iris-work
marker=$proj/build/iris-applied
dirs=(src/main src/headers libs)

hash_files() {
    find "$@" -type f -print0 2>/dev/null | LC_ALL=C sort -z | xargs -0 shasum 2>/dev/null | shasum | cut -c1-40
}
inputs_hash() { (cd "$proj" && echo "$sha" && hash_files patches && shasum "$here/sync.sh" "$here/patches.sh" | cut -c1-40) | shasum | cut -c1-40; }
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
        echo "$proj has edits in ${dirs[*]} that are not in patches/. Run 'patches.sh rebuild $proj' to keep them, or delete those directories." >&2
        exit 1
    fi
    pristine
    if [[ -f $proj/patches/deleted.txt ]]; then
        (cd "$work" && tr '\n' '\0' < "$proj/patches/deleted.txt" | xargs -0 rm -f --)
        find "$work" -type d -empty -not -path "$work/.git*" -delete
    fi
    if [[ -n "$(find "$proj/patches" -name '*.patch' 2>/dev/null | head -1)" ]]; then
        (cd "$proj/patches" && find . -name '*.patch' -print0 | LC_ALL=C sort -z | xargs -0 cat) | git -C "$work" apply --whitespace=nowarn
    fi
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
    rm -rf "$proj/patches"
    mkdir -p "$proj/patches"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=D > "$proj/patches/deleted.txt"
    [[ -s $proj/patches/deleted.txt ]] || rm "$proj/patches/deleted.txt"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=d -z | while IFS= read -r -d '' f; do
        mkdir -p "$(dirname "$proj/patches/$f")"
        git -C "$work" diff --cached --binary --no-renames -- "$f" > "$proj/patches/$f.patch"
    done
    git -C "$work" reset -q --hard
    echo "wrote $(find "$proj/patches" -name '*.patch' 2>/dev/null | wc -l | tr -d ' ') patches"
    ;;
*)
    echo "unknown command: $cmd" >&2
    exit 1
    ;;
esac

mkdir -p "$(dirname "$marker")"
printf '%s\n%s\n' "$(inputs_hash)" "$(tree_hash)" > "$marker"
