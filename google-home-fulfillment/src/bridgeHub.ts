import { Server as HttpServer, IncomingMessage } from "node:http";
import { timingSafeEqual } from "node:crypto";
import { WebSocketServer, WebSocket } from "ws";
import { BridgeCommand } from "./models.js";

function safeTokenEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

export class BridgeHub {
  private readonly wss: WebSocketServer;
  private readonly clients = new Set<WebSocket>();
  private readonly bridgeSecret: string;

  constructor(server: HttpServer, bridgeSecret: string) {
    this.bridgeSecret = bridgeSecret.trim();
    this.wss = new WebSocketServer({ server, path: "/ws/bridge" });

    this.wss.on("connection", (ws: WebSocket, req: IncomingMessage) => {
      if (!this.isAuthorized(req)) {
        ws.close(4001, "Unauthorized bridge token");
        return;
      }
      this.clients.add(ws);
      ws.on("close", () => {
        this.clients.delete(ws);
      });
      ws.on("error", () => {
        this.clients.delete(ws);
      });
    });
  }

  private isAuthorized(req: IncomingMessage): boolean {
    if (!this.bridgeSecret) {
      return true;
    }
    try {
      const host = req.headers.host || "localhost";
      const parsedUrl = new URL(req.url || "/ws/bridge", `http://${host}`);
      const queryToken = parsedUrl.searchParams.get("token") || "";
      const authHeader = req.headers.authorization || "";
      const bearerToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
      return (
        safeTokenEqual(queryToken, this.bridgeSecret) ||
        safeTokenEqual(bearerToken, this.bridgeSecret)
      );
    } catch {
      return false;
    }
  }

  public broadcast(command: BridgeCommand): number {
    const payload = JSON.stringify(command);
    let delivered = 0;
    for (const client of this.clients) {
      if (client.readyState === WebSocket.OPEN) {
        client.send(payload);
        delivered += 1;
      }
    }
    return delivered;
  }

  public connectedCount(): number {
    let open = 0;
    for (const client of this.clients) {
      if (client.readyState === WebSocket.OPEN) {
        open += 1;
      }
    }
    return open;
  }

  public async close(): Promise<void> {
    for (const client of this.clients) {
      client.close();
    }
    this.clients.clear();
    await new Promise<void>((resolve) => {
      this.wss.close(() => resolve());
    });
  }
}
