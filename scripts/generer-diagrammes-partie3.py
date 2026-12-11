#!/usr/bin/env python3
"""Génère les diagrammes techniques de la Partie 3 (PNG, 200 dpi)."""
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Rectangle

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "documentation" / "diagrams" / "partie3"
OUT.mkdir(parents=True, exist_ok=True)

INK = "#16323d"
TEAL = "#147d78"
TEAL_LIGHT = "#e3f2ef"
BLUE = "#245b78"
BLUE_LIGHT = "#e7eff5"
AMBER = "#a86212"
AMBER_LIGHT = "#fbf0df"
GREY = "#63727a"
LINE = "#b9c8c9"


def box(ax, x, y, w, h, title, lines=(), fc="#ffffff", ec=TEAL, title_color=INK,
        fontsize=10, title_size=11, lw=1.4, radius=0.018):
    patch = FancyBboxPatch((x, y), w, h, boxstyle=f"round,pad=0.004,rounding_size={radius}",
                           linewidth=lw, edgecolor=ec, facecolor=fc, zorder=2)
    ax.add_patch(patch)
    ax.text(x + w / 2, y + h - 0.045, title, ha="center", va="top",
            fontsize=title_size, fontweight="bold", color=title_color, zorder=3)
    for i, line in enumerate(lines):
        ax.text(x + w / 2, y + h - 0.088 - i * 0.038, line, ha="center", va="top",
                fontsize=fontsize, color=INK if i == 0 else GREY, zorder=3)


def arrow(ax, start, end, label=None, color=TEAL, style="-|>", lw=1.8, rad=0.0,
          label_offset=(0, 0.035), fontsize=9):
    p = FancyArrowPatch(start, end, arrowstyle=style, mutation_scale=16,
                        linewidth=lw, color=color, connectionstyle=f"arc3,rad={rad}",
                        zorder=4)
    ax.add_patch(p)
    if label:
        mx = (start[0] + end[0]) / 2 + label_offset[0]
        my = (start[1] + end[1]) / 2 + label_offset[1]
        ax.text(mx, my, label, ha="center", va="bottom", fontsize=fontsize,
                color=color, fontweight="bold", zorder=5)


def base(figsize=(14, 8)):
    fig, ax = plt.subplots(figsize=figsize)
    ax.set_xlim(0, 1)
    ax.set_ylim(0, 1)
    ax.axis("off")
    fig.patch.set_facecolor("#ffffff")
    return fig, ax


def titre(ax, text, sous_titre=None):
    ax.text(0.035, 0.955, text, ha="left", va="top", fontsize=20,
            fontweight="bold", color=INK)
    if sous_titre:
        ax.text(0.035, 0.912, sous_titre, ha="left", va="top", fontsize=10.5,
                color=GREY)


# --------------------------------------------------------------------------
# 1. Architecture en couches
# --------------------------------------------------------------------------
fig, ax = base((15, 8.4))
titre(ax, "Architecture en couches — AtelierCampus Partie 3",
      "Spring Boot 3.5 · Spring MVC · Spring Data JPA · Spring Security · H2")

box(ax, 0.05, 0.68, 0.25, 0.16, "Navigateur",
    ["HTML / CSS / JavaScript", "Fetch API, session, jeton CSRF"], BLUE_LIGHT, BLUE)
box(ax, 0.39, 0.68, 0.25, 0.16, "Contrôleurs REST",
    ["AtelierController", "InscriptionController · AuthController"], TEAL_LIGHT)
box(ax, 0.73, 0.68, 0.22, 0.16, "DTO & validation",
    ["Records Java", "Bean Validation, JSON maîtrisé"], BLUE_LIGHT, BLUE)

box(ax, 0.05, 0.44, 0.25, 0.15, "Sécurité",
    ["SecurityConfig · BCrypt (12)", "session, CSRF, rôles, 401/403"], AMBER_LIGHT, AMBER)
box(ax, 0.39, 0.44, 0.25, 0.15, "Services métier",
    ["AtelierService", "InscriptionService (@Transactional)"], TEAL_LIGHT)
box(ax, 0.73, 0.44, 0.22, 0.15, "Exceptions",
    ["ApiException", "GlobalExceptionHandler"], BLUE_LIGHT, BLUE)

box(ax, 0.05, 0.20, 0.25, 0.15, "Repositories",
    ["Spring Data JPA", "JPQL @Query / @Param"], TEAL_LIGHT)
