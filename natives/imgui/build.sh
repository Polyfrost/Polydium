#!/usr/bin/env bash
# Builds the ImGui JNI library of a relocated imgui-java package for a platform its mod ships no native for.
# Usage: build.sh <moulberry90> <windows-arm64|macos-arm64> <empty work dir> <output dir>
# macos-arm64 is only for comparing against the library the mod ships itself.
set -euo pipefail

binding=$1 target=$2
here=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$3" "$4"
work=$(cd "$3" && pwd) out=$(cd "$4" && pwd)
export LC_ALL=C
unset JDK_JAVA_OPTIONS JAVA_TOOL_OPTIONS

case $binding in
    moulberry90) commit=c80552861d5de1c929dbe3210cba8b72792e4471 ;; # imgui-java v1.90.0
    *) echo "Unknown binding $binding" >&2; exit 1 ;;
esac

if [ -n "$(ls -A "$work")" ]; then
    echo "$work is not empty" >&2
    exit 1
fi

fetch() {
    curl -fsSL --retry 3 -o "$2" "$1"
    echo "$3  $2" | shasum -a 256 -c - >&2
}

cd "$work"
mkdir -p libs
maven=https://repo1.maven.org/maven2/com
fetch $maven/badlogicgames/gdx/gdx-jnigen/2.5.2/gdx-jnigen-2.5.2.jar libs/jnigen.jar 1cc95851399693904f2da171102c5a5796616143c8351c9fe3fabc33fc7d2d22
fetch $maven/badlogicgames/gdx/gdx-jnigen-loader/2.5.2/gdx-jnigen-loader-2.5.2.jar libs/jnigen-loader.jar df81f23cfd6785c52d35e108eeaa3930f559d4d2770a6102e75ca7bfa6f9f27a
fetch $maven/github/javaparser/javaparser-core/3.14.14/javaparser-core-3.14.14.jar libs/javaparser.jar 6781985e2b17142bd07e1a7be59b793485cb026b37667377d16610ae98148b6e

case $target in
    windows-arm64)
        mingw=20261202
        case $(uname -s) in
            Darwin) host=macos-universal sha=cbf33e0d169989c45f250c01e22f6db85471def1c53474a9b408419de2f2e4fa ;;
            Linux) host=ubuntu-22.04-x86_64 sha=a6e2251b0e80035795726afe6b8f5be7c095826ff28434188ce18c4b82f0802b ;;
        esac
        fetch https://github.com/mstorsjo/llvm-mingw/releases/download/$mingw/llvm-mingw-$mingw-ucrt-$host.tar.xz mingw.tar.xz $sha
        tar xf mingw.tar.xz
        export PATH="$work/llvm-mingw-$mingw-ucrt-$host/bin:$PATH"
        prefix=aarch64-w64-mingw32-
        flags="-O2 -fmessage-length=0"
        jni_os=win32
        freetype_host=--host=aarch64-w64-mingw32
        library=imgui-$binding-java64.dll
        link="-Wl,--no-insert-timestamp -shared -static"
        ;;
    macos-arm64)
        prefix=
        flags="-O2 -fmessage-length=0 -fPIC -arch arm64 -mmacosx-version-min=11.0 -std=c++14"
        jni_os=mac
        freetype_host=
        library=libimgui-$binding-java64.dylib
        link="-shared -arch arm64 -mmacosx-version-min=11.0"
        ;;
    *) echo "Unknown target $target" >&2; exit 1 ;;
esac

git init -q src
cd src
git fetch -q --depth 1 https://github.com/SpaiR/imgui-java "$commit"
git checkout -q FETCH_HEAD
git submodule update -q --init --depth 1 include/{imgui,imnodes,imgui-node-editor,imguizmo,implot,imgui_club,imgui-knobs}

