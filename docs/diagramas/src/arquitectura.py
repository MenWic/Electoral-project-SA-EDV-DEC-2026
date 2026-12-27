#!/usr/bin/env python3
# Dibuja en SVG los diagramas de docs/diagramas/arquitectura: C4, módulos, eventos, estados y despliegue
# Cada función es un diagrama; sin argumentos todos, o solo los indicados
import json
import sys
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent
OUTPUT = HERE.parent / "arquitectura"
ICONS = json.loads((HERE / "iconos.json").read_text(encoding="utf-8"))

WIDTH = 960
INK = "#0f172a"
MUTED = "#475569"
LINE = "#334155"
EVENT = "#c2410c"

# Relleno y borde. Los servicios usan el color del módulo principal que contienen, igual que tarjetas.py
COLORS = {
    "person": ("#fff7ed", "#c2410c"), "system": ("#e0e7ff", "#4338ca"), "external": ("#f1f5f9", "#64748b"),
    "boundary": ("#f8fafc", "#4338ca"), "electoral-api": ("#dbeafe", "#1d4ed8"),
    "enrollment-service": ("#dcfce7", "#15803d"), "voting-service": ("#f3e8ff", "#7e22ce"),
    "notifications-service": ("#f5f5f4", "#57534e"), "identity": ("#fce7f3", "#be185d"),
    "partidos": ("#fef3c7", "#a16207"), "broker": ("#ffedd5", "#ea580c"), "good": ("#dcfce7", "#15803d"),
    "bad": ("#fee2e2", "#b91c1c"), "wait": ("#fef3c7", "#a16207"), "plain": ("#ffffff", "#94a3b8"),
}


