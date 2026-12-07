export interface CatalogShortcut {
  id: string;
  name: string;
  subtitle?: string;
}

export interface CatalogGradient {
  id: string;
  name: string;
  colors: string[];
  speed?: number;
  smoothness?: number;
  isOn: boolean;
  brightness: number;
  hue: number;
  saturation: number;
  value: number;
}

export interface CatalogSyncPayload {
  shortcuts: CatalogShortcut[];
  gradients: CatalogGradient[];
}

export interface SpectrumHsv {
  hue: number;
  saturation: number;
  value: number;
}

export interface DeviceRuntimeState {
  on: boolean;
  brightness: number;
  color?: {
    spectrumHsv: SpectrumHsv;
  };
}

export interface StateReportPayload {
  states: Record<string, Partial<DeviceRuntimeState>>;
}

export type BridgeCommand =
  | { type: "START_GRADIENT"; gradientId: string; brightness?: number }
  | { type: "STOP_GRADIENT"; gradientId: string }
  | { type: "SET_GRADIENT_BRIGHTNESS"; gradientId: string; brightness: number }
  | { type: "SET_GRADIENT_COLOR"; gradientId: string; hue: number; saturation: number; value: number }
  | { type: "ACTIVATE_SCENE"; shortcutId: string };

export interface SmartHomeInput {
  intent: string;
  payload?: Record<string, unknown>;
}

export interface SmartHomeRequest {
  requestId: string;
  inputs: SmartHomeInput[];
}

export interface SmartHomeSyncDevice {
  id: string;
  type: "action.devices.types.SCENE" | "action.devices.types.LIGHT";
  traits: string[];
  name: {
    defaultNames: string[];
    name: string;
    nicknames: string[];
  };
  willReportState: boolean;
  attributes: Record<string, unknown>;
  deviceInfo: {
    manufacturer: string;
    model: string;
    hwVersion: string;
    swVersion: string;
  };
  customData: Record<string, unknown>;
}
