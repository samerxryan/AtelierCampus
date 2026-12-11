#!/usr/bin/env python3
"""Génère le rapport technique final de la Partie 3 (DOCX + PDF).

Les captures utilisées sont celles de documentation/screenshots/partie3 et les
diagrammes de documentation/diagrams/partie3. Le document ne réutilise aucune
capture de la maquette antérieure ni aucun résultat du lancement pré-audit.
"""

from pathlib import Path
from PIL import Image, ImageChops
from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

ROOT = Path(__file__).resolve().parents[1]
SHOTS = ROOT / "documentation" / "screenshots" / "partie3"
DIAG = ROOT / "documentation" / "diagrams" / "partie3"
OUT_DIR = ROOT / "rapport"
ASSETS = OUT_DIR / "_assets"
OUT = OUT_DIR / "Rapport_Technique_AtelierCampus_Partie_3.docx"
PDF = OUT_DIR / "Rapport_Technique_AtelierCampus_Partie_3.pdf"

NAVY = "16324A"
TEAL = "137C76"
PALE_TEAL = "E7F3F1"
PALE_BLUE = "EAF1F7"
PALE_GREY = "F2F5F7"
GREY = "536473"
MID_GREY = "7A8894"
WHITE = "FFFFFF"
BLACK = "111111"
ORANGE = "B85C1E"


def rgb(value: str) -> RGBColor:
    return RGBColor.from_string(value)


def shade(cell, color: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), color)
    tc_pr.append(shd)


def set_cell_margins(cell, top=60, start=80, bottom=60, end=80) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for name, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn("w:" + name))
        if node is None:
            node = OxmlElement("w:" + name)
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def repeat_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    repeat = OxmlElement("w:tblHeader")
    repeat.set(qn("w:val"), "true")
    tr_pr.append(repeat)


def style_table(table, widths=None, font_size=8.0, header=True, first_col_bold=False):
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    if widths:
        for row in table.rows:
            for i, width in enumerate(widths):
                row.cells[i].width = Cm(width)
    for r, row in enumerate(table.rows):
        if r == 0 and header:
            repeat_header(row)
        for c, cell in enumerate(row.cells):
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_cell_margins(cell)
            if r == 0 and header:
                shade(cell, NAVY)
            elif r % 2 == 0:
                shade(cell, PALE_GREY)
            for p in cell.paragraphs:
                p.paragraph_format.space_before = Pt(0)
                p.paragraph_format.space_after = Pt(0)
                p.paragraph_format.line_spacing = 1.0
                for run in p.runs:
                    run.font.name = "Calibri"
                    run.font.size = Pt(font_size)
                    run.font.color.rgb = rgb(WHITE if (r == 0 and header) else BLACK)
                    if r == 0 and header:
                        run.bold = True
                    elif c == 0 and first_col_bold:
                        run.bold = True


def add_table(doc, rows, widths=None, font_size=8.0, first_col_bold=False):
    table = doc.add_table(rows=1, cols=len(rows[0]))
    table.style = "Table Grid"
    for i, value in enumerate(rows[0]):
        table.rows[0].cells[i].text = str(value)
    for values in rows[1:]:
        cells = table.add_row().cells
        for i, value in enumerate(values):
            cells[i].text = str(value)
    style_table(table, widths, font_size, True, first_col_bold)
    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_after = Pt(1)
    spacer.paragraph_format.space_before = Pt(0)
    return table


def para(doc, text="", size=9.5, color=BLACK, align=None, space_after=5,
         space_before=0, italic=False, bold=False, keep_together=True):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.space_before = Pt(space_before)
    p.paragraph_format.keep_together = keep_together
    run = p.add_run(text)
    run.font.name = "Calibri"
    run.font.size = Pt(size)
    run.font.color.rgb = rgb(color)
    run.italic = italic
    run.bold = bold
    return p


def lead_para(doc, lead, rest, size=9.5):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(5)
    p.paragraph_format.keep_together = True
    r1 = p.add_run(lead)
    r1.bold = True
    r1.font.name = "Calibri"
    r1.font.size = Pt(size)
    r1.font.color.rgb = rgb(NAVY)
    r2 = p.add_run(rest)
    r2.font.name = "Calibri"
    r2.font.size = Pt(size)
    r2.font.color.rgb = rgb(BLACK)
    return p


def heading(doc, text, level=1):
    p = doc.add_heading(text, level)
    p.paragraph_format.keep_with_next = True
    if level == 1:
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(6)
    else:
        p.paragraph_format.space_before = Pt(7)
        p.paragraph_format.space_after = Pt(4)
    return p


def bullets(doc, items):
    for lead, rest in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.left_indent = Cm(0.55)
        r = p.add_run(lead)
        r.bold = True
        r.font.name = "Calibri"
        r.font.size = Pt(9.2)
        r2 = p.add_run(rest)
        r2.font.name = "Calibri"
        r2.font.size = Pt(9.2)


