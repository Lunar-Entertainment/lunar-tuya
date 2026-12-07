# Lunar Tuya — Google Smart Home Fulfillment & WebSocket Bridge

Lightweight Node.js/TypeScript Cloud-to-cloud Smart Home fulfillment service that exposes your Lunar Tuya **Pre-Shortcuts** and **Rotating Gradients** inside the Google Home app and Google Assistant, and relays commands to/from the Android app (`GradientLoopService`) in real time over WebSockets.

## Virtual Device Mapping

| Android Concept | Google Smart Home Type | Virtual ID | Traits |
| --- | --- | --- | --- |
| Pre-Shortcut | `action.devices.types.SCENE` | `scene:<shortcutId>` | `Scene` (`ActivateScene`) |
| Rotating Gradient | `action.devices.types.LIGHT` | `gradient:<gradientId>` | `OnOff`, `Brightness`, `ColorSetting` (`hsv`) |

## Endpoints

- `POST /smarthome` — Handles Google Smart Home intents (`SYNC`, `QUERY`, `EXECUTE`, `DISCONNECT`)
- `GET /oauth/authorize`, `POST /oauth/token` — OAuth 2.0 account linking endpoints for Google Home Developer Console
- `POST /api/catalog/sync` — Called by Android app when shortcuts/gradients change; triggers Home Graph `devices:requestSync`
- `POST /api/state/report` — Called by Android app when `GradientLoopService` starts/pauses/stops; triggers Home Graph `devices:reportStateAndNotification`
- `WS /ws/bridge?token=<BRIDGE_SECRET>` — Real-time command channel pushing `START_GRADIENT`, `STOP_GRADIENT`, `SET_GRADIENT_BRIGHTNESS`, `SET_GRADIENT_COLOR`, and `ACTIVATE_SCENE` down to Android

## Local Quick Start

```bash
cp .env.example .env
npm install
npm run dev
```

In your Android `local.properties` (or via the in-app **Configure** dialog on the **Automations** tab):

```properties
LUNAR_BRIDGE_URL=http://10.0.2.2:8080
LUNAR_BRIDGE_TOKEN=change-me-bridge-secret
```

## Build & Test

```bash
npm run build
npm test
```
