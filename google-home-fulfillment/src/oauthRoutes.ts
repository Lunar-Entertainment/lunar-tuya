import { Router, Request, Response } from "express";
import { randomBytes, timingSafeEqual } from "node:crypto";
import { FulfillmentConfig } from "./config.js";

const AUTH_CODE_TTL_MS = 5 * 60 * 1000;

export function createOAuthRouter(config: FulfillmentConfig): Router {
  const router = Router();
  const pendingCodes = new Map<string, number>();

  router.get("/oauth/authorize", (req: Request, res: Response) => {
    const redirectUri = String(req.query.redirect_uri || "");
    const state = String(req.query.state || "");
    const clientId = String(req.query.client_id || "");

    if (!isAllowedRedirectUri(redirectUri)) {
      res.status(400).json({ error: "invalid_request", error_description: "Invalid redirect_uri" });
      return;
    }

    if (clientId && config.oauthClientId && !safeEqual(clientId, config.oauthClientId)) {
      res.status(400).json({ error: "unauthorized_client" });
      return;
    }

    if (req.query.auto === "true") {
      const code = issueAuthCode(pendingCodes);
      const target = buildRedirectUrl(redirectUri, code, state);
      res.redirect(302, target);
      return;
    }

    const escapedRedirect = escapeHtml(redirectUri);
    const escapedState = escapeHtml(state);
    res.setHeader("Content-Type", "text/html; charset=utf-8").send(`<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>Link Lunar Tuya with Google Home</title>
  <style>
    body { font-family: system-ui, sans-serif; background: #090d16; color: #f4f7ff; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; }
    .card { background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.16); border-radius: 20px; padding: 28px; max-width: 380px; }
    button { background: #22d3ee; color: #061018; border: 0; border-radius: 12px; padding: 12px 18px; font-weight: 700; width: 100%; cursor: pointer; margin-top: 16px; }
  </style>
</head>
<body>
  <div class="card">
    <h2>Lunar Tuya Smart Lighting</h2>
    <p>Authorize Google Home to discover your Pre-Shortcuts and Rotating Gradients.</p>
    <form method="POST" action="/oauth/authorize">
      <input type="hidden" name="redirect_uri" value="${escapedRedirect}" />
      <input type="hidden" name="state" value="${escapedState}" />
      <button type="submit">Link Google Home Account</button>
    </form>
  </div>
</body>
</html>`);
  });

  router.post("/oauth/authorize", (req: Request, res: Response) => {
    const redirectUri = String(req.body?.redirect_uri || "");
    const state = String(req.body?.state || "");
    if (!isAllowedRedirectUri(redirectUri)) {
      res.status(400).json({ error: "invalid_request", error_description: "Invalid redirect_uri" });
      return;
    }
    const code = issueAuthCode(pendingCodes);
    res.redirect(302, buildRedirectUrl(redirectUri, code, state));
  });

  router.post("/oauth/token", (req: Request, res: Response) => {
    const grantType = String(req.body?.grant_type || "");
    const { clientId, clientSecret } = extractClientCredentials(req);

    if (
      !safeEqual(clientId, config.oauthClientId) ||
      !safeEqual(clientSecret, config.oauthClientSecret)
    ) {
      res.status(401).json({ error: "invalid_client" });
      return;
    }

    if (grantType === "authorization_code") {
      const code = String(req.body?.code || "");
      if (!consumeAuthCode(pendingCodes, code)) {
        res.status(400).json({ error: "invalid_grant" });
        return;
      }
      res.json({
        token_type: "Bearer",
        access_token: config.oauthAccessToken,
        refresh_token: config.oauthRefreshToken,
        expires_in: 3600,
      });
      return;
    }

    if (grantType === "refresh_token") {
      const refreshToken = String(req.body?.refresh_token || "");
      if (!safeEqual(refreshToken, config.oauthRefreshToken)) {
        res.status(400).json({ error: "invalid_grant" });
        return;
      }
      res.json({
        token_type: "Bearer",
        access_token: config.oauthAccessToken,
        expires_in: 3600,
      });
      return;
    }

    res.status(400).json({ error: "unsupported_grant_type" });
  });

  return router;
}

function extractClientCredentials(req: Request): { clientId: string; clientSecret: string } {
  const auth = req.headers.authorization || "";
  if (auth.startsWith("Basic ")) {
    try {
      const decoded = Buffer.from(auth.slice(6).trim(), "base64").toString("utf8");
      const sep = decoded.indexOf(":");
      if (sep >= 0) {
        return {
          clientId: decoded.slice(0, sep),
          clientSecret: decoded.slice(sep + 1),
        };
      }
    } catch {
      return { clientId: "", clientSecret: "" };
    }
  }
  return {
    clientId: String(req.body?.client_id || ""),
    clientSecret: String(req.body?.client_secret || ""),
  };
}

function safeEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

function isAllowedRedirectUri(raw: string): boolean {
  if (!raw) return false;
  try {
    const parsed = new URL(raw);
    if (parsed.protocol === "https:") return true;
    return (
      parsed.protocol === "http:" &&
      (parsed.hostname === "localhost" || parsed.hostname === "127.0.0.1")
    );
  } catch {
    return false;
  }
}

function pruneExpiredCodes(pendingCodes: Map<string, number>, now = Date.now()): void {
  for (const [code, expiresAt] of pendingCodes.entries()) {
    if (expiresAt <= now) {
      pendingCodes.delete(code);
    }
  }
}

function issueAuthCode(pendingCodes: Map<string, number>): string {
  const now = Date.now();
  pruneExpiredCodes(pendingCodes, now);
  const code = randomBytes(16).toString("hex");
  pendingCodes.set(code, now + AUTH_CODE_TTL_MS);
  return code;
}

function consumeAuthCode(pendingCodes: Map<string, number>, code: string): boolean {
  const now = Date.now();
  pruneExpiredCodes(pendingCodes, now);
  if (!code) return false;
  const expiresAt = pendingCodes.get(code);
  if (!expiresAt) return false;
  pendingCodes.delete(code);
  return expiresAt > now;
}

function buildRedirectUrl(redirectUri: string, code: string, state: string): string {
  const url = new URL(redirectUri);
  url.searchParams.set("code", code);
  if (state) {
    url.searchParams.set("state", state);
  }
  return url.toString();
}

function escapeHtml(text: string): string {
  return text
    .replaceAll("&", "&amp;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;");
}