def trim_diagram(path: Path) -> Path:
    """Retire les marges blanches inutiles d’un diagramme, sans modifier son contenu."""
    ASSETS.mkdir(parents=True, exist_ok=True)
    target = ASSETS / f"{path.stem}-recadre.png"
    if target.exists() and target.stat().st_mtime >= path.stat().st_mtime:
        return target
    image = Image.open(path).convert("RGB")
    background = Image.new("RGB", image.size, (255, 255, 255))
    bbox = ImageChops.difference(image, background).getbbox()
    if bbox:
        pad = 18
        left = max(0, bbox[0] - pad)
        top = max(0, bbox[1] - pad)
        right = min(image.width, bbox[2] + pad)
        bottom = min(image.height, bbox[3] + pad)
        image.crop((left, top, right, bottom)).save(target, "PNG")
    else:
        image.save(target, "PNG")
    return target


def crop_catalogue() -> Path:
    """Extrait la partie haute du catalogue pour rester lisible dans le rapport."""
    ASSETS.mkdir(parents=True, exist_ok=True)
    target = ASSETS / "01-accueil-catalogue-haut.png"
    source = SHOTS / "01_accueil_catalogue_public.png"
    if not target.exists() or target.stat().st_mtime < source.stat().st_mtime:
        with Image.open(source) as image:
            image.crop((0, 0, image.width, 1190)).save(target, "PNG")
    return target


def image(doc, path: Path, width_cm: float, caption: str, max_height_cm=None):
    with Image.open(path) as im:
        w, h = im.size
    height_cm = width_cm * h / w
    if max_height_cm and height_cm > max_height_cm:
        height_cm = max_height_cm
        width_cm = height_cm * w / h
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(1)
    p.paragraph_format.keep_together = True
    p.add_run().add_picture(str(path), width=Cm(width_cm), height=Cm(height_cm))
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    c.paragraph_format.space_before = Pt(0)
    c.paragraph_format.space_after = Pt(5)
    c.paragraph_format.keep_with_next = False
    r = c.add_run(caption)
    r.italic = True
    r.font.name = "Calibri"
    r.font.size = Pt(7.4)
    r.font.color.rgb = rgb(GREY)


def image_pair(doc, left_path: Path, left_caption: str, right_path: Path, right_caption: str):
    """Place deux captures côte à côte avec leurs légendes."""
    table = doc.add_table(rows=1, cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    for cell in table.rows[0].cells:
        cell.width = Cm(8.6)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.TOP
        set_cell_margins(cell, 25, 55, 25, 55)
    for cell, path, caption, width in (
            (table.cell(0, 0), left_path, left_caption, 7.9),
            (table.cell(0, 1), right_path, right_caption, 5.9)):
        cell.text = ""
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        with Image.open(path) as im:
            w, h = im.size
        p.add_run().add_picture(str(path), width=Cm(width), height=Cm(width * h / w))
        c = cell.add_paragraph()
        c.alignment = WD_ALIGN_PARAGRAPH.CENTER
        c.paragraph_format.space_before = Pt(2)
        c.paragraph_format.space_after = Pt(1)
        r = c.add_run(caption)
        r.italic = True
        r.font.name = "Calibri"
        r.font.size = Pt(7.2)
        r.font.color.rgb = rgb(GREY)
    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_after = Pt(2)


def add_page_field(paragraph):
    paragraph.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    prefix = paragraph.add_run("Page ")
    prefix.font.name = "Calibri"
    prefix.font.size = Pt(7.5)
    prefix.font.color.rgb = rgb(GREY)
    field = OxmlElement("w:fldSimple")
    field.set(qn("w:instr"), "PAGE")
    paragraph._p.append(field)


def add_rule(paragraph, color="B9CDC9", size=8):
    p_pr = paragraph._p.get_or_add_pPr()
    border = OxmlElement("w:pBdr")
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), str(size))
    bottom.set(qn("w:space"), "4")
    bottom.set(qn("w:color"), color)
    border.append(bottom)
    p_pr.append(border)


def setup_document():
    doc = Document()
    section = doc.sections[0]
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(1.35)
    section.bottom_margin = Cm(1.25)
    section.left_margin = Cm(1.7)
    section.right_margin = Cm(1.7)
    section.header_distance = Cm(0.55)
    section.footer_distance = Cm(0.55)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Calibri"
    normal.font.size = Pt(9.5)
    normal.font.color.rgb = rgb(BLACK)
    normal.paragraph_format.space_after = Pt(5)
    normal.paragraph_format.line_spacing = 1.04

    for name, size, color, font_name in (
            ("Title", 28, NAVY, "Cambria"),
            ("Heading 1", 15.5, NAVY, "Cambria"),
            ("Heading 2", 11.5, TEAL, "Calibri"),
            ("Heading 3", 10.0, NAVY, "Calibri")):
        style = styles[name]
        style.font.name = font_name
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = rgb(color)
        style.paragraph_format.keep_with_next = True

    header = section.header.paragraphs[0]
    header.text = "ATELIERCAMPUS   |   DÉVELOPPEMENT JEE   |   PARTIE 3"
    header.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    for run in header.runs:
        run.font.name = "Calibri"
        run.font.size = Pt(7.2)
        run.font.color.rgb = rgb(MID_GREY)
    add_rule(header)

    footer = section.footer.paragraphs[0]
    add_page_field(footer)
    for run in footer.runs:
        run.font.name = "Calibri"
        run.font.size = Pt(7.5)
        run.font.color.rgb = rgb(GREY)

    doc.core_properties.title = "Rapport technique AtelierCampus — Partie 3"
    doc.core_properties.subject = "Spring Boot, Spring Data JPA, API REST et Spring Security"
    doc.core_properties.author = "Samer Rayen Ncib"
    doc.core_properties.keywords = "JEE, Spring Boot, JPA, REST, sécurité, concurrence, H2"
    return doc