class Canvas:
    def __init__(self, name, title, height, tag):
        self.name, self.title, self.height = name, title, height
        self.parts = []
        self.rect(24, 24, 6, 26, "#4338ca", "#4338ca", radius=3)
        self.text(44, 44, title, 20, 700)
        self.text(936, 43, tag, 13, 700, MUTED, "end")

    def rect(self, x, y, w, h, fill, stroke, radius=10, width=1.5, dash=""):
        dashed = f' stroke-dasharray="{dash}"' if dash else ""
        self.parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}" '
                          f'stroke="{stroke}" stroke-width="{width}"{dashed}/>')

    def text(self, x, y, value, size=13, weight=400, color=INK, anchor="start", style="normal"):
        self.parts.append(f'<text x="{x}" y="{y}" text-anchor="{anchor}" font-size="{size}" font-weight="{weight}" '
                          f'fill="{color}" font-style="{style}">{escape(value)}</text>')

    def icon(self, name, x, y, color, size=22):
        self.parts.append(f'<g transform="translate({x} {y}) scale({size / 24:.3f})">'
                          f'{ICONS[name].replace("{color}", color)}</g>')

    # Título con iconos arriba a la izquierda, tipo en cursiva y renglones centrados
    def box(self, x, y, w, h, kind, name, stereotype="", lines=(), icons=(), size=13, dash=""):
        fill, stroke = COLORS[kind]
        self.rect(x, y, w, h, fill, stroke, dash=dash)
        cursor = x + 11
        for icon in icons:
            self.icon(icon, cursor, y + 10, stroke)
            cursor += 28
        self.text(cursor + (2 if icons else 3), y + 27, name, 15, 700)
        baseline = y + 48
        if stereotype:
            self.text(x + w / 2, baseline, stereotype, size, 400, MUTED, "middle", "italic")
            baseline += 20
        for line in lines:
            self.text(x + w / 2, baseline, line, size, anchor="middle")
            baseline += 18

    def cylinder(self, x, y, w, h, kind, name, lines=(), icon="postgres"):
        fill, stroke = COLORS[kind]
        r = w / 2
        self.parts.append(f'<path d="M{x} {y + 9}a{r} 9 0 0 1 {w} 0v{h - 18}a{r} 9 0 0 1 -{w} 0Z M{x} {y + 9}'
                          f'a{r} 9 0 0 0 {w} 0" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>')
        self.icon(icon, x + 8, y + 24, stroke, 18)
        self.text(x + 31, y + 38, name, 13, 700)
        for index, line in enumerate(lines):
            self.text(x + w / 2, y + 58 + index * 16, line, 12, color=MUTED, anchor="middle")

    def arrow(self, points, dashed=False, color=None, both=False):
        color = color or (EVENT if dashed else LINE)
        marker = "event" if color == EVENT else "tip"
        path = " ".join(f"{x},{y}" for x, y in points)
        dash = ' stroke-dasharray="6 4"' if dashed else ""
        start = f' marker-start="url(#{marker})"' if both else ""
        self.parts.append(f'<polyline points="{path}" fill="none" stroke="{color}" stroke-width="1.8" '
                          f'stroke-linejoin="round"{dash}{start} marker-end="url(#{marker})"/>')

    # Etiqueta de una flecha, centrada sobre fondo blanco
    def label(self, x, y, value, size=12.5, color=LINE, background="#ffffff"):
        lines = value.split("\n")
        width = max(len(line) for line in lines) * size * 0.56 + 10
        self.parts.append(f'<rect x="{x - width / 2}" y="{y - size}" width="{width}" '
                          f'height="{len(lines) * (size + 4) + 2}" rx="4" fill="{background}"/>')
        for index, line in enumerate(lines):
            self.text(x, y + index * (size + 4), line, size, 600, color, "middle")

    def note(self, x, y, w, lines, kind="wait"):
        fill, stroke = ("#fff8e1", "#d4a72c") if kind == "wait" else COLORS[kind]
        self.rect(x, y, w, 16 + len(lines) * 19, fill, stroke, radius=8)
        for index, line in enumerate(lines):
            bold, _, rest = line.partition("|")
            if rest:
                self.parts.append(f'<text x="{x + 14}" y="{y + 24 + index * 19}" font-size="13" fill="{INK}">'
                                  f'<tspan font-weight="700">{escape(bold)}</tspan>{escape(rest)}</text>')
            else:
                self.text(x + 14, y + 24 + index * 19, line)

    def legend(self, swatches):
        y = self.height - 28
        self.rect(24, y - 22, 912, 1, "#cbd5e1", "#cbd5e1", radius=0, width=0)
        cursor = 44
        for kind, name in swatches:
            if kind in ("call", "event"):
                self.arrow([(cursor, y - 4), (cursor + 34, y - 4)], dashed=kind == "event")
                cursor += 42
            else:
                fill, stroke = COLORS[kind]
                self.rect(cursor, y - 11, 13, 13, fill, stroke, radius=3)
                cursor += 21
            self.text(cursor, y, name, 13, 500, MUTED)
            cursor += len(name) * 7.2 + 28

    def save(self, folder=OUTPUT):
        def tip(name, color):
            return (f'<marker id="{name}" orient="auto-start-reverse" refX="8" refY="4" markerWidth="9" '
                    f'markerHeight="8" markerUnits="userSpaceOnUse"><path d="M0 0L9 4 0 8Z" fill="{color}"/></marker>')
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{self.height}" '
               f'viewBox="0 0 {WIDTH} {self.height}" font-family="Inter, Segoe UI, Helvetica, Arial, sans-serif" '
               f'role="img" aria-label="{escape(self.title)}"><title>{escape(self.title)}</title>'
               f'<defs>{tip("tip", LINE)}{tip("event", EVENT)}</defs>'
               f'<rect width="100%" height="100%" fill="#ffffff"/>' + "\n".join(self.parts) + "</svg>\n")
        folder.joinpath(f"{self.name}.svg").write_text(svg, encoding="utf-8")
        print(folder.relative_to(HERE.parents[2]) / f"{self.name}.svg")


def context():
    c = Canvas("01-contexto", "C4 · Nivel 1 · Contexto", 660, "SISTEMA ELECTORAL / 01")
    people = [("Administrador", "Persona", ["Configura la elección,", "mueve sus fases y", "publica resultados"]),
              ("Revisor", "Persona", ["Aprueba, observa o", "rechaza partidos", "y candidaturas"]),
              ("Ciudadano", "Persona · representante", ["Se registra, inscribe su", "partido, se empadrona", "y vota"]),
              ("Público", "Persona · anónima", ["Consulta candidaturas,", "participación y", "resultados"])]
    for index, (name, stereotype, lines) in enumerate(people):
        x = 24 + index * 231
        c.box(x, 76, 219, 128, "person", name, stereotype, lines, ["person"])
        c.arrow([(x + 109, 204), (x + 109, 296)])
        c.label(x + 109, 252, "HTTP + JWT" if index < 3 else "HTTP, rutas públicas")
    c.box(24, 296, 912, 96, "system", "Sistema electoral", "Sistema",
          ["Lleva una elección simulada de Guatemala: partidos, candidaturas, padrón, votación secreta y resultados"],
          ["spring"])
    externals = [("RENAP (simulador)", ["Identidad, habilitación,", "edad y territorio"], "id", "Valida ciudadanos\nHTTPS · OAuth 2.0"),
                 ("Proveedor de correo", ["Entrega los avisos", "Mailpit en la demo"], "mail", "Envía avisos\nSMTP"),
                 ("Almacenamiento de archivos", ["Logos, fotos y documentos", "SeaweedFS en la demo"], "bucket", "Guarda y lee archivos\nAPI S3")]
    for index, (name, lines, icon, how) in enumerate(externals):
        x = 24 + index * 312
        c.box(x, 484, 288, 110, "external", name, "Sistema externo", lines, [icon])
        c.arrow([(x + 144, 392), (x + 144, 484)])
        c.label(x + 144, 434, how)
    c.legend([("person", "Persona"), ("system", "Sistema"), ("external", "Sistema externo"), ("call", "Llamada")])
    c.save()


