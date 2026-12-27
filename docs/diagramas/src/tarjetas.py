#!/usr/bin/env python3
# Dibuja en SVG las tarjetas del manual: decisiones, código, tablas, árboles, secuencias y petición y respuesta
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

# Colores por capa, los mismos en todas las figuras del blueprint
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


JAVA_KEYWORDS = {"public", "private", "final", "static", "class", "record", "interface", "return", "new", "if",
                 "throw", "void", "var", "implements", "extends", "try", "catch", "boolean", "null", "this"}


def java_tokens(code):
    spans = []
    for token in re.split(r'("(?:[^"\\]|\\.)*"|@\w+|\b\w+\b)', code):
        if not token:
            continue
        color = INK
        if token.startswith('"'):
            color = "#15803d"
        elif token.startswith("@"):
            color = "#a16207"
        elif token in JAVA_KEYWORDS:
            color = "#7c3aed"
        elif token[:1].isupper() and token.isidentifier():
            color = "#0369a1"
        spans.append(f'<tspan fill="{color}">{escape(token)}</tspan>')
    return spans


def java_line(x, y, line):
    # Resaltado mínimo: comentarios, cadenas, anotaciones, palabras clave y tipos
    spans = []
    for piece in re.split(r'(/\*.*?\*/|//.*$)', line):
        if piece.startswith("/*") or piece.startswith("//"):
            spans.append(f'<tspan fill="#64748b" font-style="italic">{escape(piece)}</tspan>')
        elif piece:
            spans.extend(java_tokens(piece))
    return (f'<text x="{x}" y="{y}" font-family="{MONO}" font-size="12.5" xml:space="preserve">'
            + "".join(spans) + "</text>")


def code_card(card, y):
    fill, stroke = LAYERS[card["layer"]]
    inner = WIDTH - 2 * MARGIN
    numbered = []
    for number, line in enumerate(card["lines"], start=1):
        for index, piece in enumerate(code_lines([line], inner - 70)):
            numbered.append((str(number) if index == 0 else "", piece if index == 0 else "    " + piece))
    height = 44 + len(numbered) * LINE + 24
    parts = [f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="{height}" rx="8" fill="#fbfcfe" stroke="{stroke}" stroke-width="1.5"/>',
             f'<path d="M{MARGIN} {y + 8} a8 8 0 0 1 8 -8 h{inner - 16} a8 8 0 0 1 8 8 v28 h{-inner} z" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>',
             f'<circle cx="{MARGIN + 18}" cy="{y + 18}" r="5" fill="#f87171"/>',
             f'<circle cx="{MARGIN + 34}" cy="{y + 18}" r="5" fill="#fbbf24"/>',
             f'<circle cx="{MARGIN + 50}" cy="{y + 18}" r="5" fill="#34d399"/>',
             text(MARGIN + 66, y + 23, card["file"], size=12.5, color=INK, family=MONO),
             text(WIDTH - MARGIN - 14, y + 23, card["role"], size=12, weight="bold", color=stroke, anchor="end")]
    for index, (number, line) in enumerate(numbered):
        line_y = y + 44 + 14 + index * LINE
        parts.append(text(MARGIN + 30, line_y, number, size=11, color="#94a3b8", family=MONO, anchor="end"))
        parts.append(java_line(MARGIN + 44, line_y, line))
    return parts, height


def bullet_block(x, y, width, mark, color, items):
    parts, cursor = [], y
    for item in items:
        for index, line in enumerate(wrap(item, width - 18, SANS_CHAR)):
            if index == 0:
                parts.append(text(x, cursor, mark, size=12, weight="bold", color=color))
            parts.append(text(x + 16, cursor, line, size=13))
            cursor += LINE
    return parts, cursor - y


