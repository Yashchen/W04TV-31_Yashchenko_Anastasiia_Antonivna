#!/usr/bin/env sh
set -eu
GRADLE_VERSION="8.13"
BASE_DIR="${HOME}/.gradle/manual-wrapper"
GRADLE_HOME="${BASE_DIR}/gradle-${GRADLE_VERSION}"
ZIP_PATH="${BASE_DIR}/gradle-${GRADLE_VERSION}-bin.zip"
if [ ! -x "${GRADLE_HOME}/bin/gradle" ]; then
  mkdir -p "${BASE_DIR}"
  echo "Downloading Gradle ${GRADLE_VERSION}..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "${ZIP_PATH}"
  elif command -v wget >/dev/null 2>&1; then
    wget "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -O "${ZIP_PATH}"
  else
    echo "curl or wget is required to download Gradle." >&2
    exit 1
  fi
  if command -v unzip >/dev/null 2>&1; then
    unzip -q -o "${ZIP_PATH}" -d "${BASE_DIR}"
  else
    echo "unzip is required to extract Gradle." >&2
    exit 1
  fi
fi
exec "${GRADLE_HOME}/bin/gradle" "$@"
