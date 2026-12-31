#!/usr/bin/env python3
# Dibuja en SVG las figuras de docs/diagramas/conceptos: las ideas de arquitectura que el manual explica
# Cada función es una figura; sin argumentos todas, o solo las indicadas. El lienzo es el de arquitectura.py
import sys

from arquitectura import COLORS, INK, LINE, MUTED, OUTPUT, Canvas

FOLDER = OUTPUT.parent / "conceptos"


# Tarjeta con título de color y renglones alineados a la izquierda
def card(c, x, y, w, h, kind, title, lines, size=13, title_size=14, icon=None):
    fill, stroke = COLORS[kind]
    c.rect(x, y, w, h, fill, stroke)
    left = x + 14
    if icon:
        c.icon(icon, left - 2, y + 9, stroke, 20)
        left += 26
    c.text(left, y + 25, title, title_size, 700, stroke)
    for index, line in enumerate(lines):
        c.text(x + 14, y + 47 + index * 18, line, size)


def mind_map():
    c = Canvas("01-mapa-mental", "Mapa mental · Qué sostiene esta arquitectura", 660, "IDEAS / 01")
    branches = [
        ("electoral-api", "module", "Separar donde se gana algo", "D9 · Parte I",
         ["Cada fase carga a un servicio distinto", "Una base y un usuario por servicio", "Módulos que cambian juntos, juntos"]),
        ("enrollment-service", "clock", "Terminar completo o deshacer", "D10 y D15 · 9.5",
         ["SAGA: pasos locales y compensación", "Una mesa bloqueada a la vez", "Consistencia eventual entre servicios"]),
        ("broker", "rabbit", "Avisar hechos sin perderlos", "D11 y D12 · 9.8",
         ["Outbox: el evento nace con el cambio", "Consumidor que descarta repetidos", "Copia local en lugar de preguntar"]),
        ("wait", "radar", "Fallar sin arrastrar a otros", "D14 · 9.5b",
         ["Tiempo máximo y reintentos", "Circuit Breaker al reservar", "Respuesta a medias, y lo dice"]),
        ("partidos", "jwt", "No confiar en la red", "D13 · sección 11",
         ["Cada servicio valida el token", "Una credencial propia entre servicios", "Rutas internas sin publicar"]),
        ("voting-service", "lock", "Proteger el secreto del voto", "D5 · 9.6",
         ["Quién votó y qué se votó, sin vínculo", "Votar no emite evento ni deja log", "Papeletas reordenadas al cerrar"])]
    for index, (kind, icon, title, where, lines) in enumerate(branches):
        fill, stroke = COLORS[kind]
        left = index % 2 == 0
        x, y = (24 if left else 636), 80 + index // 2 * 178
        edge, middle = (x + 300 if left else x), y + 74
        center = 384 if left else 576
        c.parts.append(f'<path d="M{center} 330C{(edge + center) / 2} 330 {(edge + center) / 2} {middle} {edge} {middle}" '
                       f'fill="none" stroke="{stroke}" stroke-width="3"/>')
        c.rect(x, y, 300, 148, fill, stroke, width=2)
        c.icon(icon, x + 13, y + 12, stroke, 22)
        c.text(x + 44, y + 28, title, 15, 700, stroke)
        c.text(x + 44, y + 47, where, 12.5, 500, MUTED)
        for row, line in enumerate(lines):
            c.parts.append(f'<circle cx="{x + 20}" cy="{y + 72 + row * 24}" r="3.5" fill="{stroke}"/>')
            c.text(x + 32, y + 77 + row * 24, line, 13)
    c.rect(376, 268, 208, 124, *COLORS["system"], radius=62, width=2.5)
    for index, (line, size, weight) in enumerate([("Sistema electoral", 17, 700), ("4 servicios de negocio,", 13, 400),
                                                  ("cada uno con su base,", 13, 400), ("Gateway y Eureka", 13, 400)]):
        c.text(480, 308 + index * 21, line, size, weight, anchor="middle")
    c.text(480, 638, "Cada rama es una idea, dónde se decidió y con qué se cumple", 13, 500, MUTED, "middle")
    c.save(FOLDER)


