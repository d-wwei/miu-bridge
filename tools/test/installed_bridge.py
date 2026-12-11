"""Exercise an installed bridge on a dedicated English Android test device.

Set MIU_BRIDGE_URL to the forwarded local MCP endpoint and MIU_BRIDGE_TOKEN to
the test installation's token. The fixture opens Settings on the background display.
"""
import base64
import json
import os
from pathlib import Path
import re
from statistics import median
import sys
import time
from urllib.error import HTTPError
from urllib.parse import urlsplit
from urllib.request import Request, urlopen
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "sdk"))
from miu_bridge import Phone, PhoneError


def screenshot_request(url, token, request_id):
    body = {"jsonrpc": "2.0", "id": 1, "method": "tools/call", "params": {
        "name": "phone_screenshot", "arguments": {"request_id": request_id},
    }}
    request = Request(url, data=json.dumps(body).encode(), headers={
        "Authorization": "Bearer " + token, "Content-Type": "application/json",
    })
    with urlopen(request, timeout=45) as response:
        result = json.load(response)["result"]
    assert not result.get("isError")
    return result


def jpeg(data):
    return data.startswith(b"\xff\xd8") and data.endswith(b"\xff\xd9")


def exercise(phone, url, token):
    try:
        screenshot_request(url, "invalid-test-fixture", uuid.uuid4().hex)
    except HTTPError as error:
        with error:
            assert error.code == 401, error.code
    else:
        raise AssertionError("The bridge accepted an invalid test token")
    assert "ready" in phone.status()
    package = "com.android.settings"
    entries = phone.apps_by_package([package, "test.does.not.exist", package])
    assert entries[0]["package"] == package and entries[1] is None and entries[0] == entries[2]
    print("PASS status and package inventory", flush=True)

    screen = phone.launch(package)
    categories = ("Network & internet", "Connected devices", "Display", "Accessibility")
    for _ in range(10):
        visible = [name for name in categories if screen.find(re.escape(name))]
        if screen.package == package and len(visible) >= 2:
            break
        time.sleep(0.3)
        screen = phone.snapshot()
    else:
        raise AssertionError("The fixture needs an English Android Settings home screen")
    selector = "text=" + visible[0]
    ref = phone.wait(selector + " >> nth=0").find(re.escape(visible[0]))
    assert ref
    before = phone.screenshot()
    assert jpeg(before.jpeg) and before.width > 0 and before.height > 0
    assert phone.tap(ref).package == package
    for _ in range(10):
        shot = phone.screenshot()
        if shot.jpeg != before.jpeg and phone.snapshot().text != screen.text:
            assert jpeg(shot.jpeg)
            break
        time.sleep(0.15)
    else:
        raise AssertionError("The Settings navigation did not produce new pixels and a new tree")
    phone.key("back")
    assert phone.wait("text=" + visible[1]).find(re.escape(visible[1]))
    print("PASS launch, snapshot, selector wait, tap, changed JPEG and back", flush=True)

    try:
        phone.wait('text="MiuMissingFixtureElement"', timeout_ms=300)
    except PhoneError as error:
        assert error.code == "wait_timeout", error.code
    else:
        raise AssertionError("Missing element matched")

    request_id = uuid.uuid4().hex
    def replay():
        return screenshot_request(url, token, request_id)
    first, repeated = replay(), replay()
    assert "timing" in first["_meta"] and repeated["_meta"]["replayed"]
    assert first["content"] == repeated["content"]
    assert jpeg(base64.b64decode(repeated["content"][1]["data"]))
    print("PASS wait timeout and idempotent screenshot replay", flush=True)
    for name, operation in [("snapshot", phone.snapshot), ("screenshot", phone.screenshot), ("replay", replay)]:
        for _ in range(3):
            operation()
        samples = []
        for _ in range(21):
            start = time.perf_counter_ns()
            operation()
            samples.append((time.perf_counter_ns() - start) / 1e6)
        print(f"{name} n=21 median_ms={median(samples):.3f}", flush=True)


if __name__ == "__main__":
    url, token = os.environ["MIU_BRIDGE_URL"], os.environ["MIU_BRIDGE_TOKEN"]
    if urlsplit(url).hostname not in {"localhost", "127.0.0.1", "::1"}:
        raise ValueError("Use the forwarded loopback endpoint of the test device")
    phone = Phone(url, token, retries=0, timeout=45, e2e=False)
    try:
        exercise(phone, url, token)
    finally:
        phone.close()
