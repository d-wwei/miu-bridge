#!/usr/bin/env python3
"""Regenerate the Android resources from the bilingual table, outside Gradle."""
import os
from pathlib import Path
import subprocess

if __name__ == "__main__":
    tools = Path(__file__).resolve().parent
    java = Path(os.environ["JAVA_HOME"]) / "bin/java" if "JAVA_HOME" in os.environ else "java"
    subprocess.run([java, tools / "GenerateStrings.java", tools / "strings.tsv",
                    tools.parent / "app/build/generated/miuStrings"], check=True)