def decision_path():
    c = Canvas("02-de-la-idea-a-la-arquitectura", "Cómo se llega a una decisión y cómo se aprueba", 560, "IDEAS / 02")
    steps = [("person", "1 · Idear", ["¿Qué garantía", "obliga a decidir?"],
              ["La reserva y el", "registro: los dos", "o ninguno"]),
             ("partidos", "2 · Analizar", ["¿Qué característica", "está en juego y", "qué se arriesga?"],
              ["C2 · Consistencia.", "Son dos bases:", "un lugar podría", "quedar perdido"]),
             ("system", "3 · Comparar", ["¿Qué alternativas", "hay y qué pierde", "cada una?"],
              ["Coreografía por", "eventos contra", "orquestación con", "un conductor"]),
             ("voting-service", "4 · Decidir", ["¿Qué elegimos y", "qué aceptamos", "a cambio?"],
              ["ADR-0010: SAGA", "orquestada. Sin", "electoral-api nadie", "se empadrona"]),
             ("electoral-api", "5 · Construir", ["¿Se ve la decisión", "en el código?"],
              ["EnrollCitizen", "UseCase conduce,", "SeatCompensation", "deshace"]),
             ("good", "6 · Comprobar", ["¿Qué prueba falla", "si se rompe?"],
              ["Un fallo provocado", "tras la reserva", "libera el lugar", "(carpeta 05)"])]
    c.text(24, 92, "La pregunta de cada paso", 14, 700, MUTED)
    c.text(24, 258, "Una decisión seguida de principio a fin: D10, quién conduce el empadronamiento", 14, 700, MUTED)
    for index, (kind, title, question, example) in enumerate(steps):
        x = 24 + index * 155
        fill, stroke = COLORS[kind]
        c.rect(x, 106, 137, 118, fill, stroke, width=2)
        c.text(x + 12, 131, title, 14, 700, stroke)
        for row, line in enumerate(question):
            c.text(x + 12, 156 + row * 19, line, 12.5)
        c.rect(x, 272, 137, 104, "#ffffff", stroke)
        for row, line in enumerate(example):
            c.text(x + 10, 296 + row * 20, line, 12.5)
        if index < 5:
            c.arrow([(x + 137, 165), (x + 155, 165)])
            c.arrow([(x + 137, 324), (x + 155, 324)])
    c.arrow([(867, 376), (867, 420), (247, 420), (247, 376)], dashed=True)
    c.label(557, 424, "si la revisión o una prueba contradice lo decidido, se vuelve a analizar", 13, "#c2410c")
    c.note(24, 456, 912, ["Aprobar es poder responder tres cosas:| qué exigencia cumple, qué se pierde con ella y qué prueba avisa si deja de cumplirse.",
                          "El porqué queda escrito:| el ADR guarda las alternativas y la señal que haría cambiar la decisión, y dice a cuál reemplaza."])
    c.save(FOLDER)


