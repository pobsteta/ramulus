# Outils de l'amorce IA (mission 026, ADR 0007)

Fabrique et mesure l'amorce de l'IA embarquée à partir des photos notées des fiches DEPERIS du DSF. Tout ce qui est
produit va **hors dépôt**, sous `~/dev/donnees-ramulus/` (ou `$RAMULUS_DONNEES`) : PDF, photos, vecteurs, modèle.
Aucune photo n'est envoyée à un service distant. Résultats et limites : `docs/essais/2026-10-30-amorce-ia.md`.

## Installer

```sh
python3 -m venv ~/dev/donnees-ramulus/venv
~/dev/donnees-ramulus/venv/bin/pip install -r outils/ia/requirements.txt
```

## Rejouer

```sh
~/dev/donnees-ramulus/venv/bin/python outils/ia/amorce.py              # les cinq étapes
~/dev/donnees-ramulus/venv/bin/python outils/ia/amorce.py mesurer      # une étape
```

| Étape | Module | Produit (sous `~/dev/donnees-ramulus/`) |
| --- | --- | --- |
| `telecharger` | `sources.py` | `dsf-2025/pdf/NN.pdf` + `SHA256SUMS` ; `modeles/mobilenet_v3_small.tflite` |
| `extraire` | `extraction.py`, `legendes.py` | `dsf-2025/photos/<id>.jpeg` (octets natifs), `manifeste.csv`, `ecarts.csv`, `images-non-rattachees.csv` |
| `vecteurs` | `vecteurs.py` | `dsf-2025/vecteurs.npz` (250 x 1024) |
| `mesurer` | `mesure.py`, `tete.py` | `dsf-2025/mesure.json` (validation croisée par fiche laissée de côté) |
| `exporter` | `exporter.py` | `ia-embarquee/` : extracteur, vecteurs et exemples de l'amorce, `amorce.json` |

`diag.py` affiche la mise en page des pages citées (images, légendes, dessins verts) ; il n'écrit rien.

## Tests

Hors de la commande Gradle (`.claude/test-command`) :

```sh
~/dev/donnees-ramulus/venv/bin/python -m pytest -q -p no:cacheprovider outils/ia/tests
```

Ils couvrent l'abaque (lu dans `docs/referentiels/deperis/abaque.csv`), le vote, le découpage par fiche (aucune photo
d'une fiche ne vote pour une photo de la même fiche), la lecture des légendes et le rattachement (piège de la fiche
126314, p. 3), la rotation, le dédoublonnage, le masquage des tracés incrustés. Ils ne demandent ni PDF ni modèle.

## Pour la mission 027 (reprise le 2026-12-23, mission 348)

Cet outillage est repris tel quel de la branche `mission/026-amorce-ia-dsf` (commit ee87010), **sans rien brancher dans
l'application** : l'essai a été négatif (29,7 % de classes identiques contre 30,1 % sans image, F 0/26). Il sert de
point de départ à la 027 (chercher un meilleur modèle) : elle doit **réutiliser la même mesure**, c'est-à-dire
`mesure.py` (validation croisée imbriquée par fiche laissée de côté, 246 photos) et `tete.py`, et changer seulement
l'extracteur (`vecteurs.py`) ou la tête.

**Relancer la mesure.** Rien de ce qui suit n'est dans le dépôt ; il faut d'abord le reconstituer hors dépôt :

- les 25 PDF des fiches DSF et le poids du modèle MobileNetV3-Small (étape `telecharger`, qui demande le réseau) ;
- les 250 photos extraites et le manifeste (étape `extraire`) ;
- les vecteurs `vecteurs.npz` (étape `vecteurs`).

Avec ces fichiers sous `~/dev/donnees-ramulus/` (ou `$RAMULUS_DONNEES`) :

```sh
~/dev/donnees-ramulus/venv/bin/python outils/ia/amorce.py mesurer   # écrit dsf-2025/mesure.json
```

Les tests (voir ci-dessus) tournent sans ces fichiers : 57 verts le 2026-12-23.

## Mission 408 : apprendre à voir sur les photos suisses (suite de la 027)

Données sous `~/dev/donnees-ramulus/wsl-2019/` (lecture seule), produits sous `~/dev/donnees-ramulus/wsl-408/`.
Images : WSL (Institut fédéral de recherches sur la forêt, la neige et le paysage), licence CC BY, usage commercial
compris. **À citer partout où le modèle ou un résultat paraît** : Kälin et al. (2019), *Remote Sensing of
Environment*, doi 10.1016/j.rse.2018.12.021. La note suisse (perte de feuillage en %) n'est pas DEPERIS.

```sh
python3 -m venv ~/dev/donnees-ramulus/venv-408
~/dev/donnees-ramulus/venv-408/bin/pip install -r outils/ia/requirements-408.txt
outils/ia/lancer_408.sh      # apprentissage (reprend à la dernière époque finie) puis mesure
```

| Module | Rôle |
| --- | --- |
| `wsl.py` | lecture des trois lots, photos contradictoires écartées, découpage par arbre (cassette pour Kronenbilder, qui n'a pas de numéro d'arbre), comparaison avec `notes_wsl.csv` |
| `wsl_modele.py` | MobileNetV3-Large (poids Keras Applications, Apache-2.0) ajusté sur 80 % des groupes, export `houppier.tflite` |
| `wsl_mesure.py` | contrôle suisse, puis mesure DSF de la 026 (fiche laissée de côté, imbriquée, 246 photos) |

Calcul long : `systemd-run --user --unit=calcul-408 … flock ~/.cache/nemetonplateforme/calcul.lock nice -n 15
taskset -c 0-3 outils/ia/lancer_408.sh`. Après une coupure, la même commande reprend. La carte graphique (Quadro
K5100M) est trop ancienne pour TensorFlow 2.22 : tout tourne sur le processeur.
