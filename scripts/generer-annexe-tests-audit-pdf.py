from pathlib import Path
import re
from xml.sax.saxutils import escape

from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT, TA_RIGHT
from reportlab.lib.pagesizes import A4, landscape
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import mm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    BaseDocTemplate, PageTemplate, Frame, Paragraph, Spacer, Table, LongTable,
    TableStyle, PageBreak, Image, KeepTogether,
)

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "rapport" / "Annexe_Tests_Audit_Final_AtelierCampus.pdf"
TESTS = ROOT / "documentation" / "RESULTATS_TESTS.md"
AUDIT = ROOT / "documentation" / "AUDIT_FINAL_PARTIE_2.md"
FONT_REG = Path("C:/Windows/Fonts/segoeui.ttf")
FONT_BOLD = Path("C:/Windows/Fonts/segoeuib.ttf")
FONT_ITALIC = Path("C:/Windows/Fonts/segoeuii.ttf")
pdfmetrics.registerFont(TTFont("Segoe", str(FONT_REG)))
pdfmetrics.registerFont(TTFont("Segoe-Bold", str(FONT_BOLD)))
pdfmetrics.registerFont(TTFont("Segoe-Italic", str(FONT_ITALIC)))

NAVY = colors.HexColor("#10243A")
BLUE = colors.HexColor("#1677C8")
PALE = colors.HexColor("#EFF5FA")
GRID = colors.HexColor("#C9D4DE")
INK = colors.HexColor("#24384B")
MUTED = colors.HexColor("#53687A")
GREEN = colors.HexColor("#176B45")

styles = getSampleStyleSheet()
styles.add(ParagraphStyle(name="TitleAC", parent=styles["Title"], fontName="Segoe-Bold", fontSize=25, leading=31, textColor=NAVY, alignment=TA_CENTER, spaceAfter=10))
styles.add(ParagraphStyle(name="SubAC", parent=styles["Normal"], fontName="Segoe", fontSize=13, leading=18, textColor=BLUE, alignment=TA_CENTER, spaceAfter=9))
styles.add(ParagraphStyle(name="H1AC", parent=styles["Heading1"], fontName="Segoe-Bold", fontSize=16, leading=20, textColor=NAVY, spaceBefore=5, spaceAfter=7, keepWithNext=True))
styles.add(ParagraphStyle(name="H2AC", parent=styles["Heading2"], fontName="Segoe-Bold", fontSize=11, leading=14, textColor=BLUE, spaceBefore=7, spaceAfter=4, keepWithNext=True))
styles.add(ParagraphStyle(name="BodyAC", parent=styles["BodyText"], fontName="Segoe", fontSize=8.7, leading=12, textColor=INK, spaceAfter=5))
styles.add(ParagraphStyle(name="SmallAC", parent=styles["BodyText"], fontName="Segoe", fontSize=7.2, leading=9, textColor=INK, spaceAfter=2))
styles.add(ParagraphStyle(name="CellAC", parent=styles["BodyText"], fontName="Segoe", fontSize=6.4, leading=7.8, textColor=INK, spaceAfter=0))
styles.add(ParagraphStyle(name="CellHeadAC", parent=styles["BodyText"], fontName="Segoe-Bold", fontSize=6.6, leading=8, textColor=colors.white, spaceAfter=0, alignment=TA_LEFT))
styles.add(ParagraphStyle(name="MetricAC", parent=styles["Normal"], fontName="Segoe-Bold", fontSize=18, leading=22, textColor=GREEN, alignment=TA_CENTER))
styles.add(ParagraphStyle(name="MetricLabelAC", parent=styles["Normal"], fontName="Segoe", fontSize=8, leading=10, textColor=MUTED, alignment=TA_CENTER))

def clean(s):
    s = s.strip().replace("`", "").replace("**", "").replace("__", "")
    s = re.sub(r"<br\s*/?>", "\nBRBREAK\n", s, flags=re.I)
    s = escape(s).replace("\nBRBREAK\n", "<br/>")
    for mark in ("—", "–", "‑", "−"):
        s = s.replace(mark, "-")
    return s

def split_md_row(line):
    return [cell.strip() for cell in line.strip().strip("|").split("|")]

