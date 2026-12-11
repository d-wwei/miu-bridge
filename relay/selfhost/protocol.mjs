/** Wire limits shared by the hosted and self-hosted relays. */
export const DEVICE_ID = /^[A-Za-z0-9_-]{22,64}$/;
export const HARDWARE_ID = /^[A-Za-z0-9_-]{32,64}$/;
export const MAX_PENDING = 32; // requests waiting on one phone; it runs one at a time
export const REQUEST_TIMEOUT_MS = 10 * 60_000; // tool calls can wait for the owner (handoff)
export const MAX_BODY = 1 << 20;
export const MAX_NEW_PHONES_PER_DAY = 30; // from one address; carrier networks put many owners behind one
export const KEEPALIVE_MS = 120_000;

/** @param {number} seconds */
export function keepaliveMs(seconds) {
  return seconds ? Math.min(Math.max(seconds, 30), 900) * 1000 : KEEPALIVE_MS;
}

/** @param {string} body
 * @returns {{id: unknown, sealed?: boolean} | null} The call to meter, including opaque encrypted calls.
 */
export function toolCall(body) {
  // End-to-end encrypted: nothing in it can be read here, so every such request counts as a call.
  if (body.startsWith("e1.")) return { id: null, sealed: true };
  if (!body.includes("tools/call")) return null;
  try {
    const v = JSON.parse(body);
    return v && typeof v === "object" && v.method === "tools/call" ? { id: v.id ?? null } : null;
  } catch { return null; }
}

/** @param {{id: unknown, sealed?: boolean}} rpc
 * @param {{used: number, limit: number, month: string}} usage
 * @returns {[number, object]} HTTP status and the response for this request.
 */
export function quotaExceeded(rpc, usage) {
  const message = `This phone has used its ${usage.limit} remote tool calls for ${usage.month}. ` +
    "Agents on the phone's own Wi-Fi are not limited; remote use continues next month.";
  // An encrypted request cannot be answered in kind from here: the status says it instead.
  if (rpc.sealed) return [402, { error: "this phone has used its remote tool calls for this month", code: "quota_exceeded" }];
  return [200, { jsonrpc: "2.0", id: rpc.id, result: { isError: true, content: [{ type: "text", text: `${message} [code: quota_exceeded]` }],
    structuredContent: { code: "quota_exceeded", message, used: usage.used, limit: usage.limit, month: usage.month } } }];
}
