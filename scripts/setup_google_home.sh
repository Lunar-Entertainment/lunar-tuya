#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
MAVEN_LOCAL_DIR="${PROJECT_ROOT}/mavenLocal"
USER_M2_DIR="${HOME}/.m2/repository"
LOCAL_PROPS="${PROJECT_ROOT}/local.properties"
KEYSTORE_PROPS="${PROJECT_ROOT}/keystore.properties"

SDK_SOURCE=""
ALSO_USER_M2=false
RELEASE_KEYSTORE=""
RELEASE_ALIAS=""
RELEASE_STORE_PASS=""

usage() {
    cat <<'EOF'
Usage: ./scripts/setup_google_home.sh [OPTIONS] [HOME_SDK_ZIP_OR_DIR]

Automates Google Home APIs Android SDK (play-services-home 17.x) setup:
  1. Extracts the downloaded Google Home APIs local Maven repository zip into ./mavenLocal/
     (and optionally ~/.m2/repository when --sync-m2 is passed).
  2. Verifies GOOGLE_HOME_CLOUD_PROJECT_ID, GOOGLE_HOME_WEB_CLIENT_ID, and LUNAR_BRIDGE_URL
     in local.properties.
  3. Prints Debug (and optional Release) keystore SHA-1 fingerprints for your Android OAuth 2.0
     Client ID in Google Cloud Console.

Options:
  --sdk-zip <path>           Path to Google Home APIs Android SDK .zip or extracted directory
  --sync-m2                  Also copy Maven artifacts into ~/.m2/repository
  --release-keystore <path>  Path to release .jks / .keystore file
  --release-alias <alias>    Key alias for release keystore
  --release-store-pass <pw>  Store password for release keystore
  -h, --help                 Show this help message
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --sdk-zip)
            [[ $# -ge 2 ]] || { echo "ERROR: Missing value for $1" >&2; exit 1; }
            SDK_SOURCE="$2"
            shift 2
            ;;
        --sync-m2)
            ALSO_USER_M2=true
            shift
            ;;
        --release-keystore)
            [[ $# -ge 2 ]] || { echo "ERROR: Missing value for $1" >&2; exit 1; }
            RELEASE_KEYSTORE="$2"
            shift 2
            ;;
        --release-alias)
            [[ $# -ge 2 ]] || { echo "ERROR: Missing value for $1" >&2; exit 1; }
            RELEASE_ALIAS="$2"
            shift 2
            ;;
        --release-store-pass)
            [[ $# -ge 2 ]] || { echo "ERROR: Missing value for $1" >&2; exit 1; }
            RELEASE_STORE_PASS="$2"
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            if [[ -z "${SDK_SOURCE}" ]]; then
                SDK_SOURCE="$1"
                shift
            else
                echo "Unknown argument: $1" >&2
                usage
                exit 1
            fi
            ;;
    esac
done

mkdir -p "${MAVEN_LOCAL_DIR}"

echo "=== Lunar Tuya · Google Home APIs SDK Setup ==="

if [[ -n "${SDK_SOURCE}" ]]; then
    if [[ ! -e "${SDK_SOURCE}" ]]; then
        echo "ERROR: SDK path not found: ${SDK_SOURCE}" >&2
        exit 1
    fi

    SEARCH_DIR=""
    TEMP_DIR=""
    if [[ -f "${SDK_SOURCE}" ]]; then
        if ! command -v unzip >/dev/null 2>&1; then
            echo "ERROR: 'unzip' is required to extract ${SDK_SOURCE}" >&2
            exit 1
        fi
        TEMP_DIR="$(mktemp -d)"
        trap 'rm -rf "${TEMP_DIR}"' EXIT
        echo "Extracting ${SDK_SOURCE}..."
        unzip -oq "${SDK_SOURCE}" -d "${TEMP_DIR}"
        SEARCH_DIR="${TEMP_DIR}"
    elif [[ -d "${SDK_SOURCE}" ]]; then
        SEARCH_DIR="${SDK_SOURCE}"
    fi

    GMS_DIR="$(find "${SEARCH_DIR}" -type d -path '*/com/google/android/gms' | head -n 1 || true)"
    if [[ -z "${GMS_DIR}" ]]; then
        echo "WARNING: Could not find com/google/android/gms Maven directory inside ${SDK_SOURCE}" >&2
    else
        REPO_ROOT="$(cd "${GMS_DIR}/../../../.." && pwd)"
        cp -R "${REPO_ROOT}/com" "${MAVEN_LOCAL_DIR}/"
        echo "Installed Google Home Maven artifacts -> mavenLocal/com/"
        if [[ "${ALSO_USER_M2}" == "true" ]]; then
            mkdir -p "${USER_M2_DIR}"
            cp -R "${REPO_ROOT}/com" "${USER_M2_DIR}/"
            echo "Synced Google Home Maven artifacts -> ${USER_M2_DIR}/com/"
        fi
    fi
else
    echo "No Google Home SDK zip supplied; checking installed artifacts & OAuth fingerprints."
    echo "Tip: ./scripts/setup_google_home.sh /path/to/google-home-android-sdk.zip"
fi

echo ""
echo "=== Google Home APIs Artifact Check ==="
FOUND_17="$(find "${MAVEN_LOCAL_DIR}" "${USER_M2_DIR}" -maxdepth 7 -type d -path '*/com/google/android/gms/play-services-home/17.*' 2>/dev/null | head -n 1 || true)"
if [[ -n "${FOUND_17}" ]]; then
    echo "  [OK] Detected Google Home APIs SDK: $(basename "${FOUND_17}") (${FOUND_17})"
else
    echo "  [FALLBACK] play-services-home 17.x not installed locally yet."
    echo "             Build uses public play-services-home:16.0.0 fallback until 17.x zip is installed."
fi

read_prop() {
    local file="$1"
    local key="$2"
    if [[ -f "${file}" ]]; then
        grep -E "^${key}=" "${file}" | head -n 1 | cut -d'=' -f2- | tr -d '\r' || true
    fi
}

echo ""
echo "=== OAuth & Bridge Check (local.properties) ==="
CLOUD_PROJECT_ID="$(read_prop "${LOCAL_PROPS}" "GOOGLE_HOME_CLOUD_PROJECT_ID")"
WEB_CLIENT_ID="$(read_prop "${LOCAL_PROPS}" "GOOGLE_HOME_WEB_CLIENT_ID")"
BRIDGE_URL="$(read_prop "${LOCAL_PROPS}" "LUNAR_BRIDGE_URL")"

if [[ -n "${CLOUD_PROJECT_ID}" && -n "${WEB_CLIENT_ID}" ]]; then
    echo "  [OK] GOOGLE_HOME_CLOUD_PROJECT_ID and GOOGLE_HOME_WEB_CLIENT_ID configured"
else
    echo "  [MISSING] Add Google Cloud OAuth values to ${LOCAL_PROPS}:"
    echo "    GOOGLE_HOME_CLOUD_PROJECT_ID=your-gcp-project-id"
    echo "    GOOGLE_HOME_WEB_CLIENT_ID=1234567890-xxxx.apps.googleusercontent.com"
fi

if [[ -n "${BRIDGE_URL}" ]]; then
    echo "  [OK] LUNAR_BRIDGE_URL configured: ${BRIDGE_URL}"
else
    echo "  [OPTIONAL] Set LUNAR_BRIDGE_URL (e.g. http://10.0.2.2:8080) and LUNAR_BRIDGE_TOKEN in ${LOCAL_PROPS}"
fi

print_sha1() {
    local label="$1"
    local keystore_path="$2"
    local alias_name="$3"
    local store_pass="$4"

    echo ""
    echo "=== ${label} Keystore Fingerprint (Google Cloud OAuth) ==="
    echo "Path: ${keystore_path}"
    if [[ ! -f "${keystore_path}" ]]; then
        echo "  (Keystore not found at ${keystore_path})"
        return
    fi
    if ! command -v keytool >/dev/null 2>&1; then
        echo "  WARNING: 'keytool' not found on PATH."
        return
    fi

    local cmd=(keytool -list -v -keystore "${keystore_path}")
    [[ -n "${alias_name}" ]] && cmd+=(-alias "${alias_name}")
    [[ -n "${store_pass}" ]] && cmd+=(-storepass "${store_pass}")

    local output
    if output="$("${cmd[@]}" 2>&1)"; then
        local sha1 sha256
        sha1="$(printf '%s\n' "${output}" | grep -E '^\s*SHA1:' | head -n 1 | sed 's/^\s*SHA1:\s*//' || true)"
        sha256="$(printf '%s\n' "${output}" | grep -E '^\s*SHA256:' | head -n 1 | sed 's/^\s*SHA256:\s*//' || true)"
        echo "  SHA-1   (Android OAuth Client): ${sha1:-unavailable}"
        echo "  SHA-256                       : ${sha256:-unavailable}"
    else
        echo "  Could not read keystore (${output})"
    fi
}

print_sha1 "Debug" "${HOME}/.android/debug.keystore" "androiddebugkey" "android"

if [[ -z "${RELEASE_KEYSTORE}" && -f "${KEYSTORE_PROPS}" ]]; then
    STORE_FILE="$(read_prop "${KEYSTORE_PROPS}" "storeFile")"
    if [[ -n "${STORE_FILE}" ]]; then
        if [[ "${STORE_FILE}" = /* ]]; then
            RELEASE_KEYSTORE="${STORE_FILE}"
        else
            RELEASE_KEYSTORE="${PROJECT_ROOT}/${STORE_FILE}"
        fi
    fi
    RELEASE_ALIAS="${RELEASE_ALIAS:-$(read_prop "${KEYSTORE_PROPS}" "keyAlias")}"
    RELEASE_STORE_PASS="${RELEASE_STORE_PASS:-$(read_prop "${KEYSTORE_PROPS}" "storePassword")}"
fi

if [[ -n "${RELEASE_KEYSTORE}" ]]; then
    print_sha1 "Release" "${RELEASE_KEYSTORE}" "${RELEASE_ALIAS}" "${RELEASE_STORE_PASS}"
fi

echo ""
echo "Next steps in Google Cloud Console & Google Home Developer Console:"
echo "  1. Enable the Home APIs & HomeGraph API on your GCP project."
echo "  2. Create an Android OAuth 2.0 Client ID for package 'com.lunarentertainment.lunartuya' using the SHA-1 above."
echo "  3. Create a Web Application OAuth 2.0 Client ID and put it in local.properties as GOOGLE_HOME_WEB_CLIENT_ID."
echo "  4. Start the fulfillment server under ./google-home-fulfillment/ and point Google Smart Home fulfillment to /smarthome."
