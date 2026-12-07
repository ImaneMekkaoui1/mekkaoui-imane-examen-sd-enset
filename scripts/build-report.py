#!/usr/bin/env python3
"""Génère le rapport à partir des résultats vérifiés et des captures locales."""

from itertools import count
from pathlib import Path
from xml.sax.saxutils import escape

from PIL import Image as Raster
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.platypus import (
    HRFlowable, Image, KeepTogether, PageBreak, Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle,
)
from reportlab.platypus.tableofcontents import TableOfContents

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "docs/report/Rapport_Examen_SD_Agentiques_Imane_Mekkaoui.pdf"
SHOTS = ROOT / "docs/screenshots"
REPOSITORY = "https://github.com/ImaneMekkaoui1/mekkaoui-imane-examen-sd-enset"
INK = colors.HexColor("#10213a")
ACCENT = colors.HexColor("#176d68")
TURQUOISE = colors.HexColor("#59d2c3")
MUTED = colors.HexColor("#4b5d70")
LINE = colors.HexColor("#d6e0e9")
PAPER = colors.HexColor("#f3f6f9")
MARGIN = 50
CONTENT_WIDTH = A4[0] - 2 * MARGIN - 12

STYLE = getSampleStyleSheet()
STYLE.add(ParagraphStyle("Contents", fontName="Helvetica-Bold", fontSize=27, leading=34, textColor=INK))
STYLE.add(ParagraphStyle("Section", fontName="Helvetica-Bold", fontSize=22, leading=27,
                         textColor=INK, spaceAfter=17, keepWithNext=True))
STYLE.add(ParagraphStyle("Subsection", fontName="Helvetica-Bold", fontSize=10.5, leading=14,
                         textColor=ACCENT, spaceBefore=9, spaceAfter=4, keepWithNext=True))
STYLE.add(ParagraphStyle("Body", fontName="Times-Roman", fontSize=12, leading=16.4,
                         textColor=INK, spaceAfter=8))
STYLE.add(ParagraphStyle("Caption", fontName="Helvetica", fontSize=9, leading=12,
                         textColor=MUTED, alignment=TA_LEFT))
STYLE.add(ParagraphStyle("FigureLabel", fontName="Helvetica-Bold", fontSize=8, leading=11,
                         textColor=ACCENT))
STYLE.add(ParagraphStyle("TableHead", fontName="Helvetica-Bold", fontSize=9, leading=12,
                         textColor=colors.white))
STYLE.add(ParagraphStyle("TableCell", fontName="Helvetica", fontSize=9, leading=13,
                         textColor=INK))


class Report(SimpleDocTemplate):
    def afterFlowable(self, flowable):
        if isinstance(flowable, Paragraph) and flowable.style.name == "Section":
            title = flowable.getPlainText()
            anchor = f"chapitre-{title.split(' ', 1)[0]}"
            self.canv.bookmarkPage(anchor)
            self.canv.addOutlineEntry(title, anchor)
            self.notify("TOCEntry", (0, title, self.page, anchor))


