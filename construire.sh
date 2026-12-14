#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [[ ! -f lib/gson.jar ]]; then
    echo "Erreur : placez Gson dans lib/gson.jar." >&2
    exit 1
fi

rm -rf build
mkdir -p build/classes build/fat
javac --release 21 -encoding UTF-8 -Xlint:all -cp lib/gson.jar -d build/classes src/*.java src/*/*.java

GSON_JAR="$(pwd)/lib/gson.jar"
(cd build/fat && jar --extract --file "$GSON_JAR")
rm -f build/fat/META-INF/MANIFEST.MF build/fat/module-info.class
find build/fat/META-INF -type f \( -iname '*.SF' -o -iname '*.RSA' -o -iname '*.DSA' -o -iname '*.EC' -o -name 'module-info.class' \) -delete
rm -rf build/fat/META-INF/versions

cp -R build/classes/. build/fat/
jar --create --file robot.jar --main-class Main -C build/fat .
rm -rf build
echo "JAR cree : robot.jar"