def cover(doc):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(42)
    p.paragraph_format.space_after = Pt(4)
    run = p.add_run("RAPPORT TECHNIQUE  ·  PARTIE 3")
    run.bold = True
    run.font.name = "Calibri"
    run.font.size = Pt(10.5)
    run.font.color.rgb = rgb(TEAL)

    title = doc.add_paragraph(style="Title")
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title.paragraph_format.space_after = Pt(4)
    title.add_run("AtelierCampus\nPartie 3")

    subtitle = doc.add_paragraph()
    subtitle.alignment = WD_ALIGN_PARAGRAPH.CENTER
    subtitle.paragraph_format.space_after = Pt(3)
    run = subtitle.add_run("Spring Boot 3.5  ·  Spring Data JPA  ·  API REST  ·  Spring Security")
    run.font.name = "Calibri"
    run.font.size = Pt(11.5)
    run.font.color.rgb = rgb(TEAL)

    sub2 = doc.add_paragraph()
    sub2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    sub2.paragraph_format.space_after = Pt(18)
    run = sub2.add_run("Migration maîtrisée, règles métier vérifiées et preuves d’exécution")
    run.italic = True
    run.font.name = "Calibri"
    run.font.size = Pt(9.5)
    run.font.color.rgb = rgb(GREY)

    identity = [
        ["Auteur", "Samer Rayen Ncib"],
        ["Module", "Développement JEE — Université Centrale"],
        ["Version", "Partie 3 — livraison du 11 décembre 2026"],
        ["Livrable exécutable", "target/AtelierCampus.jar"],
    ]
    add_table(doc, identity, [4.0, 12.6], 9.0, True)

    heading(doc, "Synthèse de la livraison", 1)
    para(doc,
         "La Partie 3 conserve le domaine, les règles et l’identité visuelle des parties précédentes, "
         "mais remplace la couche Servlet/JSP/JDBC par une application Spring Boot avec Spring MVC, "
         "Spring Data JPA, une API REST JSON et Spring Security. L’interface statique appelle désormais "
         "les contrôleurs REST avec le cookie de session et le jeton CSRF.",
         size=9.3)
    metrics = [
        ["36 / 36", "3", "13", "18"],
        ["tests automatisés réussis", "entités JPA", "chemins OpenAPI", "captures réelles"],
    ]
    t = doc.add_table(rows=2, cols=4)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    for r, row in enumerate(metrics):
        for c, value in enumerate(row):
            cell = t.cell(r, c)
            cell.width = Cm(4.15)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_cell_margins(cell, 110, 60, 110, 60)
            shade(cell, PALE_TEAL if r == 0 else WHITE)
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_after = Pt(0)
            run = p.add_run(value)
            run.font.name = "Calibri"
            run.bold = r == 0
            run.font.size = Pt(19 if r == 0 else 8.0)
            run.font.color.rgb = rgb(TEAL if r == 0 else GREY)

    spacer = doc.add_paragraph()
    spacer.paragraph_format.space_after = Pt(2)
    add_table(doc, [
        ["Contrôle", "Résultat observé"],
        ["Tests", "35 tests API/sécurité + 1 test de concurrence : 36 réussis, 0 échec, 0 ignoré"],
        ["Concurrence", "Deux requêtes simultanées sur la dernière place : un HTTP 201, un HTTP 409, une seule inscription CONFIRMEE"],
        ["Sécurité", "Sessions, BCrypt (coût 12), CSRF, rôles, contrôle de propriété, 401/403 JSON"],
        ["Persistance", "H2 fichier, relue après redémarrage ; aucune couche DAO/JDBC héritée compilée"],
        ["Preuves", "18 captures de l’application réelle, journal de captures et fichier de preuve HTTP"],
    ], [3.0, 13.6], 8.2, True)
    para(doc,
         "Le rapport distingue les preuves automatiques, les vérifications HTTP réelles et les captures "
         "de l’interface. Aucune capture de la maquette antérieure n’est présentée comme un résultat de la Partie 3.",
         size=8.7, color=GREY, italic=True)


