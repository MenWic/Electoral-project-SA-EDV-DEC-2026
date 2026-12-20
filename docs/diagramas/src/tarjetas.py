#!/usr/bin/env python3
# Dibuja en SVG las tarjetas de objeto (Parte II) y de petición y respuesta (Parte III) del manual
# Lee tarjetas.json y escribe un SVG por figura en docs/diagramas; sin argumentos todas, o solo las indicadas
import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

SOURCE = Path(__file__).with_name("tarjetas.json")
OUTPUT = Path(__file__).resolve().parent.parent

WIDTH = 860
MARGIN = 20
SANS = "Helvetica, Arial, sans-serif"
MONO = "Menlo, Consolas, 'DejaVu Sans Mono', monospace"
LINE = 18
MONO_CHAR = 7.4
SANS_CHAR = 7.2

# Mismos colores por capa que los diagramas Mermaid (11-blueprint-por-capa)
LAYERS = {
    "http": ("#e0f2fe", "#0369a1"),
    "core": ("#dcfce7", "#15803d"),
    "domain": ("#fef9c3", "#a16207"),
    "infra": ("#f1f5f9", "#475569"),
    "contract": ("#fae8ff", "#a21caf"),
}
METHODS = {"GET": "#15803d", "POST": "#0369a1", "PUT": "#a16207", "PATCH": "#a16207", "DELETE": "#b91c1c"}
INK = "#0f172a"
MUTED = "#475569"
GOOD = "#15803d"
BAD = "#b91c1c"


def status_color(code):
    if code < 300:
        return GOOD
    if code < 500:
        return "#c2410c"
    return BAD


def wrap(text, width_px, char_px):
    limit = max(10, int(width_px / char_px))
    lines = []
    for paragraph in text.split("\n"):
        current = ""
        for word in paragraph.split(" "):
            candidate = f"{current} {word}".strip()
            if len(candidate) > limit and current:
                lines.append(current)
                current = word
            else:
                current = candidate
        lines.append(current)
    return lines


def code_lines(lines, width_px):
    # Parte las líneas largas en el último espacio y sangra la continuación
    limit = int(width_px / MONO_CHAR)
    out = []
    for line in lines:
        indent = " " * (len(line) - len(line.lstrip()) + 4)
        while len(line) > limit:
            cut = line.rfind(" ", 0, limit)
            cut = cut if cut > len(indent) else limit
            out.append(line[:cut])
            line = indent + line[cut:].lstrip()
        out.append(line)
    return out


def text(x, y, value, size=13, weight="normal", color=INK, family=SANS, style="normal", anchor="start"):
    return (f'<text x="{x}" y="{y}" font-family="{family}" font-size="{size}" font-weight="{weight}" '
            f'font-style="{style}" fill="{color}" text-anchor="{anchor}" xml:space="preserve">{escape(value)}</text>')


def json_line(x, y, line):
    # Colorea claves, cadenas y números para que el cuerpo se lea como en un cliente HTTP
    tokens = re.split(r'("(?:[^"\\]|\\.)*"\s*:|"(?:[^"\\]|\\.)*"|-?\d+(?:\.\d+)?|true|false|null)', line)
    spans = []
    for token in tokens:
        if not token:
            continue
        color = INK
        if token.rstrip().endswith(":") and token.startswith('"'):
            color = "#1d4ed8"
        elif token.startswith('"'):
            color = "#15803d"
        elif re.fullmatch(r"-?\d+(?:\.\d+)?|true|false|null", token):
            color = "#c2410c"
        spans.append(f'<tspan fill="{color}">{escape(token)}</tspan>')
    return (f'<text x="{x}" y="{y}" font-family="{MONO}" font-size="12.5" xml:space="preserve">'
            + "".join(spans) + "</text>")


def object_card(card, y):
    fill, stroke = LAYERS[card["layer"]]
    left_width = 470
    right_x = MARGIN + left_width + 20
    right_width = WIDTH - right_x - MARGIN - 12
    members = card.get("members", [])
    rules = [("✔ ", GOOD, rule) for rule in card.get("must", [])] + \
            [("✘ ", BAD, rule) for rule in card.get("mustNot", [])]
    rule_lines = []
    for mark, color, rule in rules:
        wrapped = wrap(rule, right_width - 18, SANS_CHAR)
        rule_lines.append((mark, color, wrapped[0]))
        rule_lines.extend(("", color, extra) for extra in wrapped[1:])
    header = 62
    body = max(len(members), len(rule_lines)) * LINE + 22
    height = header + body
    parts = [
        f'<rect x="{MARGIN}" y="{y}" width="{WIDTH - 2 * MARGIN}" height="{height}" rx="8" fill="#ffffff" stroke="{stroke}" stroke-width="1.5"/>',
        f'<path d="M{MARGIN} {y + 8} a8 8 0 0 1 8 -8 h{WIDTH - 2 * MARGIN - 16} a8 8 0 0 1 8 8 v{header - 8} h{-(WIDTH - 2 * MARGIN)} z" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>',
        text(MARGIN + 16, y + 22, f"«{card['stereotype']}»", size=12, style="italic", color=MUTED),
        text(MARGIN + 16, y + 44, card["name"], size=17, weight="bold"),
        text(WIDTH - MARGIN - 16, y + 44, card["path"], size=12, color=MUTED, family=MONO, anchor="end"),
        f'<line x1="{right_x - 10}" y1="{y + header + 10}" x2="{right_x - 10}" y2="{y + height - 10}" stroke="#cbd5e1"/>',
    ]
    for index, member in enumerate(members):
        parts.append(text(MARGIN + 16, y + header + 22 + index * LINE, member, size=12.5, family=MONO))
    for index, (mark, color, line) in enumerate(rule_lines):
        line_y = y + header + 22 + index * LINE
        if mark:
            parts.append(text(right_x, line_y, mark.strip(), size=13, weight="bold", color=color))
        parts.append(text(right_x + 18, line_y, line, size=13))
    return parts, height


