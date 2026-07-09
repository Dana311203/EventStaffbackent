from pathlib import Path

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import LETTER
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import inch
from reportlab.platypus import (
    Image,
    KeepTogether,
    ListFlowable,
    ListItem,
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parents[1]
OUTPUT_DIR = ROOT / "output" / "pdf"
OUTPUT_PDF = OUTPUT_DIR / "EventStaff_informe_tecnico.pdf"
SCREENSHOT = ROOT / "eventstaff-device.png"


def p(text: str, style: ParagraphStyle) -> Paragraph:
    return Paragraph(text, style)


def bullet_items(items, style):
    return ListFlowable(
        [ListItem(p(item, style), leftIndent=8) for item in items],
        bulletType="bullet",
        leftIndent=18,
        bulletFontName="Helvetica",
        bulletFontSize=8,
    )


def header_footer(canvas, doc):
    canvas.saveState()
    width, height = LETTER
    canvas.setStrokeColor(colors.HexColor("#d9e2df"))
    canvas.setLineWidth(0.7)
    canvas.line(doc.leftMargin, height - 0.55 * inch, width - doc.rightMargin, height - 0.55 * inch)
    canvas.setFont("Helvetica", 8)
    canvas.setFillColor(colors.HexColor("#5c6f69"))
    canvas.drawString(doc.leftMargin, height - 0.43 * inch, "EventStaff - Informe técnico KMP")
    canvas.drawRightString(width - doc.rightMargin, 0.42 * inch, f"Página {doc.page}")
    canvas.restoreState()


def build_styles():
    base = getSampleStyleSheet()
    styles = {
        "cover_title": ParagraphStyle(
            "cover_title",
            parent=base["Title"],
            fontName="Helvetica-Bold",
            fontSize=27,
            leading=32,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#123c35"),
            spaceAfter=10,
        ),
        "cover_subtitle": ParagraphStyle(
            "cover_subtitle",
            parent=base["Normal"],
            fontName="Helvetica",
            fontSize=12.5,
            leading=18,
            alignment=TA_CENTER,
            textColor=colors.HexColor("#47645d"),
            spaceAfter=20,
        ),
        "section": ParagraphStyle(
            "section",
            parent=base["Heading1"],
            fontName="Helvetica-Bold",
            fontSize=15,
            leading=19,
            textColor=colors.HexColor("#123c35"),
            spaceBefore=14,
            spaceAfter=8,
        ),
        "subsection": ParagraphStyle(
            "subsection",
            parent=base["Heading2"],
            fontName="Helvetica-Bold",
            fontSize=11.5,
            leading=15,
            textColor=colors.HexColor("#1e5a4f"),
            spaceBefore=8,
            spaceAfter=5,
        ),
        "body": ParagraphStyle(
            "body",
            parent=base["BodyText"],
            fontName="Helvetica",
            fontSize=10.3,
            leading=15.2,
            alignment=TA_JUSTIFY,
            textColor=colors.HexColor("#263330"),
            spaceAfter=7,
        ),
        "body_left": ParagraphStyle(
            "body_left",
            parent=base["BodyText"],
            fontName="Helvetica",
            fontSize=10.1,
            leading=14.6,
            alignment=TA_LEFT,
            textColor=colors.HexColor("#263330"),
            spaceAfter=6,
        ),
        "small": ParagraphStyle(
            "small",
            parent=base["BodyText"],
            fontName="Helvetica",
            fontSize=8.7,
            leading=12,
            textColor=colors.HexColor("#4d5f59"),
        ),
        "table_head": ParagraphStyle(
            "table_head",
            parent=base["BodyText"],
            fontName="Helvetica-Bold",
            fontSize=8.3,
            leading=10.5,
            textColor=colors.white,
            alignment=TA_CENTER,
        ),
        "table_cell": ParagraphStyle(
            "table_cell",
            parent=base["BodyText"],
            fontName="Helvetica",
            fontSize=8.1,
            leading=10.8,
            textColor=colors.HexColor("#263330"),
        ),
        "status_ok": ParagraphStyle(
            "status_ok",
            parent=base["BodyText"],
            fontName="Helvetica-Bold",
            fontSize=9.5,
            leading=12.5,
            textColor=colors.HexColor("#146b46"),
        ),
        "status_warn": ParagraphStyle(
            "status_warn",
            parent=base["BodyText"],
            fontName="Helvetica-Bold",
            fontSize=9.5,
            leading=12.5,
            textColor=colors.HexColor("#8a4b00"),
        ),
    }
    return styles


def process_table(styles):
    rows = [
        [
            p("Proceso", styles["table_head"]),
            p("Función principal", styles["table_head"]),
            p("Descripción en EventStaff", styles["table_head"]),
            p("Implementación en KMP", styles["table_head"]),
        ],
        [
            p("Proveedores de contenido", styles["table_cell"]),
            p("Permitir que el usuario seleccione recursos del sistema.", styles["table_cell"]),
            p("La app abre el selector de imagen y el selector de contacto. El usuario decide qué imagen o contacto asociar al evento.", styles["table_cell"]),
            p("Se implementó en Android con ContentResolver, ActivityResultContracts, ContactsContract y persistencia local de la selección.", styles["table_cell"]),
        ],
        [
            p("Servicios web", styles["table_cell"]),
            p("Comunicar la app con servicios remotos mediante HTTP/HTTPS.", styles["table_cell"]),
            p("La app consulta una API REST de ejemplo y también envía/recibe asignaciones mediante un servidor REST local.", styles["table_cell"]),
            p("La lógica está en commonMain usando Ktor Client. En Android se usa la implementación JVM con cliente OkHttp.", styles["table_cell"]),
        ],
        [
            p("Tareas en segundo plano", styles["table_cell"]),
            p("Ejecutar procesos sin bloquear la interfaz.", styles["table_cell"]),
            p("Se simula una sincronización de personal y eventos mientras el usuario puede seguir usando la aplicación.", styles["table_cell"]),
            p("La lógica de estado se comparte y Android ejecuta la tarea con WorkManager y CoroutineWorker.", styles["table_cell"]),
        ],
        [
            p("Notificaciones", styles["table_cell"]),
            p("Informar eventos importantes al usuario.", styles["table_cell"]),
            p("La app muestra avisos locales de baja interrupción para asignaciones y sincronizaciones.", styles["table_cell"]),
            p("Se creó un canal de notificación en Android y se solicita permiso POST_NOTIFICATIONS cuando la versión lo requiere.", styles["table_cell"]),
        ],
    ]

    table = Table(rows, colWidths=[1.23 * inch, 1.35 * inch, 2.0 * inch, 2.15 * inch], repeatRows=1)
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#1d5c51")),
                ("GRID", (0, 0), (-1, -1), 0.45, colors.HexColor("#cbd8d4")),
                ("BACKGROUND", (0, 1), (-1, -1), colors.HexColor("#f7faf8")),
                ("VALIGN", (0, 0), (-1, -1), "TOP"),
                ("LEFTPADDING", (0, 0), (-1, -1), 6),
                ("RIGHTPADDING", (0, 0), (-1, -1), 6),
                ("TOPPADDING", (0, 0), (-1, -1), 6),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
            ]
        )
    )
    return table