SERVICES = {"electoral-api": (48, 190), "enrollment-service": (314, 190),
            "voting-service": (528, 176), "notifications-service": (724, 188)}


def containers():
    c = Canvas("02-contenedores", "C4 · Nivel 2 · Contenedores", 1090, "SISTEMA ELECTORAL / 02")
    c.box(280, 70, 330, 72, "person", "Clientes", "Administrador, revisor, ciudadano y público", icons=["person"])
    c.rect(24, 190, 912, 676, *COLORS["boundary"])
    c.text(44, 216, "Sistema electoral", 15, 700, "#4338ca")
    # Entrada y descubrimiento
    c.box(48, 236, 588, 92, "system", "gateway", "Contenedor · Spring Cloud Gateway",
          ["Única entrada: valida el JWT, crea el traceId y enruta por nombre lógico"], ["gate"])
    c.box(716, 236, 196, 92, "system", "discovery-server", "Contenedor · Eureka",
          ["Registro de instancias"], ["radar"])
    c.arrow([(445, 142), (445, 236)])
    c.label(445, 176, "HTTP · JSON · JWT")
    c.arrow([(636, 282), (716, 282)])
    c.label(676, 270, "¿dónde\nestá?", 11.5, background="#f8fafc")
    content = {
        "electoral-api": ["identity · elections", "partidos · civilregistry", "Monolito modular;", "emite los JWT y es", "dueño de los lugares"],
        "enrollment-service": ["padron", "civilregistry (ciudadanos)", "Orquesta la SAGA", "del empadronamiento"],
        "voting-service": ["voting", "Papeleta, voto,", "escrutinio, resultados", "y participación"],
        "notifications-service": ["notifications", "Correos con reintentos", "y su registro"]}
    for name, (x, w) in SERVICES.items():
        entry = x + w / 2
        # El gateway no llega hasta la última columna: esa flecha dobla
        if name == "notifications-service":
            c.arrow([(626, 328), (626, 384), (entry, 384), (entry, 404)])
        else:
            c.arrow([(min(entry, 596), 328), (min(entry, 596), 404)])
        c.box(x, 404, w, 156, name, name, "Spring Boot 4 · Java 25", content[name], size=12.5)
    c.label(420, 364, "HTTP · el servicio vuelve a validar el JWT", background="#f8fafc")
    c.arrow([(314, 482), (238, 482)])
    c.label(276, 440, "HTTP\nreservar,\nliberar", 11.5, background="#f8fafc")
    c.label(276, 508, "token\nSERVICE", 11.5, background="#f8fafc")
    # Lo que sale del sistema va primero: queda debajo de lo demás
    c.arrow([(62, 560), (62, 950)])
    c.arrow([(226, 560), (226, 950)])
    c.arrow([(330, 560), (330, 950)])
    c.arrow([(898, 560), (898, 950)])
    databases = {"electoral-api": (78, "electoral"), "enrollment-service": (344, "enrollment"),
                 "voting-service": (536, "voting"), "notifications-service": (732, "notifications")}
    for name, (x, database) in databases.items():
        c.arrow([(x + 62, 560), (x + 62, 622)])
        c.cylinder(x, 622, 124, 92, name, database, ["PostgreSQL 17", "base y usuario propios"][:1])
    c.label(140, 594, "JDBC", 11.5, background="#f8fafc")
    c.arrow([(212, 560), (212, 790), (372, 790)], dashed=True, both=True)
    c.arrow([(486, 560), (486, 764)], dashed=True, both=True)
    c.arrow([(688, 560), (688, 764)], dashed=True, both=True)
    c.arrow([(874, 764), (874, 560)], dashed=True)
    c.box(372, 764, 512, 78, "broker", "RabbitMQ", "Contenedor · exchange electoral.events y una cola por servicio",
          ["Dos puntas: publica y consume. Una punta: solo consume"],
          icons=["rabbit"])
    c.box(24, 950, 146, 86, "external", "Archivos", "Sistema externo", ["SeaweedFS"], ["bucket"])
    c.box(186, 950, 250, 86, "external", "RENAP (simulador)", "Sistema externo", ["Ciudadanos y territorio"], ["id"])
    c.box(700, 950, 236, 86, "external", "Proveedor de correo", "Sistema externo", ["Mailpit"], ["mail"])
    c.label(62, 908, "API S3")
    c.label(278, 900, "HTTPS · OAuth 2.0")
    c.label(898, 908, "SMTP")
    c.text(568, 920, "Todos los servicios se registran en Eureka", 12.5, 400, MUTED, "middle")
    c.text(568, 938, "y cada uno usa solo su base de datos", 12.5, 400, MUTED, "middle")
    c.legend([("person", "Persona"), ("system", "Contenedor"), ("external", "Sistema externo"),
              ("call", "Llamada"), ("event", "Evento")])
    c.save()