def context(doc):
    doc.add_page_break()
    heading(doc, "1. Contexte, périmètre et méthode", 1)
    heading(doc, "1.1 Continuité avec les parties 1 et 2", 2)
    para(doc,
         "Le produit reste AtelierCampus : un catalogue d’ateliers de cybersécurité, cinq étudiants, "
         "un gestionnaire, des inscriptions confirmées ou annulées et une capacité stricte. Les écrans, "
         "les libellés et les parcours de démonstration sont conservés. La Partie 3 apporte une évolution "
         "technique : les pages JSP, les Servlets, les filtres maison et les DAO JDBC disparaissent de "
         "l’architecture active au profit des couches Spring.")
    add_table(doc, [
        ["Aspect", "Partie 2 (état antérieur)", "Partie 3 (livrée)"],
        ["Présentation", "JSP + Servlets", "Interface statique HTML/CSS/JS + Fetch API"],
        ["Accès aux données", "DAO JDBC et SQL dans la couche web", "Spring Data JPA, entités et requêtes JPQL"],
        ["API", "Contrôleur JSON ad hoc", "Contrôleurs REST, DTO et validation Bean Validation"],
        ["Sécurité", "Filtre et sessions maison", "Spring Security : session, BCrypt, CSRF, rôles, 401/403"],
        ["Transactions", "Gestion manuelle", "@Transactional, verrou pessimiste, contrainte unique"],
        ["Tests", "Tests unitaires et intégration JDBC", "35 tests API/sécurité + 1 test de concurrence"],
    ], [2.8, 7.1, 7.5], 8.0, True)

    heading(doc, "1.2 Objectifs vérifiés", 2)
    bullets(doc, [
        ("Architecture en couches. ", "Les packages entity, repository, service, controller, dto, security, exception et config sont séparés."),
        ("Contrat REST stable. ", "Le catalogue, les détails, les inscriptions, les annulations et le CRUD gestionnaire répondent avec les statuts attendus."),
        ("Règles métier. ", "Atelier futur, capacité disponible, doublon, atelier complet, date passée, propriété de l’inscription et réactivation."),
        ("Concurrence. ", "Le verrou pessimiste et la contrainte unique empêchent le surbooking sur la dernière place."),
        ("Sécurité. ", "Session, régénération d’identifiant, CSRF, BCrypt, rôles et réponses JSON cohérentes."),
        ("Traçabilité. ", "Tests Surefire, preuve HTTP, captures réelles, OpenAPI, collection Postman, scripts SQL et rapport."),
    ])

    heading(doc, "1.3 Méthode de vérification", 2)
    para(doc,
         "La vérification combine quatre sources : lecture du code, exécution de la suite Maven, "
         "requêtes HTTP réelles sur l’application démarrée et campagne de captures dans Chrome piloté "
         "par Playwright. Les captures ne sont ni des maquettes ni des montages : elles sont produites "
         "contre le serveur Spring Boot local. Le journal des captures conserve le nom, la description "
         "et l’horodatage de chaque image.")
    add_table(doc, [
        ["Preuve", "Emplacement", "Ce qu’elle démontre"],
        ["Rapports Surefire", "target/surefire-reports/", "36 tests exécutés sans échec"],
        ["Preuve HTTP de concurrence", "evidence/concurrence-http.json", "201 / 409 et une seule inscription confirmée"],
        ["Captures de l’interface", "documentation/screenshots/partie3/", "Parcours réellement effectués dans Chrome"],
        ["Diagrammes", "documentation/diagrams/partie3/", "Architecture, modèle, séquence et concurrence"],
        ["Contrat et collection", "documentation/api/ et documentation/*.postman_*", "Routes, schémas et scénarios rejouables"],
    ], [3.4, 6.2, 7.8], 7.9, True)
    para(doc,
         "Hors périmètre : déploiement sur un SGBD de production, test de charge prolongé et migration "
         "automatique des données historiques de la Partie 2. Ces limites sont reprises au chapitre 6.",
         size=8.8, color=GREY, italic=True)
    heading(doc, "1.4 Environnement de vérification", 2)
    add_table(doc, [
        ["Élément", "Version / outil"],
        ["Langage et build", "Java 17, Maven Wrapper, Spring Boot 3.5.16"],
        ["Web et données", "Spring MVC, Spring Data JPA, Hibernate 6.6, H2 2.3.232"],
        ["Sécurité", "Spring Security, BCrypt (coût 12), session HTTP et CSRF"],
        ["Navigateur des captures", "Google Chrome headless piloté par playwright-core"],
    ], [4.3, 13.1], 7.8, True)
    heading(doc, "1.5 Organisation du rapport", 2)
    para(doc,
         "Les chapitres 2 à 6 décrivent l’architecture, le modèle, les règles, l’API et les résultats. "
         "Le chapitre 7 présente les captures réelles ; le chapitre 8 récapitule les livrables et les limites.",
         size=9.0)