box(ax, 0.39, 0.20, 0.25, 0.15, "Entités JPA",
    ["Etudiant · Atelier", "Inscription · Role"], TEAL_LIGHT)
box(ax, 0.73, 0.20, 0.22, 0.15, "Base H2",
    ["fichier local", "schéma + contraintes"], BLUE_LIGHT, BLUE)

arrow(ax, (0.30, 0.76), (0.39, 0.76), "HTTP JSON")
arrow(ax, (0.64, 0.76), (0.73, 0.76), "DTO")
arrow(ax, (0.175, 0.68), (0.175, 0.59), "filtre", color=AMBER)
arrow(ax, (0.30, 0.44), (0.39, 0.44), "appel")
arrow(ax, (0.64, 0.44), (0.73, 0.44), "erreurs")
arrow(ax, (0.515, 0.44), (0.515, 0.35), "JPA")
arrow(ax, (0.39, 0.275), (0.30, 0.275), "mapping")
arrow(ax, (0.73, 0.275), (0.64, 0.275), "JDBC")

ax.text(0.5, 0.085, "Aucune couche DAO/JDBC héritée n’est compilée : la persistance passe exclusivement par Spring Data JPA.",
        ha="center", va="center", fontsize=10, color=TEAL, fontweight="bold")
ax.add_patch(Rectangle((0.035, 0.055), 0.93, 0.055, facecolor=TEAL_LIGHT,
                       edgecolor="none", zorder=1))
fig.savefig(OUT / "architecture-couches.png", dpi=200, bbox_inches="tight",
            facecolor="#ffffff")
plt.close(fig)


# --------------------------------------------------------------------------
# 2. Modèle relationnel
# --------------------------------------------------------------------------
fig, ax = base((14, 8.2))
titre(ax, "Modèle de données — trois entités, deux associations",
      "Clé étrangère et unicité portées par Inscription (côté propriétaire)")

box(ax, 0.05, 0.42, 0.27, 0.39, "ETUDIANT (etudiants)", [
    "id  BIGINT  PK",
    "nom  VARCHAR(100)  NOT NULL",
    "email  VARCHAR(150)  UNIQUE NOT NULL",
    "mot_de_passe  VARCHAR(100)  BCrypt",
    "role  VARCHAR(20)  ·  rôle applicatif",
    "1 — N  inscriptions",
], TEAL_LIGHT, title_size=10.5, fontsize=8.6)
box(ax, 0.69, 0.42, 0.26, 0.39, "ATELIER (ateliers)", [
    "id  BIGINT  PK",
    "titre  VARCHAR(180)  NOT NULL",
    "description  VARCHAR(4000)",
    "date_heure  TIMESTAMP  NOT NULL",
    "capacite  INTEGER  > 0",
    "animateur / salle / niveau",
    "1 — N  inscriptions",
], TEAL_LIGHT, title_size=10.5, fontsize=9)
box(ax, 0.36, 0.38, 0.29, 0.47, "INSCRIPTION (inscriptions)", [
    "id  BIGINT  PK",
    "etudiant_id  BIGINT  FK  NOT NULL",
    "atelier_id  BIGINT  FK  NOT NULL",
    "date_inscription  TIMESTAMP  NOT NULL",
    "statut  VARCHAR(20)  CONFIRMEE / ANNULEE",
    "",
    "UNIQUE (etudiant_id, atelier_id)",
    "INDEX (atelier_id, statut)",
], BLUE_LIGHT, BLUE, title_size=10.5, fontsize=9)

arrow(ax, (0.32, 0.62), (0.36, 0.62), "N", style="-", lw=2)
arrow(ax, (0.65, 0.62), (0.69, 0.62), "N", style="-", lw=2)
ax.text(0.34, 0.645, "1", fontsize=11, color=TEAL, ha="center", fontweight="bold")
ax.text(0.67, 0.645, "1", fontsize=11, color=TEAL, ha="center", fontweight="bold")
ax.text(0.5, 0.30, "Une seule inscription par couple (étudiant, atelier) : la contrainte unique protège aussi\n"
                   "contre les doublons créés par deux requêtes concurrentes.",
        ha="center", va="center", fontsize=9.5, color=GREY)
fig.savefig(OUT / "modele-donnees.png", dpi=200, bbox_inches="tight",
            facecolor="#ffffff")
plt.close(fig)


# --------------------------------------------------------------------------
# 3. Séquence d'inscription
# --------------------------------------------------------------------------
fig, ax = base((15, 8.6))
titre(ax, "Séquence — inscription d’un étudiant (transaction et verrou pessimiste)",
      "POST /api/inscriptions avec session authentifiée et jeton CSRF")

