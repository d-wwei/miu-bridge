import assert from "node:assert/strict";
import { test } from "node:test";
import { Phone } from "../miu-bridge.mjs";

test("bulk package lookup matches individual exact lookups against the same inventory", async () => {
  for (let count = 0; count < 75; count++) {
    const apps = Array.from({ length: count }, (_, i) => ({
      label: "App", package: "com.example.p" + i, ...(i % 2 ? { blocked: true } : {}),
    }));
    let calls = 0;
    const phone = new Phone({ transport: async (tool, args) => {
      assert.equal(tool, "phone_apps");
      assert.deepEqual(args, {});
      calls++;
      return { data: { apps } };
    } });
    const names = Array.from({length: count * 2}, (_, i) => "com.example.p" + ((i * 13) % (count + 3)));
    assert.deepEqual(await phone.appsByPackage(names), names.map(n => apps.find(a => a.package === n) ?? null));
    assert.equal(calls, names.length ? 1 : 0);
  }
});