def evolution():
    c = Canvas("03-del-monolito-a-los-servicios", "Del monolito modular a los servicios", 700, "IDEAS / 03")
    c.rect(24, 76, 286, 520, *COLORS["boundary"], width=2)
    c.text(44, 104, "Versión 1.0.0 · una aplicación", 15, 700, "#4338ca")
    c.text(44, 124, "una base, un esquema por módulo", 12.5, color=MUTED)
    left = [("identity", "electoral-api"), ("elections", "electoral-api"), ("partidos", "electoral-api"),
            ("civilregistry", "external"), ("padron", "enrollment-service"), ("voting", "voting-service"),
            ("results", "voting-service"), ("notifications", "notifications-service")]
    center = {}
    for index, (name, kind) in enumerate(left):
        y = 142 + index * 55
        c.rect(44, y, 246, 41, *COLORS[kind])
        c.text(167, y + 26, name, 14, 700, anchor="middle")
        center[name] = y + 20
    right = [(76, 178, "electoral-api", "electoral-api", ["identity · elections · partidos", "Se quedan: comparten reglas", "y cambian juntos. Conserva", "el lugar de cada mesa."]),
             (270, 106, "enrollment-service", "enrollment-service", ["Sale: su pico es la fase PROGRAMADA"]),
             (392, 106, "voting-service", "voting-service", ["Salen juntos: contar sigue a cerrar"]),
             (514, 82, "notifications-service", "notifications-service", ["Sale: el SMTP falla por su cuenta"])]
    for y, h, kind, name, lines in right:
        fill, stroke = COLORS[kind]
        c.rect(520, y, 288, h, fill, stroke, width=2)
        c.text(536, y + 28, name, 16, 700, stroke)
        for row, line in enumerate(lines):
            c.text(536, y + 54 + row * 20, line, 12.5)
        c.cylinder(818, y + h / 2 - 38, 118, 76, kind, name.split("-")[0], ["su base"])
    for name, turn, target in [("identity", 400, 120), ("elections", 415, 140), ("partidos", 430, 160)]:
        c.arrow([(290, center[name]), (turn, center[name]), (turn, target), (520, target)])
    c.arrow([(290, center["civilregistry"]), (450, center["civilregistry"]), (450, 230), (520, 230)])
    c.arrow([(290, center["civilregistry"]), (450, center["civilregistry"]), (450, 295), (520, 295)])
    c.label(368, center["civilregistry"] + 5, "se copia", 12.5)
    c.arrow([(290, center["padron"]), (470, center["padron"]), (470, 330), (520, 330)])
    c.arrow([(290, center["voting"]), (520, center["voting"])])
    c.arrow([(290, center["results"]), (470, center["results"]), (470, 465), (520, 465)])
    c.arrow([(290, center["notifications"]), (520, center["notifications"])])
    c.note(24, 616, 912, ["Se perdió:| la transacción única, que confirmaba lugar y padrón a la vez. La reemplazan una SAGA y el Outbox.",
                          "Se ganó:| votar aunque caiga electoral-api y atender cada pico por separado. Salieron módulos completos, no pedazos."])
    c.save(FOLDER)


def foreign_data():
    c = Canvas("04-como-obtener-un-dato-ajeno", "Cómo obtiene un servicio un dato que no es suyo", 590, "IDEAS / 04")
    c.rect(330, 74, 300, 62, *COLORS["person"], width=2)
    c.text(480, 101, "Necesito un dato", 15, 700, anchor="middle")
    c.text(480, 121, "¿de quién es?", 13, anchor="middle")
    c.arrow([(330, 105), (164, 105), (164, 290)])
    c.label(230, 109, "mío")
    c.arrow([(480, 136), (480, 176)])
    c.label(480, 160, "de otro servicio")
    c.rect(330, 176, 300, 62, *COLORS["person"], width=2)
    c.text(480, 201, "¿Se decide ahora,", 14, 700, anchor="middle")
    c.text(480, 221, "o es un hecho que ya pasó?", 14, 700, anchor="middle")
    c.arrow([(480, 238), (480, 290)])
    c.arrow([(630, 207), (796, 207), (796, 290)])
    c.label(716, 211, "ya pasó")
    c.label(480, 266, "se decide ahora")
    card(c, 24, 290, 280, 176, "external", "Consulta a mi propia base",
         ["Transacción local e inmediata", "", "Ejemplo: enrollment-service lee", "su padrón"], icon="postgres")
    card(c, 340, 290, 280, 176, "electoral-api", "Llamada HTTP a su dueño",
         ["Respuesta al momento, pero necesito", "que el otro esté vivo", "", "Ejemplo: reservar un lugar en una", "mesa. Solo electoral-api sabe si", "queda cupo"], icon="gate")
    card(c, 656, 290, 280, 176, "broker", "Evento y copia local",
         ["Sigo funcionando si el otro cae,", "con un segundo de retraso", "", "Ejemplo: voting-service guarda quién", "puede votar cuando llega", "EmpadronamientoConfirmado"], icon="rabbit")
    c.note(24, 488, 912, ["Nunca:| leer la tabla de otro servicio. Cada usuario de PostgreSQL solo puede conectarse a su propia base."], "bad")
    c.note(24, 534, 912, ["La copia es segura| porque el calendario y la papeleta se congelan al programar, y cada cambio de fase llega como otro evento."])
    c.save(FOLDER)


