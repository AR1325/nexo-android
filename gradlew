#!/usr/bin/env sh
# Nexo uses the pinned Gradle distribution provisioned by the build environment.
# For local development, install Gradle 9.6.0 and run this script.
set -eu
if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle 9.6.0 is required. Install it or use the Nexo GitHub Actions workflow." >&2
  exit 127
fi
exec gradle "$@"
