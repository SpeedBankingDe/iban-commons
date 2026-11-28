#!/usr/bin/env python3
"""Generates the README banner from figlet output.

Renders "IBAN" and "Commons" with figlet in the font DOS Rebel and turns
every block character into a rectangle, so the SVG needs no font. Solid
blocks are filled, shade blocks are hatched like on a terminal. Writes a
light and a dark variant, the README picks one by prefers-color-scheme.

Usage: build/banner.py <path/to/DOS Rebel.flf> [output dir]

The font has to be the UTF-8 variant (block characters U+2588/U+2591),
the CP437 one (dosrebel.flf) yields garbage.
"""

import subprocess
import sys
from pathlib import Path

CELL_WIDTH = 8
CELL_HEIGHT = 16
WORD_GAP = 3

SOLID = "█"
SHADE = "░"

# (IBAN, Commons) colors, taken from the project logo
LIGHT = ("#2563eb", "#1e293b")
DARK = ("#3b82f6", "#e2e8f0")


def figlet(font, text):
    """Returns the figlet lines of text, without trailing blank lines."""
    out = subprocess.run(["figlet", "-w", "400", "-d", str(font.parent), "-f", font.stem, text],
                         capture_output=True, text=True, check=True).stdout
    lines = [line.rstrip() for line in out.split("\n")]
    while lines and not lines[-1]:
        lines.pop()
    return lines


def path_data(lines, x_offset, char):
    """Returns SVG path data covering every horizontal run of char."""
    parts = []
    for y, line in enumerate(lines):
        x = 0
        while x < len(line):
            if line[x] != char:
                x += 1
                continue
            start = x
            while x < len(line) and line[x] == char:
                x += 1
            width = (x - start) * CELL_WIDTH
            parts.append(f"M{(x_offset + start) * CELL_WIDTH} {y * CELL_HEIGHT}"
                         f"h{width}v{CELL_HEIGHT}h-{width}z")
    return "".join(parts)


def svg(first, second, colors):
    """Returns the banner SVG of both words in the given colors."""
    c1, c2 = colors
    x2 = max(map(len, first)) + WORD_GAP
    width = (x2 + max(map(len, second))) * CELL_WIDTH
    height = max(len(first), len(second)) * CELL_HEIGHT
    hatch = "M0 0h2v2H0zM2 2h2v2H2z"
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width} {height}" width="{width}" height="{height}" shape-rendering="crispEdges" role="img" aria-label="IBAN Commons">
<title>IBAN Commons</title>
<defs>
<pattern id="h1" width="4" height="4" patternUnits="userSpaceOnUse"><path fill="{c1}" d="{hatch}"/></pattern>
<pattern id="h2" width="4" height="4" patternUnits="userSpaceOnUse"><path fill="{c2}" d="{hatch}"/></pattern>
</defs>
<path fill="url(#h1)" d="{path_data(first, 0, SHADE)}"/>
<path fill="url(#h2)" d="{path_data(second, x2, SHADE)}"/>
<path fill="{c1}" d="{path_data(first, 0, SOLID)}"/>
<path fill="{c2}" d="{path_data(second, x2, SOLID)}"/>
</svg>
'''


def main():
    """Writes banner.svg and banner-dark.svg."""
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    font = Path(sys.argv[1])
    out_dir = Path(sys.argv[2] if len(sys.argv) == 3 else ".github/banner")
    out_dir.mkdir(parents=True, exist_ok=True)
    first, second = figlet(font, "IBAN"), figlet(font, "Commons")
    (out_dir / "banner.svg").write_text(svg(first, second, LIGHT), encoding="utf-8")
    (out_dir / "banner-dark.svg").write_text(svg(first, second, DARK), encoding="utf-8")


if __name__ == "__main__":
    main()
