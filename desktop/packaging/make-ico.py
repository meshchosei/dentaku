#!/usr/bin/env python3
"""Erzeugt aus dentaku.png eine mehrstufige Windows-Icon-Datei (dentaku.ico). Braucht Pillow."""
import sys
from pathlib import Path
from PIL import Image

here = Path(__file__).resolve().parent
src = Path(sys.argv[1]) if len(sys.argv) > 1 else here / "dentaku.png"
dst = Path(sys.argv[2]) if len(sys.argv) > 2 else here / "dentaku.ico"
img = Image.open(src).convert("RGBA")
img.save(dst, format="ICO", sizes=[(s, s) for s in (16, 24, 32, 48, 64, 128, 256)])
print("geschrieben:", dst)
