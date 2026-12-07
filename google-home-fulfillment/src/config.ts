export interface FulfillmentConfig {
  port: number;
  agentUserId: string;
  bridgeSecret: string;
  oauthClientId: string;
  oauthClientSecret: string;
  oauthAccessToken: string;
  oauthRefreshToken: string;
  googleServiceAccountPath: string;
}

export function loadConfig(overrides: Partial<FulfillmentConfig> = {}): FulfillmentConfig {
  return {
    port: overrides.port ?? Number(process.env.PORT || 8080),
    agentUserId: overrides.agentUserId ?? (process.env.AGENT_USER_ID || "lunar-tuya-user"),
    bridgeSecret: overrides.bridgeSecret ?? (process.env.BRIDGE_SECRET || ""),
    oauthClientId: overrides.oauthClientId ?? (process.env.OAUTH_CLIENT_ID || "lunar-tuya-google-home"),
    oauthClientSecret: overrides.oauthClientSecret ?? (process.env.OAUTH_CLIENT_SECRET || "lunar-tuya-dev-secret"),
    oauthAccessToken: overrides.oauthAccessToken ?? (process.env.OAUTH_ACCESS_TOKEN || "lunar-tuya-dev-access-token"),
    oauthRefreshToken: overrides.oauthRefreshToken ?? (process.env.OAUTH_REFRESH_TOKEN || "lunar-tuya-dev-refresh-token"),
    googleServiceAccountPath:
      overrides.googleServiceAccountPath ??
      (process.env.GOOGLE_APPLICATION_CREDENTIALS || process.env.GOOGLE_SERVICE_ACCOUNT_JSON || ""),
  };
}
