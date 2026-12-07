import express, { Express, NextFunction, Request, Response } from "express";
import { timingSafeEqual } from "node:crypto";
import http, { Server as HttpServer } from "node:http";
import { BridgeHub } from "./bridgeHub.js";
import { FulfillmentConfig, loadConfig } from "./config.js";
import { GoogleHomeGraphClient, HomeGraphClient } from "./homeGraphClient.js";
import { CatalogSyncPayload, StateReportPayload } from "./models.js";
import { createOAuthRouter } from "./oauthRoutes.js";
import { createSmartHomeRouterHandler } from "./smartHomeHandlers.js";
import { SmartHomeStateStore } from "./stateStore.js";

function safeTokenEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

export interface FulfillmentServerHandle {
  app: Express;
  server: HttpServer;
  config: FulfillmentConfig;
  store: SmartHomeStateStore;
  bridgeHub: BridgeHub;
  homeGraph: HomeGraphClient;
  close: () => Promise<void>;
}

export interface CreateFulfillmentOptions {
  config?: Partial<FulfillmentConfig>;
  homeGraphClient?: HomeGraphClient;
}

export function createFulfillmentServer(
  options: CreateFulfillmentOptions = {}
): FulfillmentServerHandle {
  const config = loadConfig(options.config);
  const store = new SmartHomeStateStore(config.agentUserId);
  const homeGraph =
    options.homeGraphClient ?? new GoogleHomeGraphClient(config.googleServiceAccountPath);

  const app = express();
  app.use(express.json({ limit: "1mb" }));
  app.use(express.urlencoded({ extended: true }));

  const server = http.createServer(app);
  const bridgeHub = new BridgeHub(server, config.bridgeSecret);

  const requireBridgeAuth = (req: Request, res: Response, next: NextFunction): void => {
    if (!config.bridgeSecret) {
      next();
      return;
    }
    const authHeader = req.headers.authorization || "";
    const bearer = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    const altHeader = String(req.headers["x-bridge-token"] || "").trim();
    if (
      !safeTokenEqual(bearer, config.bridgeSecret) &&
      !safeTokenEqual(altHeader, config.bridgeSecret)
    ) {
      res.status(401).json({ error: "unauthorized_bridge" });
      return;
    }
    next();
  };

  app.get("/health", (_req: Request, res: Response) => {
    res.json({
      ok: true,
      linked: store.isLinked(),
      connectedClients: bridgeHub.connectedCount(),
      shortcuts: store.getShortcuts().length,
      gradients: store.getGradients().length,
    });
  });

  app.get("/api/catalog", requireBridgeAuth, (_req: Request, res: Response) => {
    res.json({
      shortcuts: store.getShortcuts(),
      gradients: store.getGradients(),
      devices: store.toSyncDevices(),
      states: store.getAllDeviceStates(),
    });
  });

  app.post("/api/catalog/sync", requireBridgeAuth, async (req: Request, res: Response) => {
    const payload = req.body as CatalogSyncPayload | undefined;
    if (!payload || !Array.isArray(payload.shortcuts) || !Array.isArray(payload.gradients)) {
      res.status(400).json({ error: "Expected { shortcuts: [], gradients: [] }" });
      return;
    }

    const devices = store.replaceCatalog(payload);
    const requestSync = await homeGraph
      .requestSync(store.agentUserId)
      .catch((err: unknown) => ({
        sent: false,
        skippedReason: err instanceof Error ? err.message : "requestSync_failed",
      }));

    res.json({
      ok: true,
      syncedDevices: devices.length,
      requestSync,
    });
  });

  app.post("/api/state/report", requireBridgeAuth, async (req: Request, res: Response) => {
    const payload = req.body as StateReportPayload | undefined;
    if (
      !payload ||
      typeof payload.states !== "object" ||
      payload.states === null ||
      Array.isArray(payload.states)
    ) {
      res.status(400).json({ error: "Expected { states: { ... } }" });
      return;
    }

    const updated = store.applyReportStates(payload.states);
    const reportedKeys = Object.keys(updated);
    const reportState =
      reportedKeys.length > 0
        ? await homeGraph
            .reportStateAndNotification(
              store.agentUserId,
              `report_${Date.now()}`,
              store.getAllDeviceStates()
            )
            .catch((err: unknown) => ({
              sent: false,
              skippedReason: err instanceof Error ? err.message : "reportState_failed",
            }))
        : { sent: false, skippedReason: "no_matching_devices" };

    res.json({
      ok: true,
      reportedKeys,
      reportState,
    });
  });

  app.use(createOAuthRouter(config));
  app.post("/smarthome", createSmartHomeRouterHandler(config, store, bridgeHub, homeGraph));

  const close = async (): Promise<void> => {
    await bridgeHub.close();
    if (server.listening) {
      await new Promise<void>((resolve, reject) => {
        server.close((err) => (err ? reject(err) : resolve()));
      });
    }
  };

  return {
    app,
    server,
    config,
    store,
    bridgeHub,
    homeGraph,
    close,
  };
}