def failure_map():
    c = Canvas("05-que-pasa-si-algo-cae", "Qué sigue funcionando cuando algo cae", 720, "IDEAS / 05")
    columns = [["Iniciar", "sesión"], ["Administrar", "la elección"], ["Postular", "candidatos"], ["Empa-", "dronarse"],
               ["Votar"], ["Ver", "resultados"], ["Recibir", "correos"]]
    rows = [("gateway", "✕✕✕✕✕✕●"), ("electoral-api", "✕✕✕✕●●●"), ("enrollment-service", "●◐●✕●●●"), ("voting-service", "●◐●●✕✕●"),
            ("notifications-service", "●●●●●●◐"), ("RabbitMQ", "●◐●◐●●◐"), ("discovery-server", "●●●●●●●"), ("RENAP", "●●✕✕●●●"),
            ("Almacén de archivos", "●●✕●●●●"), ("PostgreSQL", "✕✕✕✕✕✕✕")]
    c.text(24, 104, "Si cae…", 14, 700, MUTED)
    kinds = {"●": ("good", "sigue"), "◐": ("wait", "después"), "✕": ("bad", "no")}
    for column, lines in enumerate(columns):
        for row, line in enumerate(lines):
            c.text(275 + column * 102, (88 if len(lines) == 2 else 97) + row * 18, line, 13, 700, anchor="middle")
    for row, (name, states) in enumerate(rows):
        y = 124 + row * 50
        c.text(24, y + 26, name, 14, 700)
        for column, state in enumerate(states):
            kind, word = kinds[state]
            fill, stroke = COLORS[kind]
            c.rect(228 + column * 102, y, 94, 40, fill, stroke, radius=8, width=2.5 if (row, column) == (1, 4) else 1.2)
            c.text(275 + column * 102, y + 25, word, 13, 700, stroke, "middle")
    c.note(24, 636, 912, ["Con la jornada abierta y la sesión iniciada,| votar solo depende del Gateway, de voting-service y de su base."], "good")
    c.text(24, 702, "«después»: el cambio se confirma y su efecto llega cuando el servicio vuelve, porque el evento espera en el Outbox o en su cola", 13, 500, MUTED)
    c.save(FOLDER)


def reservation_window():
    c = Canvas("06-ventana-de-la-reserva", "Cuánto dura un lugar reservado sin confirmar", 600, "IDEAS / 06")
    c.text(24, 92, "El tiempo avanza a la derecha y no está a escala", 13, 500, MUTED)
    cases = [("Todo sale bien", ["La ventana dura unas", "decenas de milisegundos"], 70, "good", "empadronado", "reserva", "registro en el padrón · 201"),
             ("Falla el registro", ["Se libera en la misma", "petición"], 190, "plain", "libre otra vez", "reserva", "SeatCompensation libera · 503"),
             ("No llegó la respuesta", ["SagaRecovery insiste", "cada 5 segundos"], 330, "plain", "libre otra vez", "¿reservó? · 504", "SagaRecovery libera"),
             ("El servicio se detiene", ["Se retoma al vencer sus", "12 segundos"], 450, "plain", "libre otra vez", "reserva", "vence y se libera")]
    for index, (title, lines, length, end_kind, end_text, start, finish) in enumerate(cases):
        y = 116 + index * 84
        c.text(24, y + 18, title, 14, 700)
        for row, line in enumerate(lines):
            c.text(24, y + 38 + row * 17, line, 12.5, color=MUTED)
        c.rect(230, y + 24, length, 34, *COLORS["wait"], radius=4)
        if length > 150:
            c.text(230 + length / 2, y + 46, "quizá ocupado" if "?" in start else "ocupado, sin confirmar", 13, 700, COLORS["wait"][1], "middle")
        c.rect(230 + length, y + 24, 706 - length, 34, *COLORS[end_kind], radius=4)
        c.text(230 + length + (706 - length) / 2, y + 46, end_text, 13, 700, COLORS[end_kind][1] if end_kind == "good" else MUTED, "middle")
        c.text(230, y + 16, start, 12.5, 600, LINE)
        c.text(max(230 + length, 300), y + 16, finish, 12.5, 600, LINE)
    c.note(24, 462, 912, ["Mientras la barra es amarilla,| el lugar cuenta en table-occupancy y todavía no en totalEnrolled.",
                          "Por eso el error posible es rechazar a alguien de más,| nunca asignar dos veces el mismo lugar."])
    c.legend([("wait", "Reservado, SAGA sin terminar"), ("good", "Confirmado en el padrón"), ("plain", "Disponible")])
    c.save(FOLDER)


