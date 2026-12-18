#!/bin/bash
# Build script for Siege of Aldoria
#   bash build.sh         → SiegeOfAldoria.jar (JAR autonome, musique incluse)
#   bash build.sh --exe   → + image d'application native via jpackage
set -e
cd "$(dirname "$0")"

# Outils Java : JAVA_HOME si défini, sinon le PATH
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVA_BIN="$JAVA_HOME/bin/"
else
    JAVA_BIN=""
fi
JAVAC="${JAVA_BIN}javac"
JAR_TOOL="${JAVA_BIN}jar"
JPACKAGE="${JAVA_BIN}jpackage"

command -v "$JAVAC" >/dev/null 2>&1 || { echo "❌ javac introuvable : installez un JDK 17+ ou définissez JAVA_HOME"; exit 1; }

echo "🏰 Building Siege of Aldoria..."

# 0. Ensure JLayer (MP3 support)
mkdir -p lib
if [ ! -f "lib/jlayer-1.0.1.jar" ]; then
    echo "  📥 Downloading JLayer (MP3)..."
    curl -sfL -o lib/jlayer-1.0.1.jar \
        "https://repo1.maven.org/maven2/javazoom/jlayer/1.0.1/jlayer-1.0.1.jar" \
        && echo "  ✅ JLayer downloaded" \
        || { rm -f lib/jlayer-1.0.1.jar; echo "  ❌ JLayer download failed"; exit 1; }
fi

# 1. Compile
rm -rf out
mkdir -p out
find src/main/java -name "*.java" > sources.txt
"$JAVAC" --release 17 -encoding UTF-8 -cp "lib/jlayer-1.0.1.jar" -d out @sources.txt
rm -f sources.txt
echo "  ✅ Compiled"

# 2. Copy resources
if [ -d "src/main/resources" ]; then
    cp -r src/main/resources/. out/
    echo "  ✅ Resources copied"
fi

# 3. Bundle JLayer classes into out/ (fat JAR — no external deps at runtime)
(cd out && "$JAR_TOOL" xf "../lib/jlayer-1.0.1.jar" && rm -rf META-INF)
echo "  ✅ JLayer bundled"

# 4. Package JAR
"$JAR_TOOL" cfe SiegeOfAldoria.jar com.siegeofaldoria.Main -C out .
echo "  ✅ JAR → SiegeOfAldoria.jar"

# 5. Build native app image (optional — pass --exe flag)
if [[ "$1" == "--exe" ]]; then
    echo "  📦 Building native app image..."
    rm -rf _pkg_input dist/
    mkdir _pkg_input
    cp SiegeOfAldoria.jar _pkg_input/

    "$JPACKAGE" \
      --type app-image \
      --input _pkg_input \
      --main-jar SiegeOfAldoria.jar \
      --main-class com.siegeofaldoria.Main \
      --name "Siege of Aldoria" \
      --app-version "1.1.0" \
      --dest dist \
      --java-options "-Xmx256m" \
      --java-options "-Dawt.useSystemAAFontSettings=on" \
      --java-options "-Dsun.java2d.opengl=true"

    rm -rf _pkg_input
    echo "  ✅ App → dist/Siege of Aldoria/"
    echo ""
    echo "  📁 Pour distribuer : zippe le dossier dist/Siege of Aldoria/"
fi

echo ""
echo "▶  Lancer : java -jar SiegeOfAldoria.jar"
[[ "$1" == "--exe" ]] && echo "▶  Ou      : dist/Siege of Aldoria/"
exit 0