def parse_md_table(lines, start):
    headers = split_md_row(lines[start])
    rows, i = [], start + 2
    while i < len(lines) and lines[i].lstrip().startswith("|"):
        rows.append(split_md_row(lines[i]))
        i += 1
    return headers, rows, i

def para(s, style="BodyAC"):
    return Paragraph(clean(s), styles[style])

def matrix_table(headers, rows):
    widths = [8*mm, 23*mm, 36*mm, 33*mm, 42*mm, 14*mm, 59*mm]
    data = [[para(h, "CellHeadAC") for h in headers]]
    for row in rows:
        data.append([para(cell, "CellAC") for cell in row])
    t = LongTable(data, colWidths=widths, repeatRows=1, hAlign="LEFT", splitByRow=1)
    t.setStyle(TableStyle([
        ("BACKGROUND", (0,0), (-1,0), NAVY),
        ("GRID", (0,0), (-1,-1), 0.35, GRID),
        ("VALIGN", (0,0), (-1,-1), "TOP"),
        ("LEFTPADDING", (0,0), (-1,-1), 3), ("RIGHTPADDING", (0,0), (-1,-1), 3),
        ("TOPPADDING", (0,0), (-1,-1), 3), ("BOTTOMPADDING", (0,0), (-1,-1), 3),
        ("ROWBACKGROUNDS", (0,1), (-1,-1), [colors.white, PALE]),
        ("TEXTCOLOR", (5,1), (5,-1), GREEN),
    ]))
    return t

def summary_table(headers, rows, widths):
    data = [[para(h, "CellHeadAC") for h in headers]] + [[para(c, "SmallAC") for c in r] for r in rows]
    t = Table(data, colWidths=widths, repeatRows=1, hAlign="LEFT")
    t.setStyle(TableStyle([
        ("BACKGROUND", (0,0), (-1,0), NAVY), ("GRID", (0,0), (-1,-1), 0.45, GRID),
        ("VALIGN", (0,0), (-1,-1), "TOP"), ("LEFTPADDING", (0,0), (-1,-1), 5),
        ("RIGHTPADDING", (0,0), (-1,-1), 5), ("TOPPADDING", (0,0), (-1,-1), 4),
        ("BOTTOMPADDING", (0,0), (-1,-1), 4),
        ("ROWBACKGROUNDS", (0,1), (-1,-1), [colors.white, PALE]),
    ]))
    return t

def on_page(canvas, doc):
    canvas.saveState()
    w, h = landscape(A4)
    canvas.setStrokeColor(GRID)
    canvas.setLineWidth(0.5)
    canvas.line(28*mm, h-17*mm, w-28*mm, h-17*mm)
    canvas.setFont("Segoe", 7)
    canvas.setFillColor(MUTED)
    canvas.drawRightString(w-28*mm, h-13*mm, "ATELIERCAMPUS | TESTS ET AUDIT FINAL")
    canvas.line(28*mm, 14*mm, w-28*mm, 14*mm)
    canvas.drawString(28*mm, 9*mm, "Université Centrale | Partie 2")
    canvas.drawRightString(w-28*mm, 9*mm, f"Page {doc.page}")
    canvas.restoreState()

doc = BaseDocTemplate(str(OUTPUT), pagesize=landscape(A4), leftMargin=28*mm, rightMargin=28*mm, topMargin=23*mm, bottomMargin=20*mm, title="Tests et audit final AtelierCampus Partie 2", author="AtelierCampus")
frame = Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, id="main", leftPadding=0, rightPadding=0, topPadding=0, bottomPadding=0)
doc.addPageTemplates([PageTemplate(id="all", frames=frame, onPage=on_page)])
story = []

test_lines = TESTS.read_text(encoding="utf-8").splitlines()
audit_lines = AUDIT.read_text(encoding="utf-8").splitlines()

# Cover and aggregate result.
story += [Spacer(1, 27*mm), para("AtelierCampus", "TitleAC"), para("Dossier des tests et de l’audit final", "SubAC"),
          Spacer(1, 7*mm), para("Partie 2 - Servlets, JDBC et sécurité", "SubAC"), Spacer(1, 10*mm)]
