"""
Generates the SpendSense logo concept SVGs in this folder.

Every mark is drawn on a 512x512 canvas as a rounded-square app icon, using the
app's brand palette: Forest #146C53, ForestDeep #0D3B2E, Mint #D5EFE2,
Gold #FFC56B, Amber #E58A3A.

Run:  python generate_logos.py
"""

import math
import os

OUT = os.path.dirname(os.path.abspath(__file__))
SIZE = 512

FOREST = "#146C53"
FOREST_DEEP = "#0D3B2E"
FOREST_MID = "#1C7458"
MINT = "#D5EFE2"
GOLD = "#FFC56B"
AMBER = "#E58A3A"


def frame(body: str, defs: str, bg: str, rx: int = 116) -> str:
    """Wraps icon artwork in a rounded-square background."""
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{SIZE}" height="{SIZE}" viewBox="0 0 {SIZE} {SIZE}">
  <defs>
    {defs}
    <clipPath id="clip"><rect x="0" y="0" width="{SIZE}" height="{SIZE}" rx="{rx}"/></clipPath>
  </defs>
  <g clip-path="url(#clip)">
    <rect x="0" y="0" width="{SIZE}" height="{SIZE}" rx="{rx}" fill="{bg}"/>
    {body}
  </g>
</svg>
'''


def dark_bg(gradient_id: str = "bg") -> str:
    return f'''<linearGradient id="{gradient_id}" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#0C382C"/>
      <stop offset="0.55" stop-color="#11503F"/>
      <stop offset="1" stop-color="#1A7157"/>
    </linearGradient>'''


def rupee(cx: float, cy: float, s: float, color: str, stroke: float = 14.0) -> str:
    """Indian Rupee glyph. Unit box is 100x120 centred on (50, 60)."""
    tx, ty = cx - 50 * s, cy - 60 * s
    return f'''<g transform="translate({tx:.2f} {ty:.2f}) scale({s})" fill="none" stroke="{color}" stroke-width="{stroke}" stroke-linecap="round" stroke-linejoin="round">
      <path d="M 12 10 H 82"/>
      <path d="M 12 32 H 86"/>
      <path d="M 56 10 C 74 10 86 18 86 32 C 86 46 72 54 52 54"/>
      <path d="M 48 54 C 56 72 68 94 84 111"/>
    </g>'''


def coin_rupee(cx: float, cy: float, s: float, color: str, stroke: float = 14.0) -> str:
    """Indian Rupee glyph for the Sense Bloom coin, with extra bar spacing for small sizes."""
    tx, ty = cx - 50 * s, cy - 60 * s
    return f'''<g transform="translate({tx:.2f} {ty:.2f}) scale({s})" fill="none" stroke="{color}" stroke-width="{stroke}" stroke-linecap="round" stroke-linejoin="round">
      <path d="M 10 8 H 82"/>
      <path d="M 10 34 H 86"/>
      <path d="M 56 8 C 74 8 86 17 86 34 C 86 48 72 54 52 54"/>
      <path d="M 48 54 C 56 72 68 94 84 111"/>
    </g>'''


def spark(cx: float, cy: float, r: float, color: str, opacity: float = 1.0) -> str:
    """Four-point sparkle with concave sides."""
    k = r * 0.27
    return f'''<path d="M {cx} {cy - r} C {cx + k:.1f} {cy - k:.1f} {cx + k:.1f} {cy - k:.1f} {cx + r} {cy}
      C {cx + k:.1f} {cy + k:.1f} {cx + k:.1f} {cy + k:.1f} {cx} {cy + r}
      C {cx - k:.1f} {cy + k:.1f} {cx - k:.1f} {cy + k:.1f} {cx - r} {cy}
      C {cx - k:.1f} {cy - k:.1f} {cx - k:.1f} {cy - k:.1f} {cx} {cy - r} Z" fill="{color}" opacity="{opacity}"/>'''


def polar(cx: float, cy: float, r: float, deg: float):
    a = math.radians(deg)
    return cx + r * math.cos(a), cy - r * math.sin(a)


def arc(cx: float, cy: float, r: float, start: float, end: float, ccw: bool = True) -> str:
    """Arc path from start degrees to end degrees (math angles, CCW = visually counter-clockwise)."""
    x1, y1 = polar(cx, cy, r, start)
    x2, y2 = polar(cx, cy, r, end)
    large = 1 if abs(end - start) > 180 else 0
    sweep = 0 if ccw else 1
    return f"M {x1:.2f} {y1:.2f} A {r} {r} 0 {large} {sweep} {x2:.2f} {y2:.2f}"


