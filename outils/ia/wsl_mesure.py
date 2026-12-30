"""Mission 408 : contrôle suisse et jugement DSF (mesure de la 026 : fiche laissée de côté, imbriquée, 246 photos).

    ~/dev/donnees-ramulus/venv-408/bin/python outils/ia/wsl_mesure.py [--echantillon]

Variantes : (a) extracteur gelé ; (b) extracteur ajusté sur les photos suisses ; (c) (b) plus la perte prédite.
Deux têtes : le vote de la 026, inchangé ; une régression ridge de MB et du second indice. La classe toujours par
l'abaque. Écrit wsl-408/mesure.json : des comptes et des moyennes, aucune note photo par photo.
"""
from __future__ import annotations

import json
import sys

import numpy as np

import mesure as m026
from sources import ABAQUE, charger_fixture
from tete import CLASSES, REPLIS, Exemple, Jeu, Prediction, Regle, charger_abaque, classe, mesurer, predire_lofo
from wsl import SORTIE

LAMBDAS = (0.01, 0.1, 1.0, 10.0)
POIDS_PERTE = (0.25, 0.5, 1.0)
TIRAGES = 2000
SEUIL_DOUBLON = 0.93      # corrélation d'image ; relevé le 2026-12-30 : doublons >= 0,94, photos distinctes <= 0,92


def doublons_entre_fiches(ids: list[str], images, seuil: float = SEUIL_DOUBLON) -> list[tuple[str, str]]:
    """Paires de photos quasi identiques (gris 56 x 56) rangées dans deux fiches différentes. Images 224 x 224."""
    g = np.stack([np.asarray(i, dtype=np.float64).reshape(56, 4, 56, 4, 3).mean((1, 3, 4)).ravel() for i in images])
    g -= g.mean(1, keepdims=True)
    g /= np.maximum(np.linalg.norm(g, axis=1, keepdims=True), 1e-9)
    fiche = [i.split("_")[0] for i in ids]
    return sorted(tuple(sorted((ids[a], ids[b]))) for a, b in zip(*np.nonzero(np.triu(g @ g.T, 1) >= seuil))
                  if fiche[a] != fiche[b])


def passe(m: dict) -> bool:
    """Critère de la 027 : classe identique >= 40 %, F >= 10 sur 26, rappel D-E-F >= 60 %."""
    return m["exacte"] >= 0.40 * m["n"] and m["rappel_f"] >= 10 and m["rappel_def"] >= 0.60 * m["n_def"]


def intervalles(ex: list[Exemple], preds: dict, tirages: int = TIRAGES, graine: int = 408) -> dict:
    """Intervalles à 95 % par rééchantillonnage des FICHES (les photos d'une fiche se ressemblent)."""
    par_fiche: dict[str, list[int]] = {}
    for i in preds:
        par_fiche.setdefault(ex[i].fiche, []).append(i)
    t = np.array([[len(l),
                   sum(preds[i].classe == ex[i].classe for i in l),
                   sum(ex[i].classe == "F" for i in l),
                   sum(ex[i].classe == "F" and preds[i].classe == "F" for i in l),
                   sum(ex[i].classe in "DEF" for i in l),
                   sum(ex[i].classe in "DEF" and preds[i].classe in "DEF" for i in l)]
                  for l in par_fiche.values()], dtype=float)
    rng = np.random.default_rng(graine)
    s = t[rng.integers(0, len(t), (tirages, len(t)))].sum(1)
    ic = lambda num, den: [round(float(q), 3) for q in np.percentile(s[:, num] / np.maximum(s[:, den], 1), (2.5, 97.5))]
    return {"exacte": ic(1, 0), "rappel_f": ic(3, 2), "rappel_def": ic(5, 4)}