def vote_privacy():
    c = Canvas("07-privacidad-del-voto", "Quién votó y qué se votó, siempre separados", 700, "VOTING-SERVICE / 07")
    card(c, 24, 74, 280, 92, "electoral-api", "electoral-api", ["Sabe quién es la cuenta 57", "No sabe si votó"], icon="person")
    card(c, 340, 74, 280, 92, "enrollment-service", "enrollment-service", ["Sabe su CUI, centro y mesa", "No sabe si votó"], icon="id")
    card(c, 656, 74, 280, 92, "notifications-service", "notifications-service", ["Sabe su correo", "No sabe si votó"], icon="mail")
    c.rect(24, 190, 912, 414, *COLORS["voting-service"], width=2)
    c.text(44, 217, "voting-service · guarda números de cuenta; nunca CUI, nombre ni correo", 15, 700, COLORS["voting-service"][1])

    def rows(x, y, w, title, header, values, colors):
        c.rect(x, y, w, 146, "#ffffff", COLORS["voting-service"][1])
        c.text(x + 14, y + 23, title, 13.5, 700)
        c.text(x + 14, y + 47, header[0], 12, 600, MUTED)
        c.text(x + w - 14, y + 47, header[1], 12, 600, MUTED, "end")
        for index, (value, xmin) in enumerate(values):
            c.text(x + 14, y + 74 + index * 26, value, 13)
            fill, stroke = COLORS[colors[index]]
            c.rect(x + w - 66, y + 58 + index * 26, 52, 22, fill, stroke, radius=5)
            c.text(x + w - 40, y + 74 + index * 26, xmin, 12.5, 700, stroke, "middle")

    participations = [("cuenta 57", "801"), ("cuenta 12", "802"), ("cuenta 90", "803")]
    marks = ["wait", "electoral-api", "good"]
    for y, moment in [(236, "Durante la jornada"), (416, "Después del cierre")]:
        c.text(44, y + 62, moment.rsplit(" ", 2)[0] if moment.startswith("Durante") else "Después", 14, 700)
        c.text(44, y + 81, "la jornada" if moment.startswith("Durante") else "del cierre", 14, 700)
        rows(150, y, 280, "participations · quién votó", ("quién", "xmin"), participations, marks)
    rows(600, 236, 316, "cast_ballots · qué se votó", ("papeleta sin dueño", "xmin"),
         [("papeleta a", "801"), ("papeleta b", "802"), ("papeleta c", "803")], marks)
    rows(600, 416, 316, "cast_ballots · reordenadas", ("papeleta sin dueño", "xmin"),
         [("papeleta c", "950"), ("papeleta a", "950"), ("papeleta b", "950")], ["external"] * 3)
    c.text(515, 292, "ninguna columna une", 12.5, 600, anchor="middle")
    c.text(515, 309, "cuenta y papeleta, pero", 12.5, 600, anchor="middle")
    c.text(515, 326, "la base anota la misma", 12.5, 600, anchor="middle")
    c.text(515, 343, "transacción", 12.5, 600, COLORS["bad"][1], "middle")
    c.text(515, 472, "Scrutiny copia,", 12.5, 600, anchor="middle")
    c.text(515, 489, "borra e inserta en", 12.5, 600, anchor="middle")
    c.text(515, 506, "orden aleatorio: al", 12.5, 600, anchor="middle")
    c.text(515, 523, "consultar, no coinciden", 12.5, 600, COLORS["good"][1], "middle")
    c.text(44, 588, "Los números son un ejemplo. xmin es la columna oculta donde PostgreSQL guarda qué transacción escribió la fila", 12.5, 500, MUTED)
    c.note(24, 622, 912, ["Hacia afuera solo salen conteos:| votar no publica eventos, no envía correos, no se registra en logs y responde 201 sin cuerpo."])
    c.save(FOLDER)


