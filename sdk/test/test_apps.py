import pathlib
import random
import sys
import unittest
from unittest.mock import Mock

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from miu_bridge import Phone


class AppsTest(unittest.TestCase):
    def test_exact_matches_in_request_order_with_one_catalogue_read(self):
        rng = random.Random(73571)
        for count in range(75):
            apps = [dict(package=f"p{i}", label="App", **({"blocked": True} if i % 2 else {})) for i in range(count)]
            names = [f"p{rng.randrange(count + 3)}" for _ in range(count * 2)]
            phone = Phone("http://localhost/mcp", "fixture")
            phone.call = Mock(return_value=({"apps": apps}, []))
            self.assertEqual(phone.apps_by_package(iter(names)),
                             [next((a for a in apps if a["package"] == name), None) for name in names])
            self.assertEqual(phone.call.call_count, int(bool(names)))

class ScreenTest(unittest.TestCase):
    def test_only_element_rows_can_supply_refs(self):
        from miu_bridge import Screen
        for i in range(1, 101):
            for heading in [f'-- window 2 "target [e{i + 100}]"', f'other [e{i + 100}] target']:
                screen = Screen({"snapshot": f'header\n{heading}\n  [e{i}] button "target"'})
                self.assertEqual(screen.find("target"), f"e{i}")

    def test_tap_forwards_the_destination_with_the_original_arguments(self):
        phone = Phone("http://localhost/mcp", "fixture")
        phone.call = Mock(return_value=({}, []))
        for hint in [None, "id=back", "role=button >> nth=-1"]:
            phone.tap("e8", screenshot=True, ready_when=hint)
            phone.call.assert_called_with("phone_tap", ref="e8", x=None, y=None, screenshot=True, ready_when=hint)
