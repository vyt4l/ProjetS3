#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
GSON_JAR="$SCRIPT_DIR/lib/gson.jar"
SRC_DIR="$SCRIPT_DIR/src"
BUILD_DIR="$SCRIPT_DIR/build"
BUILD_CLASSES="$BUILD_DIR/classes"
BUILD_FAT="$BUILD_DIR/fat"
OUTPUT_JAR="$SCRIPT_DIR/robot.jar"

JAVAC_BIN=""
JAR_BIN=""

tester_jdk() {
    local candidat="$1"
    [[ -n "$candidat" && -x "$candidat" ]] || return 1

    local reel
    reel="$(readlink -f "$candidat" 2>/dev/null || printf '%s' "$candidat")"
    local jar_candidat
    jar_candidat="$(dirname "$reel")/jar"
    if [[ ! -x "$jar_candidat" ]]; then
        jar_candidat="$(dirname "$candidat")/jar"
    fi
    [[ -x "$jar_candidat" ]] || return 1

    if "$candidat" --release 21 -version >/dev/null 2>&1; then
        JAVAC_BIN="$candidat"
        JAR_BIN="$jar_candidat"
        return 0
    fi
    return 1
}

if [[ -n "${JAVA_HOME:-}" ]]; then
    tester_jdk "${JAVA_HOME}/bin/javac" || true
fi

if [[ -z "$JAVAC_BIN" ]]; then
    JAVAC_PATH="$(command -v javac 2>/dev/null || true)"
    if [[ -n "$JAVAC_PATH" ]]; then
        tester_jdk "$JAVAC_PATH" || true
    fi
fi

if [[ -z "$JAVAC_BIN" ]]; then
    for candidat in /usr/lib/jvm/java-21*/bin/javac /usr/lib/jvm/*/bin/javac; do
        if tester_jdk "$candidat"; then
            break
        fi
    done
fi

if [[ -z "$JAVAC_BIN" || -z "$JAR_BIN" ]]; then
    echo "Erreur : aucun JDK 21 ou supérieur supportant --release 21 n'a été trouvé." >&2
    echo "Installez un JDK 21+ ou définissez JAVA_HOME puis relancez construire.sh." >&2
    exit 1
fi

if [[ ! -f "$GSON_JAR" ]]; then
    echo "Erreur : la bibliothèque Gson est introuvable dans $GSON_JAR." >&2
    exit 1
fi

if [[ ! -d "$SRC_DIR" ]]; then
    echo "Erreur : le dossier des sources est introuvable dans $SRC_DIR." >&2
    exit 1
fi

mapfile -d '' SOURCES < <(find "$SRC_DIR" -type f -name '*.java' -print0 | sort -z)
if (( ${#SOURCES[@]} == 0 )); then
    echo "Erreur : aucun fichier .java trouvé dans $SRC_DIR." >&2
    exit 1
fi

nettoyer() {
    rm -rf "$BUILD_DIR"
}
trap nettoyer EXIT

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_CLASSES" "$BUILD_FAT"

"$JAVAC_BIN" --release 21 -encoding UTF-8 -Xlint:all -cp "$GSON_JAR" -d "$BUILD_CLASSES" "${SOURCES[@]}"

(cd "$BUILD_FAT" && "$JAR_BIN" --extract --file "$GSON_JAR")

rm -f "$BUILD_FAT/META-INF/MANIFEST.MF" "$BUILD_FAT/module-info.class"
if [[ -d "$BUILD_FAT/META-INF" ]]; then
    find "$BUILD_FAT/META-INF" -type f \
        \( -iname '*.SF' -o -iname '*.RSA' -o -iname '*.DSA' -o -iname '*.EC' -o -name 'module-info.class' \) \
        -delete
    rm -rf "$BUILD_FAT/META-INF/versions"
fi

cp -R "$BUILD_CLASSES/." "$BUILD_FAT/"

"$JAR_BIN" --create --file "$OUTPUT_JAR" --main-class Main -C "$BUILD_FAT" .

rm -rf "$BUILD_DIR"
echo "JAR autonome créé : $OUTPUT_JAR"