# The mods relocate the binding from imgui to imgui.<binding>, which changes the JNI symbols and class lookups.
java_src=$work/java/imgui/$binding
mkdir -p "$java_src"
cp -R imgui-binding/src/generated/java/imgui/. "$java_src"
mv "$java_src/lwjgl3/glfw" "$java_src/glfw"
rmdir "$java_src/lwjgl3"
cp -R imgui-binding/src/main/native "$work/native"
find "$work/java" "$work/native" -type f -exec perl -pi -e '
    s/\bimgui\.lwjgl3\.glfw\b/imgui.glfw/g;
    s/^(\s*(?:package|import(?: static)?) )imgui\b/$1imgui.'"$binding"'/;
    s/\bimgui\.(?=[A-Z])/imgui.'"$binding"'./g;
    s/(FindClass\("|\bL)imgui\//$1imgui\/'"$binding"'\//g;
' {} +

mkdir -p "$work/classes" "$work/jni"
javac -nowarn -encoding UTF-8 -d "$work/classes" $(find "$work/java" -name '*.java')
unzip -qo "$work/libs/jnigen.jar" 'com/badlogic/gdx/jnigen/resources/headers/*' -d "$work"
java -cp "$work/libs/*" "$here/GenerateJni.java" "$work/java" "$work/classes" "$work/jni" > "$work/jnigen.log"

jni=$work/jni
for dir in imgui imnodes imgui-node-editor imguizmo implot imgui_club/imgui_memory_editor imgui-knobs; do
    find "include/$dir" -maxdepth 1 \( -name '*.h' -o -name '*.cpp' -o -name '*.inl' \) -exec cp {} "$jni" \;
done
cp -R "$work/native/." "$jni"
mkdir -p "$jni/misc/freetype"
cp include/imgui/misc/freetype/*.{h,cpp} "$jni/misc/freetype"

# Same source edits as imgui-java's GenerateLibs: FreeType is compiled in, but stb_truetype stays the default.
replace() {
    grep -qF "$2" "$jni/$1"
    FROM=$2 TO=$3 perl -pi -e 's/\Q$ENV{FROM}\E/$ENV{TO}/g' "$jni/$1"
}
replace imconfig.h '//#define IMGUI_ENABLE_FREETYPE' '#define IMGUI_ENABLE_FREETYPE'
replace imgui_draw.cpp 'ImGuiFreeType::GetBuilderForFreeType()' 'ImFontAtlasGetBuilderForStbTruetype()'

mkdir "$work/freetype"
tar xzf vendor/freetype-2.13.3.tar.gz -C "$work/freetype" --strip-components=1
cd "$work/freetype"
jobs=$(getconf _NPROCESSORS_ONLN)
{
    CC=${prefix}clang ./configure $freetype_host --enable-static --disable-shared \
        --without-zlib --without-bzip2 --without-png --without-harfbuzz --without-brotli
    make -j"$jobs"
} > "$work/freetype.log" 2>&1

headers=../com/badlogic/gdx/jnigen/resources/headers
cd "$jni"
# libstdc++ pulls in <exception> for crude_json.cpp, libc++ does not
find . -name '*.cpp' | sort | xargs -P "$jobs" -I{} "${prefix}clang++" -c $flags -w -include exception \
    -I"$headers" -I"$headers/$jni_os" -I. -I../freetype/include {} -o {}.o
"${prefix}clang++" $link -o "$out/$library" $(find . -name '*.o' | sort) ../freetype/objs/.libs/libfreetype.a
[ "$target" != windows-arm64 ] || llvm-strip --strip-unneeded "$out/$library"

cd "$work"
{
    echo "$library is built from https://github.com/SpaiR/imgui-java at $commit and contains the code below."
    for license in src/LICENSE src/include/*/LICENSE* freetype/docs/FTL.TXT; do
        printf '\n==== %s ====\n\n' "$license"
        cat "$license"
    done
} > "$out/${library%.*}.LICENSES.txt"
shasum -a 256 "$out/$library"
