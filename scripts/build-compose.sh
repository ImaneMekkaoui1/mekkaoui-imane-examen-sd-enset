#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

# BuildKit peut refuser le chemin décomposé Unicode de certains dossiers macOS.
# Le contexte temporaire contient les sources et exclut les fichiers locaux.
build_dir="$(mktemp -d /tmp/enset-compose.XXXXXX)"
trap 'rm -rf -- "$build_dir"' EXIT
git ls-files -co --exclude-standard -z |
    tar --null -T - -cf - |
    tar -xf - -C "$build_dir"
docker compose --project-directory "$build_dir" -f "$build_dir/docker-compose.yml" build "$@"
