#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
LIBS_DIR="${PROJECT_ROOT}/app/libs"
ASSETS_DIR="${PROJECT_ROOT}/app/src/main/assets"
LOCAL_PROPS="${PROJECT_ROOT}/local.properties"
KEYSTORE_PROPS="${PROJECT_ROOT}/keystore.properties"

SDK_SOURCE=""
RELEASE_KEYSTORE=""
RELEASE_ALIAS=""
RELEASE_STORE_PASS=""

usage() {
    cat <<'EOF'
Usage: ./scripts/setup_tuya.sh [OPTIONS] [SDK_ZIP_OR_DIR]

Automates Tuya Smart Life App SDK setup for Lunar Tuya:
  1. Extracts security-algorithm-*.aar into app/libs/ and t_s.bmp into app/src/main/assets/
     when given a downloaded Tuya App SDK zip or extracted directory.
  2. Checks local.properties for THING_SMART_APPKEY and THING_SMART_SECRET.
  3. Prints Debug (and optional Release) keystore SHA-256 and SHA-1 fingerprints
     for pasting into the Tuya IoT Platform.

Options:
  --sdk-zip <path>           Path to downloaded Tuya Android SDK .zip or directory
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

mkdir -p "${LIBS_DIR}" "${ASSETS_DIR}"

echo "=== Lunar Tuya · Tuya SDK Setup ==="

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

    FOUND_AAR="$(find "${SEARCH_DIR}" -type f -name 'security-algorithm-*.aar' | head -n 1 || true)"
    if [[ -z "${FOUND_AAR}" ]]; then
        FOUND_AAR="$(find "${SEARCH_DIR}" -type f -name '*security-algorithm*.aar' | head -n 1 || true)"
    fi

    FOUND_BMP="$(find "${SEARCH_DIR}" -type f -name 't_s.bmp' | head -n 1 || true)"

    if [[ -n "${FOUND_AAR}" ]]; then
        cp -f "${FOUND_AAR}" "${LIBS_DIR}/$(basename "${FOUND_AAR}")"
        echo "Copied AAR  -> app/libs/$(basename "${FOUND_AAR}")"
    else
        echo "WARNING: Could not find security-algorithm-*.aar inside ${SDK_SOURCE}" >&2
    fi

    if [[ -n "${FOUND_BMP}" ]]; then
        cp -f "${FOUND_BMP}" "${ASSETS_DIR}/t_s.bmp"
        echo "Copied asset -> app/src/main/assets/t_s.bmp"
    else
        echo "WARNING: Could not find t_s.bmp inside ${SDK_SOURCE}" >&2
    fi
else
    echo "No SDK zip/directory supplied; skipping binary extraction."
    echo "Tip: ./scripts/setup_tuya.sh /path/to/tuya-android-sdk.zip"
fi

echo ""
echo "=== Artifact Check ==="
AAR_PRESENT="$(find "${LIBS_DIR}" -maxdepth 1 -type f -name '*security-algorithm*.aar' | head -n 1 || true)"
if [[ -n "${AAR_PRESENT}" ]]; then
    echo "  [OK] app/libs/$(basename "${AAR_PRESENT}")"
else
    echo "  [MISSING] app/libs/security-algorithm-*.aar"
fi

if [[ -f "${ASSETS_DIR}/t_s.bmp" ]]; then
    echo "  [OK] app/src/main/assets/t_s.bmp"
else
    echo "  [MISSING] app/src/main/assets/t_s.bmp"
fi

echo ""
echo "=== Credentials Check (local.properties) ==="
read_prop() {
    local file="$1"
    local key="$2"
    if [[ -f "${file}" ]]; then
        grep -E "^${key}=" "${file}" | head -n 1 | cut -d'=' -f2- | tr -d '\r' || true
    fi
}

APP_KEY="$(read_prop "${LOCAL_PROPS}" "THING_SMART_APPKEY")"
APP_SECRET="$(read_prop "${LOCAL_PROPS}" "THING_SMART_SECRET")"

if [[ -n "${APP_KEY}" && -n "${APP_SECRET}" ]]; then
    echo "  [OK] THING_SMART_APPKEY and THING_SMART_SECRET are configured in local.properties"
else
    echo "  [MISSING] Add the following lines to ${LOCAL_PROPS}:"
    echo "    THING_SMART_APPKEY=your_tuya_app_key"
    echo "    THING_SMART_SECRET=your_tuya_app_secret"
fi

print_keystore_fingerprints() {
    local label="$1"
    local keystore_path="$2"
    local alias_name="$3"
    local store_pass="$4"

    echo ""
    echo "=== ${label} Keystore Fingerprints ==="
    echo "Path: ${keystore_path}"

    if [[ ! -f "${keystore_path}" ]]; then
        echo "  (Keystore not found at ${keystore_path})"
        return
    fi

    if ! command -v keytool >/dev/null 2>&1; then
        echo "  WARNING: 'keytool' not found on PATH; cannot read fingerprints."
        return
    fi

    local cmd=(keytool -list -v -keystore "${keystore_path}")
    if [[ -n "${alias_name}" ]]; then
        cmd+=(-alias "${alias_name}")
    fi
    if [[ -n "${store_pass}" ]]; then
        cmd+=(-storepass "${store_pass}")
    fi

    local output
    if output="$("${cmd[@]}" 2>&1)"; then
        local sha256 sha1
        sha256="$(printf '%s\n' "${output}" | grep -E '^\s*SHA256:' | head -n 1 | sed 's/^\s*SHA256:\s*//' || true)"
        sha1="$(printf '%s\n' "${output}" | grep -E '^\s*SHA1:' | head -n 1 | sed 's/^\s*SHA1:\s*//' || true)"
        echo "  SHA-256 (paste into Tuya IoT Platform): ${sha256:-unavailable}"
        echo "  SHA-1                                 : ${sha1:-unavailable}"
    else
        echo "  Could not read keystore (${output})"
    fi
}

DEBUG_KEYSTORE="${HOME}/.android/debug.keystore"
print_keystore_fingerprints "Debug" "${DEBUG_KEYSTORE}" "androiddebugkey" "android"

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
    print_keystore_fingerprints "Release" "${RELEASE_KEYSTORE}" "${RELEASE_ALIAS}" "${RELEASE_STORE_PASS}"
fi

echo ""
echo "Next steps on Tuya IoT Platform:"
echo "  1. Open App -> App SDK -> Development -> Configure Certificate"
echo "  2. Set Package Name to: com.lunarentertainment.lunartuya"
echo "  3. Paste the SHA-256 fingerprint above"
echo "  4. Download the Android SDK zip and run: ./scripts/setup_tuya.sh <sdk.zip>"