def cover(canvas, doc):
    width, height = A4
    canvas.setTitle("Gestion distribuée des bénéficiaires et des virements")
    canvas.setAuthor("Imane Mekkaoui")
    canvas.setSubject("Examen Systèmes Distribués Agentiques - ENSET Mohammedia")

    canvas.setFillColor(INK)
    canvas.rect(0, 340, width, height - 340, fill=1, stroke=0)
    canvas.setFillColor(colors.HexColor("#18334e"))
    panel = canvas.beginPath()
    panel.moveTo(width - 100, height)
    panel.lineTo(width, height)
    panel.lineTo(width, 340)
    panel.lineTo(width - 300, 340)
    panel.close()
    canvas.drawPath(panel, fill=1, stroke=0)

    canvas.setFillColor(TURQUOISE)
    canvas.setFont("Helvetica-Bold", 11)
    canvas.drawString(MARGIN, height - 71, "ENSET MOHAMMEDIA")
    canvas.setFillColor(colors.HexColor("#d8e5ef"))
    canvas.setFont("Helvetica", 11)
    canvas.drawString(MARGIN, height - 92, "Master SDIA")
    canvas.setStrokeColor(TURQUOISE)
    canvas.setLineWidth(2)
    canvas.line(MARGIN, height - 126, MARGIN + 54, height - 126)

    canvas.setFillColor(colors.white)
    canvas.setFont("Helvetica-Bold", 37)
    for i, line in enumerate(("Gestion distribuée", "des bénéficiaires", "et des virements")):
        canvas.drawString(MARGIN, height - 196 - i * 46, line)
    canvas.setFillColor(colors.HexColor("#d8e5ef"))
    canvas.setFont("Helvetica", 13)
    canvas.drawString(MARGIN, 415, "Rapport d’examen")
    canvas.setFont("Helvetica-Bold", 13)
    canvas.drawString(MARGIN, 391, "Systèmes Distribués Agentiques")

    for x, label, value in (
        (MARGIN, "ÉTUDIANTE", "Imane Mekkaoui"),
        (width / 2, "ENSEIGNANT", "Pr. Mohamed Youssfi"),
    ):
        canvas.setFillColor(ACCENT)
        canvas.setFont("Helvetica-Bold", 9)
        canvas.drawString(x, 279, label)
        canvas.setFillColor(INK)
        canvas.setFont("Times-Roman", 17)
        canvas.drawString(x, 252, value)

    canvas.setStrokeColor(LINE)
    canvas.setLineWidth(0.6)
    canvas.line(MARGIN, 208, width - MARGIN, 208)
    canvas.setFillColor(MUTED)
    canvas.setFont("Helvetica", 10)
    canvas.drawString(MARGIN, 178, "7 décembre 2026")
    label = "Consulter le dépôt du projet"
    canvas.setFillColor(ACCENT)
    canvas.drawString(MARGIN, 66, label)
    canvas.linkURL(REPOSITORY, (MARGIN, 62, MARGIN + canvas.stringWidth(label, "Helvetica", 10), 78))


def footer(canvas, doc):
    width, height = A4
    canvas.setStrokeColor(LINE)
    canvas.setLineWidth(0.5)
    canvas.line(MARGIN, height - 52, width - MARGIN, height - 52)
    canvas.line(MARGIN, 48, width - MARGIN, 48)
    canvas.setFillColor(MUTED)
    canvas.setFont("Helvetica", 8.5)
    canvas.drawString(MARGIN, height - 42, "SYSTÈMES DISTRIBUÉS AGENTIQUES")
    canvas.drawRightString(width - MARGIN, height - 42, "ENSET MOHAMMEDIA")
    canvas.drawString(MARGIN, 32, "Imane Mekkaoui  ·  Master SDIA")
    canvas.drawRightString(width - MARGIN, 32, f"{doc.page:02d}")


def p(text, style="Body"):
    return Paragraph(escape(text), STYLE[style])


def subsection(title, text):
    return [p(title, "Subsection"), p(text)]


def figure_panel(sequence, filename, caption, width_limit, height_limit):
    image = SHOTS / filename
    if not image.is_file():
        image = ROOT / "docs/architecture" / filename
    if not image.is_file():
        raise FileNotFoundError(image)

    with Raster.open(image) as raster:
        width, height = raster.size
    scale = min((width_limit - 18) / width, height_limit / height)
    path = image.relative_to(ROOT).as_posix()
    label = Paragraph(
        f'FIGURE {next(sequence):02d} &nbsp; · &nbsp; '
        f'<link href="{REPOSITORY}/blob/main/{path}" color="#176d68">Source</link>',
        STYLE["FigureLabel"],
    )
    artwork = Image(str(image), width * scale, height * scale)
    artwork.hAlign = "CENTER"
    panel = Table([[label], [artwork], [p(caption, "Caption")]], colWidths=[width_limit])
    panel.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), PAPER),
        ("ALIGN", (0, 1), (-1, 1), "CENTER"),
        ("BOX", (0, 0), (-1, -1), 0.45, LINE),
        ("LEFTPADDING", (0, 0), (-1, -1), 9),
        ("RIGHTPADDING", (0, 0), (-1, -1), 9),
        ("TOPPADDING", (0, 0), (-1, -1), 5),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 5),
    ]))
    return panel


