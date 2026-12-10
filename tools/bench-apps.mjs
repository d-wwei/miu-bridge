// Run with MIU_BRIDGE_URL and MIU_BRIDGE_TOKEN. Only reads the phone's app list.
import assert from "node:assert/strict";
import { performance } from "node:perf_hooks";
import { Phone } from "../sdk/miu-bridge.mjs";

const phone = new Phone({ retries: 0 });
const installed = (await phone.apps()).map(app => app.package);
const count = Number(process.argv[2] ?? installed.length);
if (!Number.isSafeInteger(count) || count <= 0) throw new Error("give a positive number of package names");
const names = Array.from({ length: count }, (_, i) => installed[i] ?? `dev.miubridge.benchmark.missing${i}`);
const jobs = {
  async individual() {
    const found = [];
    for (const name of names) found.push((await phone.apps(name)).find(app => app.package === name) ?? null);
    return found;
  },
  async bulk() { return phone.appsByPackage(names); },
  async existingCatalogue() {
    const byName = new Map((await phone.apps()).map(app => [app.package, app]));
    return names.map(name => byName.get(name) ?? null);
  },
};
const samples = { individual: [], bulk: [], existingCatalogue: [] };
for (const order of [Object.keys(jobs), Object.keys(jobs).reverse(), Object.keys(jobs)]) {
  let expected;
  for (const key of order) {
    const start = performance.now();
    const found = await jobs[key]();
    samples[key].push(performance.now() - start);
    if (expected) assert.deepEqual(found, expected);
    expected = found;
  }
}
console.log(JSON.stringify({ lookups: names.length, installedMatches: names.filter(n => installed.includes(n)).length, samplesMs: samples }));