def architecture(doc):
    doc.add_page_break()
    heading(doc, "2. Architecture logicielle", 1)
    para(doc,
         "Le navigateur envoie des requêtes JSON à Spring MVC. Spring Security intercepte la requête, "
         "vérifie la session, le rôle et le jeton CSRF, puis les contrôleurs traduisent HTTP vers les DTO. "
         "Les services portent les frontières transactionnelles et les repositories Spring Data JPA "
         "exécutent les requêtes Hibernate sur H2 fichier.")
    image(doc, trim_diagram(DIAG / "architecture-couches.png"), 17.0,
          "Figure 1 — Architecture en couches de la Partie 3. La persistance passe exclusivement par Spring Data JPA.")
    add_table(doc, [
        ["Package", "Responsabilité principale", "Éléments représentatifs"],
        ["entity", "Modèle persistant, relations et contraintes", "Etudiant, Atelier, Inscription, Role"],
        ["repository", "Accès aux données, JPQL paramétrée et verrous", "AtelierRepository, InscriptionRepository"],
        ["service", "Règles métier et transactions", "AtelierService, InscriptionService, AuthentificationService"],
        ["controller", "Contrat HTTP et codes de statut", "AtelierController, InscriptionController, AuthController"],
        ["dto", "Requêtes/réponses sans cycle JSON", "AtelierDto, InscriptionDto, LoginRequest, ErreurApi"],
        ["security", "Session, BCrypt, CSRF, rôles et 401/403", "SecurityConfig, UserDetailsService"],
        ["exception", "Format d’erreur unique", "ApiException, GlobalExceptionHandler"],
        ["config", "Jeu de démonstration idempotent", "SeedData"],
    ], [2.6, 7.1, 7.7], 8.0, True)
    para(doc,
         "Le rendu JSON est assuré par des DTO : les collections @OneToMany ne sont jamais sérialisées "
         "directement, ce qui supprime les boucles Etudiant → Inscription → Etudiant. "
         "spring.jpa.open-in-view=false impose aux services de charger explicitement ce dont ils ont besoin.",
         size=8.9, color=GREY, italic=True)


def data_model(doc):
    doc.add_page_break()
    heading(doc, "3. Modèle de données et relations JPA", 1)
    para(doc,
         "Trois entités suffisent au domaine. Inscription est le côté propriétaire des associations : "
         "elle porte les deux clés étrangères, la date, le statut et la contrainte d’unicité. "
         "Etudiant et Atelier exposent les collections inverses avec mappedBy.")
    image(doc, trim_diagram(DIAG / "modele-donnees.png"), 17.0,
          "Figure 2 — Trois entités, deux associations @ManyToOne et une contrainte unique sur le couple étudiant/atelier.")
    add_table(doc, [
        ["Entité / table", "Relation", "Règles et contraintes"],
        ["Etudiant / etudiants", "1 — N Inscription", "Email unique, nom obligatoire, mot de passe BCrypt, rôle ETUDIANT ou GESTIONNAIRE."],
        ["Atelier / ateliers", "1 — N Inscription", "Titre et description obligatoires, date obligatoire, capacité strictement positive."],
        ["Inscription / inscriptions", "N — 1 Etudiant ; N — 1 Atelier", "Clés étrangères NOT NULL, date d’inscription, statut CONFIRMEE ou ANNULEE."],
        ["Contrainte", "UNIQUE (etudiant_id, atelier_id)", "Un seul enregistrement par couple ; la réactivation réutilise la ligne annulée."],
        ["Index", "(atelier_id, statut)", "Accélère le comptage des confirmées et le contrôle de capacité."],
    ], [4.0, 4.8, 8.6], 8.0, True)
    heading(doc, "3.1 Choix de mapping", 2)
    bullets(doc, [
        ("Côté propriétaire. ", "Les @ManyToOne sont déclarées dans Inscription avec optional=false et @JoinColumn(nullable=false)."),
        ("Côté inverse. ", "Les @OneToMany de Etudiant et Atelier sont en mappedBy ; aucune colonne de jointure supplémentaire n’est créée."),
        ("Statut lisible. ", "L’énumération est persistée en texte (EnumType.STRING), ce qui rend les données H2 directement inspectables."),
        ("Secrets. ", "Le mot de passe est stocké sous forme BCrypt et n’apparaît dans aucun DTO de réponse."),
        ("Schéma. ", "Hibernate met à jour le schéma H2 ; les scripts database/schema.sql et database/data.sql fournissent une référence portable."),
    ])
    para(doc,
         "La contrainte unique n’est pas seulement déclarative : elle constitue la seconde ligne de défense "
         "si deux transactions concurrentes parvenaient à contourner le verrou applicatif.",
         size=8.9, color=GREY, italic=True)


