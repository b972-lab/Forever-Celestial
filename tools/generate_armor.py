"""Recreate the four material swatches used by the procedural boss."""
from math import sin
from pathlib import Path
from PIL import Image

output = Path(__file__).resolve().parents[1] / "src/main/resources/assets/forever_celestial/textures/entity/armor.png"
image = Image.new("RGBA", (32, 32))
colors = [(37, 43, 52), (186, 116, 47), (237, 48, 58), (247, 231, 198)]
for y in range(32):
    for x in range(32):
        slot, u = divmod(x, 8)
        grain = (x * 13 + y * 7 + x * y) % 11 - 5
        edge = 17 if u in (1, 6) or y in (1, 30) else 0
        bands = int(12 * sin(y * .53 + u * .2))
        image.putpixel((x, y), tuple(max(0, min(255, c + grain + edge + bands)) for c in colors[slot]) + (255,))
image.save(output)
