import {
  CatalogGradient,
  CatalogShortcut,
  CatalogSyncPayload,
  DeviceRuntimeState,
  SmartHomeSyncDevice,
} from "./models.js";

const DEFAULT_SHORTCUTS: CatalogShortcut[] = [
  { id: "sc_aurora", name: "Aurora Loop", subtitle: "Gradient" },
  { id: "sc_sunset", name: "Sunset Ember", subtitle: "Gradient" },
  { id: "sc_focus", name: "Crisp Focus", subtitle: "5400K" },
  { id: "sc_cyber", name: "Cyber Pulse", subtitle: "Color" },
  { id: "sc_lounge", name: "Warm Lounge", subtitle: "2400K" },
  { id: "sc_nebula", name: "Lunar Nebula", subtitle: "Gradient" },
];

const DEFAULT_GRADIENTS: CatalogGradient[] = [
  {
    id: "grad_aurora",
    name: "Aurora Loop",
    colors: ["#7B61FF", "#00E5FF", "#00FFA3"],
    speed: 0.45,
    smoothness: 0.88,
    isOn: false,
    brightness: 85,
    hue: 250,
    saturation: 0.62,
    value: 1,
  },
  {
    id: "grad_sunset",
    name: "Sunset Ember",
    colors: ["#FF5E62", "#FF9966", "#FF3CAC"],
    speed: 0.35,
    smoothness: 0.85,
    isOn: false,
    brightness: 80,
    hue: 358,
    saturation: 0.63,
    value: 1,
  },
  {
    id: "grad_nebula",
    name: "Lunar Nebula",
    colors: ["#8E2DE2", "#4A00E0", "#00D2FF", "#FF4B8B"],
    speed: 0.55,
    smoothness: 0.92,
    isOn: false,
    brightness: 90,
    hue: 272,
    saturation: 0.8,
    value: 0.89,
  },
];

export class SmartHomeStateStore {
  public readonly agentUserId: string;
  private linked = true;
  private shortcuts: CatalogShortcut[] = [...DEFAULT_SHORTCUTS];
  private gradients: CatalogGradient[] = [...DEFAULT_GRADIENTS];
  private states = new Map<string, DeviceRuntimeState>();

  constructor(agentUserId: string) {
    this.agentUserId = agentUserId;
    this.rebuildStatesFromGradients();
  }

  private rebuildStatesFromGradients(): void {
    const nextStates = new Map<string, DeviceRuntimeState>();
    for (const gradient of this.gradients) {
      const id = gradientDeviceId(gradient.id);
      const prev = this.states.get(id);
      nextStates.set(id, {
        on: gradient.isOn ?? prev?.on ?? false,
        brightness: clampBrightness(gradient.brightness ?? prev?.brightness ?? 85),
        color: {
          spectrumHsv: {
            hue: gradient.hue ?? prev?.color?.spectrumHsv.hue ?? 240,
            saturation: clampUnit(gradient.saturation ?? prev?.color?.spectrumHsv.saturation ?? 0.8),
            value: clampUnit(gradient.value ?? prev?.color?.spectrumHsv.value ?? 0.9),
          },
        },
      });
    }
    this.states = nextStates;
  }

  public isLinked(): boolean {
    return this.linked;
  }

  public setLinked(linked: boolean): void {
    this.linked = linked;
  }

  public getShortcuts(): CatalogShortcut[] {
    return [...this.shortcuts];
  }

  public getGradients(): CatalogGradient[] {
    return [...this.gradients];
  }

  public hasScene(deviceId: string): boolean {
    const rawId = deviceId.replace(/^scene:/, "");
    return this.shortcuts.some((s) => s.id === rawId);
  }

  public hasGradient(deviceId: string): boolean {
    const rawId = deviceId.replace(/^gradient:/, "");
    return this.gradients.some((g) => g.id === rawId);
  }

  public replaceCatalog(payload: CatalogSyncPayload): SmartHomeSyncDevice[] {
    this.linked = true;
    this.shortcuts = Array.isArray(payload.shortcuts) ? [...payload.shortcuts] : [];
    this.gradients = Array.isArray(payload.gradients) ? [...payload.gradients] : [];
    this.rebuildStatesFromGradients();
    return this.toSyncDevices();
  }

  public toSyncDevices(): SmartHomeSyncDevice[] {
    const sceneDevices: SmartHomeSyncDevice[] = this.shortcuts.map((sc) => ({
      id: sceneDeviceId(sc.id),
      type: "action.devices.types.SCENE",
      traits: ["action.devices.traits.Scene"],
      name: {
        defaultNames: [sc.name],
        name: sc.name,
        nicknames: [sc.name],
      },
      willReportState: false,
      attributes: {
        sceneReversible: false,
      },
      deviceInfo: {
        manufacturer: "Lunar Entertainment",
        model: "Lunar Pre-Shortcut",
        hwVersion: "1.0",
        swVersion: "1.0",
      },
      customData: {
        kind: "shortcut",
        shortcutId: sc.id,
        subtitle: sc.subtitle ?? "",
      },
    }));

    const gradientDevices: SmartHomeSyncDevice[] = this.gradients.map((g) => ({
      id: gradientDeviceId(g.id),
      type: "action.devices.types.LIGHT",
      traits: [
        "action.devices.traits.OnOff",
        "action.devices.traits.Brightness",
        "action.devices.traits.ColorSetting",
      ],
      name: {
        defaultNames: [`${g.name} Gradient`],
        name: g.name,
        nicknames: [g.name, `${g.name} Loop`],
      },
      willReportState: true,
      attributes: {
        colorModel: "hsv",
        commandOnlyColorSetting: false,
      },
      deviceInfo: {
        manufacturer: "Lunar Entertainment",
        model: "Lunar Rotating Gradient",
        hwVersion: "1.0",
        swVersion: "1.0",
      },
      customData: {
        kind: "gradient",
        gradientId: g.id,
        colors: g.colors,
      },
    }));

    return [...sceneDevices, ...gradientDevices];
  }