def ecart_apparie(ex: list[Exemple], preds: dict, ref: dict, tirages: int = TIRAGES, graine: int = 408) -> dict:
    """Écart de classes identiques avec la référence, sur les mêmes photos, fiches rééchantillonnées (95 %)."""
    par_fiche: dict[str, list[int]] = {}
    for i in preds:
        par_fiche.setdefault(ex[i].fiche, []).append(i)
    t = np.array([[len(l), sum(int(preds[i].classe == ex[i].classe) - int(ref[i].classe == ex[i].classe) for i in l)]
                  for l in par_fiche.values()], dtype=float)
    rng = np.random.default_rng(graine)
    s = t[rng.integers(0, len(t), (tirages, len(t)))].sum(1)
    return {"ecart": round(float(t[:, 1].sum() / t[:, 0].sum()), 3),
            "ic95": [round(float(q), 3) for q in np.percentile(s[:, 1] / s[:, 0], (2.5, 97.5))]}


def imbriquee_vote(jeux: list[Jeu], abaque, evaluees: list[int]) -> dict:
    """La mesure de la 026 ; avec plusieurs jeux (poids de la perte), le poids se choisit aussi sans la fiche testée."""
    preds: dict[int, Prediction] = {}
    for f in sorted(set(jeux[0].fiche.tolist())):
        dehors = [i for i in evaluees if jeux[0].fiche[i] != f]
        meilleur = None
        for jeu in jeux:
            r = m026.choisir(jeu, abaque, {f}, evaluees)
            s = m026._score(mesurer(jeu.ex, predire_lofo(jeu, None, r, abaque, sur=dehors, fiches_exclues={f},
                                                          replis=REPLIS[r.perimetre])))
            if meilleur is None or s > meilleur[0]:
                meilleur = (s, jeu, r)
        _, jeu, r = meilleur
        sur = [i for i in evaluees if jeu.fiche[i] == f]
        preds.update(predire_lofo(jeu, None, r, abaque, sur=sur, replis=REPLIS[r.perimetre]))
    return preds


def ridge(x: np.ndarray, y: np.ndarray, app: np.ndarray, sur: np.ndarray, lam: float) -> np.ndarray:
    """Régression ridge (forme duale, centrée) apprise sur `app`, prédite sur `sur`."""
    mx, my = x[app].mean(0), y[app].mean(0)
    a = x[app] - mx
    alpha = np.linalg.solve(a @ a.T + lam * np.eye(len(app)), y[app] - my)
    return (x[sur] - mx) @ a.T @ alpha + my


def imbriquee_ridge(xs: list[np.ndarray], ex: list[Exemple], abaque, evaluees: list[int]) -> dict:
    """Ridge sur MB et le second indice. Réglage (entrée, lambda) choisi sans la fiche testée, par fiche laissée de
    côté parmi les autres. N'apprennent que les photos de l'amorce."""
    fiche = np.array([e.fiche for e in ex])
    amorce = np.array([e.dans_amorce for e in ex])
    y = np.array([[e.mb or 0, e.second or 0] for e in ex], dtype=float)
    reglages = [(x, lam) for x in xs for lam in LAMBDAS]

    def predire(x, lam, sur, exclues) -> dict:
        app = np.flatnonzero(amorce & ~np.isin(fiche, list(exclues)))
        assert not set(fiche[app]) & set(fiche[sur]), "fuite : une fiche apprend et se juge"
        notes = np.clip(np.floor(ridge(x, y, app, sur, lam) + 0.5), 0, 5).astype(int)
        return {int(i): Prediction(ex[i].id, int(a), int(b), classe(abaque, int(a), int(b)), 0.0, "ridge", [])
                for i, (a, b) in zip(sur, notes)}

    fiches = sorted(set(fiche.tolist()))
    par_fiche = {f: np.array([i for i in evaluees if fiche[i] == f], dtype=int) for f in fiches}
    cache: dict = {}       # (réglage, {fiche testée, fiche interne}) : symétrique, calculé une fois
    preds: dict[int, Prediction] = {}
    for f in fiches:
        scores = []
        for n, (x, lam) in enumerate(reglages):
            interne: dict = {}
            for g in fiches:
                if g == f or not len(par_fiche[g]):
                    continue
                cle = (n, g, frozenset((f, g)))
                if cle not in cache:
                    cache[cle] = predire(x, lam, par_fiche[g], {f, g})
                interne.update(cache[cle])
            scores.append(m026._score(mesurer(ex, interne)))
        x, lam = reglages[max(range(len(reglages)), key=lambda n: scores[n])]
        if len(par_fiche[f]):
            preds.update(predire(x, lam, par_fiche[f], {f}))
    return preds


