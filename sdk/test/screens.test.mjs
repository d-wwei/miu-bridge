import assert from "node:assert/strict";
import fs from "node:fs";
import vm from "node:vm";
import { test } from "node:test";
import { Phone, Screen } from "../miu-bridge.mjs";

// Run the same prelude ScriptRunner passes to Android's WebView.
const runner = fs.readFileSync(new URL("../../app/src/main/java/dev/miubridge/core/ScriptRunner.kt", import.meta.url), "utf8");
const prelude = runner.match(/private val PRELUDE = """([\s\S]*?)"""\.trimIndent\(\)/)[1];
const sandbox = vm.createContext({});
vm.runInContext(prelude, sandbox);

test("host and on-phone searches return only element rows, regardless of a RegExp's history", () => {
  for (let i = 1; i <= 75; i++) {
    const snapshot = `display 4\n-- window 1 "match [e999]"\n  [e${i}] button "match"`;
    for (const flags of ["", "g", "i", "gi", "y", "gy"]) {
      const source = flags.includes("y") ? ".*match" : "match";
      const pattern = new RegExp(source, flags);
      pattern.lastIndex = i;
      const screen = new Screen({ snapshot });
      assert.equal(screen.find(pattern), "e" + i);
      assert.equal(pattern.lastIndex, i);
      Object.assign(sandbox, { snapshot, source, flags, index: i });
      assert.equal(vm.runInContext(`(() => {
        const re = new RegExp(source, flags);
        re.lastIndex = index;
        const ref = __screen({snapshot}).find(re);
        return re.lastIndex === index && ref;
      })()`, sandbox), "e" + i);
    }
  }
});

test("on-phone batch lookup reads the inventory once and preserves missing and repeated names", () => {
  for (let i = 0; i <= 30; i++) {
    let calls = 0;
    const apps = [{ package: "p", blocked: true, label: "P" }];
    Object.assign(sandbox, {
      names: Array.from({length: i}, (_, j) => j % 2 ? "__proto__" : "p"),
      __pb: {call(name) { calls++; assert.equal(name, "phone_apps"); return JSON.stringify({ok:true,result:{apps}}); }},
    });
    const result = JSON.parse(vm.runInContext("JSON.stringify(phone.appsByPackage(names))", sandbox));
    assert.deepEqual(result, sandbox.names.map(n => n === "p" ? apps[0] : null));
    assert.equal(calls, i ? 1 : 0);
  }
});

test("host and on-phone taps forward destination hints and preserve coordinate inputs", async () => {
  for (const target of ["e1", Object.freeze({ x: 13, y: 17 })]) {
    for (const opts of [undefined, { screenshot: true }, { readyWhen: "id=back", screenshot: true }]) {
      const expected = typeof target === "string" ? { ref: target } : { ...target };
      if (opts?.screenshot) expected.screenshot = true;
      if (opts?.readyWhen) expected.ready_when = opts.readyWhen;
      const check = (name, args) => {
        assert.equal(name, "phone_tap");
        assert.deepEqual(args, expected);
      };
      const host = new Phone({ transport: async (name, args) => { check(name, args); return { data: {} }; } });
      await host.tap(target, opts);
      Object.assign(sandbox, { target, opts, __pb: { call(name, json) {
        check(name, JSON.parse(json));
        return JSON.stringify({ ok: true, result: {} });
      } } });
      vm.runInContext("phone.tap(target, opts)", sandbox);
    }
  }
});
