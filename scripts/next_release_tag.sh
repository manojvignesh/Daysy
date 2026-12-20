#!/usr/bin/env bash
set -euo pipefail

# Computes the next semantic version tag (vMAJOR.MINOR.PATCH).
# Usage: ./scripts/next_release_tag.sh [major|minor|patch]

BUMP="${1:-patch}"
LATEST_TAG="$(git tag -l 'v[0-9]*.[0-9]*.[0-9]*' --sort=-v:refname | head -n 1 || true)"

if [[ -z "$LATEST_TAG" ]]; then
  echo "v0.1.0"
  exit 0
fi

VERSION="${LATEST_TAG#v}"
IFS='.' read -r MAJOR MINOR PATCH <<< "$VERSION"

case "$BUMP" in
  major)
    MAJOR=$((MAJOR + 1))
    MINOR=0
    PATCH=0
    ;;
  minor)
    MINOR=$((MINOR + 1))
    PATCH=0
    ;;
  patch)
    PATCH=$((PATCH + 1))
    ;;
  *)
    echo "Unknown bump type: $BUMP (expected major, minor, or patch)" >&2
    exit 1
    ;;
esac

echo "v${MAJOR}.${MINOR}.${PATCH}"
