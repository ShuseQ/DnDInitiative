#!/usr/bin/env bash
set -euo pipefail

if [ $# -ne 1 ]; then
  echo "Использование: $0 <версия>"
  echo "Пример: $0 0.1.2"
  exit 1
fi

VERSION="${1#v}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$APK" ]; then
  echo "APK не найден. Сначала выполните: ./gradlew assembleDebug"
  exit 1
fi

RELEASE_DIR="$ROOT/releases/v$VERSION"
SOURCE_ZIP="$RELEASE_DIR/DndInitiative-v$VERSION-source.zip"
RELEASE_APK="$RELEASE_DIR/DndInitiative-v$VERSION.apk"

mkdir -p "$RELEASE_DIR"
cp "$APK" "$RELEASE_APK"
rm -f "$SOURCE_ZIP"

# build/, .gradle/ и сами релизы в архив исходников не попадают.
zip -rq "$SOURCE_ZIP" . \
  -x "releases/*" \
     ".gradle/*" \
     ".kotlin/*" \
     ".git/*" \
     "build/*" \
     "app/build/*" \
     "local.properties" \
     ".idea/*" \
     "captures/*" \
     "*.iml" \
     ".DS_Store" \
     "*.apk" \
     "*.zip"

if [ ! -f "$RELEASE_DIR/RELEASE_NOTES.md" ]; then
  cat > "$RELEASE_DIR/RELEASE_NOTES.md" <<EOF
# DndInitiative v$VERSION

- APK: \`DndInitiative-v$VERSION.apk\`
- Исходники: \`DndInitiative-v$VERSION-source.zip\`

Добавьте описание изменений этой версии.
EOF
fi

(
  cd "$RELEASE_DIR"
  sha256sum "DndInitiative-v$VERSION.apk" "DndInitiative-v$VERSION-source.zip" > SHA256SUMS
)

echo "Релиз v$VERSION сохранён в $RELEASE_DIR"
