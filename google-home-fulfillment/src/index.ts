import "dotenv/config";
import { createFulfillmentServer } from "./app.js";

const handle = createFulfillmentServer();
const { port } = handle.config;

handle.server.listen(port, () => {
  console.log(
    `[lunar-tuya-fulfillment] listening on http://0.0.0.0:${port} (ws path: /ws/bridge)`
  );
});

const shutdown = async () => {
  try {
    await handle.close();
  } finally {
    process.exit(0);
  }
};

process.on("SIGINT", shutdown);
process.on("SIGTERM", shutdown);
