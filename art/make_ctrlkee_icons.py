"""Renders CtrlKee legacy launcher PNGs + store icon; geometry mirrors ic_launcher_foreground.xml."""
from PIL import Image, ImageDraw

BG, MINT = "#1E1B4B", "#2DD4BF"
RES = "app/src/main/res/mipmap-"
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def render(size, round_):
    s = size * 4
    k = s / 72  # viewport units 18..90 fill the canvas
    f = lambda v: (v - 18) * k
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if round_:
        d.ellipse([0, 0, s - 1, s - 1], fill=BG)
    else:
        d.rounded_rectangle([0, 0, s - 1, s - 1], radius=0.18 * s, fill=BG)
    # Pillow strokes inward: use outer bounds of the centered vector stroke
    d.rounded_rectangle([f(28)] * 2 + [f(80)] * 2, radius=12 * k, outline=MINT, width=round(4 * k))
    d.ellipse([f(37), f(45), f(55), f(63)], outline=MINT, width=round(4 * k))
    for x0, y0, x1, y1 in [(53, 52, 68, 56), (60, 56, 63, 61), (65, 56, 68, 60)]:
        d.rectangle([f(x0), f(y0), f(x1) - 1, f(y1) - 1], fill=MINT)
    return img.resize((size, size), Image.LANCZOS)


for density, px in SIZES.items():
    render(px, False).save(f"{RES}{density}/ic_launcher.png")
    render(px, True).save(f"{RES}{density}/ic_launcher_round.png")
render(512, False).save("fastlane/metadata/android/en-US/images/icon.png")