def modules():
    c = Canvas("03-modulos-y-contratos", "Módulos y contratos de electoral-api", 640, "ELECTORAL-API / 03")
    c.box(24, 80, 250, 110, "identity", "identity", "Cuentas, login y JWT", ["publica AccountRegistered"], ["person"])
    c.box(560, 80, 376, 128, "partidos", "partidos", "Partidos, candidaturas y revisión",
          ["publica ReviewResolved", "implementa ICandidacyFacts en CandidacyFacts"], ["module"])
    c.box(560, 330, 376, 146, "electoral-api", "elections", "Elección, centros, mesas y su ocupación",
          ["publica ElectionProgrammed, Opened y Closed", "atiende a enrollment-service en /internal/v1"], ["module"])
    c.box(24, 330, 250, 146, "external", "civilregistry", "Capa anticorrupción frente a RENAP",
          ["RenapCitizenRegistry", "RenapTerritoryCatalog"], ["id"], size=12.5)
    c.arrow([(149, 190), (149, 330)])
    c.label(149, 258, "ICitizenRegistry")
    c.arrow([(560, 150), (420, 150), (420, 360), (274, 360)])
    c.label(420, 258, "ICitizenRegistry")
    c.arrow([(560, 420), (274, 420)])
    c.label(420, 424, "ITerritoryCatalog")
    c.arrow([(660, 208), (660, 330)])
    c.label(660, 252, "IElectionGuard\nIElectionLookup\nIVotingStructureLookup", 12)
    c.arrow([(850, 330), (850, 208)], dashed=True, color=LINE)
    c.label(850, 260, "ICandidacyFacts\ndependencia invertida", 12)
    c.note(24, 512, 912, ["Contrato:| solo se importa el paquete core/moduleapi de otro módulo. Las flechas no forman ciclos.",
                          "Lo comprueba:| ArchitectureTest (ArchUnit) en cada ./mvnw verify, en los cuatro servicios."])
    c.legend([("call", "Usa la interfaz del otro módulo")])
    c.arrow([(330, c.height - 32), (364, c.height - 32)], dashed=True, color=LINE)
    c.text(372, c.height - 28, "La define uno y la implementa el otro", 13, 500, MUTED)
    c.save()


