"""Données suisses du WSL (mission 408) : lecture des trois lots et découpage apprentissage / contrôle.

Licence CC BY : Kälin et al. (2019), Remote Sensing of Environment, doi 10.1016/j.rse.2018.12.021 ; images : WSL.
La note suisse est une perte de feuillage en % : ce n'est PAS DEPERIS, aucune classe n'en est tirée.
Rien de ce qui est lu ou produit ici ne va dans le dépôt.
"""
from __future__ import annotations

import csv
import hashlib
from dataclasses import dataclass
from pathlib import Path

from sources import DONNEES

WSL = DONNEES / "wsl-2019"
SORTIE = DONNEES / "wsl-408"


@dataclass(frozen=True)
class Photo:
    nom: str          # nom sans extension
    lot: str          # kronenbilder, parcours, sanasilva
    essence: str
    perte: float      # %
    groupe: str       # unité indivisible du découpage : arbre, cassette ou image


# Noms allemands -> une essence commune aux trois lots (contrôle « par essence »). Ordre significatif.
_ESSENCES = (("douglas", "Douglasie"), ("dougl", "Douglasie"), ("fichte", "Épicéa"), ("- fi", "Épicéa"),
             ("tanne", "Sapin"), ("lärche", "Mélèze"), ("lä", "Mélèze"), ("buche", "Hêtre"), ("esche", "Frêne"),
             ("eiche", "Chêne"), ("ahorn", "Érable"), ("kastanie", "Châtaignier"), ("kast", "Châtaignier"),
             ("föhre", "Pin"), ("fö", "Pin"), ("birke", "Bouleau"), ("erle", "Aulne"), ("linde", "Tilleul"))
_ABREGES = {"Ta": "Sapin", "Es": "Frêne", "Ei": "Chêne", "Av": "Érable", "Bu": "Hêtre", "Bi": "Bouleau",
            "Geb. Ta": "Sapin"}


def essence_commune(nom) -> str:
    n = str(nom or "").strip()
    if n in _ABREGES:
        return _ABREGES[n]
    for motif, essence in _ESSENCES:
        if motif in n.lower():
            return essence
    return "autre"


def _perte(v) -> float | None:
    """Perte en % valide (0 à 100) ; 999, vide ou texte veulent dire absent."""
    try:
        x = float(v)
    except (TypeError, ValueError):
        return None
    return x if 0 <= x <= 100 else None


def sans_contradiction(photos: list[Photo]) -> list[Photo]:
    """Une photo à plusieurs notes différentes (plusieurs arbres sur l'image) est écartée ; les doublons, réunis."""
    par_nom: dict[tuple[str, str], list[Photo]] = {}
    for p in photos:
        par_nom.setdefault((p.lot, p.nom), []).append(p)
    return [l[0] for l in par_nom.values() if len({p.perte for p in l}) == 1]


def lire_kronenbilder(lignes: list[tuple]) -> list[Photo]:
    """Feuille `Kronenb` (en-tête compris). Sans numéro d'arbre : la cassette entière est le groupe."""
    t = list(lignes[0])
    cassette, ess, perte = t.index("Kassetten Nr"), t.index("Baumart"), t.index("Verlichtung")
    nom, remarque = t.index("filename"), t.index("Bemerkungen")
    out = []
    for r in lignes[1:]:
        p = _perte(r[perte])
        if p is None or not r[nom] or "Bäume" in str(r[remarque] or ""):
            continue
        out.append(Photo(str(r[nom]).strip(), "kronenbilder", essence_commune(r[ess]), p, f"K{r[cassette]}"))
    return sans_contradiction(out)


def lire_parcours(lignes: list[tuple], codes: list[tuple]) -> list[Photo]:
    """Feuilles `Parc-Dia` et `Treespec_codes`. Perte : `Alle`, sinon (999) `NBV`. `Art` se lit par `LFI`."""
    especes = especes_par_code(codes)
    t = list(lignes[0])
    arbre, parc, art = t.index("Baumnum"), t.index("Parc"), t.index("Art")
    alle, nbv, scan = t.index("Alle"), t.index("NBV"), t.index("Diascan")
    out = []
    for r in lignes[1:]:
        p = _perte(r[alle])
        if p is None:
            p = _perte(r[nbv])
        if p is None or not r[scan]:
            continue
        out.append(Photo(str(r[scan]).strip(), "parcours", especes.get(r[art], "autre"), p,
                         f"P{r[parc]}-{r[arbre]}"))
    return sans_contradiction(out)


def especes_par_code(codes: list[tuple]) -> dict:
    """`Treespec_codes` : code `LFI` -> essence commune (première ligne du code)."""
    c = list(codes[0])
    out: dict = {}
    for r in codes[1:]:
        out.setdefault(r[c.index("LFI")], essence_commune(r[c.index("NAME")]))
    return out


def essences_sanasilva(lignes: list[list], especes: dict) -> dict[int, str]:
    """Feuille `Tabelle2` d'un `diatest-*.xls` : numéro d'arbre (col. A), essence en code LFI (col. B)."""
    return {int(r[0]): especes.get(r[1], "autre") for r in lignes
            if len(r) > 1 and isinstance(r[0], (int, float)) and isinstance(r[1], (int, float))}