def figure(sequence, filename, caption, max_height=315):
    panel = figure_panel(sequence, filename, caption, CONTENT_WIDTH, max_height)
    return [KeepTogether([panel, Spacer(1, 10)])]


def figure_pair(sequence, left, right):
    gap = 12
    width = (CONTENT_WIDTH - gap) / 2
    panels = [figure_panel(sequence, *entry, width, 160) for entry in (left, right)]
    pair = Table([[panels[0], "", panels[1]]], colWidths=[width, gap, width], hAlign="LEFT")
    pair.setStyle(TableStyle([
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 0),
        ("RIGHTPADDING", (0, 0), (-1, -1), 0),
        ("TOPPADDING", (0, 0), (-1, -1), 0),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 0),
    ]))
    return [KeepTogether([pair, Spacer(1, 10)])]


def chapter(title, blocks):
    return [PageBreak(), p(title, "Section"),
            HRFlowable(width="14%", thickness=2.0, color=TURQUOISE, hAlign="LEFT", spaceAfter=10),
            *blocks]


def grid(headers, rows, widths):
    scale = CONTENT_WIDTH / sum(widths)
    data = [[p(header, "TableHead") for header in headers]]
    data += [[p(cell, "TableCell") for cell in row] for row in rows]
    table = Table(data, colWidths=[width * scale for width in widths], repeatRows=1, hAlign="LEFT")
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), INK),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [PAPER, colors.white]),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("LINEBELOW", (0, 0), (-1, 0), 1.25, TURQUOISE),
        ("LINEBELOW", (0, 1), (-1, -1), 0.35, LINE),
        ("LEFTPADDING", (0, 0), (-1, -1), 10),
        ("RIGHTPADDING", (0, 0), (-1, -1), 10),
        ("TOPPADDING", (0, 0), (-1, -1), 8),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 8),
    ]))
    return [table, Spacer(1, 10)]


