import { Request, Response } from "express";
import { timingSafeEqual } from "node:crypto";
import { BridgeHub } from "./bridgeHub.js";
import { FulfillmentConfig } from "./config.js";
import { HomeGraphClient } from "./homeGraphClient.js";
import { SmartHomeRequest } from "./models.js";
import { SmartHomeStateStore } from "./stateStore.js";

function safeTokenEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

interface ExecuteTarget {
  id: string;
}

interface ExecuteInstruction {
  command: string;
  params?: Record<string, unknown>;
}

interface ExecuteCommandBlock {
  devices: ExecuteTarget[];
  execution: ExecuteInstruction[];
}

export function createSmartHomeRouterHandler(
  config: FulfillmentConfig,
  store: SmartHomeStateStore,
  bridgeHub: BridgeHub,
  homeGraph: HomeGraphClient
) {
  return async (req: Request, res: Response): Promise<void> => {
    const authHeader = req.headers.authorization || "";
    const bearer = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!bearer || (config.oauthAccessToken && !safeTokenEqual(bearer, config.oauthAccessToken))) {
      res.status(401).json({ error: "unauthorized" });
      return;
    }

    const body = req.body as SmartHomeRequest | undefined;
    if (!body || !Array.isArray(body.inputs) || body.inputs.length === 0) {
      res.status(400).json({ error: "invalid_smarthome_request" });
      return;
    }

    const requestId = body.requestId || `req_${Date.now()}`;
    const primaryInput = body.inputs[0];

    switch (primaryInput.intent) {
      case "action.devices.SYNC": {
        store.setLinked(true);
        res.json({
          requestId,
          payload: {
            agentUserId: store.agentUserId,
            devices: store.toSyncDevices(),
          },
        });
        return;
      }

      case "action.devices.QUERY": {
        const requestedDevices = (primaryInput.payload?.devices as ExecuteTarget[] | undefined) || [];
        const devices: Record<string, Record<string, unknown>> = {};
        for (const dev of requestedDevices) {
          if (dev?.id) {
            devices[dev.id] = store.queryDevice(dev.id);
          }
        }
        res.json({
          requestId,
          payload: { devices },
        });
        return;
      }

      case "action.devices.EXECUTE": {
        const blocks = (primaryInput.payload?.commands as ExecuteCommandBlock[] | undefined) || [];
        const commandResults: Array<Record<string, unknown>> = [];
        let stateMutated = false;

        for (const block of blocks) {
          const devices = block.devices || [];
          const executions = block.execution || [];

          for (const exec of executions) {
            for (const target of devices) {
              if (!target?.id) continue;
              const result = await executeSingleCommand(target.id, exec, store, bridgeHub);
              if (result.mutatedState) {
                stateMutated = true;
              }
              commandResults.push(result.response);
            }
          }
        }

        if (stateMutated) {
          await homeGraph
            .reportStateAndNotification(store.agentUserId, requestId, store.getAllDeviceStates())
            .catch(() => undefined);
        }

        res.json({
          requestId,
          payload: {
            commands: commandResults,
          },
        });
        return;
      }

      case "action.devices.DISCONNECT": {
        store.setLinked(false);
        res.json({});
        return;
      }

      default: {
        res.status(400).json({
          requestId,
          errorCode: "notSupported",
        });
      }
    }
  };
}