def events():
    c = Canvas("03b-eventos", "Eventos entre servicios", 700, "SISTEMA ELECTORAL / 03B")
    rows = [("CuentaRegistrada", "identity", "electoral-api", ["notifications-service"]),
            ("RevisionResuelta", "partidos", "electoral-api", ["notifications-service"]),
            ("EmpadronamientoConfirmado", "padron", "enrollment-service", ["notifications-service", "voting-service"]),
            ("EleccionAbierta", "elections", "electoral-api", ["voting-service"]),
            ("EleccionCerrada", "elections", "electoral-api", ["voting-service"]),
            ("EleccionProgramada", "elections", "electoral-api", ["voting-service", "enrollment-service"]),
            ("ResultadosDefinitivosPublicados", "voting", "voting-service", ["electoral-api"])]
    c.text(119, 84, "PUBLICA", 12, 700, MUTED, "middle")
    c.text(424, 84, "RABBITMQ · exchange electoral.events", 12, 700, MUTED, "middle")
    c.text(812, 84, "CONSUME", 12, 700, MUTED, "middle")
    consumers = {"notifications-service": (100, 128, ["NotificationsListener", "guarda el contacto", "o el aviso PENDIENTE"]),
                 "voting-service": (248, 146, ["VotingListener → VotingDay", "copia papeleta y padrón,", "abre, cierra y escruta"]),
                 "enrollment-service": (414, 110, ["PadronListener", "copia elección y límite"]),
                 "electoral-api": (544, 82, ["ElectionsListener → PUBLICADA"])}
    c.rect(268, 96, 312, 530, "#fffaf5", COLORS["broker"][1], width=1.2, dash="5 4")
    ports = {"notifications-service": [132, 160, 192], "voting-service": [280, 312, 336, 362],
             "enrollment-service": [470], "electoral-api": [586]}
    used = {name: 0 for name in ports}
    for index, (event, module, producer, targets) in enumerate(rows):
        y = 108 + index * 73
        fill, stroke = COLORS[producer]
        c.rect(24, y, 190, 54, fill, stroke)
        c.text(119, y + 23, producer, 13.5, 700, anchor="middle")
        c.text(119, y + 42, module, 12.5, color=MUTED, anchor="middle")
        c.arrow([(214, y + 27), (284, y + 27)], dashed=True)
        c.rect(284, y + 6, 280, 42, "#ffffff", COLORS["broker"][1], radius=21)
        c.text(424, y + 32, event, 14, 700, anchor="middle")
        for target in targets:
            port = ports[target][used[target]]
            used[target] += 1
            start = y + 27
            c.arrow([(564, start), (618, start), (650, port), (688, port)], dashed=True)
    for name, (y, h, lines) in consumers.items():
        c.box(688, y, 248, h, name, name, lines[0], lines[1:], ["bell"])
    c.legend([("event", "Evento: se entrega al menos una vez; el consumidor descarta el repetido por eventId")])
    c.save()


def components():
    c = Canvas("04-componentes-empadronamiento", "C4 · Nivel 3 · Componentes de enrollment-service", 1010, "ENROLLMENT-SERVICE / 04")
    c.box(24, 72, 200, 62, "system", "gateway", "HTTP · JWT", icons=["gate"])
    c.rect(24, 176, 912, 640, "#ffffff", COLORS["enrollment-service"][1])
    c.text(144, 200, "enrollment-service · módulo padron", 14, 700, COLORS["enrollment-service"][1])
    bands = [("HTTP", 212, 92, "#e0f2fe"), ("NÚCLEO", 316, 214, "#f0fdf4"), ("DOMINIO", 542, 96, "#fefce8"),
             ("ADAPTADORES", 650, 152, "#f1f5f9")]
    for name, y, h, fill in bands:
        c.rect(40, y, 880, h, fill, fill, radius=8)
        c.text(52, y + 18, name, 11.5, 700, MUTED)

    def part(x, y, w, name, lines, stroke, h=54):
        c.rect(x, y, w, h, "#ffffff", stroke, radius=8)
        c.text(x + w / 2, y + 21, name, 13, 700, anchor="middle")
        for index, line in enumerate(lines):
            c.text(x + w / 2, y + 39 + index * 16, line, 12, color=MUTED, anchor="middle")

    http, core, domain, infra = "#0369a1", "#15803d", "#a16207", "#475569"
    part(60, 236, 250, "EnrollCitizenEndpoint", ["POST …/enrollments · CITIZEN"], http)
    part(330, 236, 270, "GetMyEnrollmentRequestEndpoint", ["estado de mi solicitud"], http)
    part(620, 236, 280, "ListEnrollmentRequestsEndpoint", ["ejecuciones de la SAGA · ADMIN"], http)
    part(60, 342, 330, "EnrollCitizenUseCase", ["orquesta: verificar → reservar → registrar"], core)
    part(430, 342, 210, "SagaProgress", ["anota cada paso, fila bloqueada"], core)
    part(680, 342, 220, "SagaRecovery", ["cada 5 s compensa lo inconcluso"], core)
    part(430, 446, 210, "SeatCompensation", ["libera y marca COMPENSADA"], core)
    part(60, 446, 330, "Puertos", ["ICitizenRegistry · ISeatReservations · I…Repository"], core)
    part(680, 446, 220, "Consultas", ["reporte del padrón, mi mesa"], core)
    part(60, 566, 330, "EnrollmentSaga", ["qué puede pasar después de cada paso"], domain)
    part(430, 566, 210, "Enrollment", ["habilitado y 18 años"], domain)
    part(680, 566, 220, "ElectionCopy", ["plazo de empadronamiento"], domain)
    adapters = [(60, 150, "RenapCitizenRegistry", ["token OAuth", "en caché"]),
                (222, 184, "SeatReservationsHttp…", ["reintentos por fuera,", "circuito por dentro"]),
                (418, 176, "…PersistenceAdapter", ["JPA y JdbcClient"]),
                (606, 144, "OutboxRelay", ["envía pendientes", "cada segundo"]),
                (762, 142, "PadronListener", ["EleccionProgramada"])]
    for x, w, name, lines in adapters:
        part(x, 690, w, name, lines, infra, 76)
    c.arrow([(124, 134), (124, 236)])
    c.arrow([(185, 290), (185, 342)])
    c.arrow([(390, 369), (430, 369)])
    c.arrow([(680, 369), (640, 369)])
    c.arrow([(560, 446), (560, 396)])
    c.arrow([(225, 396), (225, 446)])
    c.arrow([(390, 385), (410, 385), (410, 422), (470, 422), (470, 446)])
    c.arrow([(790, 396), (790, 422), (610, 422), (610, 446)])
    c.arrow([(430, 464), (390, 464)])
    c.arrow([(60, 369), (50, 369), (50, 593), (60, 593)])
    c.arrow([(410, 690), (410, 486), (390, 486)], dashed=True, color="#64748b")
    c.label(410, 668, "implementan los puertos", 12, background="#f1f5f9")
    externals = [(60, 150, "external", "RENAP", "HTTPS", "id"), (222, 184, "electoral-api", "electoral-api", "HTTP · SERVICE", "module"),
                 (418, 176, "enrollment-service", "base enrollment", "JDBC", "postgres"), (606, 298, "broker", "RabbitMQ", "AMQP", "rabbit")]
    for x, w, kind, name, how, icon in externals:
        c.box(x, 876, w, 58, kind, name, how, icons=[icon])
    c.arrow([(135, 766), (135, 876)])
    c.arrow([(314, 766), (314, 876)])
    c.arrow([(506, 766), (506, 876)])
    c.arrow([(678, 766), (678, 876)], dashed=True)
    c.arrow([(833, 876), (833, 766)], dashed=True)
    c.legend([("call", "Llamada"), ("event", "Evento")])
    c.text(300, c.height - 28, "Las dependencias apuntan hacia adentro: el dominio no conoce Spring ni la red", 13, 500, MUTED)
    c.save()


