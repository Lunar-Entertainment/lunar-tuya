import { AddressInfo } from "node:net";
import request from "supertest";
import { afterEach, describe, expect, it, vi } from "vitest";
import { WebSocket } from "ws";
import { createFulfillmentServer, FulfillmentServerHandle } from "../src/app.js";
import { HomeGraphClient } from "../src/homeGraphClient.js";
import { BridgeCommand, DeviceRuntimeState } from "../src/models.js";

function createMockHomeGraph(): HomeGraphClient & {
  requestSyncCalls: string[];
  reportCalls: Array<{ agentUserId: string; states: Record<string, DeviceRuntimeState> }>;
} {
  const requestSyncCalls: string[] = [];
  const reportCalls: Array<{ agentUserId: string; states: Record<string, DeviceRuntimeState> }> = [];
  return {
    requestSyncCalls,
    reportCalls,
    requestSync: vi.fn(async (agentUserId: string) => {
      requestSyncCalls.push(agentUserId);
      return { sent: true };
    }),
    reportStateAndNotification: vi.fn(async (agentUserId, _requestId, states) => {
      reportCalls.push({ agentUserId, states });
      return { sent: true };
    }),
  };
}

describe("Lunar Tuya Google Smart Home Fulfillment & Bridge", () => {
  const activeHandles: FulfillmentServerHandle[] = [];

  afterEach(async () => {
    while (activeHandles.length > 0) {
      const handle = activeHandles.pop();
      if (handle) {
        await handle.close();
      }
    }
  });

  function startTestServer(mockGraph = createMockHomeGraph()) {
    const handle = createFulfillmentServer({
      config: {
        bridgeSecret: "test-bridge-secret",
        oauthAccessToken: "test-oauth-access",
        oauthRefreshToken: "test-oauth-refresh",
        oauthClientId: "test-client",
        oauthClientSecret: "test-secret",
      },
      homeGraphClient: mockGraph,
    });
    activeHandles.push(handle);
    return { handle, mockGraph };
  }

  it("handles SYNC returning Pre-Shortcuts as SCENE and Gradients as LIGHT devices", async () => {
    const { handle } = startTestServer();
    const res = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-sync-1",
        inputs: [{ intent: "action.devices.SYNC" }],
      });

    expect(res.status).toBe(200);
    expect(res.body.requestId).toBe("req-sync-1");
    expect(res.body.payload.agentUserId).toBe("lunar-tuya-user");

    const devices = res.body.payload.devices as Array<{
      id: string;
      type: string;
      traits: string[];
    }>;
    const scenes = devices.filter((d) => d.type === "action.devices.types.SCENE");
    const lights = devices.filter((d) => d.type === "action.devices.types.LIGHT");

    expect(scenes.length).toBeGreaterThanOrEqual(2);
    expect(scenes[0].id.startsWith("scene:")).toBe(true);
    expect(scenes[0].traits).toContain("action.devices.traits.Scene");

    expect(lights.length).toBeGreaterThanOrEqual(2);
    expect(lights[0].id.startsWith("gradient:")).toBe(true);
    expect(lights[0].traits).toEqual(
      expect.arrayContaining([
        "action.devices.traits.OnOff",
        "action.devices.traits.Brightness",
        "action.devices.traits.ColorSetting",
      ])
    );
  });

  it("replaces virtual catalog on /api/catalog/sync and triggers Home Graph requestSync", async () => {
    const { handle, mockGraph } = startTestServer();

    const syncCatalogRes = await request(handle.app)
      .post("/api/catalog/sync")
      .set("Authorization", "Bearer test-bridge-secret")
      .send({
        shortcuts: [{ id: "sc_custom_1", name: "Cyber Pink", subtitle: "Solid neon" }],
        gradients: [
          {
            id: "grad_neon_pulse",
            name: "Neon Pulse",
            colors: ["#FF00AA", "#00E5FF"],
            isOn: true,
            brightness: 90,
            hue: 310,
            saturation: 1,
            value: 0.9,
          },
        ],
      });

    expect(syncCatalogRes.status).toBe(200);
    expect(syncCatalogRes.body.syncedDevices).toBe(2);
    expect(mockGraph.requestSyncCalls).toEqual(["lunar-tuya-user"]);

    const smartHomeSync = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-sync-2",
        inputs: [{ intent: "action.devices.SYNC" }],
      });

    const ids = (smartHomeSync.body.payload.devices as Array<{ id: string }>).map((d) => d.id);
    expect(ids).toEqual(["scene:sc_custom_1", "gradient:grad_neon_pulse"]);
  });

  it("relays EXECUTE OnOff, Brightness, Color, and ActivateScene to live Android WebSocket bridge", async () => {
    const { handle, mockGraph } = startTestServer();

    await new Promise<void>((resolve) => {
      handle.server.listen(0, "127.0.0.1", () => resolve());
    });
    const addr = handle.server.address() as AddressInfo;
    const wsUrl = `ws://127.0.0.1:${addr.port}/ws/bridge?token=test-bridge-secret`;

    const received: BridgeCommand[] = [];
    const ws = new WebSocket(wsUrl);
    await new Promise<void>((resolve, reject) => {
      ws.on("open", () => resolve());
      ws.on("error", reject);
    });
    ws.on("message", (data) => {
      received.push(JSON.parse(data.toString()) as BridgeCommand);
    });

    const execOnRes = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-exec-1",
        inputs: [
          {
            intent: "action.devices.EXECUTE",
            payload: {
              commands: [
                {
                  devices: [{ id: "gradient:grad_aurora" }],
                  execution: [{ command: "action.devices.commands.OnOff", params: { on: true } }],
                },
              ],
            },
          },
        ],
      });

    expect(execOnRes.status).toBe(200);
    expect(execOnRes.body.payload.commands[0].status).toBe("SUCCESS");
    expect(mockGraph.reportCalls.length).toBeGreaterThanOrEqual(1);

    await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-exec-2",
        inputs: [
          {
            intent: "action.devices.EXECUTE",
            payload: {
              commands: [
                {
                  devices: [{ id: "gradient:grad_aurora" }],
                  execution: [
                    { command: "action.devices.commands.BrightnessAbsolute", params: { brightness: 60 } },
                  ],
                },
              ],
            },
          },
        ],
      });

    await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-exec-3",
        inputs: [
          {
            intent: "action.devices.EXECUTE",
            payload: {
              commands: [
                {
                  devices: [{ id: "scene:sc_aurora" }],
                  execution: [{ command: "action.devices.commands.ActivateScene", params: {} }],
                },
              ],
            },
          },
        ],
      });

    await new Promise((r) => setTimeout(r, 80));
    ws.close();

    expect(received).toEqual([
      { type: "START_GRADIENT", gradientId: "grad_aurora", brightness: 85 },
      { type: "SET_GRADIENT_BRIGHTNESS", gradientId: "grad_aurora", brightness: 60 },
      { type: "ACTIVATE_SCENE", shortcutId: "sc_aurora" },
    ]);
  });

  it("updates state from Android /api/state/report and reflects it in QUERY + handles DISCONNECT", async () => {
    const { handle } = startTestServer();

    const reportRes = await request(handle.app)
      .post("/api/state/report")
      .set("Authorization", "Bearer test-bridge-secret")
      .send({
        states: {
          "gradient:grad_sunset": {
            on: true,
            brightness: 72,
            color: { spectrumHsv: { hue: 40, saturation: 0.9, value: 0.72 } },
          },
        },
      });
    expect(reportRes.status).toBe(200);
    expect(reportRes.body.reportedKeys).toEqual(["gradient:grad_sunset"]);

    const queryRes = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-query-1",
        inputs: [
          {
            intent: "action.devices.QUERY",
            payload: { devices: [{ id: "gradient:grad_sunset" }] },
          },
        ],
      });

    expect(queryRes.status).toBe(200);
    expect(queryRes.body.payload.devices["gradient:grad_sunset"]).toMatchObject({
      online: true,
      status: "SUCCESS",
      on: true,
      brightness: 72,
    });

    const disconnectRes = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-disc-1",
        inputs: [{ intent: "action.devices.DISCONNECT" }],
      });

    expect(disconnectRes.status).toBe(200);
    expect(handle.store.isLinked()).toBe(false);
  });

  it("completes OAuth authorize redirect and token exchange", async () => {
    const { handle } = startTestServer();

    const authRes = await request(handle.app).get(
      "/oauth/authorize?client_id=test-client&redirect_uri=https://oauth-redirect.googleusercontent.com/r/lunar&state=xyz123&auto=true"
    );
    expect(authRes.status).toBe(302);
    const location = authRes.headers.location as string;
    const redirectUrl = new URL(location);
    const code = redirectUrl.searchParams.get("code");
    expect(code).toBeTruthy();
    expect(redirectUrl.searchParams.get("state")).toBe("xyz123");

    const tokenRes = await request(handle.app)
      .post("/oauth/token")
      .type("form")
      .send({
        grant_type: "authorization_code",
        client_id: "test-client",
        client_secret: "test-secret",
        code,
      });

    expect(tokenRes.status).toBe(200);
    expect(tokenRes.body).toMatchObject({
      token_type: "Bearer",
      access_token: "test-oauth-access",
      refresh_token: "test-oauth-refresh",
    });
  });

  it("rejects empty client credentials, accepts Basic Auth on /oauth/token, and blocks unsafe redirect_uri", async () => {
    const { handle } = startTestServer();

    const unsafeAuthRes = await request(handle.app).get(
      "/oauth/authorize?client_id=test-client&redirect_uri=javascript:alert(1)&auto=true"
    );
    expect(unsafeAuthRes.status).toBe(400);

    const authRes = await request(handle.app).get(
      "/oauth/authorize?client_id=test-client&redirect_uri=https://oauth-redirect.googleusercontent.com/r/lunar&auto=true"
    );
    const code = new URL(authRes.headers.location as string).searchParams.get("code");
    expect(code).toBeTruthy();

    const missingCredsRes = await request(handle.app)
      .post("/oauth/token")
      .type("form")
      .send({ grant_type: "authorization_code", code });
    expect(missingCredsRes.status).toBe(401);

    const basicHeader = Buffer.from("test-client:test-secret", "utf8").toString("base64");
    const basicTokenRes = await request(handle.app)
      .post("/oauth/token")
      .set("Authorization", `Basic ${basicHeader}`)
      .type("form")
      .send({ grant_type: "authorization_code", code });
    expect(basicTokenRes.status).toBe(200);
    expect(basicTokenRes.body.access_token).toBe("test-oauth-access");
  });

  it("rejects non-numeric BrightnessAbsolute without corrupting stored state", async () => {
    const { handle } = startTestServer();

    const execRes = await request(handle.app)
      .post("/smarthome")
      .set("Authorization", "Bearer test-oauth-access")
      .send({
        requestId: "req-nan-1",
        inputs: [
          {
            intent: "action.devices.EXECUTE",
            payload: {
              commands: [
                {
                  devices: [{ id: "gradient:grad_aurora" }],
                  execution: [
                    { command: "action.devices.commands.BrightnessAbsolute", params: { brightness: "oops" } },
                  ],
                },
              ],
            },
          },
        ],
      });

    expect(execRes.status).toBe(200);
    expect(execRes.body.payload.commands[0]).toMatchObject({
      status: "ERROR",
      errorCode: "valueOutOfRange",
    });
    expect(handle.store.getGradientState("gradient:grad_aurora")?.brightness).toBe(85);
  });
});