def two_credentials():
    c = Canvas("08-dos-credenciales", "Dos credenciales y dos comprobaciones", 610, "SEGURIDAD / 08")
    c.text(24, 92, "Una persona, con el token de usuario (JWT_SECRET, 60 minutos)", 14, 700, COLORS["electoral-api"][1])
    steps = [("person", "person", "Cliente", ["Token firmado por", "electoral-api"]),
             ("system", "gate", "gateway", ["¿Firma, emisor y", "vencimiento válidos?"]),
             ("electoral-api", "jwt", "Endpoint", ["Valida otra vez y", "comprueba el rol"]),
             ("good", "lock", "Caso de uso", ["¿El recurso es de", "quien lo pide?"])]
    for index, (kind, icon, title, lines) in enumerate(steps):
        x = 24 + index * 240
        card(c, x, 108, 192, 92, kind, title, lines, icon=icon)
        if index < 3:
            c.arrow([(x + 192, 154), (x + 240, 154)])
    c.text(24, 244, "Un servicio, con su propio token (SERVICE_JWT_SECRET, 1 minuto)", 14, 700, COLORS["enrollment-service"][1])
    card(c, 24, 260, 312, 92, "enrollment-service", "enrollment-service", ["Firma un token con rol SERVICE", "en cada llamada"], icon="jwt")
    card(c, 624, 260, 312, 92, "electoral-api", "electoral-api · /internal/v1/**", ["Reservar, liberar y consultar ocupación", "Solo acepta el rol SERVICE"], icon="lock")
    c.arrow([(336, 306), (624, 306)])
    c.label(480, 310, "directo, sin pasar por el Gateway", 12.5)
    c.text(24, 396, "Lo que se intenta y dónde se detiene", 14, 700, COLORS["bad"][1])
    attempts = [("Llegar directo a un servicio, sin token", "401", "el servicio valida por sí mismo"),
                ("Pedir una ruta con otro rol", "403", "lo decide el rol, en el Endpoint"),
                ("Pedir /internal por el Gateway", "404", "la ruta no está publicada"),
                ("Pedir /internal como administrador", "403", "una persona nunca recibe el rol SERVICE")]
    for index, (attempt, status, why) in enumerate(attempts):
        y = 412 + index * 42
        c.rect(24, y, 912, 34, "#ffffff", "#cbd5e1", radius=8)
        c.text(40, y + 22, attempt, 13.5, 600)
        c.rect(420, y + 5, 54, 24, *COLORS["bad"], radius=6)
        c.text(447, y + 22, status, 13, 700, COLORS["bad"][1], "middle")
        c.text(496, y + 22, why, 13.5, color=MUTED)
    c.save(FOLDER)


def measurements():
    c = Canvas("09-lo-que-se-midio", "Lo que se midió con el sistema funcionando", 742, "IDEAS / 09")
    c.text(24, 88, "Tiempo de respuesta por el Gateway", 15, 700)
    c.text(24, 108, "Barra: la mitad responde antes. Raya: 95 de cada 100 responden antes", 13, 400, MUTED)
    # Operación, condición, mediana y percentil 95 en milisegundos
    times = [("Votar", "de uno en uno", 5, 8), ("Votar", "50 a la vez", 145, 294),
             ("Ver mi papeleta", "50 a la vez", 50, 95), ("Ver la participación", "50 a la vez", 81, 158),
             ("Listar elecciones", "50 a la vez", 111, 312), ("Iniciar sesión", "10 a la vez", 276, 405),
             ("Empadronarse", "de uno en uno", 217, 228)]
    left, scale = 300, 1.15
    c.rect(left, 122, 1, 206, "#cbd5e1", "#cbd5e1", radius=0, width=0)
    for index, (name, condition, half, most) in enumerate(times):
        y = 126 + index * 29
        c.text(24, y + 13, name, 13.5, 600)
        c.text(left - 12, y + 13, condition, 12.5, 400, MUTED, "end")
        c.rect(left, y, half * scale, 18, "#1d4ed8", "#1d4ed8", radius=3, width=0)
        c.parts.append(f'<path d="M{left + half * scale} {y + 9}H{left + most * scale}M{left + most * scale} {y + 3}v12" '
                       f'stroke="{LINE}" stroke-width="2" fill="none"/>')
        c.text(left + most * scale + 10, y + 13, f"{half} ms · {most} ms", 13)

    c.text(24, 366, "Muchas solicitudes a la vez: el resultado es exacto", 15, 700)
    exact = [("120 piden 40 lugares", "40", ["entran. Los otros 80", "reciben un rechazo"], "enrollment-service"),
             ("Una cuenta vota 50 veces", "1", ["papeleta. Las otras 49", "reciben 409"], "voting-service"),
             ("8 revisores, una solicitud", "1", ["decisión. Las otras 7", "se rechazan"], "partidos"),
             ("Un evento llega 2 veces", "1", ["registro y un solo", "correo"], "broker")]
    for index, (title, number, lines, kind) in enumerate(exact):
        x = 24 + index * 231
        fill, stroke = COLORS[kind]
        c.rect(x, 380, 219, 104, fill, stroke)
        c.text(x + 14, 405, title, 13.5, 700)
        c.text(x + 14, 459, number, 38, 700, stroke)
        for row, line in enumerate(lines):
            c.text(x + (72 if len(number) > 1 else 46), 440 + row * 19, line, 13)

    c.text(24, 522, "Con una parte caída o lenta: lo demás sigue", 15, 700)
    failures = [("RabbitMQ detenido", "wait", ["10 de 10 se empadronan", "200 de 200 votan",
                                              "La copia de votación queda al día", "6.7 s después de reiniciarlo"]),
                ("electoral-api no contesta", "wait", ["300 de 300 votan", "Empadronarse falla en 1.4 s y,",
                                                      "con el circuito abierto, en 0.2 s", "Ningún lugar queda perdido"]),
                ("Un servicio tarda 1 s", "wait", ["100 solicitudes juntas al Gateway", "Con 5 conexiones: 20.1 s",
                                                  "Con 50 conexiones: 2.2 s"])]
    for index, (title, kind, lines) in enumerate(failures):
        card(c, 24 + index * 308, 536, 296, 124, kind, title, lines, 13.5)
    c.text(480, 692, "Las condiciones de cada medición están en la sección 12.1 del manual", 13, 500, MUTED, "middle")
    c.text(480, 714, "Una sola máquina de 4 núcleos: sirven para comparar y comprobar, no como capacidad de producción", 13, 500,
           MUTED, "middle")
    c.save(FOLDER)