def deployment():
    c = Canvas("05-despliegue", "Despliegue · Docker Compose", 1010, "SISTEMA ELECTORAL / 05")
    c.box(24, 72, 440, 96, "external", "Docker Hub", "Registro de imágenes",
          ["menwic/<servicio>:2.0.0 · una por servicio, seis en total"], ["docker"])
    c.box(496, 72, 440, 96, "person", "Cliente", "Postman o navegador",
          ["entra solo por http://127.0.0.1:8080"], ["browser"])
    c.rect(24, 236, 912, 580, *COLORS["boundary"])
    c.icon("docker", 40, 248, "#2496ed")
    c.text(72, 265, "Un equipo con Docker · red electoral-net · todos los puertos publicados solo en 127.0.0.1", 14, 700)
    c.arrow([(244, 168), (244, 236)])
    c.label(244, 206, "docker compose up")
    c.arrow([(716, 168), (716, 296)])
    c.label(716, 206, "8080")

    def container(x, y, w, h, kind, name, port, lines, icon):
        c.box(x, y, w, h, kind, name, port, lines, [icon], size=12.5)

    container(500, 296, 420, 92, "system", "gateway", ":8080 · 384 MB", ["espera a que Eureka esté sano"], "gate")
    container(40, 296, 420, 92, "system", "discovery-server", ":8761 · 384 MB", ["panel de instancias registradas"], "radar")
    services = [("electoral-api", ":8081 · 768 MB", ["perfiles docker y demo", "migraciones V1 a V13"]),
                ("enrollment-service", ":8083 · 512 MB", ["perfiles docker y demo", "migraciones V1 y V2"]),
                ("voting-service", ":8084 · 512 MB", ["perfiles docker y demo", "migraciones V1 y V2"]),
                ("notifications-service", ":8082 · 512 MB", ["perfiles docker y demo", "migraciones V1 a V3"])]
    for index, (name, port, lines) in enumerate(services):
        container(40 + index * 222, 424, 214, 112, name, name, port, lines, "module")
    c.arrow([(710, 388), (710, 406)], color=LINE)
    c.text(480, 562, "Cada servicio arranca cuando Eureka, RabbitMQ y su base están sanos", 12.5, 400, MUTED, "middle")
    container(40, 580, 214, 118, "external", "postgres", ":5432 · postgres:17", ["4 bases y 4 usuarios", "volumen postgres-data"], "postgres")
    container(262, 580, 214, 118, "external", "rabbitmq", ":5672 · consola :15672", ["rabbitmq:4-management", "volumen rabbitmq-data"], "rabbit")
    container(484, 580, 214, 118, "external", "mailpit", "SMTP :1025 · web :8025", ["axllent/mailpit"], "mail")
    container(706, 580, 214, 118, "external", "seaweedfs", "S3 :8333 · filer :8888", ["chrislusf/seaweedfs", "volumen seaweed-data"], "bucket")
    c.box(40, 716, 436, 78, "plain", "databases", "se ejecuta una vez: crea las bases y los usuarios, y termina", dash="5 4", size=12.5)
    c.arrow([(147, 716), (147, 698)])
    c.box(496, 860, 440, 80, "external", "RENAP (simulador)", "Sistema externo · Internet", icons=["id"])
    c.arrow([(716, 816), (716, 860)])
    c.label(780, 843, "HTTPS")
    c.note(24, 860, 448, ["Secretos:| por variables de entorno (.env, fuera de Git)",
                          "Salud:| HEALTHCHECK de cada imagen sobre Actuator"])
    c.legend([("system", "Infraestructura propia"), ("electoral-api", "Servicio"), ("external", "Imagen de terceros o externo")])
    c.save()


