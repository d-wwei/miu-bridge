"""Time read → tap → observed destination on Huawei Settings over a forwarded local MCP endpoint."""
import argparse
import json
import os
import statistics
import sys
import time
from pathlib import Path
from urllib.parse import urlsplit

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "sdk"))
from miu_bridge import Phone

SETTINGS = "com.android.settings"
DASHBOARD = r"#dashboard_container\b"
SEARCH = r"\binput\b.*#search_src_text\b"
DESTINATION = r"#search_result_back\b"


def run(phone, count, ready_when):
    state = phone.status()
    if state.get("locked") or state.get("handed_off") or state.get("package") not in (None, SETTINGS):
        raise RuntimeError("The test needs an unlocked phone and an available background display")
    screen = phone.launch(SETTINGS)
    rows = []
    try:
        for index in range(count + 2):
            if screen.find(DESTINATION):
                screen = phone.tap(screen.find(DESTINATION))
            if not screen.find(DASHBOARD):
                screen = phone.wait("id=dashboard_container")
            start = time.perf_counter_ns()
            before = phone.snapshot()
            target = before.find(SEARCH)
            if before.package != SETTINGS or not target or not before.find(DASHBOARD) or before.find(DESTINATION):
                raise RuntimeError("Settings search is not on the expected source page")
            read = time.perf_counter_ns()
            screen = phone.tap(target, ready_when=ready_when) if ready_when else phone.tap(target)
            returned = time.perf_counter_ns()
            if not screen.find(DESTINATION):
                screen = phone.wait("id=search_result_back")
            if screen.find(DASHBOARD):
                screen = phone.wait("id=dashboard_container", state="gone")
            if screen.package != SETTINGS or not screen.find(DESTINATION) or screen.find(DASHBOARD):
                raise RuntimeError("Settings did not reach its separate search page")
            confirmed = time.perf_counter_ns()
            rows.append([round((n - start) / 1e6, 3) for n in (read, returned, confirmed)])
    finally:
        if screen.package == SETTINGS and screen.find(DESTINATION):
            phone.tap(screen.find(DESTINATION))
        if not state.get("package"):
            phone.key("home")
    times = sorted(row[-1] for row in rows[2:])
    return {"n": count, "warmups": 2, "read_tap_confirm_ms": rows, "median_ms": statistics.median(times),
            "p95_ms": times[(95 * count + 99) // 100 - 1]}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--samples", type=int, default=15, choices=range(1, 101), metavar="1..100")
    parser.add_argument("--ready-when", action="store_const", const="id=search_result_back")
    args = parser.parse_args()
    if urlsplit(os.environ["MIU_BRIDGE_URL"]).hostname not in ("localhost", "127.0.0.1", "::1"):
        raise ValueError("Set MIU_BRIDGE_URL to the forwarded USB endpoint")
    client = Phone(retries=0)
    try:
        print(json.dumps(run(client, args.samples, args.ready_when)))
    finally:
        client.close()
