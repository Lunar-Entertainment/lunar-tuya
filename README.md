# Lunar Tuya

Android smart lighting application built with **Kotlin, Jetpack Compose (BOM), Material 3, Hilt, Coroutines/Flow, Room, and the Tuya Smart Life App SDK (`com.thingclips.smart:thingsmart:5.17.2`)** using **Clean Architecture + MVVM**.

See [rules.md](rules.md) for stack rules (Compose-only UI; never use XML layouts).

## Tuya SDK Setup (`scripts/setup_tuya.sh`)

1. Run the helper script to inspect your debug/release keystore **SHA-256** fingerprints:
   ```bash
   ./scripts/setup_tuya.sh
   ```
2. On the **Tuya IoT Platform** (`App -> App SDK -> Development`):
   - Set Package Name to `com.lunarentertainment.lunartuya`
   - Paste the printed **SHA-256** certificate fingerprint
   - Copy your `AppKey` and `AppSecret` into `local.properties` (see `local.properties.example`):
     ```properties
     THING_SMART_APPKEY=your_tuya_app_key
     THING_SMART_SECRET=your_tuya_app_secret
     ```
   - Download the Android App SDK zip and extract `security-algorithm-*.aar` + `t_s.bmp` automatically:
     ```bash
     ./scripts/setup_tuya.sh /path/to/tuya-android-sdk.zip
     ```

## Google Home APIs SDK Setup (`scripts/setup_google_home.sh`)

Google publishes only Matter commissioning (`play-services-home:16.0.0`) on public Google Maven; full **Home APIs SDK** (`HomeClient`, `Structure`, `Device`, and `Automation` DSL) comes in the `play-services-home:17.x` local Maven ZIP from the Google Home Developers portal. This repo compiles immediately in fallback mode and upgrades automatically to full `HomeClient` once the SDK ZIP is extracted into `mavenLocal/`.

1. Print your Debug/Release **SHA-1** certificate fingerprints for your Google Cloud Console Android OAuth Client:
   ```bash
   ./scripts/setup_google_home.sh
   ```
2. Extract the downloaded `play-services-home:17.x` SDK ZIP into `mavenLocal/`:
   ```bash
   ./scripts/setup_google_home.sh /path/to/google-home-android-sdk.zip
   ```
3. Configure `local.properties` (see `local.properties.example`):
   ```properties
   GOOGLE_HOME_WEB_CLIENT_ID=your-web-oauth-client-id.apps.googleusercontent.com
   GOOGLE_HOME_CLOUD_PROJECT_ID=your-gcp-project-id
   GOOGLE_HOME_SDK_VERSION=17.1.0
   LUNAR_BRIDGE_URL=http://10.0.2.2:8080
   LUNAR_BRIDGE_TOKEN=your-bridge-secret
   ```

## Self-Hostable Smart Home Fulfillment & WebSocket Bridge (`google-home-fulfillment/`)

Expose Lunar Tuya **Pre-Shortcuts** (`action.devices.types.SCENE` → `scene:<id>`) and **Rotating Gradients** (`action.devices.types.LIGHT` → `gradient:<id>` with `OnOff`, `Brightness`, `ColorSetting`) inside Google Home and Google Assistant:

- **Bidirectional WebSocket + REST Bridge:**
  - Android pushes catalog snapshots (`POST /api/catalog/sync` → Home Graph `requestSync`) and active `GradientLoopService` states (`POST /api/state/report` → `reportStateAndNotification`).
  - Google Home `EXECUTE` intents broadcast `START_GRADIENT`, `STOP_GRADIENT`, `SET_GRADIENT_BRIGHTNESS`, `SET_GRADIENT_COLOR`, and `ACTIVATE_SCENE` over `/ws/bridge` straight to `TuyaSmartLightRepository` and `GradientLoopService`.
- Run locally or via Docker:
  ```bash
  cd google-home-fulfillment
  cp .env.example .env
  npm install
  npm run build && npm test
  ```

## Features & Architecture

- **Tuya Smart Life SDK Integration (`data/tuya/` & `data/repository/`):**
  - `ThingHomeSdkGateway` wraps `ThingHomeSdk` user auth (`loginWithEmail`, `loginWithPhonePassword`, `logout`), Home/Room/Group discovery (`queryHomeList`, `getHomeDetail`), live MQTT/LAN `IDevListener` callbacks, and DP command publishing (`publishDps`).
  - `TuyaDpCodec` maps Tuya lighting DPs (`switch_led`, `work_mode`, `bright_value_v2`, `temp_value_v2`, `colour_data_v2` 12-char HSV hex `HHHHSSSSVVVV` + legacy v1 support).
  - `TuyaSmartLightRepository` implements `SmartLightRepository`, coordinates `GradientLoopController`, and listens to `LunarBridgeClient` for remote Google Home commands.
- **Google Home SDK & Bridge (`data/googlehome/`):**
  - Conditional source sets (`src/googleHomeSdk/` for `17.x` `HomeClient` + Automation DSL; `src/googleHomeFallback/` for public `16.0.0` compatibility + Credential Manager Sign-In).
  - `AndroidLunarBridgeClient` maintains a reconnecting OkHttp WebSocket to `/ws/bridge` plus REST calls for catalog sync and state reporting.
- **Foreground Rotating Gradient Service (`service/GradientLoopService.kt`):**
  - Persistent `MediaStyle` foreground notification with Pause/Resume and Stop controls.
  - Smooth cyclic HSV interpolation (`GradientInterpolator`) throttled between **600ms and 1000ms** to avoid Zigbee/Wi-Fi mesh congestion, dispatching via `publishGroupDps` for Tuya groups or `publishDeviceDps` for single bulbs/rooms.
- **Dark-First Glassmorphic Compose UI (`ui/`):**
  - **Dashboard:** Tuya sign-in/home switcher, live gradient loop status banner, one-tap **Pre-Shortcuts**, room filter pills, and glowing 2-column device cards.
  - **Rotating Gradient Studio:** Interactive 2–6 color HSV wheel, animated gradient ring preview, speed/smoothness sliders, target selector, and shortcut saving.
  - **Easy Automations:** Google Home & Bridge connection card, `Local Rule` vs `Google Home Native` engine selector (Presence, Schedule, Motion/Contact Sensors, Voice), and native Google Home rules list.

## Build, Test & Lint

```bash
# Android debug APK, unit tests, instrumented test APK, and Lint
./gradlew assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug

# Fulfillment service build & Vitest suite (run inside google-home-fulfillment/)
npm run build && npm test
```