def saga_states():
    c = Canvas("06-estados-saga", "Estados de la SAGA · EnrollmentSaga", 560, "ENROLLMENT-SERVICE / 06")

    def state(x, y, name, kind, note, w=190):
        fill, stroke = COLORS[kind]
        c.rect(x, y, w, 62, fill, stroke, radius=31, width=2)
        c.text(x + w / 2, y + 27, name, 15, 700, anchor="middle")
        c.text(x + w / 2, y + 46, note, 12, color=MUTED, anchor="middle")

    c.parts.append(f'<circle cx="50" cy="231" r="10" fill="{INK}"/>')
    c.arrow([(60, 231), (190, 231)])
    c.label(122, 216, "start()", 12)
    state(190, 200, "INICIADA", "electoral-api", "la solicitud avanza")
    state(730, 90, "COMPLETADA", "good", "201 con centro y mesa")
    state(730, 200, "FALLIDA", "bad", "nada que deshacer")
    state(420, 340, "COMPENSANDO", "wait", "liberando el lugar")
    state(730, 340, "COMPENSADA", "external", "el lugar quedó libre")
    c.arrow([(285, 200), (285, 121), (730, 121)])
    c.label(508, 97, "complete() · padrón, estado y evento\nse confirman en una transacción", 12)
    c.arrow([(380, 231), (730, 231)])
    c.label(555, 207, "fail() · RENAP no lo confirma, sin cupo,\nfuera de plazo o la reserva nunca salió", 12)
    c.arrow([(285, 262), (285, 371), (420, 371)])
    c.label(285, 306, "startCompensation() · la reserva no respondió\no falló el registro en el padrón", 12)
    c.arrow([(610, 371), (730, 371)])
    c.label(670, 358, "compensate()", 12)
    c.note(24, 432, 912, ["Pasos que quedan guardados:| SOLICITUD_ACEPTADA → CIUDADANO_VERIFICADO → RESERVA_INTENTADA →",
                          "LUGAR_RESERVADO → PADRON_REGISTRADO, o LUGAR_LIBERADO si se compensó. Cada uno con su hora."])
    c.legend([("call", "Método de EnrollmentSaga que hace la transición")])
    c.save()