def exchange_card(card, y):
    inner = WIDTH - 2 * MARGIN
    method_color = METHODS[card["method"]]
    request = code_lines(card.get("request", []), inner - 64)
    response = code_lines(card.get("response", []), inner - 64)
    code = card["status"]
    parts = [f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="__HEIGHT__" rx="8" fill="#ffffff" stroke="#334155" stroke-width="1.5"/>',
             f'<path d="M{MARGIN} {y + 8} a8 8 0 0 1 8 -8 h{inner - 16} a8 8 0 0 1 8 8 v34 h{-inner} z" fill="#1e293b"/>',
             f'<rect x="{MARGIN + 12}" y="{y + 10}" width="{len(card["method"]) * 9 + 16}" height="22" rx="4" fill="{method_color}"/>',
             text(MARGIN + 20, y + 26, card["method"], size=12.5, weight="bold", color="#ffffff", family=MONO)]
    path_x = MARGIN + 12 + len(card["method"]) * 9 + 28
    parts.append(text(path_x, y + 26, card["path"], size=13, color="#f8fafc", family=MONO))
    cursor = y + 42 + 24
    parts.append(text(MARGIN + 16, cursor, card["title"], size=14, weight="bold"))
    if card.get("actor"):
        parts.append(text(WIDTH - MARGIN - 16, cursor, card["actor"], size=12, color=MUTED, anchor="end"))
    cursor += 12
    if request:
        box = len(request) * LINE + 14
        parts.append(f'<rect x="{MARGIN + 16}" y="{cursor}" width="{inner - 32}" height="{box}" rx="5" fill="#f8fafc" stroke="#e2e8f0"/>')
        for index, line in enumerate(request):
            parts.append(json_line(MARGIN + 28, cursor + 20 + index * LINE, line))
        cursor += box + 12
    color = status_color(code)
    parts.append(f'<rect x="{MARGIN + 16}" y="{cursor}" width="{len(str(code)) * 9 + 18}" height="24" rx="12" fill="{color}"/>')
    parts.append(text(MARGIN + 25, cursor + 17, str(code), size=13, weight="bold", color="#ffffff", family=MONO))
    parts.append(text(MARGIN + 16 + len(str(code)) * 9 + 28, cursor + 17, card["reason"], size=13, weight="bold", color=color))
    cursor += 32
    if response:
        box = len(response) * LINE + 14
        parts.append(f'<rect x="{MARGIN + 16}" y="{cursor}" width="{inner - 32}" height="{box}" rx="5" fill="#f8fafc" stroke="#e2e8f0"/>')
        for index, line in enumerate(response):
            parts.append(json_line(MARGIN + 28, cursor + 20 + index * LINE, line))
        cursor += box + 12
    for line in wrap(card["shows"], inner - 40, SANS_CHAR):
        cursor += LINE
        parts.append(text(MARGIN + 16, cursor, line, size=13, style="italic", color=MUTED))
    if card.get("by"):
        cursor += LINE + 2
        parts.append(text(MARGIN + 16, cursor, "Responde: " + card["by"], size=12, color=MUTED, family=MONO))
    height = cursor - y + 16
    parts[0] = parts[0].replace("__HEIGHT__", str(height))
    return parts, height


def figure(name, spec):
    parts = [text(WIDTH / 2, 30, spec["title"], size=16, color="#1f2933", anchor="middle")]
    y = 50
    for card in spec["cards"]:
        drawn, height = exchange_card(card, y) if "method" in card else object_card(card, y)
        parts.extend(drawn)
        y += height + 18
    height = y + 2
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{height}" viewBox="0 0 {WIDTH} {height}">'
           f'<rect width="100%" height="100%" fill="#ffffff"/>' + "".join(parts) + "</svg>\n")
    (OUTPUT / f"{name}.svg").write_text(svg, encoding="utf-8")
    print(f"docs/diagramas/{name}.svg")


def main():
    figures = json.loads(SOURCE.read_text(encoding="utf-8"))
    wanted = sys.argv[1:] or list(figures)
    for name in wanted:
        figure(name, figures[name])


if __name__ == "__main__":
    main()