def business(doc):
    doc.add_page_break()
    heading(doc, "4. Règles métier, transactions et concurrence", 1)
    para(doc,
         "InscriptionService est le cœur métier. L’inscription et l’annulation sont transactionnelles. "
         "La ligne Atelier est verrouillée en écriture avant tout comptage de capacité ; deux demandes "
         "simultanées sur la dernière place sont donc sérialisées.")
    image(doc, trim_diagram(DIAG / "sequence-inscription.png"), 17.0,
          "Figure 3 — Séquence d’une inscription : session, CSRF, verrou pessimiste, comptage et flush.")
    add_table(doc, [
        ["Opération", "Règle implémentée", "Réponse en cas d’échec"],
        ["Inscription", "Atelier futur, pas de doublon confirmé, capacité disponible ; verrou pessimiste sur l’atelier", "409"],
        ["Annulation", "Propriétaire issu de la session, atelier futur, statut confirmé ; verrou sur l’inscription puis l’atelier", "403 ou 409"],
        ["Réactivation", "Réutilise l’inscription ANNULEE, remet le statut CONFIRMEE et la date à jour", "409 si complet"],
        ["Capacité", "Seules les inscriptions CONFIRMEE comptent ; une annulation libère la place", "—"],
        ["Modification", "La capacité ne peut pas descendre sous le nombre de confirmées", "409"],
        ["Suppression", "Refusée s’il reste des confirmées ; les annulées sont purgées avant l’atelier", "409"],
    ], [3.0, 11.1, 3.3], 8.2, True)
    heading(doc, "4.1 Verrou et double protection", 2)
    para(doc,
         "AtelierRepository.findByIdForUpdate utilise @Lock(PESSIMISTIC_WRITE) et une requête JPQL "
         "paramétrée. Le service verrouille l’atelier avant de compter les CONFIRMEE, puis enregistre "
         "et flush l’inscription. La contrainte UNIQUE (etudiant_id, atelier_id) reste active comme "
         "filet de sécurité. L’annulation verrouille l’inscription puis l’atelier, ce qui protège aussi "
         "deux annulations simultanées de la même ligne.")
    add_table(doc, [
        ["Protection", "Effet attendu", "Preuve"],
        ["Verrou pessimiste Atelier", "Une seule transaction calcule puis consomme la dernière place", "ConcurrenceTest + script HTTP"],
        ["Contrainte UNIQUE", "Aucun doublon étudiant/atelier même en cas de course", "Test doublon et schéma SQL"],
        ["Statut CONFIRMEE uniquement", "Les annulations ne consomment pas de place", "Catalogue et tests d’inscription"],
        ["Contrôle de propriété serveur", "L’email de session, jamais un identifiant client, décide du droit d’annuler", "Test 403 et capture 15"],
    ], [4.0, 9.2, 4.2], 8.2, True)


def api_security(doc):
    doc.add_page_break()
    heading(doc, "5. Contrat REST et sécurité", 1)
    para(doc,
         "Treize chemins sont documentés dans documentation/api/openapi.yaml. Les lectures du catalogue "
         "sont publiques ; les écritures et les vues complètes exigent un rôle ; l’identité de l’étudiant "
         "est toujours lue dans la session.")
    add_table(doc, [
        ["Méthode et route", "Accès", "Réponse principale"],
        ["GET /api/csrf", "Public", "200 — jeton et nom d’en-tête"],
        ["POST /api/auth/login", "Public + CSRF", "200 — profil et rôle"],
        ["POST /api/auth/logout", "Authentifié + CSRF", "204 — session invalidée"],
        ["GET /api/me", "Authentifié", "200 — profil"],
        ["GET /api/ateliers?q=", "Public", "200 — catalogue futur disponible"],
        ["GET /api/ateliers/recherche?q=", "Public", "200 — recherche JPQL paramétrée"],
        ["GET /api/ateliers/{id}", "Public", "200 — détail ; 404 si inconnu"],
        ["GET /api/ateliers/tous", "GESTIONNAIRE", "200 — vue complète"],
        ["POST /api/ateliers", "GESTIONNAIRE + CSRF", "201 — atelier créé"],
        ["PUT /api/ateliers/{id}", "GESTIONNAIRE + CSRF", "200 — atelier modifié"],
        ["DELETE /api/ateliers/{id}", "GESTIONNAIRE + CSRF", "204 — supprimé ; 409 si confirmées"],
        ["GET /api/ateliers/{id}/inscriptions", "GESTIONNAIRE", "200 — participants"],
        ["POST /api/inscriptions", "ETUDIANT + CSRF", "201 — inscription confirmée"],
        ["PUT /api/inscriptions/{id}/annulation", "ETUDIANT + CSRF + propriétaire", "200 — inscription annulée"],
        ["GET /api/mes-inscriptions?confirmees=", "ETUDIANT", "200 — historique ou filtre confirmé"],
    ], [7.3, 4.4, 5.7], 7.5, True)
    heading(doc, "5.1 Statuts et corps d’erreur", 2)
    add_table(doc, [
        ["Statut", "Cas observé", "Corps"],
        ["200", "Lecture, modification, annulation", "Ressource JSON"],
        ["201", "Création d’atelier ou inscription", "Ressource créée"],
        ["204", "Suppression ou déconnexion", "Sans corps"],
        ["400", "Validation, paramètre manquant, corps illisible", "ErreurApi + détails par champ"],
        ["401", "Session absente ou mauvais mot de passe", "ErreurApi JSON"],
        ["403", "Rôle refusé, CSRF absent, inscription d’autrui", "ErreurApi JSON"],
        ["404", "Atelier ou inscription inexistante", "ErreurApi JSON"],
        ["409", "Doublon, atelier complet, atelier passé, capacité/suppression", "ErreurApi JSON"],
    ], [2.4, 8.7, 6.3], 8.0, True)
    heading(doc, "5.2 Dispositifs de sécurité", 2)
    bullets(doc, [
        ("Session. ", "SessionCreationPolicy.IF_REQUIRED, cookie HttpOnly et SameSite=Strict, régénération par changeSessionId après login."),
        ("Mots de passe. ", "BCrypt avec facteur 12 ; les hash ne sont jamais renvoyés ni journalisés dans les réponses."),
        ("CSRF. ", "Jeton stocké en session, en-tête X-CSRF-TOKEN exigé sur les écritures ; l’absence est testée et renvoie 403."),
        ("Rôles. ", "Les règles gestionnaire sont déclarées avant le motif public /api/ateliers/* pour éviter un contournement d’ordre."),
        ("Propriété. ", "L’annulation compare l’email de la session à celui de l’inscription, côté serveur."),
        ("Déconnexion. ", "invalidateHttpSession, clearAuthentication et suppression du cookie JSESSIONID."),
    ])


