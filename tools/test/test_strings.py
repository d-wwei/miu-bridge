import collections
import pathlib
import random
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[2]


def read_locales(res):
    return [
        {node.attrib["name"]: node.text or "" for node in ET.parse(res / folder / "strings.xml").getroot()}
        for folder in ("values", "values-zh")
    ]


class StringsTest(unittest.TestCase):
    def test_every_generated_locale_covers_the_app(self):
        uses = set()
        for path in (ROOT / "app/src/main").rglob("*"):
            if path.suffix in {".kt", ".xml"}:
                uses.update(re.findall(r"(?<!android\.)\bR\.string\.(\w+)|@string/(\w+)", path.read_text()))
        keys = {code or xml for code, xml in uses}
        with tempfile.TemporaryDirectory() as tmp:
            repo = pathlib.Path(tmp)
            shutil.copytree(ROOT / "tools", repo / "tools")
            subprocess.run([sys.executable, repo / "tools/strings.py"], cwd=repo, check=True)
            en, zh = read_locales(repo / "app/build/generated/miuStrings")
            rows = [line.split("\t") for line in (repo / "tools/strings.tsv").read_text().splitlines()
                    if line and not line.startswith("#")]
            self.assertEqual(en, {key: text for key, text, _ in rows})
            self.assertEqual(zh, {key: text for key, _, text in rows})
            self.assertEqual(en.keys(), zh.keys())
            self.assertFalse(keys - en.keys(), sorted(keys - en.keys()))
            for key in keys:
                with self.subTest(key=key):
                    placeholders = r"%(?:\d+\$)?[dsf]"
                    self.assertEqual(collections.Counter(re.findall(placeholders, en[key])),
                                     collections.Counter(re.findall(placeholders, zh[key])))


    def test_generated_values_round_trip_in_both_locales(self):
        rng = random.Random(73571)
        alphabet = '中AΩ😀&<>% \\"\''
        rows = [(f"key_{i}", *["".join(rng.choices(alphabet, k=rng.randrange(40))) for _ in range(2)])
                for i in range(250)]
        with tempfile.TemporaryDirectory() as tmp:
            repo = pathlib.Path(tmp)
            tools = repo / "tools"
            tools.mkdir()
            for name in ("GenerateStrings.java", "strings.py"):
                shutil.copy(ROOT / "tools" / name, tools)
            (tools / "strings.tsv").write_text("".join("\t".join(row) + "\n" for row in rows))
            subprocess.run([sys.executable, tools / "strings.py"], cwd=repo, check=True)
            for i, locale in enumerate(read_locales(repo / "app/build/generated/miuStrings"), 1):
                self.assertEqual(locale, {row[0]: row[i] for row in rows})
