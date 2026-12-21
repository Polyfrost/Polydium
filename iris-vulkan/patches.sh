#!/usr/bin/env bash
set -euo pipefail
shopt -s inherit_errexit 2>/dev/null || true

cmd=${1:?usage: patches.sh apply|rebuild <project-dir>}
proj=$(cd "${2:?usage: patches.sh apply|rebuild <project-dir>}" && pwd)
here=$(cd "$(dirname "$0")" && pwd)
dirs=(src/main src/headers libs)
work=$proj/build/iris-work
marker=$proj/.iris-applied

version() {
    local b v
    b=$(basename "$1")
    v=${b#iris-vulkan-}
    if [[ $v == "$b" ]]; then v=26.2; fi
    echo "$v"
}
patches_of() { echo "$here/patches/$(version "$1")"; }
parent_of() {
    if [[ -f $1/iris-parent ]]; then (cd "$1/$(tr -d '[:space:]' < "$1/iris-parent")" && pwd); fi
}

hash_files() {
    find "$@" -type f -print0 2>/dev/null | LC_ALL=C sort -z | xargs -0 shasum 2>/dev/null | shasum | cut -c1-40
}
inputs_hash() {
    local parent
    parent=$(parent_of "$1")
    {
        if [[ -n $parent ]]; then inputs_hash "$parent"; else tr -d '[:space:]' < "$1/iris-commit"; echo; fi
        hash_files "$(patches_of "$1")"
        shasum "$here/sync.sh" "$here/patches.sh" | cut -c1-40
    } | shasum | cut -c1-40
}
tree_hash() { (cd "$proj" && hash_files "${dirs[@]}"); }

patch_into() {
    local pd fresh=0
    pd=$(patches_of "$1")
    [[ -d $pd ]] || return 0
    if [[ ! -d $2/.git ]]; then git -C "$2" init -q || exit 1; fresh=1; fi
    if [[ -f $pd/deleted.txt ]]; then
        (cd "$2" && tr '\n' '\0' < "$pd/deleted.txt" | xargs -0 rm -f --)
        find "$2" -type d -empty -not -path "$2/.git*" -delete
    fi
    if [[ -n "$(find "$pd" -name '*.patch' | head -1)" ]]; then
        (cd "$pd" && find . -name '*.patch' -print0 | LC_ALL=C sort -z | xargs -0 cat) | git -C "$2" apply --whitespace=nowarn || exit 1
    fi
    if (( fresh )); then rm -rf "$2/.git"; fi
}

base_tree() {
    local parent sha src out
    parent=$(parent_of "$1")
    if [[ -n $parent ]]; then
        result_tree "$parent" || exit 1
        return
    fi
    sha=$(tr -d '[:space:]' < "$1/iris-commit")
    src=$1/build/iris-src-$sha
    out=$1/build/iris-upstream-$sha-$(shasum "$here/sync.sh" | cut -c1-8)
    if [[ ! -d $out ]]; then
        if [[ ! -d $src ]]; then
            rm -rf "$src.tmp" && mkdir -p "$src.tmp"
            curl -fsSL "https://codeload.github.com/IrisShaders/Iris/tar.gz/$sha" | tar -xz -C "$src.tmp" --strip-components=1 || exit 1
            mv "$src.tmp" "$src" || exit 1
        fi
        rm -rf "$out.tmp" && mkdir -p "$out.tmp"
        bash "$here/sync.sh" "$src" "$out.tmp" >/dev/null || exit 1
        mv "$out.tmp" "$out" || exit 1
    fi
    echo "$out"
}

result_tree() {
    local h out base
    h=$(inputs_hash "$1")
    out=$1/build/iris-result-$h
    if [[ ! -d $out ]]; then
        base=$(base_tree "$1") || exit 1
        rm -rf "$1"/build/iris-result-* "$1/build/iris-result.tmp"
        mkdir -p "$1/build"
        cp -R "$base" "$1/build/iris-result.tmp" || exit 1
        patch_into "$1" "$1/build/iris-result.tmp" || exit 1
        mv "$1/build/iris-result.tmp" "$out" || exit 1
    fi
    echo "$out"
}

# Copy aside and rename, so an interrupted copy never leaves a directory that looks complete
copy_in() {
    rm -rf "$proj/$2.tmp"
    mkdir -p "$(dirname "$proj/$2")"
    cp -R "$1/$2" "$proj/$2.tmp" && mv "$proj/$2.tmp" "$proj/$2"
}

case $cmd in
apply)
    # A deleted generated directory is never an edit: put back whatever is missing
    present=(); for d in "${dirs[@]}"; do [[ -e $proj/$d ]] && present+=("$d"); done
    (( ${#present[@]} )) || rm -f "$marker"
    if [[ -f $marker && "$(sed -n 1p "$marker")" == "$(inputs_hash "$proj")" ]]; then
        (( ${#present[@]} == ${#dirs[@]} )) && exit 0
        result=$(result_tree "$proj") || exit 1
        for d in "${dirs[@]}"; do
            [[ -e $proj/$d ]] || copy_in "$result" "$d" || exit 1
        done
        exit 0
    fi
    if [[ -f $marker && "$(sed -n 2p "$marker")" != "$(tree_hash)" ]] || [[ ! -f $marker && -d $proj/src/main ]]; then
        echo "$proj has edits in ${dirs[*]} that are not in $(patches_of "$proj"). Run 'patches.sh rebuild $proj' to keep them, or delete those directories." >&2
        exit 1
    fi
    result=$(result_tree "$proj")
    for d in "${dirs[@]}"; do
        rm -rf "${proj:?}/$d"
        copy_in "$result" "$d" || exit 1
    done
    ;;
rebuild)
    base=$(base_tree "$proj")
    if [[ ! -d $work/.git || "$(git -C "$work" log -1 --format=%s)" != "base $base" ]]; then
        rm -rf "$work"
        mkdir -p "$(dirname "$work")"
        cp -R "$base" "$work"
        git -C "$work" init -q
        git -C "$work" add -A
        git -C "$work" -c user.name=iris -c user.email=iris@localhost -c commit.gpgsign=false commit -qm "base $base"
    fi
    git -C "$work" reset -q --hard
    git -C "$work" clean -qfdx
    for d in "${dirs[@]}"; do
        rm -rf "${work:?}/$d"
        cp -R "$proj/$d" "$work/$d"
    done
    git -C "$work" add -A
    pd=$(patches_of "$proj")
    rm -rf "$pd" && mkdir -p "$pd"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=D > "$pd/deleted.txt"
    [[ -s $pd/deleted.txt ]] || rm "$pd/deleted.txt"
    git -C "$work" diff --cached --name-only --no-renames --diff-filter=d -z | while IFS= read -r -d '' f; do
        mkdir -p "$(dirname "$pd/$f")"
        git -C "$work" diff --cached --binary --no-renames -- "$f" > "$pd/$f.patch"
        if ! grep -q '^GIT binary patch' "$pd/$f.patch"; then
            sed -i.bak -E '/^index [0-9a-f]+\.\.[0-9a-f]+/d' "$pd/$f.patch" && rm "$pd/$f.patch.bak"
        fi
    done
    git -C "$work" reset -q --hard
    echo "wrote $(find "$pd" -name '*.patch' | wc -l | tr -d ' ') patches in $pd"
    ;;
*)
    echo "unknown command: $cmd" >&2
    exit 1
    ;;
esac

printf '%s\n%s\n' "$(inputs_hash "$proj")" "$(tree_hash)" > "$marker"
