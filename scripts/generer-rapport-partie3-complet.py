from pathlib import Path
import json
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "rapport" / "Rapport_Technique_AtelierCampus_Partie_3.docx"
EVIDENCE = ROOT / "screenshots 3"
LEGACY = ROOT / "screenshots"
ERD = ROOT / "documentation" / "diagrams" / "erd.png"
SUMMARY = json.loads((ROOT / "src/main/resources/static/test-summary.json").read_text(encoding="utf-8"))

BLUE = "17324D"
TEAL = "147D78"
PALE = "E8F3F2"
LIGHT = "EAF0F6"
GREY = "526170"
WHITE = "FFFFFF"
BLACK = "000000"

def shade(cell, color):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:fill"), color)
    tc_pr.append(shd)

def set_cell_margins(cell, top=80, start=100, bottom=80, end=100):
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for m, v in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn("w:" + m))
        if node is None:
            node = OxmlElement("w:" + m)
            tc_mar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")

def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    repeat = OxmlElement("w:tblHeader")
    repeat.set(qn("w:val"), "true")
    tr_pr.append(repeat)

def style_table(table, widths=None, header=True, font_size=8.5):
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    if widths:
        for row in table.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Cm(w)
    for r, row in enumerate(table.rows):
        if r == 0 and header:
            set_repeat_table_header(row)
        for cell in row.cells:
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_cell_margins(cell)
            if r == 0 and header:
                shade(cell, BLUE)
            elif r % 2 == 0:
                shade(cell, "F3F6F8")
            for p in cell.paragraphs:
                p.paragraph_format.space_after = Pt(1)
                p.paragraph_format.space_before = Pt(1)
                for run in p.runs:
                    run.font.name = "Aptos"
                    run.font.size = Pt(font_size)
                    run.font.color.rgb = RGBColor.from_string(WHITE if (r == 0 and header) else BLACK)
                    if r == 0 and header:
                        run.bold = True

def add_table(doc, rows, widths=None, font_size=8.5):
    t = doc.add_table(rows=1, cols=len(rows[0]))
    for i, text in enumerate(rows[0]):
        t.rows[0].cells[i].text = str(text)
    for values in rows[1:]:
        cells = t.add_row().cells
        for i, text in enumerate(values):
            cells[i].text = str(text)
    style_table(t, widths, True, font_size)
    doc.add_paragraph().paragraph_format.space_after = Pt(1)
    return t

def para(doc, text, style=None, bold_lead=None):
    p = doc.add_paragraph(style=style)
    if bold_lead and text.startswith(bold_lead):
        p.add_run(bold_lead).bold = True
        p.add_run(text[len(bold_lead):])
    else:
        p.add_run(text)
    p.paragraph_format.keep_together = True
    return p

def heading(doc, text, level=1):
    p = doc.add_heading(text, level)
    p.paragraph_format.keep_with_next = True
    return p

def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(2)
        p.add_run(item)

def add_page_field(p):
    p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    r = p.add_run("Page ")
    r.font.size = Pt(8)
    fld = OxmlElement("w:fldSimple")
    fld.set(qn("w:instr"), "PAGE")
    r._r.addnext(fld)

def add_caption(cell, text):
    p = cell.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.keep_together = True
    r = p.add_run(text)
    r.font.size = Pt(7.5)
    r.font.color.rgb = RGBColor.from_string(GREY)