  public queryDevice(deviceId: string): Record<string, unknown> {
    if (deviceId.startsWith("scene:") && this.hasScene(deviceId)) {
      return {
        online: true,
        status: "SUCCESS",
      };
    }

    const state = this.states.get(deviceId);
    if (state) {
      return {
        online: true,
        status: "SUCCESS",
        on: state.on,
        brightness: state.brightness,
        ...(state.color ? { color: state.color } : {}),
      };
    }

    return {
      online: false,
      status: "ERROR",
      errorCode: "deviceNotFound",
    };
  }

  public getGradientState(deviceId: string): DeviceRuntimeState | undefined {
    return this.states.get(deviceId);
  }

  public setGradientOn(deviceId: string, on: boolean): DeviceRuntimeState | undefined {
    const existing = this.states.get(deviceId);
    if (!existing) return undefined;

    if (on) {
      for (const [id, st] of this.states.entries()) {
        if (id !== deviceId && st.on) {
          this.states.set(id, { ...st, on: false });
        }
      }
    }

    const next: DeviceRuntimeState = { ...existing, on };
    this.states.set(deviceId, next);
    return next;
  }

  public setGradientBrightness(deviceId: string, brightness: number): DeviceRuntimeState | undefined {
    const existing = this.states.get(deviceId);
    if (!existing) return undefined;

    const clamped = clampBrightness(brightness);
    for (const [id, st] of this.states.entries()) {
      if (id !== deviceId && st.on) {
        this.states.set(id, { ...st, on: false });
      }
    }

    const next: DeviceRuntimeState = {
      ...existing,
      on: true,
      brightness: clamped,
    };
    this.states.set(deviceId, next);
    return next;
  }

  public setGradientColor(
    deviceId: string,
    hue: number,
    saturation: number,
    value: number
  ): DeviceRuntimeState | undefined {
    const existing = this.states.get(deviceId);
    if (!existing) return undefined;

    for (const [id, st] of this.states.entries()) {
      if (id !== deviceId && st.on) {
        this.states.set(id, { ...st, on: false });
      }
    }

    const clampedHue = Number.isFinite(hue) ? ((hue % 360) + 360) % 360 : 0;
    const clampedVal = clampUnit(value);
    const next: DeviceRuntimeState = {
      on: true,
      brightness: clampBrightness(Math.round(clampedVal * 100)),
      color: {
        spectrumHsv: {
          hue: clampedHue,
          saturation: clampUnit(saturation),
          value: clampedVal,
        },
      },
    };
    this.states.set(deviceId, next);
    return next;
  }

  public applyReportStates(incoming: Record<string, Partial<DeviceRuntimeState>>): Record<string, DeviceRuntimeState> {
    const updated: Record<string, DeviceRuntimeState> = {};
    for (const [deviceId, patch] of Object.entries(incoming)) {
      const existing = this.states.get(deviceId);
      if (!existing || !patch || typeof patch !== "object") continue;
      const incomingHue = patch.color?.spectrumHsv?.hue;
      const merged: DeviceRuntimeState = {
        on: typeof patch.on === "boolean" ? patch.on : existing.on,
        brightness:
          typeof patch.brightness === "number" && Number.isFinite(patch.brightness)
            ? clampBrightness(patch.brightness)
            : existing.brightness,
        color: patch.color?.spectrumHsv
          ? {
              spectrumHsv: {
                hue:
                  typeof incomingHue === "number" && Number.isFinite(incomingHue)
                    ? ((incomingHue % 360) + 360) % 360
                    : existing.color?.spectrumHsv.hue ?? 0,
                saturation: clampUnit(
                  patch.color.spectrumHsv.saturation,
                  existing.color?.spectrumHsv.saturation ?? 1
                ),
                value: clampUnit(
                  patch.color.spectrumHsv.value,
                  existing.color?.spectrumHsv.value ?? 1
                ),
              },
            }
          : existing.color,
      };
      this.states.set(deviceId, merged);
      updated[deviceId] = merged;
    }
    return updated;
  }

  public getAllDeviceStates(): Record<string, DeviceRuntimeState> {
    const out: Record<string, DeviceRuntimeState> = {};
    for (const [id, state] of this.states.entries()) {
      out[id] = state;
    }
    return out;
  }
}

export function sceneDeviceId(shortcutId: string): string {
  return shortcutId.startsWith("scene:") ? shortcutId : `scene:${shortcutId}`;
}

export function gradientDeviceId(gradientId: string): string {
  return gradientId.startsWith("gradient:") ? gradientId : `gradient:${gradientId}`;
}

function clampBrightness(value: number, fallback = 85): number {
  if (!Number.isFinite(value)) return fallback;
  return Math.max(1, Math.min(100, Math.round(value)));
}

function clampUnit(value: number, fallback = 1): number {
  if (!Number.isFinite(value)) return fallback;
  return Math.max(0, Math.min(1, value));
}