def write(name: str, svg: str) -> None:
    with open(os.path.join(OUT, name), "w", encoding="utf-8") as fh:
        fh.write(svg)
    print("wrote", name)


# ---------------------------------------------------------------------------------------------
# 01 - Rupee Spark
# ---------------------------------------------------------------------------------------------
def logo_01() -> str:
    body = f'''
    <circle cx="446" cy="58" r="170" fill="#FFFFFF" opacity="0.055"/>
    <circle cx="60" cy="470" r="120" fill="#000000" opacity="0.10"/>
    {rupee(238, 264, 2.08, "#FFFFFF")}
    {spark(394, 138, 50, GOLD)}
    <circle cx="444" cy="206" r="10" fill="{GOLD}" opacity="0.95"/>
    <circle cx="342" cy="92" r="6.5" fill="{GOLD}" opacity="0.8"/>
    '''
    return frame(body, dark_bg(), "url(#bg)")


# ---------------------------------------------------------------------------------------------
# 02 - SMS Bubble
# ---------------------------------------------------------------------------------------------
def logo_02() -> str:
    body = f'''
    <circle cx="64" cy="60" r="150" fill="#FFFFFF" opacity="0.05"/>
    <circle cx="470" cy="480" r="140" fill="#000000" opacity="0.10"/>
    <path d="M 170 128 H 342 A 66 66 0 0 1 408 194 V 278 A 66 66 0 0 1 342 344 H 240 L 150 418
             Q 132 432 137 409 L 148 344 H 170 A 66 66 0 0 1 104 278 V 194 A 66 66 0 0 1 170 128 Z"
          fill="#FFFFFF"/>
    {rupee(246, 236, 1.46, "#0E4436")}
    <circle cx="398" cy="130" r="36" fill="{GOLD}" stroke="#11503F" stroke-width="11"/>
    <circle cx="386" cy="118" r="9" fill="#FFFFFF" opacity="0.45"/>
    '''
    return frame(body, dark_bg(), "url(#bg)")


# ---------------------------------------------------------------------------------------------
# 03 - Rising Bars
# ---------------------------------------------------------------------------------------------
def logo_03() -> str:
    body = f'''
    <circle cx="450" cy="64" r="160" fill="#FFFFFF" opacity="0.055"/>
    <circle cx="56" cy="470" r="120" fill="#000000" opacity="0.10"/>
    <rect x="116" y="272" width="68" height="116" rx="34" fill="{MINT}" opacity="0.60"/>
    <rect x="218" y="208" width="68" height="180" rx="34" fill="{MINT}" opacity="0.84"/>
    <rect x="320" y="144" width="68" height="244" rx="34" fill="#FFFFFF"/>
    <circle cx="354" cy="118" r="48" fill="url(#coin)"/>
    {rupee(354, 118, 0.64, "#0E4436")}
    '''
    defs = dark_bg() + f'''
    <linearGradient id="coin" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFD68F"/>
      <stop offset="1" stop-color="{GOLD}"/>
    </linearGradient>'''
    return frame(body, defs, "url(#bg)")


# ---------------------------------------------------------------------------------------------
# 04 - Sense Bloom
# ---------------------------------------------------------------------------------------------
def logo_04() -> str:
    big = "M 256 256 C 220 222 208 160 256 90 C 304 160 292 222 256 256 Z"
    small = "M 256 256 C 232 232 224 188 256 136 C 288 188 280 232 256 256 Z"
    petals = []
    # cardinal petals (behind)
    for angle in (0, 90, 180, 270):
        petals.append(f'<path d="{small}" fill="#1B8367" transform="rotate({angle} 256 256)"/>')
    # diagonal petals (front), alternating mint tones
    for i, angle in enumerate((45, 135, 225, 315)):
        color = MINT if i % 2 == 0 else "#86D9B9"
        petals.append(f'<path d="{big}" fill="{color}" transform="rotate({angle} 256 256)"/>')
    body = f'''
    <circle cx="256" cy="256" r="230" fill="#FFFFFF" opacity="0.04"/>
    {''.join(petals)}
    <circle cx="256" cy="256" r="80" fill="url(#coin)"/>
    {coin_rupee(256, 256, 1.0, "#0E4436")}
    '''
    defs = f'''<radialGradient id="bg" cx="0.5" cy="0.45" r="0.75">
      <stop offset="0" stop-color="#1A7358"/>
      <stop offset="0.6" stop-color="#11503F"/>
      <stop offset="1" stop-color="#0B3327"/>
    </radialGradient>
    <linearGradient id="coin" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFD68F"/>
      <stop offset="1" stop-color="{GOLD}"/>
    </linearGradient>'''
    return frame(body, defs, "url(#bg)")