metrics = Table([
    [para("30", "MetricAC"), para("0", "MetricAC"), para("0", "MetricAC"), para("0", "MetricAC")],
    [para("tests réussis", "MetricLabelAC"), para("échec", "MetricLabelAC"), para("erreur", "MetricLabelAC"), para("ignoré", "MetricLabelAC")],
], colWidths=[40*mm]*4, hAlign="CENTER")
metrics.setStyle(TableStyle([("VALIGN",(0,0),(-1,-1),"MIDDLE"),("TOPPADDING",(0,0),(-1,-1),4),("BOTTOMPADDING",(0,0),(-1,-1),4)]))
story += [metrics, Spacer(1, 8*mm), para("Rejeu du 17 novembre 2026 - Windows 11, Microsoft OpenJDK 17.0.21, Maven Wrapper 3.9.14, Apache Tomcat 10.1.61 et H2 2.3.232.", "BodyAC"),
          para("Les suites Maven comprennent 24 tests historiques de Partie 1 et 6 tests JDBC métier/intégration de Partie 2. Les vérifications HTTP et de redémarrage ont été rejouées contre l’application locale.", "BodyAC"),
          Spacer(1, 6*mm), para("Dépôt : samerxryan/AtelierCampus - branche feature/partie-2-servlets-jdbc - commit 7c27d4e.", "BodyAC"), PageBreak()]

# Full T01-T30 scenario matrix.
story += [para("1. Matrice des 30 scénarios", "H1AC"), para("Les statuts ci-dessous reprennent les résultats consignés et les sources de preuve. Une capture est indiquée uniquement lorsqu’un fichier PNG réel est disponible.", "BodyAC")]
i = next(i for i, line in enumerate(test_lines) if line.startswith("| ID |"))
headers, rows, _ = parse_md_table(test_lines, i)
story.append(matrix_table(headers, rows))
story.append(PageBreak())

# Actual Maven and local verification outcomes.
story += [para("2. Résultats du rejeu", "H1AC"), para("Résultats Maven reconstruits depuis les rapports Surefire, complétés par les scripts HTTP locaux.", "BodyAC")]
i = next(i for i, line in enumerate(test_lines) if line.startswith("| Suite | Tests | Réussis |"))
h, r, _ = parse_md_table(test_lines, i)
story.append(summary_table(h, r, [60*mm, 22*mm, 25*mm, 25*mm, 25*mm, 25*mm]))
story += [Spacer(1, 4*mm), para("Le rejeu de verification-locale.ps1 a réussi : catalogue, recherche, injection SQL, XSS, contrôle d’accès, identifiants invalides, CSRF absent/invalide (HTTP 403), inscription, annulation, propriété, GET sans mutation et rôles.", "BodyAC"),
          para("verification-crud-gestionnaire.ps1 a effectué la création, la modification puis la suppression HTTP d’un atelier temporaire. verification-redemarrage.ps1 a arrêté Tomcat, vérifié son arrêt, l’a relancé et a retrouvé le statut ANNULEE dans la base H2 fichier.", "BodyAC"),
          para("Tests JDBC ciblés", "H2AC")]
story.append(summary_table(["Test d’intégration", "Résultat vérifié"], [
    ["inscriptionEtAnnulationReactivateLeMemeEnregistrement", "Réservation, annulation puis réactivation de la même ligne et clé."],
    ["atelierCompletEtAtelierCommenceSontRefuses", "Refus si capacité atteinte ou date de début passée."],
    ["etudiantNePeutPasAnnulerUneInscriptionDUnAutreEtudiant", "Annulation d’autrui rejetée; confirmation conservée."],
    ["deuxDemandesConcurentesNeDepassentPasLaCapacite", "Deux threads; une réussite et une seule confirmation pour une place."],
    ["rechercheParametreeNeTraitePasLeTexteCommeSql", "Charge SQL traitée comme texte; résultat vide."],
    ["suppressionEtReductionRespectentLesInscriptionsConfirmees", "Réduction de capacité et suppression occupée refusées."],
], [92*mm, 149*mm]))
story.append(PageBreak())

