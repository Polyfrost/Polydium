#!/usr/bin/env bash
# Fails if the iris-vulkan jar nested in a Polydium jar ships a path that stock Iris also owns.
set -euo pipefail
jar=${1:?usage: check-jar.sh <polydium-26.2.jar>}
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
nested=$(unzip -Z1 "$jar" | grep '^META-INF/jars/polydium-iris-vulkan-.*\.jar$') || { echo "no nested iris-vulkan jar in $jar"; exit 1; }
unzip -q -o "$jar" "$nested" -d "$tmp"
echo "nested: $nested ($(unzip -Z1 "$tmp/$nested" | wc -l | tr -d ' ') entries)"
if unzip -Z1 "$tmp/$nested" | grep -E '^(net/irisshaders/|kroppeb/|de/odysseus/|assets/iris/|[^/]+\.(fsh|vsh|csh)$|mixins\.iris\.|iris\.accesswidener$|iris(-fabric)?\.refmap\.json$)'; then
    echo "FAIL: paths above collide with stock Iris"
    exit 1
fi
echo "OK: no stock Iris paths"