def status_table(styles):
    rows = [
        [p("Elemento probado", styles["table_head"]), p("Resultado", styles["table_head"]), p("Evidencia", styles["table_head"])],
        [p("Compilación del proyecto", styles["table_cell"]), p("Correcto", styles["status_ok"]), p("Gradle generó el APK debug sin errores.", styles["table_cell"])],
        [p("Instalación en dispositivos", styles["table_cell"]), p("Correcto", styles["status_ok"]), p("La app se instaló en vivo V2419 y HUAWEI STK-LX3.", styles["table_cell"])],
        [p("Almacenamiento local", styles["table_cell"]), p("Correcto", styles["status_ok"]), p("Se guardaron datos en SharedPreferences en ambos teléfonos.", styles["table_cell"])],
        [p("Intercambio por USB", styles["table_cell"]), p("Correcto", styles["status_ok"]), p("Cada dispositivo envió una asignación y ambos recibieron la lista del servidor.", styles["table_cell"])],
        [p("Modo local/offline", styles["table_cell"]), p("Correcto", styles["status_ok"]), p("La asignación se guarda y consulta sin depender del servidor.", styles["table_cell"])],
        [p("Modo LAN", styles["table_cell"]), p("Pendiente", styles["status_warn"]), p("Los teléfonos no alcanzan la IP 192.168.1.115:8080 por la red Wi-Fi.", styles["table_cell"])],
    ]

    table = Table(rows, colWidths=[2.0 * inch, 1.25 * inch, 3.48 * inch], repeatRows=1)
    table.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#1d5c51")),
                ("GRID", (0, 0), (-1, -1), 0.45, colors.HexColor("#cbd8d4")),
                ("BACKGROUND", (0, 1), (-1, -1), colors.HexColor("#fbfcfb")),
                ("VALIGN", (0, 0), (-1, -1), "TOP"),
                ("LEFTPADDING", (0, 0), (-1, -1), 6),
                ("RIGHTPADDING", (0, 0), (-1, -1), 6),
                ("TOPPADDING", (0, 0), (-1, -1), 6),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
            ]
        )
    )
    return table