# ---------------------------------------------------------------------------------------------
# 05 - Signal Ripple
# ---------------------------------------------------------------------------------------------
def logo_05() -> str:
    cx, cy = 256, 272
    rings = ""
    for r, w, op in ((126, 24, 0.95), (172, 22, 0.62), (218, 20, 0.34)):
        rings += (f'<path d="{arc(cx, cy, r, 80, 380)}" fill="none" stroke="{MINT}" '
                  f'stroke-width="{w}" stroke-linecap="round" opacity="{op}"/>')
    body = f'''
    <circle cx="{cx}" cy="{cy}" r="215" fill="#FFFFFF" opacity="0.035"/>
    {rings}
    <circle cx="{cx}" cy="{cy}" r="74" fill="#0C382C" opacity="0.35"/>
    <circle cx="{cx}" cy="{cy}" r="64" fill="url(#coin)"/>
    {rupee(cx, cy, 0.88, "#0E4436")}
    {spark(390, 142, 32, GOLD)}
    '''
    defs = f'''<radialGradient id="bg" cx="0.5" cy="0.55" r="0.8">
      <stop offset="0" stop-color="#1A7358"/>
      <stop offset="0.6" stop-color="#11503F"/>
      <stop offset="1" stop-color="#0B3327"/>
    </radialGradient>
    <linearGradient id="coin" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FFD68F"/>
      <stop offset="1" stop-color="{GOLD}"/>
    </linearGradient>'''
    return frame(body, defs, "url(#bg)")


# ---------------------------------------------------------------------------------------------
# 06 - Coin Loop (light)
# ---------------------------------------------------------------------------------------------
def logo_06() -> str:
    cx, cy, r = 256, 270, 146
    theta = -28.0
    ex, ey = polar(cx, cy, r, theta)
    # unit tangent for counter-clockwise motion on screen
    tx, ty = -math.sin(math.radians(theta)), -math.cos(math.radians(theta))
    nx, ny = -ty, tx
    tip = (ex + tx * 72, ey + ty * 72)
    base = (ex - tx * 14, ey - ty * 14)
    p1 = (base[0] + nx * 52, base[1] + ny * 52)
    p2 = (base[0] - nx * 52, base[1] - ny * 52)
    body = f'''
    <circle cx="430" cy="70" r="150" fill="{GOLD}" opacity="0.20"/>
    <circle cx="70" cy="470" r="130" fill="{FOREST}" opacity="0.07"/>
    <path d="{arc(cx, cy, r, 58, 332)}" fill="none" stroke="url(#ring)" stroke-width="46" stroke-linecap="round"/>
    <path d="M {tip[0]:.1f} {tip[1]:.1f} L {p1[0]:.1f} {p1[1]:.1f} L {p2[0]:.1f} {p2[1]:.1f} Z"
          fill="{GOLD}" stroke="{GOLD}" stroke-width="16" stroke-linejoin="round"/>
    <circle cx="{cx}" cy="{cy}" r="80" fill="url(#coin)"/>
    {rupee(cx, cy, 1.02, "#FFFFFF")}
    '''
    defs = f'''<linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#FCFAF4"/>
      <stop offset="1" stop-color="#EFE8D8"/>
    </linearGradient>
    <linearGradient id="ring" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#0D3B2E"/>
      <stop offset="1" stop-color="{FOREST_MID}"/>
    </linearGradient>
    <linearGradient id="coin" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#0F4637"/>
      <stop offset="1" stop-color="{FOREST}"/>
    </linearGradient>'''
    return frame(body, defs, "url(#bg)")


if __name__ == "__main__":
    write("logo-01-rupee-spark.svg", logo_01())
    write("logo-02-sms-bubble.svg", logo_02())
    write("logo-03-rising-bars.svg", logo_03())
    write("logo-04-sense-bloom.svg", logo_04())
    write("logo-05-signal-ripple.svg", logo_05())
    write("logo-06-coin-loop-light.svg", logo_06())