def results(doc):
    doc.add_page_break()
    heading(doc, "6. Résultats des tests et preuves d’exécution", 1)
    para(doc,
         "La commande .\\mvnw.cmd clean package a été exécutée sur le code final. Elle compile les 27 sources, "
         "exécute les deux suites, produit target/AtelierCampus.jar et se termine par BUILD SUCCESS.")
    add_table(doc, [
        ["Suite", "Tests", "Réussis", "Échecs", "Erreurs", "Ignorés"],
        ["Partie3ApiTest", "35", "35", "0", "0", "0"],
        ["ConcurrenceTest", "1", "1", "0", "0", "0"],
        ["Total", "36", "36", "0", "0", "0"],
    ], [6.0, 2.2, 2.2, 2.2, 2.2, 2.2], 8.5, True)
    para(doc,
         "La suite API couvre le catalogue, la recherche JPQL (dont une charge d’injection), le détail, "
         "les codes 201/400/401/403/404/409, les rôles, le CSRF, l’inscription, l’annulation, la réactivation, "
         "le CRUD gestionnaire, les participants et l’absence de mot de passe dans les réponses. "
         "ConcurrenceTest n’est pas @Transactional : chaque requête ouvre sa propre transaction, ce qui "
         "permet d’observer réellement le verrou pessimiste.")
    image(doc, trim_diagram(DIAG / "concurrence.png"), 16.0,
          "Figure 4 — Scénario de concurrence : deux demandes, un verrou, une seule inscription confirmée.")
    heading(doc, "6.1 Preuve HTTP réelle", 2)
    para(doc,
         "Le script scripts/test-concurrence-http.mjs crée un atelier de capacité 1, connecte deux étudiants "
         "dans deux contextes de cookies distincts, puis lance les deux POST avec Promise.all. La liste des "
         "participants est relue avec la session du gestionnaire. Résultat du 11 décembre 2026 à 23 h 26 :")
    add_table(doc, [
        ["Observation", "Valeur"],
        ["Requêtes simultanées", "2 POST /api/inscriptions"],
        ["Statuts", "201 et 409"],
        ["Inscriptions CONFIRMEE pour l’atelier", "1"],
        ["Message du 409", "« Cet atelier est complet : aucune place disponible »"],
        ["Fichier de preuve", "evidence/concurrence-http.json"],
        ["Verdict", "conforme = true"],
    ], [7.9, 9.4], 8.4, True)
    heading(doc, "6.2 Limites assumées", 2)
    bullets(doc, [
        ("Base. ", "Les tests utilisent H2 mémoire et l’exécution H2 fichier ; aucun SGBD externe n’est déployé."),
        ("Charge. ", "Le scénario prouve la course sur une place, pas un test de charge prolongé."),
        ("Migration. ", "Les données historiques de la Partie 2 ne sont pas migrées automatiquement ; le seed Partie 3 est reproductible."),
        ("Captures. ", "Elles sont datées et issues du serveur local ; elles ne remplacent pas les rapports Surefire, elles les illustrent."),
    ])


def screenshots_public(doc):
    doc.add_page_break()
    heading(doc, "7. Captures réelles de l’application", 1)
    para(doc,
         "Les 18 images de documentation/screenshots/partie3 ont été prises dans Google Chrome headless "
         "piloté par playwright-core, contre l’application Spring Boot réellement démarrée. Le journal "
         "JOURNAL_CAPTURES.json associe chaque fichier à sa description et à son horodatage. Les extraits "
         "ci-dessous illustrent les parcours ; le dossier complet conserve les autres vues.")
    image(doc, crop_catalogue(), 11.5,
          "Capture 1 — Catalogue public : uniquement les ateliers futurs disposant d’au moins une place (haut de page).")
    image(doc, SHOTS / "04_connexion_etudiant.png", 15.2,
          "Capture 2 — Formulaire de connexion : email, mot de passe et jeton CSRF géré par l’interface.")
    image(doc, SHOTS / "05_espace_etudiant.png", 15.2,
          "Capture 3 — Espace étudiant connecté : session active, inscription confirmée et action d’annulation.")


