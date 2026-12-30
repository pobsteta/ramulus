# Essai du 30 décembre 2026 : apprendre sur les photos du WSL, juger sur les photos du DSF

Mission 408, suite de la [fiche 027](../../pilotage/missions/027-meilleur-modele-ia.md). Outils et commandes :
`outils/ia/README.md`. Chiffres : `~/dev/donnees-ramulus/wsl-408/mesure.json`, hors dépôt, sauf mention contraire.
Aucune photo, aucun poids, aucune note photo par photo dans le dépôt ; aucune photo envoyée à un service distant.

## La réponse

Sur des arbres suisses qu'il n'a jamais vus, le modèle estime la perte de feuillage bien mieux qu'une réponse qui ne
regarde pas la photo : il se trompe en moyenne de 10 points au lieu de 18. Sur les photos du DSF, il ne donne la bonne
classe DEPERIS que dans 39 % des cas au mieux, sous les 40 % demandés, et ne reconnaît qu'un arbre F sur 26. **Aucune
variante ne passe le critère : on ne met rien dans l'application.**

## 1. Ce qui a été fait

- **Données suisses** : trois lots, 4 143 photos notées en perte de feuillage (%). 236 photos à notes contradictoires
  (plusieurs arbres sur l'image) sont écartées. Comparé au fichier du script rapide de l'orchestrateur : aucune note
  différente sur les photos communes. 293 photos dépassent 60 % de perte, 13 sont à 100 % (sortie de `wsl.py`).
- **La note suisse n'est pas DEPERIS** : pas de mortalité de branches séparée. Aucune classe n'en est tirée.
- **Modèle** : MobileNetV3-Large (poids Keras Applications, Apache-2.0, appris sur ImageNet), ajusté sur 3 161 photos,
  contrôlé sur 982 (journal du calcul). Époques fixées d'avance, aucun réglage sur le contrôle ni sur le DSF.
- **Embarquable** : export LiteRT de 11,9 Mo, sortie identique à celle de Keras sur la photo vérifiée (journal du
  calcul). Il n'a pas été essayé sur un téléphone.

## 2. Contrôle suisse

Erreur moyenne en points de perte, sur des groupes jamais vus à l'apprentissage. 36 photos presque identiques à une
photo d'apprentissage sont retirées : il en reste 946. « Sans image » : la médiane de l'essence dans les photos
d'apprentissage.

**Ensemble : 10,2 points contre 18,3 sans image, corrélation 0,80.** Gain de 8,1 points, intervalle à 95 % de 5,7 à
10,8 (groupes rééchantillonnés) : il dépasse nettement l'incertitude.

| Essence | Photos | Erreur du modèle | Erreur sans image | Corrélation |
| --- | --- | --- | --- | --- |
| Épicéa | 283 | 9,3 | 20,1 | 0,86 |
| Hêtre | 127 | 7,3 | 12,0 | 0,83 |
| Pin | 118 | 14,8 | 29,9 | 0,81 |
| Autres | 91 | 10,5 | 22,1 | 0,83 |
| Sapin | 73 | 10,5 | 14,6 | 0,70 |
| **Mélèze** | 63 | **14,4** | **11,2** | 0,74 |
| Chêne | 44 | 6,9 | 15,4 | 0,89 |
| Châtaignier | 34 | 14,4 | 22,7 | 0,69 |
| **Frêne** | 32 | **10,5** | **7,8** | 0,25 |
| Érable | 23 | 7,2 | 9,6 | 0,67 |
| Aulne | 20 | 11,1 | 19,0 | 0,92 |
| Tilleul | 20 | 5,1 | 16,0 | 0,59 |
| Bouleau | 18 | 7,7 | 11,7 | 0,86 |

- **Frêne et mélèze : l'image fait moins bien que la médiane.** Le frêne est à peine classé (corrélation 0,25). Le
  mélèze est classé à peu près dans le bon ordre (0,74) mais avec une erreur plus forte ; un décalage d'ensemble est
  une explication possible, non vérifiée.
- **Arbres au-dessus de 60 % de perte** (105 photos) : erreur de 20,5 points, contre 55,0 sans image, mais corrélation
  de 0,15. Le modèle voit qu'ils sont atteints, il les départage à peine.
- Par lot : Kronenbilder 11,5 (sans image 23,3), Parcours 9,7 (15,0), Sanasilva 6,8 (11,7).

## 3. Jugement DSF

Mesure de la 026 : fiche laissée de côté, réglage choisi sans la fiche testée, 246 photos, classe par l'abaque.
(a) extracteur gelé ; (b) extracteur ajusté sur les photos suisses ; (c) ajusté, plus la perte prédite. Deux têtes :
le vote par voisins de la 026, et une régression ridge de MB et de MR ou MA. Intervalles à 95 %, fiches
rééchantillonnées.

**Seuils : classe identique ≥ 40 % (99 photos), au moins 10 arbres F sur 26, rappel D-E-F ≥ 60 % (65 sur 108).**

| Variante | Classe identique (seuil 40 %) | Arbres F (seuil 10/26) | Rappel D-E-F (seuil 60 %) | À une classe près | Écart avec sans image (points) |
| --- | --- | --- | --- | --- | --- |
| Sans image | 30,1 % [25,1 ; 34,5] | 0 [0 ; 0 %] | 23 % [6 ; 43] | 70 % | — |
| (a) gelé, vote | 29,7 % [24,7 ; 34,6] | 0 [0 ; 0 %] | 44 % [31 ; 58] | 70 % | −0,4 [−3,4 ; +3,0] |
| (a) gelé, ridge | 34,1 % [28,7 ; 39,1] | 1 [0 ; 12 %] | **60 %** [49 ; 73] | 74 % | +4,1 [−0,4 ; +8,1] |
| (b) ajusté, vote | 31,7 % [25,8 ; 37,3] | 1 [0 ; 13 %] | 49 % [42 ; 57] | 80 % | +1,6 [−2,9 ; +6,2] |
| (b) ajusté, ridge | 37,8 % [32,8 ; 42,8] | 1 [0 ; 13 %] | **68 %** [58 ; 78] | 83 % | +7,7 [+3,0 ; +13,1] |
| (c) + perte, vote | 32,5 % [26,0 ; 39,0] | 1 [0 ; 12 %] | 58 % [48 ; 69] | 81 % | +2,4 [−3,3 ; +8,1] |
| (c) + perte, ridge | **39,0 %** [34,1 ; 43,6] | 1 [0 ; 13 %] | **70 %** [59 ; 82] | 83 % | +8,9 [+4,5 ; +13,6] |
| Perte prédite seule, ridge | 28,0 % [22,3 ; 33,5] | 0 [0 ; 0 %] | 31 % [20 ; 43] | 72 % | −2,0 [−5,4 ; +1,2] |

En gras : seuil D-E-F atteint, et meilleure classe identique.

- **Aucune variante ne passe.** La meilleure, (c) ridge, est à 3 photos du seuil de classe identique et à 9 arbres F du
  seuil des F.
- **La prendre après coup est optimiste** : sept variantes avec image ont été mesurées, et la meilleure est choisie sur
  les photos qui la jugent. Son 39 % est plutôt un plafond qu'une attente.
- **L'écart avec « sans image »** dépasse l'incertitude pour (b) ridge et (c) ridge (l'intervalle de la différence,
  photo par photo, reste au-dessus de zéro), pas pour les autres. Cet intervalle ne tient pas compte du choix parmi les
  variantes.
- L'apport propre de l'ajustement suisse, (b) contre (a), n'a pas d'intervalle mesuré : on ne l'affirme pas.
- L'intervalle de la classe identique de (c) ridge contient 40 % : la mesure ne permet pas de dire que le modèle est
  sous ce seuil avec certitude. Le critère se lit sur la valeur mesurée, et le seuil des F est loin dans tous les cas.
- Rappel : l'essai à l'aveugle du 2026-10-28, avec un grand modèle distant, faisait 54 % et 11 F sur 26, sur 237
  photos.

## 4. Pourquoi les arbres F échappent

**Mesuré** (matrices de confusion) : la plupart des arbres F sont vus dégradés, mais pas assez. (c) ridge en place 22 sur 26
en D, E ou F, dont un seul en F.

| Les 26 F sont proposés en | A | B | C | D | E | F |
| --- | --- | --- | --- | --- | --- | --- |
| Sans image | 0 | 0 | 20 | 6 | 0 | 0 |
| (a) gelé, vote | 0 | 0 | 7 | 19 | 0 | 0 |
| (b) ajusté, ridge | 0 | 1 | 5 | 12 | 7 | 1 |
| (c) + perte, ridge | 0 | 0 | 4 | 15 | 6 | 1 |

- (c) ridge ne propose F que **2 fois sur 246** (une juste). Les E glissent de même : sur 18, 13 sont proposés en D.
- La perte prédite monte bien avec la classe du DSF (médiane : A 17 %, B 22 %, C 34 %, D 46 %, E 60 %, F 74 %), mais
  les classes se chevauchent fortement : la moitié centrale des E va de 49 à 75 %, celle des F de 55 à 98 %. Seule,
  elle ne fait pas mieux que « sans image ».

**Supposé**, non démontré par cette mesure :

- *Têtes qui tirent vers le milieu* : la régression et le vote par voisins évitent les notes extrêmes, or F demande
  des notes hautes.
- *Peu d'arbres très atteints en Suisse* : 7 % des photos au-dessus de 60 %, 13 morts. Le contrôle suisse montre que le
  modèle les départage mal ; on n'a pas mesuré que plus d'exemples y remédieraient.
- *Perte de feuillage sans mortalité de branches* : DEPERIS note la mortalité (MB), que le modèle n'a jamais apprise
  sur les photos suisses.
- *Essences* : toutes celles du DSF ne sont peut-être pas représentées dans les données suisses.
- *Cadrage* : photo entière réduite à 224 × 224, sans recadrage sur le houppier ; les fines branches mortes peuvent
  disparaître.

## 5. Limites

- **Kronenbilder est découpé par cassette, pas par arbre** : le lot n'a pas de numéro d'arbre. La cassette entière va
  d'un seul côté, ce qui évite la fuite si un arbre ne figure pas dans deux cassettes ; ce point n'est pas vérifiable.
- **Contrôle suisse** : mêmes sources de photos que l'apprentissage. Il ne dit rien des photos prises au téléphone.
- **246 photos, 25 fiches** : des photos choisies pour illustrer, pas un échantillon de terrain ; 26 F seulement.
- **Modèle jugé** : celui appris sur 80 % des données suisses, pas sur la totalité.
- **Droits des photos du DSF** : « propriété du ministère », reproduction réservée ; usage sans accord du DSF, risque
  assumé par Pascal pour l'amorce (ADR 0007, ajout du 2026-10-30). Un modèle réglé sur ces photos et distribué serait
  à réexaminer.
- L'échantillon de terrain de la fiche (dix photos F avec la proposition) n'est pas préparé : rien n'est proposé à
  l'intégration.

## 6. Et après

Deux pistes, non lancées, sans promesse de résultat.

1. **Des photos de terrain notées MB et MR/MA, avec assez d'arbres E et F**, prises au téléphone. Il faudrait des
   tournées, du temps d'opérateur et l'accord de qui détient les photos. Elles serviraient aussi de jeu de jugement
   neuf.
2. **Regarder le houppier de plus près** (recadrage ou tuiles, image plus grande). Il faudrait un nouveau calcul, sans
   nouvelles données. Les 246 photos ayant déjà servi à comparer des variantes, un succès devrait être confirmé sur des
   photos neuves.

## 7. Source et licence des données suisses

Images : WSL (Institut fédéral de recherches sur la forêt, la neige et le paysage). Licence **CC BY**, usage commercial
compris. À citer partout où le modèle ou ce rapport paraît : Kälin et al. (2019), *Remote Sensing of Environment*,
doi 10.1016/j.rse.2018.12.021.