async function executeSingleCommand(
  deviceId: string,
  exec: ExecuteInstruction,
  store: SmartHomeStateStore,
  bridgeHub: BridgeHub
): Promise<{ mutatedState: boolean; response: Record<string, unknown> }> {
  const params = exec.params || {};

  if (exec.command === "action.devices.commands.ActivateScene") {
    if (!store.hasScene(deviceId)) {
      return {
        mutatedState: false,
        response: { ids: [deviceId], status: "ERROR", errorCode: "deviceNotFound" },
      };
    }
    bridgeHub.broadcast({
      type: "ACTIVATE_SCENE",
      shortcutId: deviceId.replace(/^scene:/, ""),
    });
    return {
      mutatedState: false,
      response: {
        ids: [deviceId],
        status: "SUCCESS",
        states: { online: true },
      },
    };
  }

  if (!store.hasGradient(deviceId)) {
    return {
      mutatedState: false,
      response: { ids: [deviceId], status: "ERROR", errorCode: "deviceNotFound" },
    };
  }

  const rawGradientId = deviceId.replace(/^gradient:/, "");

  switch (exec.command) {
    case "action.devices.commands.OnOff": {
      const on = Boolean(params.on);
      const updated = store.setGradientOn(deviceId, on);
      if (on) {
        bridgeHub.broadcast({
          type: "START_GRADIENT",
          gradientId: rawGradientId,
          brightness: updated?.brightness ?? 85,
        });
      } else {
        bridgeHub.broadcast({
          type: "STOP_GRADIENT",
          gradientId: rawGradientId,
        });
      }
      return {
        mutatedState: true,
        response: {
          ids: [deviceId],
          status: "SUCCESS",
          states: { online: true, ...updated },
        },
      };
    }

    case "action.devices.commands.BrightnessAbsolute": {
      const raw = params.brightness;
      if (typeof raw !== "number" || !Number.isFinite(raw)) {
        return {
          mutatedState: false,
          response: { ids: [deviceId], status: "ERROR", errorCode: "valueOutOfRange" },
        };
      }
      const updated = store.setGradientBrightness(deviceId, raw);
      bridgeHub.broadcast({
        type: "SET_GRADIENT_BRIGHTNESS",
        gradientId: rawGradientId,
        brightness: updated?.brightness ?? raw,
      });
      return {
        mutatedState: true,
        response: {
          ids: [deviceId],
          status: "SUCCESS",
          states: { online: true, ...updated },
        },
      };
    }

    case "action.devices.commands.ColorAbsolute": {
      const hsv = extractHsvColor(params.color as Record<string, unknown> | undefined);
      if (!hsv) {
        return {
          mutatedState: false,
          response: { ids: [deviceId], status: "ERROR", errorCode: "valueOutOfRange" },
        };
      }
      const updated = store.setGradientColor(deviceId, hsv.hue, hsv.saturation, hsv.value);
      bridgeHub.broadcast({
        type: "SET_GRADIENT_COLOR",
        gradientId: rawGradientId,
        hue: hsv.hue,
        saturation: hsv.saturation,
        value: hsv.value,
      });
      return {
        mutatedState: true,
        response: {
          ids: [deviceId],
          status: "SUCCESS",
          states: { online: true, ...updated },
        },
      };
    }

    default:
      return {
        mutatedState: false,
        response: { ids: [deviceId], status: "ERROR", errorCode: "functionNotSupported" },
      };
  }
}

function extractHsvColor(
  colorParam: Record<string, unknown> | undefined
): { hue: number; saturation: number; value: number } | null {
  if (!colorParam) return null;

  const hsvObj = (colorParam.spectrumHSV || colorParam.spectrumHsv) as
    | { hue?: number; saturation?: number; value?: number }
    | undefined;
  if (hsvObj && typeof hsvObj.hue === "number") {
    return {
      hue: hsvObj.hue,
      saturation: typeof hsvObj.saturation === "number" ? hsvObj.saturation : 1,
      value: typeof hsvObj.value === "number" ? hsvObj.value : 1,
    };
  }

  if (typeof colorParam.spectrumRGB === "number") {
    return rgbIntToHsv(colorParam.spectrumRGB);
  }

  return null;
}

function rgbIntToHsv(rgb: number): { hue: number; saturation: number; value: number } {
  const r = ((rgb >> 16) & 0xff) / 255;
  const g = ((rgb >> 8) & 0xff) / 255;
  const b = (rgb & 0xff) / 255;

  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  const delta = max - min;

  let hue = 0;
  if (delta !== 0) {
    if (max === r) {
      hue = 60 * (((g - b) / delta) % 6);
    } else if (max === g) {
      hue = 60 * ((b - r) / delta + 2);
    } else {
      hue = 60 * ((r - g) / delta + 4);
    }
  }
  if (hue < 0) hue += 360;

  const saturation = max === 0 ? 0 : delta / max;
  return { hue, saturation, value: max };
}