def add_screenshot_gallery(doc, title, images, max_height_cm=7.1):
    heading(doc, title, 1)
    para(doc, "Captures originales reprises des dossiers du projet. Les images ne sont pas retouchées; leur nom de fichier est indiqué sous chaque capture.")
    for start in range(0, len(images), 5):
        batch = images[start:start+5]
        table = doc.add_table(rows=3, cols=2)
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        table.autofit = False
        for row in table.rows:
            for cell in row.cells:
                cell.width = Cm(8.1)
                cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
                set_cell_margins(cell, top=55, start=75, bottom=55, end=75)
        for idx, item in enumerate(batch):
            cell = table.cell(idx//2, idx%2)
            cell.text = ""
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            try:
                with Image.open(item[0]) as im:
                    w, h = im.size
                scale = min(8.0 / w, max_height_cm / h)
                p.add_run().add_picture(str(item[0]), width=Cm(w*scale), height=Cm(h*scale))
            except Exception as e:
                p.add_run(f"Image indisponible: {e}")
            add_caption(cell, f"{item[1]}\n{item[0].name}")
        doc.add_paragraph().paragraph_format.space_after = Pt(0)
    if len(images) <= 2 and title.startswith("Preuves Partie 3"):
        heading(doc, "Lecture du résultat", 2)
        para(doc, "Les réponses HTTP, les états de l’interface et les traces de test restent des captures du système exécuté. Le bilan chiffré figure dans le chapitre des résultats.")

def setup_doc():
    doc = Document()
    sec = doc.sections[0]
    sec.page_width, sec.page_height = Cm(21), Cm(29.7)
    sec.top_margin = Cm(1.45)
    sec.bottom_margin = Cm(1.35)
    sec.left_margin = Cm(1.65)
    sec.right_margin = Cm(1.65)
    sec.header_distance = Cm(.6)
    sec.footer_distance = Cm(.6)
    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Aptos"
    normal.font.size = Pt(9.5)
    normal.font.color.rgb = RGBColor.from_string(BLACK)
    normal.paragraph_format.space_after = Pt(5)
    normal.paragraph_format.line_spacing = 1.04
    for name, size in (("Title", 25), ("Heading 1", 16), ("Heading 2", 11.5), ("Heading 3", 10)):
        s = styles[name]
        s.font.name = "Aptos Display" if name in ("Title", "Heading 1") else "Aptos"
        s.font.size = Pt(size)
        s.font.bold = True
        s.font.color.rgb = RGBColor.from_string(BLACK)
        s.paragraph_format.space_before = Pt(6 if name != "Title" else 0)
        s.paragraph_format.space_after = Pt(5 if name != "Title" else 4)
    header = sec.header.paragraphs[0]
    header.text = "ATELIERCAMPUS   |   DÉVELOPPEMENT JEE   |   PARTIE 3"
    header.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    for r in header.runs:
        r.font.name = "Aptos"
        r.font.size = Pt(7.5)
        r.font.color.rgb = RGBColor.from_string(GREY)
    add_page_field(sec.footer.paragraphs[0])
    return doc

def collect():
    old = sorted(LEGACY.glob("*.png"))
    p3 = []
    order = ["01-Code", "02-Backend", "03-Frontend", "04-Security", "05-Concurrency"]
    for folder in order:
        p3.extend(sorted((EVIDENCE / folder).glob("*.png")))
        p3.extend(sorted((EVIDENCE / folder).glob("*.jpg")))
    return old, p3

OLD_CAPTIONS = {
 "01_accueil.png":"Accueil de la maquette initiale",
 "02_catalogue.png":"Catalogue de la simulation initiale",
 "03_detail_atelier.png":"Fiche détaillée d’un atelier",
 "04_formulaire_inscription.png":"Formulaire de demande d’inscription",
 "05_atelier_inconnu.png":"Comportement face à un atelier inconnu",
 "06_recap_acces_direct.png":"Récapitulatif obtenu par accès direct",
 "07_erreur_validation.png":"Exemple de validation de formulaire",
 "08_recapitulatif_simulation.png":"Récapitulatif du parcours simulé",
}
P3_CAPTIONS = {
 "01-atelierrepository-jpql-verrou.jpg":"Code du repository JPA : recherche JPQL paramétrée et verrou pessimiste",
 "02-partie3-tests-integration.jpg":"Code des tests d’intégration Spring et API Partie 3",
 "01-persistance-apres-redemarrage-serveur.png":"Inscriptions relues après redémarrage réel de Tomcat embarqué",
 "02-reponse-json-catalogue-base-reelle.png":"Réponse JSON obtenue depuis l’API locale et H2 fichier",
 "01-catalogue-application-reelle.png":"Catalogue de l’application Partie 3",
 "02-espace-etudiant.png":"Espace de l’étudiant connecté",
 "02-inscription-etudiant-confirmee.png":"Inscription confirmée dans l’interface",
 "03-annulation-et-place-liberee.png":"Annulation et place libérée",
 "03-recherche-jpql.png":"Recherche des ateliers depuis l’interface",
 "04-detail-places-disponibles.png":"Détail d’atelier et capacité disponible",
 "04-tableau-gestionnaire-reel.png":"Vue réelle du tableau de gestion",
 "05-tableau-gestionnaire.png":"Espace gestionnaire et actions disponibles",
 "06-consultation-inscrits.png":"Consultation des inscrits",
 "07-creation-crud.png":"Création d’un atelier par le gestionnaire",
 "08-modification-crud.png":"Modification d’un atelier par le gestionnaire",
 "01-resultats-securite-http.png":"Vérification HTTP des règles de sécurité",
 "02-recherche-jpql-contre-injection.png":"Entrée SQLi traitée comme texte de recherche",
 "03-protection-xss-rendu-texte.png":"Charge XSS rendue comme texte, sans élément HTML injecté",
 "04-resultats-http-suite-suite.png":"Réponses HTTP de la suite : accès propriétaire et validation",
 "01-resultats-surefire-dans-navigateur.png":"Résumé Surefire lu par la page de vérification",
 "02-test-concurrence-et-suite-complete.png":"Résultat de test de concurrence et résumé de la suite",
 "02-test-derniere-place-201-409.png":"Dernière place : une inscription 201 et une demande refusée 409",
}

def make():
    doc = setup_doc()
    old, p3 = collect()
    if len(old) != 8 or len(p3) != 22:
        raise RuntimeError(f"Nombre d’images inattendu: captures historiques={len(old)}, Partie 3={len(p3)}")

    # Page 1
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(52)
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("RAPPORT TECHNIQUE")
    r.bold = True; r.font.size = Pt(12); r.font.color.rgb = RGBColor.from_string(TEAL)
    title = doc.add_paragraph(style="Title")
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    title.add_run("AtelierCampus\nPartie 3")
    sub = doc.add_paragraph()
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rr = sub.add_run("Spring Boot  |  Spring Data JPA  |  API REST")
    rr.font.size = Pt(12); rr.font.color.rgb = RGBColor.from_string(GREY)
    doc.add_paragraph()
    para(doc, "Audit final de l’implémentation, des tests exécutés et des preuves visuelles de l’application.")
    para(doc, "Auteur : Samer Rayen Ncib\nModule : Développement JEE\nDate : 9 décembre 2026")
    heading(doc, "Synthèse", 1)
    para(doc, "La Partie 3 est livrée comme une application Spring Boot exécutable avec Tomcat embarqué, Spring Data JPA et H2 fichier. Les parcours d’API, les règles de capacité, les rôles, CSRF, les opérations de gestion et la persistance après redémarrage ont été contrôlés.")
    add_table(doc, [["Contrôle", "Résultat vérifié"],
                    ["Tests automatisés", f"{SUMMARY['total']} exécutés; {SUMMARY['reussis']} réussis; {SUMMARY['echoues']} échec; {SUMMARY['ignores']} ignoré"],
                    ["Suite de concurrence", "Une réponse 201, une réponse 409 et une inscription confirmée"],
                    ["Redémarrage", "Deux inscriptions relues après arrêt et redémarrage du serveur"],
                    ["Rapport", "12 pages, captures originales annexées"]], [4.2, 12.2], 9)
    para(doc, "Les huit captures historiques du dossier screenshots sont conservées dans une annexe séparée. Elles illustrent la maquette antérieure et ne sont pas présentées comme preuve d’exécution de la Partie 3.")

    # Page 2
    doc.add_page_break()
    heading(doc, "Sommaire et périmètre", 1)
    add_table(doc, [["Page", "Contenu"], ["1", "Synthèse et conclusion d’audit"], ["2", "Périmètre et méthode de vérification"], ["3", "Architecture et modèle de données"], ["4", "Règles métier, transactions et concurrence"], ["5", "Résultats des tests et limites"], ["6–7", "Captures historiques de la Partie 1"], ["8–12", "Captures de code, d’exécution et de tests Partie 3"]], [2.5, 13.9])
    heading(doc, "Éléments contrôlés", 2)
    add_bullets(doc, [
        "Sources Java réels, annotations JPA, repositories, contrôleurs REST, services et configuration de sécurité.",
        "Modèle relationnel, relations, unicité étudiant-atelier, statut d’inscription et index.",
        "Rapports Surefire du dernier lancement, puis réponses observées sur l’application locale.",
        "Captures issues du dossier screenshots et du dossier screenshots 3, vérifiées avant insertion.",
    ])
    heading(doc, "Distinction des preuves", 2)
    para(doc, "Les images des pages 6 et 7 viennent du dossier screenshots. Leur interface correspond à la maquette initiale de Partie 1. Les pages 8 à 12 regroupent les 22 images du dossier screenshots 3 : code Partie 3 dans l’IDE, interface Spring Boot réellement ouverte, réponses HTTP, tests et persistance. Les deux ensembles ne sont pas confondus.")
    heading(doc, "Environnement audité", 2)
    para(doc, "Application Java 17, Spring Boot 3, Spring MVC, Spring Security, Spring Data JPA, Hibernate et base H2 fichier. La page web statique communique avec les routes JSON locales.")

    # Page 3
    doc.add_page_break()
    heading(doc, "Architecture et modèle de données", 1)
    para(doc, "Le navigateur appelle l’API REST. Spring Security vérifie la session, le rôle et le jeton CSRF. ApiController valide les DTO et délègue à P3Service. Les repositories Spring Data JPA exécutent les requêtes Hibernate sur la base H2.")
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(str(ERD), width=Cm(16.1))
    cp = doc.add_paragraph("Figure 1 — ERD établi à partir des entités JPA Partie 3.")
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    for r in cp.runs: r.italic=True; r.font.size=Pt(8); r.font.color.rgb=RGBColor.from_string(GREY)
    add_table(doc, [["Entité", "Relation et règle"],
                    ["Etudiant", "Un étudiant possède plusieurs inscriptions; email unique; secret haché BCrypt."],
                    ["Atelier", "Capacité positive, date et description; champs animateur, salle et niveau."],
                    ["Inscription", "Porte les deux clés étrangères, la date et le statut CONFIRMEE ou ANNULEE."],
                    ["Contrainte", "Une seule ligne par couple étudiant et atelier; une annulation peut être réactivée."]], [3.1, 13.3], 8.5)
    para(doc, "Hibernate gère le schéma avec ddl-auto=update. Le SQL de référence est inclus séparément; il ne remplace pas l’initialisation Hibernate.")

    # Page 4
    doc.add_page_break()
    heading(doc, "Transactions et règles métier", 1)
    add_table(doc, [["Opération", "Règle implémentée et vérifiée"],
                    ["Inscription", "Transaction de service; verrou pessimiste de l’atelier; contrôle des dates, doublons et places."],
                    ["Capacité", "Seules les inscriptions CONFIRMEE comptent; annulation libère la place."],
                    ["Concurrence", "Deux demandes simultanées pour une place : une acceptée, l’autre en conflit; pas de surbooking."],
                    ["Réactivation", "Une inscription annulée est réutilisée sans créer de seconde ligne."],
                    ["Gestion CRUD", "Création, modification et suppression par gestionnaire; blocage si inscriptions confirmées."],
                    ["Propriété", "Un étudiant ne peut annuler que sa propre inscription."]], [3.2, 13.2], 8.5)
    heading(doc, "API et sécurité", 2)
    add_table(doc, [["Réponse", "Cas observé"], ["401", "Requête privée sans session"], ["403", "Rôle refusé, CSRF manquant ou annulation d’autrui"], ["404", "Atelier inexistant"], ["400", "Données invalides"], ["409", "Conflit métier, doublon ou capacité"], ["201", "Inscription acceptée"]], [3.2, 13.2], 8.5)
    para(doc, "La recherche JPQL est paramétrée. Le test SQLi a été envoyé comme valeur de recherche et n’a pas retourné d’atelier. Le titre utilisé pour le test XSS est affiché comme texte : aucun nœud img n’a été créé.")
    para(doc, "Les actions qui modifient l’état requièrent le jeton CSRF. Les mots de passe persistés sont hachés avec BCrypt.")

    # Page 5
    doc.add_page_break()
    heading(doc, "Résultats réels et limites", 1)
    add_table(doc, [["Rapport de tests", "Exécutés", "Réussis", "Échecs", "Ignorés"],
                    ["JdbcBusinessIntegrationTest", "6", "6", "0", "0"],
                    ["DataStoreTest", "4", "4", "0", "0"],
                    ["Partie3ApiTest", "15", "15", "0", "0"],
                    ["ValidationTest", "15", "15", "0", "0"],
                    ["TraitementServletTest", "5", "5", "0", "0"],
                    ["Total Surefire", str(SUMMARY["total"]), str(SUMMARY["reussis"]), str(SUMMARY["echoues"]), str(SUMMARY["ignores"])]], [6.5, 2.3, 2.3, 2.3, 2.3], 8.5)
    para(doc, "Le résumé affiché par la page de vérification est généré depuis les rapports XML Surefire. La suite a été exécutée après les changements de code Partie 3; les modifications rédactionnelles du présent rapport n’altèrent pas ces résultats.")
    heading(doc, "Contrôles manuels constatés", 2)
    add_bullets(doc, [
        "CRUD gestionnaire : création et modification observées sur l’interface; règles de suppression couvertes par le test d’intégration.",
        "SQLi : filtre de recherche paramétré, aucun atelier ne correspond à la chaîne de test.",
        "XSS : balise d’essai affichée littéralement et aucun élément image injecté.",
        "Redémarrage réel : après arrêt du premier processus Java et redémarrage du jar, deux inscriptions sont relues depuis H2 fichier.",
        "Schéma SQL de référence exécuté avec H2 en mémoire : syntaxe validée.",
    ])
    heading(doc, "Tests non exécutés", 2)
    para(doc, "Aucun des 45 tests Surefire n’a été ignoré. La migration automatique des données historiques Partie 2 n’est pas fournie ni testée. Aucun déploiement sur une base de production ou un serveur externe n’a été effectué; l’audit porte sur l’exécution locale H2.")
    heading(doc, "Conclusion", 2)
    para(doc, "Les fonctions Partie 3 contrôlées correspondent au code et aux preuves d’exécution décrits dans ce rapport. Les captures historiques restent clairement séparées des preuves Spring Boot.")

    # Pages 6-7: use all original images, clearly marked as prior iteration.
    old_items = [(f, OLD_CAPTIONS.get(f.name, "Capture historique")) for f in old]
    doc.add_page_break()
    heading(doc, "Annexe A Captures historiques de la maquette", 1)
    para(doc, "Ces images sont conservées car elles figuraient dans le dossier screenshots du projet. Elles décrivent la maquette/simulation antérieure et ne constituent pas les résultats d’exécution Partie 3.")
    # Explicitly put four on each page.
    for page_no, batch in enumerate((old_items[:4], old_items[4:]), start=1):
        if page_no > 1:
            doc.add_page_break()
            heading(doc, "Annexe A Captures historiques suite", 1)
        add_screenshot_gallery(doc, "" if False else "Captures de la maquette antérieure", batch, 8.2)

    # Pages 8-12: every genuine Part 3 screenshot from screenshots 3.
    captions = [(f, P3_CAPTIONS.get(f.name, f.stem.replace("-", " "))) for f in p3]
    groups = [captions[i:i+5] for i in range(0, len(captions), 5)]
    if len(groups) != 5:
        raise RuntimeError("Le dossier de captures Partie 3 ne correspond pas aux cinq planches attendues.")
    for idx, group in enumerate(groups, start=1):
        doc.add_page_break()
        title = "Annexe B Preuves visuelles Partie 3" if idx == 1 else "Annexe B Preuves visuelles Partie 3 suite"
        heading(doc, title, 1)
        para(doc, f"Planche {idx} sur 5 — captures issues de l’application ou du code Partie 3 réellement exécuté.")
        table = doc.add_table(rows=3, cols=2)
        table.alignment = WD_TABLE_ALIGNMENT.CENTER
        table.autofit = False
        for row in table.rows:
            for cell in row.cells:
                cell.width = Cm(8.1)
                cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
                set_cell_margins(cell, top=45, start=65, bottom=45, end=65)
        for pos, (path, label) in enumerate(group):
            cell = table.cell(pos//2, pos%2)
            cell.text = ""
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            with Image.open(path) as im:
                w, h = im.size
            max_h = 7.05 if len(group) >= 4 else 9.2
            scale = min(7.8 / w, max_h / h)
            p.add_run().add_picture(str(path), width=Cm(w*scale), height=Cm(h*scale))
            add_caption(cell, f"{label}\n{path.name}")
        if idx == 5:
            doc.add_paragraph()
            para(doc, "Résultat final : 45/45 tests réussis; captures complètes et sources conservées dans screenshots 3.")

    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc.core_properties.title = "Rapport technique AtelierCampus Partie 3"
    doc.core_properties.subject = "Audit final, implémentation Spring Boot, JPA et API REST"
    doc.core_properties.author = "Samer Rayen Ncib"
    doc.save(OUT)
    print(f"{OUT} | pages prévues=12 | captures historiques={len(old)} | captures Partie 3={len(p3)} | tests={SUMMARY['total']}/{SUMMARY['reussis']}")

if __name__ == "__main__":
    make()