# Los pasos del centro son la dirección propuesta: por eso van con borde punteado
def growth():
    c = Canvas("10-como-sigue-creciendo", "Cómo sigue creciendo: señal, paso y punto de partida", 750, "IDEAS / 10")
    for x, title in [(24, "Cuando aparezca esta señal…"), (336, "…el paso sería (propuesto)"), (648, "Lo que ya está listo hoy")]:
        c.text(x, 92, title, 14, 700, MUTED)
    rows = [("Más demanda en una fase", ["Pico de empadronamiento", "o de votación"],
             "Más instancias del servicio", ["Solo del que tiene la carga"],
             ["Sin sesión en memoria y con los", "bloqueos en la base. Probado con", "dos instancias de cada servicio"]),
            ("PostgreSQL llega a su límite", ["Las cuatro bases comparten", "servidor"],
             "Un servidor por base", ["Después, partir por elección", "participaciones y papeletas"],
             ["Cada servicio tiene su base y su", "usuario, sin tablas ni claves", "foráneas compartidas"]),
            ("RENAP limita el ritmo", ["Picos sostenidos sobre 60", "consultas por minuto"],
             "202 y una cola de solicitudes", ["El trámite termina en", "segundo plano"],
             ["La SAGA guarda cada paso y el", "ciudadano ya puede consultar", "el estado de su solicitud"]),
            ("Más aplicaciones o equipos", ["O cerrar una sesión en el", "momento"],
             "Servicio de identidad (IAM)", ["Tokens revocables y con", "un destino cada uno"],
             ["Un solo servicio emite tokens de", "usuario, y el de servicio ya lleva", "su destino en aud"]),
            ("Alguien más necesita los hechos", ["Auditoría, estadísticas,", "otro canal de avisos"],
             "Un consumidor nuevo", ["Declara su propia cola"],
             ["Eventos con versión y catálogo.", "Quien publica no se entera ni", "cambia"]),
            ("Seguir trazas a gran escala", ["Más servicios y más", "instancias"],
             "Recolector y trazas", ["Una herramienta que junte y", "grafique los logs"],
             ["Logs en JSON con el mismo traceId", "por HTTP y por RabbitMQ"])]
    for index, (signal, why, step, how, ready) in enumerate(rows):
        y = 106 + index * 98
        for x, kind, title, lines in [(24, "wait", signal, why), (336, "system", step, how)]:
            fill, stroke = COLORS[kind]
            c.rect(x, y, 288, 86, fill, stroke, dash="6 4" if kind == "system" else "")
            c.text(x + 14, y + 25, title, 14, 700, stroke)
            for row, line in enumerate(lines):
                c.text(x + 14, y + 47 + row * 18, line, 13)
        c.rect(648, y, 288, 86, *COLORS["good"])
        for row, line in enumerate(ready):
            c.text(662, y + 27 + row * 20, line, 13)
        c.arrow([(312, y + 43), (336, y + 43)])
        c.parts.append(f'<path d="M624 {y + 43}H648" stroke="{COLORS["good"][1]}" stroke-width="2" fill="none"/>')
    c.legend([("wait", "Señal"), ("system", "Paso propuesto, sin construir"), ("good", "Ya construido")])
    c.save(FOLDER)


