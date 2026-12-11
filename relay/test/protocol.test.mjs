import assert from "node:assert/strict";
import { test } from "node:test";
import { keepaliveMs, toolCall, quotaExceeded } from "../selfhost/protocol.mjs";

test("requested keepalive intervals stay in range and an absent interval takes the default", () => {
  for (const seconds of [...Array.from({ length: 1801 }, (_, i) => i - 200), NaN, Infinity, -Infinity]) {
    const ms = keepaliveMs(seconds);
    assert.equal(ms, !seconds ? 120000 : seconds < 30 ? 30000 : seconds > 900 ? 900000 : seconds * 1000);
  }
});

test("both relays meter tool calls and preserve ids and structured allowance errors", () => {
  for (const id of [null, false, 0, 7, "", "test", [3], { a: 5 }]) {
    for (const method of ["ping", "tools/list", "tools/call", "tools/call/extra"]) {
      const rpc = toolCall(JSON.stringify({ id, method, params: { text: "tools/call" } }));
      if (method !== "tools/call") { assert.equal(rpc, null); continue; }
      assert.deepEqual(rpc, { id });
      const usage = { month: "2026-12", used: 90, limit: 90 };
      const [status, body] = quotaExceeded(rpc, usage);
      const message = "This phone has used its 90 remote tool calls for 2026-12. " +
        "Agents on the phone's own Wi-Fi are not limited; remote use continues next month.";
      assert.equal(status, 200);
      assert.deepEqual(body, { jsonrpc: "2.0", id, result: { isError: true,
        content: [{ type: "text", text: message + " [code: quota_exceeded]" }],
        structuredContent: { code: "quota_exceeded", message, ...usage }
      } });
    }
  }
  for (const text of ["", "{", "tools/call", "null", "[]"]) assert.equal(toolCall(text), null);
  const opaque = toolCall("e1.ciphertext");
  assert.deepEqual(opaque, { id: null, sealed: true });
  assert.deepEqual(quotaExceeded(opaque, { used: 1, month: "2026-12", limit: 1 }),
    [402, { error: "this phone has used its remote tool calls for this month", code: "quota_exceeded" }]);
});
