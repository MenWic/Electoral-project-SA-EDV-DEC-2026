#!/usr/bin/env python3
# Dibuja en SVG los diagramas de secuencia de docs/diagramas a partir de secuencias.json
# Sin argumentos todos, o solo los indicados. El lienzo es el de arquitectura.py
import json
import sys
from pathlib import Path

from arquitectura import COLORS, EVENT, INK, LINE, MUTED, OUTPUT, Canvas

SOURCE = Path(__file__).with_name("secuencias.json")
HEAD_TOP, HEAD_HEIGHT = 72, 64
CHAR = 6.9


# Franjas a la derecha: el estado de algo a lo largo de la secuencia. Cada paso puede cambiarlo
class Rail:
    def __init__(self, title, x):
        self.title, self.x, self.value, self.kind, self.start, self.parts = title, x, None, None, 0, []

    def change(self, value, kind, y):
        if self.value:
            self.parts.append((self.start, y, self.value, self.kind))
        self.value, self.kind, self.start = value, kind, y


def draw_rail(c, rail):
    c.text(rail.x + 22, HEAD_TOP + 38, rail.title, 13, 700, MUTED, "middle")
    for start, end, value, kind in rail.parts:
        fill, stroke = COLORS[kind]
        c.rect(rail.x, start, 44, end - start - 3, fill, stroke, radius=6)
        x, y = rail.x + 27, (start + end) / 2
        c.parts.append(f'<text transform="translate({x} {y}) rotate(-90)" text-anchor="middle" font-size="12.5" '
                       f'font-weight="700" fill="{stroke}">{value}</text>')


def draw(name, spec):
    c = Canvas(name, spec["title"], 0, spec["tag"])
    people = {person["id"]: person for person in spec["participants"]}
    first, last = spec["participants"][0], spec["participants"][-1]
    left, right = first["x"] - first["w"] / 2, last["x"] + last["w"] / 2
    rails = {rail["id"]: Rail(rail["title"], rail["x"]) for rail in spec.get("rails", [])}
    header, c.parts = c.parts, []
    frames, groups = [], []
    gaps = {person: [] for person in people}
    y, step = HEAD_TOP + HEAD_HEIGHT + 20, 0

    for item in spec["steps"]:
        if "phase" in item:
            c.rect(left, y, right - left, 24, "#f1f5f9", "#f1f5f9", radius=6, width=0)
            c.text(left + 12, y + 17, item["phase"], 13, 700, MUTED)
            y += 38
        elif "group" in item:
            groups.append((item, y))
            y += 38
        elif "end" in item:
            group, start = groups.pop()
            fill, stroke = COLORS[group["kind"]]
            inset = len(groups) * 10
            x, w = left + inset, right - left - 2 * inset
            frames.insert(0, f'<rect x="{x}" y="{start}" width="{w}" height="{y - start}" rx="10" fill="{fill}" '
                             f'fill-opacity="0.45" stroke="{stroke}" stroke-width="1.5"/>')
            c.rect(x, start, len(group["group"]) * 7.4 + 24, 25, stroke, stroke, radius=8)
            c.text(x + 12, start + 17, group["group"], 13, 700, "#ffffff")
            y += 16
        elif "note" in item:
            c.note(left, y, right - left, item["note"])
            y += 32 + len(item["note"]) * 19
        elif "space" in item:
            y += item["space"]
        elif "state" in item:
            for rail, (value, kind) in item["state"].items():
                rails[rail].change(value, kind, y)
        else:
            step += 1
            y = draw_step(c, people, item, step, y, gaps)
            for rail, (value, kind) in item.get("to_state", {}).items():
                rails[rail].change(value, kind, y - 16)
    for rail in rails.values():
        rail.change(None, None, y)
        draw_rail(c, rail)

    body, c.parts = c.parts, []
    for person in people.values():
        fill, stroke = COLORS[person["kind"]]
        x, w = person["x"], person["w"]
        # La línea de vida se interrumpe donde pasa un texto, para que se lea limpio
        top = HEAD_TOP + HEAD_HEIGHT
        for start, end in gaps[person["id"]] + [(y, y)]:
            c.parts.append(f'<line x1="{x}" y1="{top}" x2="{x}" y2="{start}" stroke="{stroke}" '
                           f'stroke-width="1.3" stroke-dasharray="4 4" stroke-opacity="0.6"/>')
            top = end
        c.rect(x - w / 2, HEAD_TOP, w, HEAD_HEIGHT, fill, stroke, width=2)
        c.text(x, HEAD_TOP + 28, person["name"], 14, 700, anchor="middle")
        c.text(x, HEAD_TOP + 48, person["sub"], 12, color=MUTED, anchor="middle")
    c.parts = header + frames + c.parts + body
    c.height = y + 48
    legend(c, y + 24, spec["steps"])
    c.save(OUTPUT.parent)


def draw_step(c, people, item, step, y, gaps):
    source, target = people[item["from"]], people[item["to"]]
    event, reply = item["kind"] == "event", item["kind"] == "return"
    color = EVENT if event else MUTED if reply else LINE
    lines = item["label"].split("\n")
    arrow_y = y + len(lines) * 17 + 4
    x1, x2 = source["x"], target["x"]
    if source is target:
        side = -1 if item.get("side") == "left" else 1
        c.arrow([(x1, arrow_y - 12), (x1 + 34 * side, arrow_y - 12), (x1 + 34 * side, arrow_y + 8), (x1 + 6 * side, arrow_y + 8)])
        label_x, anchor, number_y = x1 + 44 * side, "end" if side < 0 else "start", arrow_y - 12
    else:
        c.arrow([(x1, arrow_y), (x2, arrow_y)], dashed=event or reply, color=color)
        label_x, anchor, number_y = (x1 + x2) / 2 + (6 if x2 > x1 else -6), "middle", arrow_y
    for row, line in enumerate(lines):
        width = len(line) * CHAR
        start = label_x - (width / 2 if anchor == "middle" else width if anchor == "end" else 0)
        baseline = y + 12 + row * 17
        for person in people.values():
            if start - 4 < person["x"] < start + width + 4:
                gaps[person["id"]].append((baseline - 13, baseline + 5))
        c.text(label_x, baseline, line, 13 if row == 0 else 12.5, 600 if row == 0 else 400,
               (EVENT if event else INK) if row == 0 else MUTED, anchor)
    stroke = COLORS[source["kind"]][1]
    c.parts.append(f'<circle cx="{x1}" cy="{number_y}" r="11" fill="{stroke}" stroke="#ffffff" stroke-width="2"/>')
    c.text(x1, number_y + 4, str(step), 11.5, 700, "#ffffff", "middle")
    return arrow_y + 20


def legend(c, y, steps):
    kinds = {item.get("kind") for item in steps if "from" in item}
    c.rect(24, y - 18, 912, 1, "#cbd5e1", "#cbd5e1", radius=0, width=0)
    x = 44
    for kind, name, color in [("call", "Llamada", LINE), ("return", "Respuesta", MUTED),
                              ("event", "Evento, por el Outbox y RabbitMQ", EVENT)]:
        if kind in kinds:
            c.arrow([(x, y), (x + 34, y)], dashed=kind != "call", color=color)
            c.text(x + 44, y + 4, name, 13, 500, MUTED)
            x += 72 + len(name) * 7.4


if __name__ == "__main__":
    specs = json.loads(SOURCE.read_text(encoding="utf-8"))
    for wanted in sys.argv[1:] or specs:
        draw(wanted, specs[wanted])