def screenshots_student(doc):
    doc.add_page_break()
    heading(doc, "7.1 Inscription, annulation et réactivation", 1)
    image(doc, SHOTS / "06_inscription_confirmee.png", 10.7,
          "Capture 4 — Inscription acceptée : toast de succès et place réservée.")
    image(doc, SHOTS / "08_annulation.png", 15.2,
          "Capture 5 — Annulation : la place est restituée et le statut passe à ANNULÉE.")
    image(doc, SHOTS / "09_reactivation.png", 15.2,
          "Capture 6 — Réactivation : le même enregistrement est réutilisé, sans doublon.")


def screenshots_manager(doc):
    doc.add_page_break()
    heading(doc, "7.2 Gestion des ateliers et participants", 1)
    image(doc, SHOTS / "10_gestionnaire_tableau_de_bord.png", 15.4,
          "Capture 7 — Tableau de bord gestionnaire : indicateurs, états, actions et vue complète.")
    image(doc, SHOTS / "13_gestionnaire_participants.png", 9.6,
          "Capture 8 — Participants d’un atelier et statut de chaque inscription.")
    image(doc, SHOTS / "12_gestionnaire_atelier_cree.png", 14.2,
          "Capture 9 — Atelier créé depuis le formulaire et visible immédiatement.")


def screenshots_api(doc):
    doc.add_page_break()
    heading(doc, "7.3 Preuves HTTP et sécurité", 1)
    image_pair(
        doc,
        SHOTS / "14_api_400_401_403_404.png",
        "Capture 10 — Statuts réels 401, 404, 400 et 403 observés sur l’API.",
        SHOTS / "15_api_csrf_ownership_409.png",
        "Capture 11 — CSRF absent, propriété d’une inscription et atelier complet : 403/409."
    )
    image(doc, SHOTS / "16_concurrence_http.png", 14.5,
          "Capture 12 — Preuve HTTP de concurrence : 201 / 409, une seule inscription confirmée, conforme = OUI.")


def conclusion(doc):
    doc.add_page_break()
    heading(doc, "8. Conclusion et livrables", 1)
    para(doc,
         "La Partie 3 atteint l’objectif de migration : le domaine et les parcours des parties précédentes "
         "sont conservés, tandis que la persistance, le web, la sécurité et les tests passent sur l’écosystème "
         "Spring. Les règles sensibles — capacité, dernière place, doublon, propriété, CSRF, rôles — sont "
         "couvertes par des tests et par des preuves HTTP observées. Les 36 tests réussissent et le JAR "
         "exécutable est produit.")
    add_table(doc, [
        ["Livrable", "Emplacement"],
        ["JAR exécutable", "target/AtelierCampus.jar"],
        ["Rapport PDF / DOCX", "rapport/Rapport_Technique_AtelierCampus_Partie_3.pdf et .docx"],
        ["Sources et documentation", "src/, README.md, documentation/"],
        ["Contrat OpenAPI", "documentation/api/openapi.yaml"],
        ["Collection Postman", "documentation/AtelierCampus_Partie3.postman_collection.json"],
        ["Preuve de concurrence", "evidence/concurrence-http.json"],
        ["Captures réelles", "documentation/screenshots/partie3/ (18 images + journal)"],
        ["Base et scripts SQL", "database/schema.sql, database/data.sql, database/README.md"],
    ], [6.1, 11.1], 8.2, True)
    para(doc,
         "Les limites sont explicites : exécution locale H2, pas de déploiement SGBD externe, pas de test "
         "de charge prolongé et pas de migration automatique des données de la Partie 2. Dans ce périmètre, "
         "le comportement observé correspond au contrat et aux règles annoncées.",
         size=8.9, color=GREY, italic=True)
    heading(doc, "8.1 Perspectives", 2)
    bullets(doc, [
        ("Base cible. ", "Remplacer H2 fichier par PostgreSQL ou MySQL et versionner le schéma avec Flyway."),
        ("Intégration continue. ", "Exécuter les 36 tests, le packaging et la validation OpenAPI à chaque commit."),
        ("Migration historique. ", "Importer les données de la Partie 2 avec un script de reprise et un contrôle de cohérence."),
        ("Exploitation. ", "Ajouter supervision, journalisation corrélée et limitation de débit sur les routes publiques."),
    ])
    rule = doc.add_paragraph()
    rule.paragraph_format.space_before = Pt(10)
    rule.paragraph_format.space_after = Pt(4)
    add_rule(rule, "D5E3E0", 6)
    para(doc, "Samer Rayen Ncib — Développement JEE — 11 décembre 2026",
         size=8.8, color=GREY, align=WD_ALIGN_PARAGRAPH.CENTER)


def main():
    doc = setup_document()
    cover(doc)
    context(doc)
    architecture(doc)
    data_model(doc)
    business(doc)
    api_security(doc)
    results(doc)
    screenshots_public(doc)
    screenshots_student(doc)
    screenshots_manager(doc)
    screenshots_api(doc)
    conclusion(doc)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    doc.save(OUT)
    print(f"DOCX écrit : {OUT}")


if __name__ == "__main__":
    main()