# Audit findings, fixes, evidence and schema.
story += [para("3. Audit final de cohérence", "H1AC"), para("Comparaison effectuée entre le rapport, le SQL, le code Java, les tests automatisés et les captures locales.", "BodyAC"),
          para("Corrections apportées au rapport", "H2AC"),
          para("Le SQL data.sql insère les quatre ateliers et le marqueur d’initialisation. Les six comptes et les inscriptions de démonstration sont créés par Database.initialize, appelé depuis AppContextListener.", "BodyAC"),
          para("L’URL et les identifiants JDBC sont configurables, mais l’application charge explicitement le pilote H2. Le texte a été corrigé pour ne pas laisser entendre qu’un autre moteur est pris en charge.", "BodyAC"),
          para("Opérations et règles métier", "H2AC"),
          para("Les gestionnaires créent, modifient et suppriment les ateliers; la suppression est refusée en présence d’inscriptions confirmées. Une réduction de capacité sous le nombre confirmé est également refusée. Le scénario HTTP CRUD a réussi et nettoie son atelier temporaire en fin de test.", "BodyAC"),
          para("La réservation verrouille la ligne Atelier avec SELECT ... FOR UPDATE et réalise validation, comptage, écriture et commit dans une transaction JDBC; les exceptions entraînent un rollback. Le test de concurrence a obtenu une seule inscription confirmée pour une seule place.", "BodyAC"),
          para("Sécurité vérifiée", "H2AC"),
          para("PreparedStatement protège les requêtes paramétrées; les vues échappent le contenu avec c:out/fn:escapeXml; le filtre vérifie le rôle et le jeton CSRF sur les POST. Le rejeu HTTP a confirmé les réponses 403 lorsque le jeton CSRF est absent ou invalide.", "BodyAC"),
          para("Persistance", "H2AC"),
          para("Tomcat a réellement été arrêté puis relancé. Après le redémarrage, le compte étudiant a retrouvé son inscription ANNULEE dans la base fichier H2.", "BodyAC"),
          PageBreak(), para("4. Preuves visuelles SQL et XSS", "H1AC"),
          para("Les deux captures ci-dessous proviennent du navigateur affichant l’application exécutée sur localhost. La charge SQL ne révèle aucun atelier; la balise script reste du texte et ne s’exécute pas.", "BodyAC")]

img1 = ROOT / "documentation/captures/08_audit_final/01_sql_injection_sans_resultat.png"
img2 = ROOT / "documentation/captures/08_audit_final/02_xss_texte_echappe.png"
pic_width, pic_height = 112*mm, 68*mm
proofs = Table([
    [Image(str(img1), width=pic_width, height=pic_height), Image(str(img2), width=pic_width, height=pic_height)],
    [para("Injection SQL - aucun résultat détourné", "SmallAC"), para("XSS - balise script affichée comme texte", "SmallAC")]
], colWidths=[pic_width+3*mm, pic_width+3*mm], hAlign="CENTER")
proofs.setStyle(TableStyle([("ALIGN",(0,0),(-1,-1),"CENTER"),("VALIGN",(0,0),(-1,-1),"MIDDLE"),("BOTTOMPADDING",(0,0),(-1,-1),5)]))
story += [proofs, Spacer(1, 5*mm), PageBreak(), para("Modèle de données", "H1AC"), para("Les cardinalités et contraintes du diagramme correspondent à database/schema.sql. Inscription référence exactement un étudiant et un atelier; chaque étudiant ou atelier peut avoir zéro ou plusieurs inscriptions. La paire étudiant/atelier est unique.", "BodyAC")]
erd = ROOT / "documentation/erd_ateliercampus.png"
erd_w = 210*mm
erd_h = erd_w * 820 / 1800
story += [Image(str(erd), width=erd_w, height=erd_h), Spacer(1, 2*mm),
          para("Limites explicites des preuves", "H2AC"),
          para("Les captures SQL et XSS sont présentes. CSRF, concurrence, CRUD et persistance sont documentés par réponses HTTP, assertions JUnit et scripts, sans capture de navigateur dédiée. Aucun résultat de test n’a été reconstitué à partir d’une maquette. Le PDF académique principal reste un document distinct de 8 pages.", "BodyAC")]

OUTPUT.parent.mkdir(parents=True, exist_ok=True)
doc.build(story)
print(OUTPUT)