actors = [
    (0.10, "Navigateur"),
    (0.30, "Inscription\nController"),
    (0.50, "Inscription\nService"),
    (0.70, "Repositories\nJPA"),
    (0.89, "H2"),
]
for x, label in actors:
    box(ax, x - 0.075, 0.75, 0.15, 0.08, label, (), BLUE_LIGHT if x < 0.45 else TEAL_LIGHT,
        title_size=9.2)
    ax.plot([x, x], [0.73, 0.14], color=LINE, linewidth=1.1, linestyle=(0, (3, 3)), zorder=1)

steps = [
    (0.10, 0.30, "POST + cookie + X-CSRF-TOKEN"),
    (0.30, 0.50, "inscrire(email, atelierId)"),
    (0.50, 0.70, "findByIdForUpdate(id)  —  SELECT … FOR UPDATE"),
    (0.70, 0.89, "verrou ligne atelier"),
    (0.50, 0.70, "countByAtelier_IdAndStatut(CONFIRMEE)"),
    (0.70, 0.89, "comptage"),
    (0.50, 0.50, "contrôles : date future, doublon, capacité"),
    (0.50, 0.70, "saveAndFlush(inscription)"),
    (0.70, 0.89, "INSERT / UPDATE"),
    (0.50, 0.30, "InscriptionDto (201)"),
    (0.30, 0.10, "JSON 201"),
]
y = 0.68
for src, dst, label in steps:
    if src == dst:
        ax.text(src + 0.01, y, "auto-contrôle", fontsize=8.5, color=AMBER, va="center")
    else:
        arrow(ax, (src, y), (dst, y), lw=1.3, label=label, label_offset=(0, 0.008), fontsize=8.3)
    y -= 0.055

ax.text(0.5, 0.08, "Le verrou est pris avant le comptage : la deuxième transaction attend, puis constate l’atelier complet et reçoit 409.",
        ha="center", fontsize=9.5, color=TEAL, fontweight="bold")
fig.savefig(OUT / "sequence-inscription.png", dpi=200, bbox_inches="tight",
            facecolor="#ffffff")
plt.close(fig)


# --------------------------------------------------------------------------
# 4. Concurrence dernière place
# --------------------------------------------------------------------------
fig, ax = base((14, 7.6))
titre(ax, "Concurrence sur la dernière place — preuve attendue",
      "Deux étudiants, un atelier de capacité 1, deux requêtes simultanées")

box(ax, 0.04, 0.62, 0.22, 0.16, "Étudiant A", ["POST /api/inscriptions"], BLUE_LIGHT, BLUE)
box(ax, 0.04, 0.36, 0.22, 0.16, "Étudiant B", ["POST /api/inscriptions"], BLUE_LIGHT, BLUE)
box(ax, 0.37, 0.45, 0.24, 0.24, "Service transactionnel", [
    "verrou pessimiste atelier",
    "comptage des CONFIRMEE",
    "contrôle capacité",
], TEAL_LIGHT, title_size=10.5)
box(ax, 0.72, 0.45, 0.24, 0.24, "Base H2", [
    "une seule ligne",
    "CONFIRMEE",
    "contrainte UNIQUE",
], AMBER_LIGHT, AMBER, title_size=10.5)

arrow(ax, (0.26, 0.70), (0.37, 0.62), "1")
arrow(ax, (0.26, 0.44), (0.37, 0.52), "2")
arrow(ax, (0.61, 0.57), (0.72, 0.57), "sérialisation")
ax.text(0.50, 0.30, "Résultat observé : HTTP 201 pour A  ·  HTTP 409 pour B  ·  1 seule inscription confirmée",
        ha="center", fontsize=11, color=INK, fontweight="bold")
ax.add_patch(Rectangle((0.10, 0.23), 0.80, 0.10, facecolor=TEAL_LIGHT, edgecolor="none", zorder=1))
ax.text(0.5, 0.13, "Le test JUnit ConcurrenceTest et le script scripts/test-concurrence-http.mjs produisent la même preuve.",
        ha="center", fontsize=9.5, color=GREY)
fig.savefig(OUT / "concurrence.png", dpi=200, bbox_inches="tight",
            facecolor="#ffffff")
plt.close(fig)

print("Diagrammes générés dans", OUT)
for f in sorted(OUT.glob("*.png")):
    print(" -", f.name)
