import { GoogleAuth } from "google-auth-library";
import { DeviceRuntimeState } from "./models.js";

export interface HomeGraphResult {
  sent: boolean;
  skippedReason?: string;
}

export interface HomeGraphClient {
  requestSync(agentUserId: string): Promise<HomeGraphResult>;
  reportStateAndNotification(
    agentUserId: string,
    requestId: string,
    states: Record<string, DeviceRuntimeState>
  ): Promise<HomeGraphResult>;
}

export class GoogleHomeGraphClient implements HomeGraphClient {
  private readonly serviceAccountPath: string;
  private auth: GoogleAuth | null = null;

  constructor(serviceAccountPath: string) {
    this.serviceAccountPath = serviceAccountPath.trim();
  }

  private getAuth(): GoogleAuth | null {
    if (!this.serviceAccountPath) {
      return null;
    }
    if (!this.auth) {
      this.auth = new GoogleAuth({
        keyFile: this.serviceAccountPath,
        scopes: ["https://www.googleapis.com/auth/homegraph"],
      });
    }
    return this.auth;
  }

  public async requestSync(agentUserId: string): Promise<HomeGraphResult> {
    const auth = this.getAuth();
    if (!auth) {
      return { sent: false, skippedReason: "GOOGLE_APPLICATION_CREDENTIALS not configured" };
    }
    const client = await auth.getClient();
    await client.request({
      url: "https://homegraph.googleapis.com/v1/devices:requestSync",
      method: "POST",
      data: {
        agentUserId,
        async: false,
      },
    });
    return { sent: true };
  }

  public async reportStateAndNotification(
    agentUserId: string,
    requestId: string,
    states: Record<string, DeviceRuntimeState>
  ): Promise<HomeGraphResult> {
    const auth = this.getAuth();
    if (!auth) {
      return { sent: false, skippedReason: "GOOGLE_APPLICATION_CREDENTIALS not configured" };
    }
    const formattedStates: Record<string, Record<string, unknown>> = {};
    for (const [deviceId, st] of Object.entries(states)) {
      formattedStates[deviceId] = {
        online: true,
        on: st.on,
        brightness: st.brightness,
        ...(st.color ? { color: st.color } : {}),
      };
    }

    const client = await auth.getClient();
    await client.request({
      url: "https://homegraph.googleapis.com/v1/devices:reportStateAndNotification",
      method: "POST",
      data: {
        requestId,
        agentUserId,
        payload: {
          devices: {
            states: formattedStates,
          },
        },
      },
    });
    return { sent: true };
  }
}
