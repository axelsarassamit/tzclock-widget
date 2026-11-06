#!/usr/bin/env python3
"""Generate one SVG preview per widget theme, matching WidgetStyle.kt tokens.
Run from the design/ folder:  python make_theme_previews.py
"""
import os

W, H = 880, 360
PAD = 28
ROWS = [("Singapore", "17:49"), ("London", "09:49"), ("New York", "03:49"), ("Stockholm", "10:49")]

# name, filename, corner, bg_start, bg_end, stroke, accent, primary, muted, divider
THEMES = [
    ("Midnight Glass", "theme_midnight", 22, "#1B2540", "#0F1524", "#2E3956", "#6FE7D1", "#F5F7FF", "#9AA6C8", "#253053"),
    ("Daylight",       "theme_daylight", 22, "#FFFFFF", "#EDE9E0", "#D6D1C4", "#0E7C7B", "#141A26", "#4A5371", "#D6D1C4"),
    ("Mono Slate",     "theme_mono",     14, "#1A1A1A", "#1A1A1A", "#2A2A2A", "#FFFFFF", "#E6E6E6", "#8A8A8A", "#2A2A2A"),
    ("Aurora",         "theme_aurora",   22, "#6FE7D1", "#A855F7", "#00000000", "#FFFFFF", "#F0F7FF", "#CFE1F5", "#FFFFFF40"),
    ("Papercut",       "theme_papercut", 22, "#F5F1E6", "#F5F1E6", "#D6C7A1", "#B23A48", "#141A26", "#6B6455", "#D6C7A1"),
]

# Aurora needs a 3-stop gradient; special-case its middle stop.
AURORA_MID = "#4F7EF7"


def svg(name, fname, corner, bg0, bg1, stroke, accent, primary, muted, divider):
    stroke_attr = "" if stroke == "#00000000" else f' stroke="{stroke}" stroke-width="1"'
    if name == "Aurora":
        grad = (f'<linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'
                f'<stop offset="0%" stop-color="{bg0}"/>'
                f'<stop offset="55%" stop-color="{AURORA_MID}"/>'
                f'<stop offset="100%" stop-color="{bg1}"/></linearGradient>')
    else:
        grad = (f'<linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'
                f'<stop offset="0%" stop-color="{bg0}"/>'
                f'<stop offset="100%" stop-color="{bg1}"/></linearGradient>')

    rows_svg = []
    y = 168
    for city, t in ROWS:
        rows_svg.append(
            f'<text x="{PAD+8}" y="{y}" fill="{muted}" font-family="Inter, Roboto, sans-serif" font-size="15">{city.upper()}</text>'
            f'<text x="{W-PAD-8}" y="{y}" fill="{primary}" font-family="JetBrains Mono, monospace" font-size="26" text-anchor="end">{t}</text>'
        )
        y += 44

    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">
  <defs>{grad}</defs>
  <rect width="{W}" height="{H}" fill="#0B1220"/>
  <rect x="10" y="10" width="{W-20}" height="{H-20}" rx="{corner}" fill="url(#g)"{stroke_attr}/>
  <text x="{PAD+8}" y="92" fill="{accent}" font-family="JetBrains Mono, monospace" font-weight="700" font-size="64">{16}{":"}{49}</text>
  <text x="{PAD+8+230}" y="60" fill="{primary}" font-family="Inter, Roboto, sans-serif" font-weight="700" font-size="18">Bangkok</text>
  <text x="{PAD+8+230}" y="84" fill="{muted}" font-family="Inter, Roboto, sans-serif" font-size="15">Local · FRI</text>
  <line x1="{PAD+8}" y1="124" x2="{W-PAD-8}" y2="124" stroke="{divider}" stroke-width="1"/>
  {''.join(rows_svg)}
  <text x="{PAD+8}" y="{H-14}" fill="{muted}" font-family="Inter, Roboto, sans-serif" font-size="13" opacity="0.7">{name}</text>
</svg>
'''


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    out = os.path.join(here, "themes")
    os.makedirs(out, exist_ok=True)
    for t in THEMES:
        name, fname, *rest = t
        path = os.path.join(out, f"{fname}.svg")
        with open(path, "w", encoding="utf-8") as f:
            f.write(svg(name, fname, *rest))
        print("wrote", path)


if __name__ == "__main__":
    main()
