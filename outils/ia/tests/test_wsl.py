"""Mission 408 : lecture des lots suisses, découpage sans fuite, critère et têtes. Aucune donnée réelle ici."""
import numpy as np

import wsl
import wsl_mesure
from tete import Exemple, Jeu, charger_abaque
from sources import ABAQUE

KRB = [("Kassetten Nr", "Baumart", "Verlichtung", "Bemerkungen", "filename"),
       (1, "Fichte (Kamm)", 10, None, "Krb_1"),
       (1, "Bu", None, None, "Krb_2"),                                   # sans note
       (2, "Wey-Fö", 40, "2 Bäume 25% und 40% Verlichtung", "Krb_3"),    # deux arbres
       (2, "Es", 999, None, "Krb_4")]
CODES = [("CODE", "LFI", "EK", "NAME"), (99, 50, 10, "Buche"), (10, 7, 50, "Fichte, Rottanne")]
PARC = [("Baumnum", "Art", "Alle", "NBV", "Parc", "Diascan"),
        (101, 50, 999, 20, "Br", "Br001"),      # Alle absent : NBV
        (101, 50, 30, 10, "Br", "Br002"),       # même arbre, autre année
        (102, 50, 5, 5, "Br", "Br003"),
        (103, 50, 60, 60, "Br", "Br003"),       # notes contradictoires : écartée
        (104, 50, 999, 999, "Br", "Br004")]


def test_kronenbilder():
    p = wsl.lire_kronenbilder(KRB)
    assert [(x.nom, x.perte, x.essence, x.groupe) for x in p] == [("Krb_1", 10, "Épicéa", "K1")]


def test_parcours_art_par_lfi_et_contradictions():
    p = wsl.lire_parcours(PARC, CODES)
    assert [(x.nom, x.perte) for x in p] == [("Br001", 20), ("Br002", 30)]
    assert {x.essence for x in p} == {"Hêtre"}          # LFI 50, pas EK 50 (épicéa)
    assert {x.groupe for x in p} == {"PBr-101"}


def test_sanasilva_mediane_et_essence():
    lignes = [["", ""], ["OBS", "BANR", "MITTEL", "MEDIAN"], ["", "", "", ""], ["", 2.0, 73.3, 72.5]]
    esp = wsl.essences_sanasilva([["Baum-Nr.", "Baumart"], [2.0, 50.0]], wsl.especes_par_code(CODES))
    p = wsl.lire_sanasilva(lignes, esp)
    assert [(x.nom, x.perte, x.essence) for x in p] == [("Urmeter_002", 72.5, "Hêtre")]


def test_un_arbre_ne_se_partage_jamais():
    photos = [wsl.Photo(f"p{i}", "parcours", "Hêtre", 10, f"arbre{i % 200}") for i in range(1000)]
    app, ctl = wsl.decouper(photos)
    assert not {p.groupe for p in app} & {p.groupe for p in ctl}
    assert len(app) + len(ctl) == 1000 and 0.1 < len(ctl) / 1000 < 0.3
    assert wsl.decouper(photos) == (app, ctl)          # déterministe : la reprise garde le même découpage


def test_image_en_double_reperee():
    rng = np.random.default_rng(1)
    a, b = (rng.integers(0, 255, (32, 32, 3)).astype(np.uint8) for _ in range(2))
    assert wsl.deja_vues([a], [a.copy(), b]) == [True, False]


def test_comparaison_nomme_sanasilva(tmp_path):
    f = tmp_path / "n.csv"
    f.write_text("photo,perte,la,ok\n2,72.5,TRUE,TRUE\nBr9,10,TRUE,TRUE\n", encoding="utf-8")
    c = wsl.comparer([wsl.Photo("Urmeter_002", "sanasilva", "Hêtre", 72.5, "x")], f)
    assert (c["communs"], c["notes_differentes"], c["seulement_ancien"]) == (1, 0, 1)


def test_critere():
    m = {"n": 246, "exacte": 99, "rappel_f": 10, "rappel_def": 65, "n_def": 108}
    assert wsl_mesure.passe(m)
    for k, v in (("exacte", 98), ("rappel_f", 9), ("rappel_def", 64)):
        assert not wsl_mesure.passe({**m, k: v})


def _jeu(n_fiches=4, par_fiche=6):
    rng = np.random.default_rng(0)
    ex = [Exemple(f"{f}_{i}", str(f), "Hêtre", "ETE", "FEUILLU", i % 6, i % 6, "ABCDEF"[i % 6], True)
          for f in range(n_fiches) for i in range(par_fiche)]
    return ex, rng.normal(size=(len(ex), 8))


def test_ridge_sans_fuite_de_fiche():
    """Changer les notes d'une fiche ne change rien à ce qui est prédit pour elle."""
    ex, v = _jeu()
    abaque, tout = charger_abaque(ABAQUE), list(range(len(ex)))
    avant = wsl_mesure.imbriquee_ridge([v], ex, abaque, tout)
    for e in ex:
        if e.fiche == "0":
            e.mb, e.second = 5 - e.mb, 5 - e.second
    apres = wsl_mesure.imbriquee_ridge([v], ex, abaque, tout)
    assert len(avant) == len(ex)
    assert [(avant[i].mb, avant[i].second) for i in range(6)] == [(apres[i].mb, apres[i].second) for i in range(6)]


def test_vote_a_plusieurs_entrees_sans_fuite_de_fiche():
    ex, v = _jeu()
    abaque, tout = charger_abaque(ABAQUE), list(range(len(ex)))
    avant = wsl_mesure.imbriquee_vote([Jeu(ex, v), Jeu(ex, v[:, :4])], abaque, tout)
    for e in ex:
        if e.fiche == "0":
            e.mb, e.second = 5 - e.mb, 5 - e.second
    apres = wsl_mesure.imbriquee_vote([Jeu(ex, v), Jeu(ex, v[:, :4])], abaque, tout)
    assert [(avant[i].mb, avant[i].second) for i in range(6)] == [(apres[i].mb, apres[i].second) for i in range(6)]


def test_intervalles_encadrent():
    ex, v = _jeu()
    preds = wsl_mesure.imbriquee_ridge([v], ex, charger_abaque(ABAQUE), list(range(len(ex))))
    ic = wsl_mesure.intervalles(ex, preds, tirages=200)
    assert all(0 <= bas <= haut <= 1 for bas, haut in ic.values())


def test_ecart_apparie_nul_contre_soi_et_positif_contre_faux():
    ex, v = _jeu()
    preds = wsl_mesure.imbriquee_ridge([v], ex, charger_abaque(ABAQUE), list(range(len(ex))))
    assert wsl_mesure.ecart_apparie(ex, preds, preds, tirages=50) == {"ecart": 0.0, "ic95": [0.0, 0.0]}
    juste = {i: wsl_mesure.Prediction(e.id, 0, 0, e.classe, 0, "", []) for i, e in enumerate(ex)}
    faux = {i: wsl_mesure.Prediction(e.id, 0, 0, "?", 0, "", []) for i, e in enumerate(ex)}
    assert wsl_mesure.ecart_apparie(ex, juste, faux, tirages=50) == {"ecart": 1.0, "ic95": [1.0, 1.0]}


def test_perte_par_classe():
    ex, _ = _jeu(1, 6)
    r = wsl_mesure.perte_par_classe(ex, np.arange(6.0), list(range(6)))
    assert r["F"] == {"n": 1, "quartiles": [5.0, 5.0, 5.0]}