def story():
    sequence = count(1)
    toc = TableOfContents()
    toc.levelStyles = [ParagraphStyle("TOC", fontName="Helvetica", fontSize=10.5, leading=21, textColor=INK)]
    toc.dotsMinLevel = 0
    return [
        Spacer(1, 1), PageBreak(),
        p("Table des matières", "Contents"), Spacer(1, 10), toc,
        Spacer(1, 22),
        HRFlowable(width="100%", thickness=0.6, color=LINE, spaceAfter=15),
        p("Introduction", "Section"),
        p("Le projet étudie la gestion des bénéficiaires et des virements à travers une preuve de concept bancaire. "
              "Les commandes suivent les règles métier et alimentent un journal d’événements. Les consultations utilisent des "
              "projections spécialisées. L’assistant interroge ces projections par MCP depuis le portail web."),
        p("Le rapport reprend les neuf questions de l’énoncé. Les résultats proviennent d’essais locaux, de tests automatisés "
              "et du pipeline GitHub Actions. Toutes les données de démonstration sont fictives."),
        *chapter("1. Préparation et consignes à respecter", [
            *subsection("Objectif", "Préparer le dépôt privé au format imposé, conserver l’historique du travail et remettre le code et le rapport."),
            *subsection("Solution", "Le dépôt existant a été renommé mekkaoui-imane-examen-sd-enset et sa visibilité privée a été contrôlée. "
                        "Le parent Maven gère Java 21, Spring Boot 3.5.13, Spring Cloud 2025.0.2, Spring AI 1.1.4 et Axon 4.12.0. "
                        "Les six applications et les contrats partagés ont chacun un module."),
            *subsection("Résultats et démarches restantes", "Les commits ont leurs dates d’origine. Les trois intervalles entre les commits de réalisation, "
                        "22 min 12 s, 17 min 03 s et 18 min 59 s, s’écartent de la cible de 15 minutes. "
                        "Le Google Sheet, le dépôt dans Classroom et la publication du dépôt à la fin de l’épreuve restent à effectuer."),
            *figure(sequence, "31-git-commits.png", "Historique Git horodaté, capturé pendant la validation du projet."),
        ]),
        *chapter("2. Architecture et diagramme de classes", [
            *subsection("Organisation des services", "Distinguer l’accès utilisateur, les services métier, la configuration et les flux événementiels. "
                        "Angular communique par la Gateway WebFlux. Les services consultent Config Server, s’enregistrent dans Eureka "
                        "et traitent les commandes, requêtes et événements avec Axon Server. Les serveurs MCP exposent les seules lectures."),
            *figure(sequence, "01-technical-architecture.png", "Topologie du POC et sens des échanges."),
            *figure(sequence, "02-global-class-diagram.png", "Composants métier, agrégats et projections CQRS."),
            *subsection("Vérification", "Les diagrammes Mermaid ont été rendus en SVG. Le routage HTTP, Eureka, l’import de configuration, "
                        "la connexion Axon et les deux sessions MCP ont été observés pendant les essais."),
            *figure(sequence, "cqrs.png", "Écriture par événements et lecture par projection H2."),
        ]),
        *chapter("3. Service de gestion des bénéficiaires", [
            *subsection("Objectif et implémentation", "L’API transmet CreateBeneficiaryCommand au CommandGateway. BeneficiaryAggregate "
                        "valide le nom, le prénom, le type et le RIB. BeneficiaryCreatedEvent initialise son identifiant. Le processeur "
                        "de suivi écrit BeneficiaryEntity dans H2 et le QueryGateway consulte la projection."),
            *subsection("Contrôle RIB et résultats", "La méthode privée vérifie 24 chiffres ASCII et préserve les zéros initiaux. "
                        "La simulation couvre le format. Les cinq essais Axon passent. Les essais HTTP créent PHYSICAL et LEGAL, "
                        "consultent les objets projetés, reçoivent 422 pour un RIB invalide et 400 pour un prénom ou un type invalide."),
            *figure(sequence, "07-beneficiary-creation-success.png", "Création confirmée par une réponse 202."),
            *figure(sequence, "08-invalid-rib-rejected.png", "Refus du RIB de deux chiffres."),
            *figure(sequence, "09-beneficiaries-list.png", "Lecture de données issues de la projection."),
        ]),
        *chapter("4. Service de gestion des virements", [
            *subsection("Objectif et implémentation", "CreateTransferCommand contient les données de transfert. Le montant BigDecimal "
                        "dépasse 100 DH, possède au plus deux décimales et doit être couvert par le solde simulé de 10 000 DH. "
                        "Une requête Axon interservices interroge la projection bénéficiaires. TransferCreatedEvent produit l’état PENDING."),
            *grid(["Départ", "Commande", "Événement et état terminal"], [
                ["PENDING", "ExecuteTransferCommand", "TransferExecutedEvent · EXECUTED"],
                ["PENDING", "RejectTransferCommand", "TransferRejectedEvent · REJECTED"],
                ["PENDING", "CancelTransferCommand", "TransferCanceledEvent · CANCELED"],
            ], [80, 170, 245]),
            *subsection("Essais et résultats", "Les 19 cas Axon vérifient NORMAL et INSTANT, le seuil, le solde, le bénéficiaire absent "
                        "et les transitions après reconstruction par les événements. Les essais API retrouvent les états dans H2. "
                        "Les valeurs 100 DH, 99,99 DH et 10 000,01 DH sont refusées. Une transition depuis un état terminal renvoie 409."),
            *figure_pair(sequence,
                         ("13-transfer-pending.png", "Projection du virement à l’état PENDING."),
                         ("17-invalid-transition-rejected.png", "Annulation refusée après exécution.")),
            *subsection("Rejeu et portée de la simulation", "Une projection H2 neuve a retrouvé par rejeu un virement "
                        "antérieur au redémarrage d’Axon. La simulation vérifie la capacité d’un compte par demande, "
                        "sans mise à jour d’un solde comptable."),
            *figure(sequence, "18-axon-events.png", "Les créations et transitions apparaissent dans l’Event Store.", max_height=255),
            *figure(sequence, "19-h2-projections.png", "Requêtes SQL sur les deux fichiers H2 lors d’un arrêt contrôlé.", max_height=188),

        ]),
        *chapter("5. Assistant conversationnel", [
            *subsection("Objectif", "Relier le chatbot aux modèles de lecture avec le protocole MCP."),
            *subsection("Solution", "Les serveurs MCP exposent six outils et interrogent QueryGateway. Spring AI initialise les deux "
                        "sessions Streamable HTTP, découvre tools/list et exécute tools/call. ChatClient et Ollama choisissent "
                        "l’outil. ConsultationResults lit le résultat et affiche les noms, montants en DH et états réels, sans RIB."),
            *figure(sequence, "mcp.png", "Choix de l’outil et appel MCP via le chatbot."),
            *subsection("Essais", "Les six outils ont été appelés directement et via le client Spring AI. Les cinq questions "
                        "fonctionnelles portent sur la liste des bénéficiaires, les virements PENDING, les virements EXECUTED, "
                        "le bénéficiaire sélectionné et ses virements. Les cinq questions passent dans Compose. Le script recoupe les identifiants, montants en DH et états avec les lectures HTTP et vérifie l’absence de RIB dans la réponse."),
            *figure(sequence, "20-mcp-tools.png", "Catalogue et résultats de consultation des deux serveurs."),
            *figure(sequence, "21-chatbot-conversation.png", "Consultation du détail d’un bénéficiaire fictif dans Angular."),
            *subsection("Limitation", "Le choix de l’outil dépend du modèle local et de son interprétation. "
                        "Lorsqu’aucun appel n’a abouti, le chatbot ne présente aucune donnée métier."),
        ]),
        *chapter("6. Services techniques", [
            *subsection("Objectif et solution", "Eureka fournit la découverte. WebFlux et les URI lb:// assurent le routage. "
                        "Le profil native sert config-repo et les quatre clients importent la configuration au démarrage. "
                        "Axon Server conserve les événements et distribue les messages aux deux services métier."),
            *subsection("Vérification", "Le registre Eureka affiche quatre clients UP. La Gateway renvoie HTTP 200 sur les lectures, "
                        "avec une réponse CORS valide. L’endpoint Actuator du service bénéficiaires restitue un marqueur venant du dépôt de configuration."),
            *figure(sequence, "03-eureka-dashboard.png", "Enregistrement des applications clientes."),
            *figure(sequence, "04-axon-server-dashboard.png", "Applications métier reliées à Axon Server.", max_height=268),
            *figure(sequence, "05-config-server.png", "Configuration servie et effectivement chargée.", max_height=260),
        ]),
        *chapter("7. Interface Angular", [
            *subsection("Objectif et solution", "Le portail responsive présente un tableau de bord, les formulaires et listes de bénéficiaires "
                        "et virements, les transitions autorisées et l’assistant. Les services HttpClient appellent des chemins relatifs "
                        "routés par la Gateway. Après 202, le portail attend la lecture de l’objet ou l’état attendu."),
            *subsection("Vérification", "Le build Angular et les trois cas Vitest réussissent. Playwright saisit un bénéficiaire, consulte le "
                        "détail, vérifie le seuil et le refus du solde, crée puis exécute un virement, et contrôle le retrait des actions en état final."),
            *figure(sequence, "22-angular-dashboard.png", "Compteurs calculés sur les données renvoyées par la Gateway."),
            *figure(sequence, "23-beneficiaries-interface.png", "Répertoire et détail d’un bénéficiaire de démonstration.", max_height=263),
            *figure(sequence, "24-transfers-interface.png", "Suivi et actions métier autorisées selon l’état.", max_height=270),
        ]),
        *chapter("8. Pipeline DevOps", [
            *subsection("Objectif et solution", "Sept Dockerfiles construisent les applications. Compose relie huit services par DNS et "
                        "définit des vérifications de santé et des volumes distincts pour Axon et H2. GitHub Actions exécute Maven et "
                        "Angular puis construit les images. La publication GHCR et le déploiement SSH par SHA sont conditionnels."),
            *subsection("Vérification et limitations", "La définition Compose est valide. Les sept images ont été construites localement "
                        "et par GitHub Actions. Les huit conteneurs sont sains. Les essais HTTP et la conversation ont abouti dans Compose. Le pipeline publie les images si le paramètre est activé. "
                        "L’environnement de déploiement distant n’a pas été fourni."),
            *figure(sequence, "28-maven-tests.png", "Tests Maven et état des modules."),
            *figure(sequence, "29-docker-containers.png", "Conteneurs observés par Docker Compose."),
            *figure(sequence, "30-github-actions.png", "Exécution réelle des étapes de validation et de construction."),
        ]),
        *chapter("9. Proposition de sécurité", [
            *subsection("Objectif", "Protéger les identités, les données bancaires et les flux distribués."),
            *subsection("Identité et accès", "Keycloak fournit OpenID Connect. Angular effectue Authorization Code avec PKCE S256. "
                        "La Gateway et chaque Resource Server contrôlent signature, émetteur, audience et durée du JWT. Les rôles "
                        "CLIENT et ADMIN encadrent les actions. La vérification du claim sub et du propriétaire s’applique aux "
                        "bénéficiaires, virements et comptes sources. Le contrôle est effectué dans le service responsable de la donnée."),
            *subsection("Communications et données", "Les flux utilisent HTTPS ou TLS interne, avec mTLS pour les workloads sensibles. "
                        "Les outils MCP ont une portée bank:read, une audience spécifique et une identité déléguée. Les connexions d’administration "
                        "restent privées. Les secrets sont gérés par un coffre. Les RIB sont masqués ou tokenisés, les sauvegardes chiffrées "
                        "et les entrées contrôlées par format et requêtes paramétrées."),
            *subsection("Périmètre et tests à mener", "Le POC limite MCP à la lecture, valide les champs métier et publie les ports Compose "
                        "sur la boucle locale. Keycloak, RBAC, ACL par propriétaire, TLS et mTLS constituent la cible. "
                        "Le plan de tests inclut des JWT invalides, des opérations de rôle interdites et l’isolation de deux clients."),
            *figure(sequence, "securite.png", "Flux proposé entre navigateur, Keycloak, Gateway et services."),
        ]),
        *chapter("Conclusion", [
            p("Le POC démontre la création et le suivi de virements, l’écriture par événements, les lectures H2 et la consultation MCP "
              "depuis un portail Angular. Les tests distinguent les décisions métier, la persistance dans Axon et la cohérence éventuelle "
              "des projections. VALIDATION.md détaille les résultats et CHECKLIST.md les compare aux neuf questions."),
            p("La validation opérationnelle concerne des données fictives. Les contrôles d’identité bancaire et le déploiement distant "
              "relèvent des suites de l’expérimentation."),
        ]),
    ]


if __name__ == "__main__":
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    pdf = Report(str(OUTPUT), pagesize=A4, rightMargin=MARGIN, leftMargin=MARGIN, topMargin=69, bottomMargin=63)
    pdf.multiBuild(story(), onFirstPage=cover, onLaterPages=footer)
    print(OUTPUT)