def time_budget():
    c = Canvas("11-presupuesto-de-tiempo", "Presupuesto de tiempo del empadronamiento", 470, "IDEAS / 11")
    left, scale = 60, 56
    c.text(24, 92, "Lo máximo que puede durar cada parte. Cuando todo responde, el trámite completo toma unos 220 ms", 13, 500, MUTED)
    c.rect(left, 112, 15 * scale, 44, *COLORS["boundary"])
    c.text(left + 14, 139, "gateway · espera hasta 15 s", 14, 700, COLORS["boundary"][1])
    c.rect(left, 166, 12 * scale, 44, *COLORS["enrollment-service"])
    c.text(left + 14, 193, "enrollment-service · el trámite completo, hasta 12 s", 14, 700, COLORS["enrollment-service"][1])
    c.text(left + 12 * scale + 12, 186, "Margen: responde quien", 12.5, 500, MUTED)
    c.text(left + 12 * scale + 12, 203, "sabe qué quedó hecho", 12.5, 500, MUTED)
    split = left + 6.8 * scale
    c.rect(left, 220, 6.8 * scale, 88, *COLORS["external"])
    c.text(left + 14, 245, "RENAP · hasta 6.8 s", 14, 700)
    c.text(left + 14, 268, "Token: 2 s si lo renueva otra solicitud", 13)
    c.text(left + 14, 288, "Consulta: 1 s para conectar y 4 s para leer", 13)
    c.rect(split, 220, 5.2 * scale, 88, *COLORS["electoral-api"])
    c.text(split + 14, 245, "Reservar · 5.2 s apartados", 14, 700, COLORS["electoral-api"][1])
    x = split + 2
    for index, (length, name) in enumerate([(1.5, "1.5 s"), (0.2, ""), (1.5, "1.5 s"), (0.4, ""), (1.5, "1.5 s")]):
        if name:
            c.rect(x, 260, length * scale, 30, "#ffffff", COLORS["electoral-api"][1], radius=4)
            c.text(x + length * scale / 2, 280, name, 13, 600, anchor="middle")
        x += length * scale
    c.rect(left, 324, 15 * scale, 1, "#cbd5e1", "#cbd5e1", radius=0, width=0)
    for second in range(0, 16, 3):
        c.text(left + second * scale, 344, f"{second} s", 12.5, 500, MUTED, "middle")
    c.note(24, 366, 912, ["Lo que ya no cabe no se inicia:| si RENAP gasta su parte, se responde 503 sin haber pedido un lugar que habría que devolver.",
                          "Tres intentos con pausas de 200 y 400 ms:| suman 5.1 s y caben en lo apartado. Todos los valores se ajustan por entorno."])
    c.save(FOLDER)


DIAGRAMS = {"01-mapa-mental": mind_map, "02-de-la-idea-a-la-arquitectura": decision_path,
            "03-del-monolito-a-los-servicios": evolution, "04-como-obtener-un-dato-ajeno": foreign_data,
            "05-que-pasa-si-algo-cae": failure_map, "06-ventana-de-la-reserva": reservation_window,
            "07-privacidad-del-voto": vote_privacy, "08-dos-credenciales": two_credentials, "09-lo-que-se-midio": measurements,
            "10-como-sigue-creciendo": growth, "11-presupuesto-de-tiempo": time_budget}

if __name__ == "__main__":
    for wanted in sys.argv[1:] or DIAGRAMS:
        DIAGRAMS[wanted]()