def circuit_states():
    c = Canvas("07-circuito", "Circuit Breaker al reservar un lugar", 470, "ENROLLMENT-SERVICE / 07")
    states = [(24, "good", "CLOSED", ["Todas las llamadas pasan.", "Cuenta los fallos de las", "últimas 10 llamadas."]),
              (362, "bad", "OPEN", ["No llama: responde 503", "de inmediato. Así espera", "10 segundos."]),
              (700, "wait", "HALF_OPEN", ["Deja pasar 2 llamadas", "reales y decide con", "su resultado."])]
    for x, kind, name, lines in states:
        fill, stroke = COLORS[kind]
        c.rect(x, 150, 236, 118, fill, stroke, width=2)
        c.text(x + 118, 178, name, 16, 700, stroke, "middle")
        for index, line in enumerate(lines):
            c.text(x + 118, 203 + index * 19, line, 13, anchor="middle")
    c.arrow([(260, 200), (362, 200)])
    c.label(311, 172, "50 % falla,\ndesde la\nquinta", 12)
    c.arrow([(598, 200), (700, 200)])
    c.label(649, 188, "10 s", 12)
    c.arrow([(780, 268), (780, 310), (480, 310), (480, 268)])
    c.label(630, 314, "vuelven a fallar", 12)
    c.arrow([(818, 150), (818, 100), (142, 100), (142, 150)])
    c.label(480, 104, "responden bien: el circuito se cierra solo, sin reiniciar nada", 12)
    c.note(24, 344, 912, ["Cuenta como fallo:| un 5xx, tiempo agotado, conexión rechazada o ninguna instancia en Eureka.",
                          "No cuenta:| un 4xx. «Sin cupo» o «fuera de plazo» son respuestas correctas del negocio."])
    c.legend([("call", "Cambio de estado; queda en el log como «Circuito electoral-api»")])
    c.save()


def election_states():
    c = Canvas("08-estados-eleccion", "Estados de la elección · Election", 498, "ELECTORAL-API / 08")
    states = [("external", "CONFIGURACION", ["Centros, mesas,", "partidos y", "candidaturas"]),
              ("enrollment-service", "PROGRAMADA", ["Papeleta fija.", "Los ciudadanos", "se empadronan"]),
              ("voting-service", "ABIERTA", ["Se vota hasta", "closesAt"]),
              ("wait", "CERRADA", ["Se cuenta y se", "publican los", "preliminares"]),
              ("good", "PUBLICADA", ["Resultados", "definitivos,", "sin retorno"])]
    changes = [("schedule", "SCHEDULE", ["Venció el plazo de candidaturas", "Sigue abierto el de empadronamiento", "Hay una presidencial aprobada",
                                         "Cada municipio con centros tiene", "alcaldía aprobada", "Cada centro tiene una mesa"], "EleccionProgramada"),
               ("open", "OPEN", ["Llegó startsAt"], "EleccionAbierta"),
               ("close", "CLOSE", ["Llegó closesAt"], "EleccionCerrada"),
               ("publish", "la anuncia voting-service", ["Se publicaron los resultados", "definitivos"], "ResultadosDefinitivosPublicados")]
    for index, (kind, name, lines) in enumerate(states):
        x = 24 + index * 192
        fill, stroke = COLORS[kind]
        c.rect(x, 80, 144, 118, fill, stroke, radius=14, width=2)
        c.text(x + 72, 108, name, 14, 700, stroke, "middle")
        for row, line in enumerate(lines):
            c.text(x + 72, 134 + row * 18, line, 12.5, anchor="middle")
        if index < 4:
            c.arrow([(x + 144, 139), (x + 192, 139)])
            c.parts.append(f'<circle cx="{x + 166}" cy="139" r="11" fill="{LINE}" stroke="#ffffff" stroke-width="2"/>')
            c.text(x + 166, 143, str(index + 1), 11.5, 700, "#ffffff", "middle")
    columns = [(24, 252), (292, 140), (448, 140), (604, 332)]
    for index, ((method, action, rules, event), (x, w)) in enumerate(zip(changes, columns)):
        c.rect(x, 222, w, 192, "#ffffff", "#94a3b8")
        c.text(x + 14, 247, f"{index + 1} · {method}()", 14, 700)
        c.text(x + 14, 266, action, 12.5, 500, MUTED)
        for row, rule in enumerate(rules):
            c.text(x + 14, 290 + row * 18, rule, 12.5)
        c.text(x + 14, 402, event, 12.5 if index else 13, 700, EVENT)
    c.text(24, 442, "El administrador pide los cambios 1 a 3 en POST /api/v1/elections/{code}/transitions. "
           "TransitionElectionUseCase guarda", 13, color=MUTED)
    c.text(24, 461, "el nuevo estado y su evento en la misma transacción. Ninguna fase se salta ni vuelve atrás. "
           "En naranja, el evento de cada cambio", 13, color=MUTED)
    c.save()


DIAGRAMS = {"01-contexto": context, "02-contenedores": containers, "03-modulos-y-contratos": modules,
            "03b-eventos": events, "04-componentes-empadronamiento": components, "05-despliegue": deployment,
            "06-estados-saga": saga_states, "07-circuito": circuit_states,
            "08-estados-eleccion": election_states}

if __name__ == "__main__":
    for wanted in sys.argv[1:] or DIAGRAMS:
        DIAGRAMS[wanted]()
