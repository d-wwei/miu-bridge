import assert from "node:assert/strict";
import { Buffer } from "node:buffer";
import { test } from "node:test";
import { Phone } from "../miu-bridge.mjs";

test("screenshots preserve every byte, including empty, padded and unpadded images", async (t) => {
  let encoded;
  t.mock.method(globalThis, "fetch", async () => ({
    ok: true, headers: { get: () => null },
    text: async () => JSON.stringify({ result: { content: [{ type: "image", data: encoded }] } }),
  }));
  const phone = new Phone({ url: "http://localhost/mcp", token: "fixture", e2e: false, retries: 0 });
  let seed = 73571;
  function next() {
    seed = (Math.imul(1664525, seed) + 1013904223) >>> 0;
    return seed;
  }
  for (const buffer of [Buffer, undefined]) {
    const saved = globalThis.Buffer;
    try {
      globalThis.Buffer = buffer;
      for (const size of [0, 1, 2, 3, 32767, 32768, 32769, ...Array.from({ length: 60 }, () => next() % 8192)]) {
        const expected = Uint8Array.from({ length: size }, () => next() >>> 24);
        const padded = Buffer.from(expected).toString("base64");
        for (const form of [padded, padded.replace(/=+$/, ""), padded.replace(/.{64}/g, "$&\n")]) {
          encoded = form;
          const { jpeg } = await phone.screenshot();
          assert.deepEqual(jpeg, expected);
          assert.equal(jpeg.buffer.byteLength, size);
        }
      }
      for (encoded of ["A", "#", "A=BC", "AA==!"]) await assert.rejects(phone.screenshot());
    } finally {
      globalThis.Buffer = saved;
    }
  }
});