def normer(v: np.ndarray) -> np.ndarray:
    v = np.asarray(v, dtype=np.float64)
    return v / np.linalg.norm(v, axis=1, keepdims=True)


def avec_perte(v: np.ndarray, perte: np.ndarray, poids: float) -> np.ndarray:
    """Ajoute la perte prédite (%/100, centrée sur une constante fixe : aucune statistique du DSF)."""
    return np.hstack([normer(v), poids * (np.asarray(perte, dtype=np.float64)[:, None] / 100.0 - 0.3) * 4.0])


def perte_par_classe(ex: list[Exemple], perte: np.ndarray, evaluees: list[int]) -> dict:
    """Quartiles de la perte prédite sur les photos DSF, par classe imprimée (des agrégats, aucune photo)."""
    out = {}
    for c in CLASSES:
        v = [float(perte[i]) for i in evaluees if ex[i].classe == c]
        if v:
            out[c] = {"n": len(v), "quartiles": [round(float(q), 1) for q in np.percentile(v, (25, 50, 75))]}
    return out


def controle_suisse(z) -> dict:
    """Erreur absolue moyenne et corrélation sur des arbres jamais vus, face à la médiane de l'essence sans image."""
    vu = z["vu"].astype(bool)     # image quasi identique à une image d'apprentissage : retirée du contrôle
    z = {k: (z[k][~vu] if k in ("vrai", "pred", "essence", "lot", "groupe") else z[k]) for k in z.files}
    med = {e: float(np.median(z["vrai_app"][z["essence_app"] == e])) for e in set(z["essence_app"].tolist())}
    glob = float(np.median(z["vrai_app"]))
    ref = np.array([med.get(e, glob) for e in z["essence"].tolist()])

    def bloc(masque) -> dict:
        v, p, r = z["vrai"][masque], z["pred"][masque], ref[masque]
        return {"n": int(masque.sum()), "erreur": round(float(np.abs(p - v).mean()), 2),
                "erreur_sans_image": round(float(np.abs(r - v).mean()), 2),
                "correlation": round(float(np.corrcoef(p, v)[0, 1]), 3) if len(v) > 2 and np.std(v) and np.std(p) else None}

    tout = np.ones(len(z["vrai"]), bool)
    rng = np.random.default_rng(408)
    groupes = [np.flatnonzero(z["groupe"] == g) for g in sorted(set(z["groupe"].tolist()))]
    gain = []
    for _ in range(TIRAGES):
        i = np.concatenate([groupes[k] for k in rng.integers(0, len(groupes), len(groupes))])
        gain.append(np.abs(ref[i] - z["vrai"][i]).mean() - np.abs(z["pred"][i] - z["vrai"][i]).mean())
    return {"retirees_car_deja_vues": int(vu.sum()), "global": bloc(tout), "gain_ic95": [round(float(q), 2) for q in np.percentile(gain, (2.5, 97.5))],
            "par_essence": {e: bloc(z["essence"] == e) for e in sorted(set(z["essence"].tolist()))},
            "par_lot": {l: bloc(z["lot"] == l) for l in sorted(set(z["lot"].tolist()))},
            "perte_sup_60": bloc(z["vrai"] > 60)}


