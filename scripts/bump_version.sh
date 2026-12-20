#!/usr/bin/env bash
set -euo pipefail

# Updates literal versionName and versionCode in androidApp/build.gradle.kts
# so F-Droid checkupdates and release APKs stay aligned with the release tag.
# Usage: ./scripts/bump_version.sh vMAJOR.MINOR.PATCH

TAG="${1:?Usage: ./scripts/bump_version.sh vMAJOR.MINOR.PATCH}"
VERSION="${TAG#v}"
IFS='.' read -r MAJOR MINOR PATCH <<< "$VERSION"

if [[ -z "${MAJOR:-}" || -z "${MINOR:-}" || -z "${PATCH:-}" ]]; then
  echo "Invalid version tag: $TAG (expected vMAJOR.MINOR.PATCH)" >&2
  exit 1
fi

VERSION_CODE=$((MAJOR * 10000 + MINOR * 100 + PATCH))
GRADLE_FILE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/androidApp/build.gradle.kts"

python3 - "$GRADLE_FILE" "$VERSION" "$VERSION_CODE" <<'PY'
import pathlib, re, sys

path = pathlib.Path(sys.argv[1])
version_name = sys.argv[2]
version_code = sys.argv[3]

text = path.read_text()
text, n_code = re.subn(r'versionCode\s*=\s*\d+', f'versionCode = {version_code}', text, count=1)
text, n_name = re.subn(r'versionName\s*=\s*"[^"]*"', f'versionName = "{version_name}"', text, count=1)

if n_code != 1 or n_name != 1:
    sys.exit(f"Failed to update version fields (code={n_code}, name={n_name})")

path.write_text(text)
print(f"Updated {path.name} -> versionName=\"{version_name}\", versionCode={version_code}")
PY