def lire_sanasilva(lignes: list[list], essences: dict[int, str] | None = None) -> list[Photo]:
    """Une feuille `diatest-*.xls` : médiane de six notateurs, photo `Urmeter_NNN` = colonne `BANR`."""
    entete = next(i for i, r in enumerate(lignes) if "BANR" in r)
    banr, med = lignes[entete].index("BANR"), lignes[entete].index("MEDIAN")
    out = []
    for r in lignes[entete + 1:]:
        n, p = r[banr], _perte(r[med])
        if not isinstance(n, (int, float)) or p is None:
            continue
        nom = f"Urmeter_{int(n):03d}"
        out.append(Photo(nom, "sanasilva", (essences or {}).get(int(n), "autre"), p, nom))
    return sans_contradiction(out)


def chemins_images(racine: Path = WSL) -> dict[str, Path]:
    return {f.stem: f for motif in ("Kronenbilder2/*.tif", "Parcoursscans/*/*.tif", "Sanasilva Standard/*/*.jpg")
            for f in racine.glob(motif)}


def lire_tout(racine: Path = WSL) -> list[Photo]:
    """Les trois lots, réduits aux photos dont le fichier est là."""
    import openpyxl
    import xlrd

    def feuilles(chemin, *noms):
        wb = openpyxl.load_workbook(chemin, read_only=True, data_only=True)
        return [list(wb[n].iter_rows(values_only=True)) for n in noms]

    photos = lire_kronenbilder(*feuilles(racine / "Kronenbilder2" / "Kronenbilder.xlsx", "Kronenb"))
    parc, codes = feuilles(racine / "Parcoursscans" / "Parcdias.xlsx", "Parc-Dia", "Treespec_codes")
    photos += lire_parcours(parc, codes)
    urmeter = []
    for f in sorted(racine.glob("Sanasilva Standard/*/diatest-*.xls")):
        b = xlrd.open_workbook(f)
        notes, esp = ([s.row_values(i) for i in range(s.nrows)]
                      for s in (b.sheet_by_index(0), b.sheet_by_name("Tabelle2")))
        urmeter += lire_sanasilva(notes, essences_sanasilva(esp, especes_par_code(codes)))
    photos += sans_contradiction(urmeter)
    images = chemins_images(racine)
    return [p for p in photos if p.nom in images]


def est_controle(groupe: str, part: float = 0.2) -> bool:
    """Découpage déterministe par groupe : un arbre (une cassette) est tout entier d'un côté."""
    h = int(hashlib.sha256(f"408:{groupe}".encode()).hexdigest()[:8], 16)
    return h / 0x100000000 < part


def decouper(photos: list[Photo]) -> tuple[list[Photo], list[Photo]]:
    app = [p for p in photos if not est_controle(p.groupe)]
    ctl = [p for p in photos if est_controle(p.groupe)]
    return app, ctl


def empreinte(image) -> int:
    """Empreinte perceptive 16 x 16 d'une image réduite (H, L, 3) : clair ou sombre par rapport à la moyenne."""
    gris = image.astype(float).mean(axis=2)
    h, w = gris.shape
    blocs = gris[:h // 16 * 16, :w // 16 * 16].reshape(16, h // 16, 16, w // 16).mean(axis=(1, 3))
    return int("".join("1" if v else "0" for v in (blocs > blocs.mean()).ravel()), 2)


def deja_vues(app, controle, seuil: int = 6) -> list[bool]:
    """Images du contrôle quasi identiques à une image d'apprentissage (au plus `seuil` bits d'écart sur 256)."""
    vues = [empreinte(i) for i in app]
    return [any(bin(e ^ v).count("1") <= seuil for v in vues) for e in map(empreinte, controle)]


def comparer(photos: list[Photo], csv_rapide: Path) -> dict:
    """Écarts avec `notes_wsl.csv` (script rapide de l'orchestrateur) : des comptes, aucune note."""
    with open(csv_rapide, encoding="utf-8") as f:
        # le script rapide nomme les photos Sanasilva par leur seul numéro
        ancien = {(f"Urmeter_{int(r['photo']):03d}" if r["photo"].isdigit() else r["photo"]): float(r["perte"]) for r in csv.DictReader(f)
                  if r["ok"] == "TRUE" and r["la"] == "TRUE" and _perte(r["perte"]) is not None}
    nouveau = {p.nom: p.perte for p in photos}
    communs = ancien.keys() & nouveau.keys()
    return {"ancien": len(ancien), "nouveau": len(nouveau), "communs": len(communs),
            "notes_differentes": sum(ancien[n] != nouveau[n] for n in communs),
            "seulement_ancien": len(ancien.keys() - nouveau.keys()),
            "seulement_nouveau": len(nouveau.keys() - ancien.keys())}


if __name__ == "__main__":
    ph = lire_tout()
    app, ctl = decouper(ph)
    print("lots", {l: sum(p.lot == l for p in ph) for l in ("kronenbilder", "parcours", "sanasilva")})
    print("apprentissage", len(app), "contrôle", len(ctl), "groupes", len({p.groupe for p in ph}))
    print("perte > 60 %", sum(p.perte > 60 for p in ph), "; 100 %", sum(p.perte == 100 for p in ph))
    print("comparaison", comparer(ph, WSL / "notes_wsl.csv"))
