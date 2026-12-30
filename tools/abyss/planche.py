"""Assemble des images en planche : python tools/abyss/planche.py sortie.png colonnes image..."""
import sys
from pathlib import Path
from PIL import Image, ImageDraw
out, cols, files = sys.argv[1], int(sys.argv[2]), sys.argv[3:]
im = [Image.open(f) for f in files]; w, h = im[0].size
sheet = Image.new("RGB", (w * cols, h * ((len(im) + cols - 1) // cols)))
for i, m in enumerate(im):
    ImageDraw.Draw(m).text((6, 4), Path(files[i]).stem, fill=(255, 255, 120))
    sheet.paste(m, (i % cols * w, i // cols * h))
sheet.save(out)