def jugement_dsf(gele, ajuste, ecartees: frozenset = frozenset()) -> dict:
    """`ecartees` : photos retirées à la fois de l'apprentissage des têtes et de la mesure."""
    abaque = charger_abaque(ABAQUE)
    fx = charger_fixture()
    _, ex = m026.charger_jeu()        # mêmes exemples que la 026 ; ses vecteurs ne servent pas ici
    incoh = set(fx["incoherences_connues"])
    for e in ex:
        e.dans_amorce = e.dans_amorce and e.id not in ecartees
    evaluees = [i for i, e in enumerate(ex) if e.id not in incoh | ecartees]
    ordre = lambda z: [z["ids"].tolist().index(e.id) for e in ex]
    va, vb = gele["vecteurs"][ordre(gele)], ajuste["vecteurs"][ordre(ajuste)]
    perte = ajuste["perte"][ordre(ajuste)]
    essences = sorted({e.essence for e in ex})
    ess = np.array([[e.essence == s for s in essences] for e in ex], dtype=float) * 0.5
    entrees = {"a_gele": [va], "b_ajuste": [vb], "c_ajuste_perte": [avec_perte(vb, perte, w) for w in POIDS_PERTE]}
    res: dict = {}
    ref = predire_lofo(Jeu(ex, va), None, Regle(1, "mediane", False, "essence"), abaque, sur=evaluees,
                       replis=REPLIS["essence"], sans_image=True)

    def noter(nom, preds):
        m = mesurer(ex, preds)
        res[nom] = {**{k: v for k, v in m.items() if k != "confusion"}, "confusion": m["confusion"],
                    "ic95": intervalles(ex, preds), "passe": passe(m),
                    "contre_sans_image": ecart_apparie(ex, preds, ref)}
        print(f"{nom:<24} exacte {m['exacte']}/{m['n']} ({m['exacte'] / m['n']:.1%}) {res[nom]['ic95']['exacte']}  "
              f"F {m['rappel_f']}/{m['n_f']} {[ex[i].id for i in preds if ex[i].classe == preds[i].classe == 'F']}  D-E-F {m['rappel_def']}/{m['n_def']}  passe={passe(m)}", flush=True)

    noter("sans_image", ref)
    for nom, liste in entrees.items():
        noter(f"{nom}/vote", imbriquee_vote([Jeu(ex, v) for v in liste], abaque, evaluees))
        xs = [np.hstack([v if nom.startswith("c") else normer(v), ess]) for v in liste]
        noter(f"{nom}/ridge", imbriquee_ridge(xs, ex, abaque, evaluees))
    noter("perte_seule/ridge", imbriquee_ridge(
        [np.hstack([avec_perte(vb, perte, 1.0)[:, -1:], ess])], ex, abaque, evaluees))
    res["perte_predite_par_classe"] = perte_par_classe(ex, perte, evaluees)
    return res


def main(echantillon: bool = False, sans_doublons: bool = False) -> None:
    if sans_doublons:       # la mesure DSF sans les copies de la fiche 23, écrite à part
        import wsl_modele
        ecartees = frozenset(b for _, b in doublons_entre_fiches(*wsl_modele.vecteurs_dsf()))
        print("écartées :", sorted(ecartees))
        res = jugement_dsf(np.load(SORTIE / "dsf-gele.npz"), np.load(SORTIE / "dsf-ajuste.npz"), ecartees)
        (SORTIE / "mesure-sans-doublons.json").write_text(json.dumps(res, ensure_ascii=False, indent=1),
                                                          encoding="utf-8")
        return
    d = SORTIE / "echantillon" if echantillon else SORTIE
    s = controle_suisse(np.load(d / "controle.npz"))
    print("contrôle suisse", json.dumps(s, ensure_ascii=False))
    res = {"controle_suisse": s, "dsf": jugement_dsf(np.load(d / "dsf-gele.npz"), np.load(d / "dsf-ajuste.npz"))}
    (d / "mesure.json").write_text(json.dumps(res, ensure_ascii=False, indent=1), encoding="utf-8")


if __name__ == "__main__":
    main("--echantillon" in sys.argv, "--sans-doublons" in sys.argv)