def decision_card(card, y):
    inner = WIDTH - 2 * MARGIN
    parts = []
    question = wrap(card["question"], inner - 40, 8.2)
    top = 16 + len(question) * 22 + 10
    parts.append(f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="{top}" rx="8" fill="#eef4fb" stroke="#2f5d8a" stroke-width="1.5"/>')
    for index, line in enumerate(question):
        parts.append(text(MARGIN + 20, y + 30 + index * 22, line, size=16, weight="bold"))
    name_width, column = 220, (inner - 220 - 40) / 2
    cursor = y + top + 26
    parts.append(text(MARGIN + 18, cursor, "ALTERNATIVA", size=11.5, weight="bold", color=MUTED))
    parts.append(text(MARGIN + name_width + 20, cursor, "▲ LO QUE GANA", size=11.5, weight="bold", color=GOOD))
    parts.append(text(MARGIN + name_width + 30 + column, cursor, "▼ LO QUE PIERDE", size=11.5, weight="bold", color=BAD))
    cursor += 10
    for option in card["options"]:
        chosen = option.get("chosen", False)
        gains_x = MARGIN + name_width + 20
        loses_x = gains_x + column + 10
        name_lines = wrap(option["name"], name_width - 40, 7.8)
        gains, gains_height = bullet_block(gains_x, 0, column, "▲", GOOD, option["gains"])
        loses, loses_height = bullet_block(loses_x, 0, column, "▼", BAD, option["loses"])
        height = max(len(name_lines) * 20 + (30 if chosen else 0), gains_height, loses_height) + 24
        fill, stroke = ("#dcfce7", GOOD) if chosen else ("#ffffff", "#cbd5e1")
        parts.append(f'<rect x="{MARGIN}" y="{cursor}" width="{inner}" height="{height}" rx="8" fill="{fill}" stroke="{stroke}" stroke-width="{2 if chosen else 1}"/>')
        for index, line in enumerate(name_lines):
            parts.append(text(MARGIN + 18, cursor + 26 + index * 20, line, size=14, weight="bold",
                              color=INK if chosen else MUTED))
        if chosen:
            chip_y = cursor + 26 + len(name_lines) * 20 - 6
            parts.append(f'<rect x="{MARGIN + 18}" y="{chip_y}" width="78" height="22" rx="11" fill="{GOOD}"/>')
            parts.append(text(MARGIN + 57, chip_y + 15, "ELEGIDA", size=11.5, weight="bold", color="#ffffff", anchor="middle"))
        for piece in gains + loses:
            parts.append(re.sub(r'y="(-?[\d.]+)"', lambda m: f'y="{float(m.group(1)) + cursor + 26}"', piece, count=1))
        cursor += height + 10
    verdict = card["verdict"]
    lines = [("Elegimos: ", verdict["chosen"])] + [("Por qué: ", verdict["because"])] + [("Aceptamos: ", verdict["accept"])]
    wrapped = [(label, wrap(value, inner - 150, SANS_CHAR)) for label, value in lines]
    height = sum(len(chunk) for _, chunk in wrapped) * 20 + 30 + 22
    parts.append(f'<rect x="{MARGIN}" y="{cursor}" width="{inner}" height="{height}" rx="8" fill="#fef9c3" stroke="#a16207" stroke-width="1.5"/>')
    line_y = cursor + 28
    for label, chunk in wrapped:
        parts.append(text(MARGIN + 18, line_y, label.strip(), size=13.5, weight="bold", color="#854d0e"))
        for line in chunk:
            parts.append(text(MARGIN + 120, line_y, line, size=13.5))
            line_y += 20
    parts.append(text(WIDTH - MARGIN - 16, line_y + 6, verdict["adr"], size=12.5, style="italic", color="#854d0e", anchor="end"))
    cursor += height
    return parts, cursor - y


SCHEMA_COLORS = {
    "identity": ("#fdf2f8", "#be185d"), "elections": ("#eff6ff", "#1d4ed8"), "partidos": ("#fefce8", "#a16207"),
    "padron": ("#f0fdf4", "#15803d"), "voting": ("#faf5ff", "#7e22ce"), "messaging": ("#fff7ed", "#c2410c"),
    "notifications": ("#f5f5f4", "#57534e"),
}


def table_card(card, y):
    # Una tabla del modelo físico: tipo, columna, clave y nota, con el color de su esquema
    fill, stroke = SCHEMA_COLORS[card["table"].split(".")[0]]
    inner = WIDTH - 2 * MARGIN
    columns = card["columns"]
    height = 34 + len(columns) * 24 + 6
    parts = [f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="{height}" rx="6" fill="#ffffff" stroke="{stroke}" stroke-width="1.5"/>',
             f'<path d="M{MARGIN} {y + 6} a6 6 0 0 1 6 -6 h{inner - 12} a6 6 0 0 1 6 6 v28 h{-inner} z" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>',
             text(MARGIN + 14, y + 22, card["table"], size=14, weight="bold", family=MONO)]
    if card.get("purpose"):
        parts.append(text(WIDTH - MARGIN - 14, y + 22, card["purpose"], size=12, style="italic", color=MUTED, anchor="end"))
    for index, (kind, name, key, note) in enumerate(columns):
        row_y = y + 34 + index * 24
        if index % 2:
            parts.append(f'<rect x="{MARGIN + 1}" y="{row_y}" width="{inner - 2}" height="24" fill="#f8fafc"/>')
        base = row_y + 17
        parts.append(text(MARGIN + 14, base, kind, size=12, color=MUTED, family=MONO))
        parts.append(text(MARGIN + 130, base, name, size=12.5, weight="bold" if key else "normal", family=MONO))
        if key:
            color = "#a16207" if "PK" in key else ("#1d4ed8" if "FK" in key else "#7c3aed")
            parts.append(text(MARGIN + 350, base, key, size=11.5, weight="bold", color=color, family=MONO))
        parts.append(text(MARGIN + 420, base, note, size=12.5, color=INK))
    return parts, height


def links_card(card, y):
    inner = WIDTH - 2 * MARGIN
    height = 20 + len(card["links"]) * 22 + 10
    parts = [f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="{height}" rx="6" fill="#f8fafc" stroke="#cbd5e1"/>']
    for index, (kind, value) in enumerate(card["links"]):
        line_y = y + 28 + index * 22
        dash = "" if kind == "fk" else ' stroke-dasharray="5 4"'
        parts.append(f'<line x1="{MARGIN + 16}" y1="{line_y - 4}" x2="{MARGIN + 52}" y2="{line_y - 4}" stroke="#334155" stroke-width="2"{dash}/>')
        parts.append(text(MARGIN + 62, line_y, ("FK  " if kind == "fk" else "id  ") + value, size=12.5, family=MONO))
    return parts, height


def tree_card(card, y):
    # Árbol de carpetas con el orden de lectura (número) y el papel de cada archivo
    inner = WIDTH - 2 * MARGIN
    rows = card["tree"]
    height = 20 + len(rows) * 26 + 10
    parts = [f'<rect x="{MARGIN}" y="{y}" width="{inner}" height="{height}" rx="8" fill="#ffffff" stroke="#334155" stroke-width="1.5"/>']
    for index, row in enumerate(rows):
        depth, name, layer, step, note = row
        row_y = y + 20 + index * 26
        x = MARGIN + 16 + depth * 18
        if layer:
            fill, stroke = LAYERS[layer]
            parts.append(f'<rect x="{x - 6}" y="{row_y}" width="{len(name) * MONO_CHAR + 12}" height="21" rx="4" fill="{fill}" stroke="{stroke}"/>')
        parts.append(text(x, row_y + 15, name, size=12.5, weight="bold" if layer else "normal",
                          color=INK if layer else MUTED, family=MONO))
        if step:
            parts.append(f'<circle cx="{MARGIN + 470}" cy="{row_y + 10}" r="10" fill="#1e293b"/>')
            parts.append(text(MARGIN + 470, row_y + 15, step, size=11.5, weight="bold", color="#ffffff", anchor="middle"))
        if note:
            parts.append(text(MARGIN + 488, row_y + 15, note, size=12.5))
    return parts, height


# Colores por módulo, los mismos de arquitectura/03-modulos-y-contratos; "client" y "db" para los extremos de una secuencia
MODULES = {
    "client": ("#fff7ed", "#c2410c"),
    "db": ("#e0e7ff", "#4338ca"),
    "external": ("#f1f5f9", "#64748b"),
    "elections": ("#dbeafe", "#1d4ed8"),
    "partidos": ("#fef3c7", "#a16207"),
    "padron": ("#dcfce7", "#15803d"),
    "voting": ("#f3e8ff", "#7e22ce"),
    "results": ("#cffafe", "#0e7490"),
    "identity": ("#fce7f3", "#be185d"),
    "notifications": ("#f5f5f4", "#57534e"),
    "civilregistry": ("#e2e8f0", "#475569"),
}
GROUPS = {"tx": ("#ecfdf5", "#15803d"), "bad": ("#fef2f2", "#b91c1c"), "good": ("#ecfdf5", "#15803d"),
          "loop": ("#f8fafc", "#64748b"), "after": ("#f5f3ff", "#7e22ce")}
ARROW_DEFS = ('<defs><marker id="seq-arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" '
              'orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#334155"/></marker></defs>')


def sequence_card(card, y):
    # Diagrama de secuencia con el estilo de las tarjetas: cabeceras por módulo, pasos numerados,
    # etiquetas sobre fondo blanco, grupos (transacción, bucle, alternativa) y notas
    people = card["participants"]
    inner = WIDTH - 2 * MARGIN
    column = inner / len(people)
    xs = {person["id"]: MARGIN + column * (index + 0.5) for index, person in enumerate(people)}
    head_w = min(column - 14, 190)
    parts = []
    head_h = 58
    for person in people:
        fill, stroke = MODULES[person.get("color", "external")]
        x = xs[person["id"]]
        parts.append(f'<rect x="{x - head_w / 2}" y="{y}" width="{head_w}" height="{head_h}" rx="8" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        parts.append(text(x, y + 24, person["name"], size=13.5, weight="bold", anchor="middle"))
        if person.get("sub"):
            parts.append(text(x, y + 43, person["sub"], size=11.5, color=MUTED, anchor="middle", family=MONO))
    cursor = y + head_h + 22
    body = []
    boxes = []
    open_groups = []
    step = 0
    for item in card["steps"]:
        if "group" in item:
            open_groups.append((item, cursor))
            cursor += 30
            continue
        if "end" in item:
            group, start = open_groups.pop()
            cursor += 6
            fill, stroke = GROUPS[group["group"]]
            depth = len(open_groups)
            left, right = MARGIN + 4 + depth * 10, WIDTH - MARGIN - 4 - depth * 10
            dash = ' stroke-dasharray="5 4"' if group["group"] == "loop" else ""
            boxes.insert(0, f'<rect x="{left}" y="{start}" width="{right - left}" height="{cursor - start}" rx="8" fill="{fill}" stroke="{stroke}" stroke-width="1.2"{dash}/>')
            label_w = len(group["label"]) * SANS_CHAR + 20
            body.append(f'<rect x="{left}" y="{start}" width="{label_w}" height="22" rx="8" fill="{stroke}"/>')
            body.append(text(left + 10, start + 15, group["label"], size=12, weight="bold", color="#ffffff"))
            cursor += 14
            continue
        if "note" in item:
            over = item.get("over") or [people[0]["id"], people[-1]["id"]]
            left = min(xs[o] for o in over) - head_w / 2
            right = max(xs[o] for o in over) + head_w / 2
            lines = wrap(item["note"], right - left - 24, SANS_CHAR)
            height = 14 + len(lines) * LINE
            body.append(f'<rect x="{left}" y="{cursor}" width="{right - left}" height="{height}" rx="6" fill="#fff8e1" stroke="#d4a72c"/>')
            for index, line in enumerate(lines):
                body.append(text((left + right) / 2, cursor + 21 + index * LINE, line, size=12.5, anchor="middle"))
            cursor += height + 14
            continue
        step += 1
        source, target = xs[item["from"]], xs[item["to"]]
        kind = item.get("kind", "call")
        lines = item["label"].split("\n")
        label_h = len(lines) * 16
        if source == target:
            top = cursor
            # Si la etiqueta no cabe a la derecha, la vuelta se dibuja hacia la izquierda
            fits = source + 42 + max(len(line) for line in lines) * 7.4 < WIDTH - MARGIN
            side = 1 if fits else -1
            loop_w = 34 * side
            body.append(f'<path d="M{source},{top + label_h} h{loop_w} v18 h{2 * side - loop_w}" fill="none" stroke="#334155" stroke-width="1.5" marker-end="url(#seq-arrow)"/>')
            for index, line in enumerate(lines):
                body.append(text(source + loop_w + 8 * side, top + 12 + index * 16 + label_h / 2, line, size=12.5,
                                 family=MONO if index == 0 else SANS, color=INK if index == 0 else MUTED,
                                 anchor="start" if fits else "end"))
            arrow_y = top + label_h
            cursor = top + label_h + 34
        else:
            arrow_y = cursor + label_h + 6
            dash = ' stroke-dasharray="5 4"' if kind in ("return", "event") else ""
            body.append(f'<line x1="{source}" y1="{arrow_y}" x2="{target}" y2="{arrow_y}" stroke="#334155" stroke-width="1.5"{dash} marker-end="url(#seq-arrow)"/>')
            middle = (source + target) / 2
            widest = max(len(line) for line in lines) * 7.0 + 12
            body.append(f'<rect x="{middle - widest / 2}" y="{cursor - 2}" width="{widest}" height="{label_h + 4}" rx="3" fill="#ffffff" fill-opacity="0.92"/>')
            for index, line in enumerate(lines):
                body.append(text(middle, cursor + 12 + index * 16, line, size=12.5, anchor="middle",
                                 family=MONO if index == 0 and kind == "call" else SANS,
                                 weight="bold" if kind == "event" and index == 0 else "normal",
                                 color=INK if index == 0 else MUTED))
            cursor = arrow_y + 18
        body.append(f'<circle cx="{source}" cy="{arrow_y}" r="9" fill="#1e293b"/>')
        body.append(text(source, arrow_y + 4, str(step), size=10.5, weight="bold", color="#ffffff", anchor="middle"))
    bottom = cursor + 6
    lifelines = []
    for person in people:
        x = xs[person["id"]]
        lifelines.append(f'<line x1="{x}" y1="{y + head_h}" x2="{x}" y2="{bottom}" stroke="#94a3b8" stroke-width="1.2" stroke-dasharray="4 4"/>')
    return [ARROW_DEFS] + boxes + lifelines + parts + body, bottom - y


def grid_card(card, y):
    # Cuadrícula de módulos o esquemas: barra superior, mosaicos con el color de su módulo y barra inferior
    columns = card.get("columns", 4)
    inner = WIDTH - 2 * MARGIN
    gap = 12
    tile_w = (inner - gap * (columns - 1)) / columns
    parts = []
    cursor = y
    if card.get("head"):
        parts.append(f'<rect x="{MARGIN}" y="{cursor}" width="{inner}" height="44" rx="10" fill="#1e293b"/>')
        parts.append(text(WIDTH / 2, cursor + 28, card["head"], size=14, weight="bold", color="#ffffff", anchor="middle"))
        cursor += 44 + gap
    tiles = card["tiles"]
    rows = [tiles[i:i + columns] for i in range(0, len(tiles), columns)]
    for row in rows:
        height = 46 + max(len(tile.get("lines", [])) for tile in row) * 17
        for index, tile in enumerate(row):
            x = MARGIN + index * (tile_w + gap)
            fill, stroke = MODULES[tile.get("color", "external")]
            dash = ' stroke-dasharray="6 4"' if tile.get("dashed") else ""
            parts.append(f'<rect x="{x}" y="{cursor}" width="{tile_w}" height="{height}" rx="10" fill="{fill}" stroke="{stroke}" stroke-width="1.8"{dash}/>')
            parts.append(f'<rect x="{x}" y="{cursor}" width="{tile_w}" height="6" rx="3" fill="{stroke}"/>')
            parts.append(text(x + 14, cursor + 28, tile["name"], size=14.5, weight="bold", color=stroke))
            if tile.get("badge"):
                badge_w = len(tile["badge"]) * 6.6 + 14
                parts.append(f'<rect x="{x + tile_w - badge_w - 10}" y="{cursor + 14}" width="{badge_w}" height="20" rx="10" fill="{stroke}"/>')
                parts.append(text(x + tile_w - badge_w / 2 - 10, cursor + 28, tile["badge"], size=11, weight="bold", color="#ffffff", anchor="middle"))
            for line_index, line in enumerate(tile.get("lines", [])):
                # `nombre` va en monoespaciada y el resto del renglón, como nota
                mono = line.startswith("`")
                name, _, note = line.strip("`").partition("` ") if mono else ("", "", line)
                if mono:
                    name = name.rstrip("`")
                    parts.append(text(x + 14, cursor + 50 + line_index * 17, name, size=12, family=MONO))
                    if note:
                        parts.append(text(x + 20 + len(name) * MONO_CHAR, cursor + 50 + line_index * 17, note, size=12, color=MUTED))
                else:
                    parts.append(text(x + 14, cursor + 50 + line_index * 17, note, size=12.5, color=MUTED))
        cursor += height + gap
    if card.get("foot"):
        fill, stroke = card.get("footColor", ("#fff8e1", "#d4a72c"))
        parts.append(f'<rect x="{MARGIN}" y="{cursor}" width="{inner}" height="40" rx="10" fill="{fill}" stroke="{stroke}"/>')
        parts.append(text(WIDTH / 2, cursor + 25, card["foot"], size=13, anchor="middle"))
        cursor += 40
    return parts, cursor - y


def figure(name, spec):
    parts = [text(WIDTH / 2, 30, spec["title"], size=16, color="#1f2933", anchor="middle")] if spec.get("title") else []
    y = 50 if spec.get("title") else 10
    for card in spec["cards"]:
        if "method" in card:
            drawn, height = exchange_card(card, y)
        elif "lines" in card:
            drawn, height = code_card(card, y)
        elif "tree" in card:
            drawn, height = tree_card(card, y)
        elif "table" in card:
            drawn, height = table_card(card, y)
        elif "links" in card:
            drawn, height = links_card(card, y)
        elif "tiles" in card:
            drawn, height = grid_card(card, y)
        elif "participants" in card:
            drawn, height = sequence_card(card, y)
        elif "options" in card:
            drawn, height = decision_card(card, y)
        else:
            drawn, height = object_card(card, y)
        parts.extend(drawn)
        y += height + (10 if "table" in card else 18)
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