def build_story(styles):
    story = []

    story.append(Spacer(1, 1.0 * inch))
    story.append(p("Informe técnico del proyecto EventStaff", styles["cover_title"]))
    story.append(
        p(
            "Aplicación móvil multiplataforma con Kotlin Multiplatform para la administración de meseros, encargados y eventos en restaurantes.",
            styles["cover_subtitle"],
        )
    )
    story.append(Spacer(1, 0.25 * inch))
    summary = Table(
        [
            [p("<b>Materia:</b> Servicio y notificación en aplicaciones móviles", styles["body_left"])],
            [p("<b>Tecnología principal:</b> Kotlin Multiplatform, Android Studio y Kotlin", styles["body_left"])],
            [p("<b>Fecha:</b> 9 de julio de 2026", styles["body_left"])],
            [p("<b>Estado:</b> Funcional en modo local y USB; modo LAN pendiente por bloqueo de red/firewall.", styles["body_left"])],
        ],
        colWidths=[6.5 * inch],
    )
    summary.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, -1), colors.HexColor("#eef6f2")),
                ("BOX", (0, 0), (-1, -1), 0.8, colors.HexColor("#9fbfb5")),
                ("LEFTPADDING", (0, 0), (-1, -1), 14),
                ("RIGHTPADDING", (0, 0), (-1, -1), 14),
                ("TOPPADDING", (0, 0), (-1, -1), 8),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 8),
            ]
        )
    )
    story.append(summary)
    story.append(Spacer(1, 0.4 * inch))
    story.append(
        p(
            "Este documento describe qué se desarrolló, cómo funciona la aplicación y cuál es el error técnico que permanece presente durante la prueba por red LAN.",
            styles["body"],
        )
    )
    story.append(PageBreak())

    story.append(p("1. Descripción general del proyecto", styles["section"]))
    story.append(
        p(
            "EventStaff es una aplicación orientada al control operativo de restaurantes. Su objetivo es facilitar la administración de meseros, encargados y eventos, manteniendo la información organizada y disponible desde dispositivos móviles. El proyecto se desarrolló con Kotlin Multiplatform para separar la lógica de negocio compartida de las funciones específicas del sistema operativo Android.",
            styles["body"],
        )
    )
    story.append(
        p(
            "La aplicación no se limita a mostrar datos estáticos. Integra mecanismos reales de una aplicación móvil moderna: acceso a contenido del sistema, comunicación con servicios web, procesos en segundo plano, almacenamiento local, notificaciones y envío de información entre dos dispositivos.",
            styles["body"],
        )
    )

    story.append(p("2. Trabajo realizado", styles["section"]))
    story.append(
        bullet_items(
            [
                "Se diseñó una interfaz profesional llamada EventStaff con tarjetas operativas, botones claros e iconografía para cada proceso.",
                "Se creó un módulo compartido KMP para modelos, lógica del evento, cliente web y estructuras de intercambio.",
                "Se implementó almacenamiento local para conservar el resumen del evento, selección de contacto, selección de imagen, modo de servidor y transferencias.",
                "Se agregó selección real de imagen y contacto mediante componentes del sistema Android.",
                "Se integró Ktor Client para consultar servicios web y enviar/recibir asignaciones REST.",
                "Se implementó WorkManager para ejecutar una sincronización en segundo plano.",
                "Se agregó un canal de notificaciones locales de baja interrupción.",
                "Se preparó un servidor REST local de prueba para validar comunicación entre dos dispositivos.",
            ],
            styles["body_left"],
        )
    )

    story.append(p("3. Funcionamiento de la aplicación", styles["section"]))
    story.append(
        p(
            "Al abrir la aplicación, el usuario visualiza un panel operativo con el evento activo, el número de meseros disponibles, los encargados activos y las acciones principales. Desde el mismo panel puede seleccionar contenido del dispositivo, guardar información, consultar un servicio web, sincronizar, enviar asignaciones, recibir asignaciones o mostrar una notificación.",
            styles["body"],
        )
    )
    story.append(
        p(
            "El flujo principal de uso es el siguiente: el usuario prepara o consulta la asignación del evento, selecciona opcionalmente una imagen o contacto, guarda el resumen localmente y después decide si trabajará en modo local, modo USB o modo LAN. En modo local, los datos permanecen en el teléfono. En modo USB, los dispositivos se comunican con el servidor local de la computadora usando adb reverse. En modo LAN, los teléfonos intentan comunicarse con la IP de la computadora dentro de la misma red Wi-Fi.",
            styles["body"],
        )
    )

    if SCREENSHOT.exists():
        story.append(Spacer(1, 4))
        story.append(
            KeepTogether(
                [
                    p("Vista de la aplicación durante las pruebas", styles["subsection"]),
                    Image(str(SCREENSHOT), width=2.15 * inch, height=4.8 * inch),
                    p("Captura usada como evidencia visual de la interfaz EventStaff en dispositivo Android.", styles["small"]),
                ]
            )
        )

    story.append(PageBreak())
    story.append(p("4. Tabla comparativa de procesos implementados", styles["section"]))
    story.append(process_table(styles))

    story.append(p("5. Arquitectura utilizada", styles["section"]))
    story.append(
        p(
            "La arquitectura separa responsabilidades para mantener el proyecto ordenado. El módulo compartido contiene las reglas de negocio, modelos de datos y comunicación web reutilizable. El módulo Android contiene las funciones que dependen directamente del sistema, como permisos, proveedores de contenido, almacenamiento, notificaciones y tareas en segundo plano.",
            styles["body"],
        )
    )
    story.append(
        bullet_items(
            [
                "<b>commonMain:</b> contiene modelos como StaffMember, RestaurantEvent y SharedAssignmentDto, además de servicios compartidos y cliente Ktor.",
                "<b>androidMain/app:</b> integra ContentResolver, ActivityResultContracts, SharedPreferences, WorkManager y NotificationCompat.",
                "<b>Servidor REST local:</b> recibe asignaciones mediante POST /assignments y devuelve la lista mediante GET /assignments.",
            ],
            styles["body_left"],
        )
    )

    story.append(p("6. Pruebas realizadas", styles["section"]))
    story.append(status_table(styles))
    story.append(Spacer(1, 8))
    story.append(
        p(
            "Las pruebas se realizaron con dos dispositivos Android conectados a la computadora: vivo V2419 y HUAWEI STK-LX3. En ambos casos la aplicación se instaló, abrió y ejecutó correctamente. Se confirmó que los datos se guardan localmente, que el intercambio por USB funciona y que las notificaciones se muestran sin bloquear la experiencia del usuario.",
            styles["body"],
        )
    )

    story.append(p("7. Error presente", styles["section"]))
    story.append(
        p(
            "El error pendiente se presenta únicamente en el modo LAN. La aplicación intenta conectarse al servidor REST mediante la dirección http://192.168.1.115:8080, que corresponde a la IP Wi-Fi de la computadora. Aunque el servidor local está activo y escucha en 0.0.0.0:8080, los dos teléfonos no logran alcanzar esa IP desde la red inalámbrica.",
            styles["body"],
        )
    )
    story.append(
        p(
            "Durante la prueba, ambos dispositivos fallaron al hacer ping a 192.168.1.115. Esto indica que el problema no está en la lógica principal de la aplicación, sino en la conectividad de red entre los teléfonos y la computadora. La causa más probable es una regla de Windows Defender Firewall, una configuración de red pública o un bloqueo del router que impide conexiones entrantes hacia el puerto 8080.",
            styles["body"],
        )
    )

    error_box = Table(
        [
            [p("<b>Mensaje observado:</b>", styles["body_left"])],
            [p("No se pudieron recibir asignaciones. Failed to connect to /192.168.1.115:8080.", styles["body_left"])],
            [p("<b>Interpretación:</b>", styles["body_left"])],
            [p("La app funciona, pero el teléfono no puede llegar al servidor por la red LAN.", styles["body_left"])],
            [p("<b>Solución recomendada:</b>", styles["body_left"])],
            [p("Permitir conexiones entrantes TCP al puerto 8080 en Windows Defender Firewall y confirmar que la red Wi-Fi esté configurada como privada.", styles["body_left"])],
        ],
        colWidths=[6.5 * inch],
    )
    error_box.setStyle(
        TableStyle(
            [
                ("BACKGROUND", (0, 0), (-1, -1), colors.HexColor("#fff7e8")),
                ("BOX", (0, 0), (-1, -1), 0.8, colors.HexColor("#d79b49")),
                ("LEFTPADDING", (0, 0), (-1, -1), 10),
                ("RIGHTPADDING", (0, 0), (-1, -1), 10),
                ("TOPPADDING", (0, 0), (-1, -1), 5),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
            ]
        )
    )
    story.append(error_box)

    story.append(p("8. Conclusión", styles["section"]))
    story.append(
        p(
            "EventStaff cumple con los procesos solicitados para una aplicación móvil moderna en Kotlin Multiplatform. La aplicación permite trabajar con contenido del sistema, servicios web, tareas en segundo plano, almacenamiento local, notificaciones e intercambio de información entre dispositivos. El funcionamiento fue validado correctamente en modo local y en modo USB. El único punto pendiente es habilitar la comunicación por LAN, la cual depende de permitir el tráfico de red hacia la computadora en el puerto 8080.",
            styles["body"],
        )
    )

    return story


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    styles = build_styles()
    doc = SimpleDocTemplate(
        str(OUTPUT_PDF),
        pagesize=LETTER,
        rightMargin=0.65 * inch,
        leftMargin=0.65 * inch,
        topMargin=0.78 * inch,
        bottomMargin=0.65 * inch,
        title="Informe técnico EventStaff",
        author="EventStaff",
    )
    doc.build(build_story(styles), onFirstPage=header_footer, onLaterPages=header_footer)
    print(OUTPUT_PDF)


if __name__ == "__main__":
    main()
