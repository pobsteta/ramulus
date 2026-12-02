# ADR 0004 — Position approchée : le centre au GNSS du téléphone et au piquet, les arbres par leur rang et un numéro peint

- **Date :** 2026-10-28
- **Statut :** acceptée par Pascal (2026-10-28, porte n° 1), après critique du `contradicteur`
- **Proposée par :** Claude (orchestrateur)
- **Tranchée par :** Pascal

## La décision en une phrase

Ramulus relève le centre de chaque placette au GNSS du téléphone, moyenné, et le centre est matérialisé par un
piquet ; chaque arbre noté, sans position propre, est pris dans l'ordre d'un tour d'horizon depuis le nord (sens
horaire) parmi les arbres de la règle, et porte un numéro peint saisi dans la tournée, pour retrouver les mêmes
arbres l'année suivante et à la contre-notation.

## Contexte

- Brief validé : placettes tirées par Nemeton, règle de choix des arbres en paramètre de campagne ; Nemeton fait
  foi et calcule le bilan par placette et par unité de gestion.
- Options présentées à Pascal le 2026-10-28 : GNSS du téléphone et distance-azimut par arbre ; RTK obligatoire comme
  Groma ; position approchée (retenue).
- Le bilan DEPERIS d'un peuplement ne demande que les classes des arbres d'une placette rattachée à son unité de
  gestion (note DGAL 2018-433 : placettes de 20 arbres) : la position de chaque arbre n'y entre pas.

## Arbitrages après la critique (Pascal, 2026-10-28)

- **État et suivi** : position approchée gardée, avec un **repère léger** : piquet au centre, **numéro à la
  peinture** sur chaque arbre noté (colonne `repere` de `notations`). Le suivi des mêmes arbres et la contre-notation
  sur les mêmes arbres tiennent.
- **Ordre** : `regle_choix` porte un ordre fixe, **tour d'horizon depuis le nord dans le sens horaire**, parmi les
  arbres de Kraft 1 à 3 par défaut ; le rang est la position dans ce tour.
- **Seuil de 30 m** : simple signal d'erreur grossière ; il ne détecte pas un changement de lot d'arbres (erreur
  GNSS sous couvert : 6,1 m en moyenne, 13,4 m au CEP95, Purfürst 2022, repris de Surculus ADR 0003) ; c'est le
  piquet et le numéro peint qui le font.

## Conséquences sur le contrat (ADR 0003)

- `centres` (POINT) : position moyennée, précision horizontale, nombre de mesures, source (`telephone`, ou `rtk` si
  un récepteur est branché), `date_releve`.
- `notations` et `contre_notations` deviennent des **tables d'attributs sans géométrie** (GeoPackage, table
  `attributes`, variante par défaut de GDAL), rattachées par `plot_id`, `rang` et `repere` (numéro peint) ; une
  fixture vérifie qu'elles se relisent en R et dans QField ; plus de distance, d'azimut, ni de convergence des méridiens.
- Un test vérifie qu'un centre relevé en France tombe en France, et qu'un centre à plus de N mètres du point prévu
  est signalé (N à fixer par Pascal ; proposition : 30 m, de l'ordre de la précision d'un téléphone sous couvert
  forestier, à vérifier par l'`acquereur`).

## Le crible FRANCE

| Lettre | Réponse | Ce que ça coûte | Prêts à payer ? |
|---|---|---|---|
| **F** | Pas de récepteur, pas de boussole, pas de télémètre | — | oui |
| **R** | L'opérateur relève le centre ; Nemeton rattache la placette à l'unité de gestion | — | oui |
| **A** | Centre trop loin du point prévu : signalé ; arbres impossibles à retrouver un à un | voir valeurs sacrifiées | à confirmer par Pascal |
| **N** | Distance-azimut, RTK : présentés, non retenus | — | — |
| **C** | Le plus économe en temps et en matériel | — | oui |
| **É** | Les placettes restent compatibles avec un plan Nemeton ; un relevé plus précis pourra s'ajouter (colonne de source) | — | — |

## Valeurs sacrifiées

- **La position de chaque arbre** : on retrouve l'arbre par son numéro peint, pas par ses coordonnées ; un numéro
  effacé se refait par le tour d'horizon depuis le piquet.
- **Le temps** de peindre un numéro et de planter un piquet à la première visite.
- **La mesure de la mortalité sans repère** : un arbre mort reste repérable par son numéro ; un arbre abattu et
  remplacé par la règle sort de la série (état « non noté » non retenu, spec § 4).
- **Le rapprochement avec Groma** (inventaire arbre par arbre) : impossible sans position.

## Ajout du 2026-10-28 (Pascal, après la mission 001)

- **Correction de citation (G2).** Les chiffres « 6,1 m en moyenne, 13,4 m au CEP95 » cités plus haut sont la ligne
  « All » du tableau 4 de Purfürst 2022. Cette ligne inclut le récepteur géodésique de référence Geo 7X. Pour les
  téléphones seuls, la moyenne est de 6,50 m et le CEP95 va de 13,38 m (multifréquence) à 13,64 m (monofréquence).
  Le pire téléphone, le Xcover 4, a un CEP95 de 41,99 m. Source : `docs/referentiels/gnss-telephone.yaml`. La phrase
  d'origine est gardée, et cet ajout la corrige. Surculus, qui porte la même citation (ADR 0003), est prévenu par un
  brief.
- **Seuil de 30 m (G1).** Il est gardé comme **signal sans blocage**. Il reste **provisoire** jusqu'à la mesure de
  Pascal : 5 relevés du même piquet sous couvert, avec le téléphone de l'opérateur.
- **Règle de choix (K1).** Kraft 1 à 3 par défaut, d'après ICP partie IV, § 4.1 p. 6. Le DSF dit « dominant ou
  codominant » ; cet écart est écrit dans `docs/referentiels/kraft.yaml`.

## Ajout du 2026-10-29 (Pascal, mission 018) — on ne peint pas les arbres

Rien de ce qui précède n'est effacé ; ceci le corrige.

- **Décision de Pascal :** « Non on ne peint pas de numéro, les arbres sont incrémentés automatiquement depuis le nord
  dans le sens horaire d'une montre, de façon automatique. » Le « numéro à la peinture » de l'arbitrage du 2026-10-28
  tombe : le **rang**, attribué par l'application, suffit à rattacher un arbre.
- **Le rang** : le premier arbre noté d'une placette porte le rang 1, puis chaque arbre enregistré fait passer au
  suivant, jusqu'à `nb_arbres`. L'opérateur ne le choisit pas. Il peut rouvrir un arbre déjà noté pour le corriger :
  l'arbre garde son rang. Provisoire : une correction écrit une nouvelle ligne du même rang, signalée `doublon_arbre` au
  rendu ; le remplacement de la ligne est l'objet de la mission 015, et la règle de la ligne qui fait foi sera décidée
  par Pascal.
- **`repere` reste dans `deperis-v1`, facultatif (NULL permis).** Il désigne un repère physique qui existe déjà sur
  l'arbre (plaque, ancienne marque), jamais demandé à l'opérateur : si la tournée de départ en porte un pour cet arbre,
  Ramulus le recopie dans la notation ; sinon il écrit NULL. La suppression de la colonne avant le gel du format est une
  question posée à Pascal.
- **`doublon_arbre`** : même `plot_id` et même `rang` ; ou même `plot_id` et même `repere` si les deux `repere` sont non
  NULL. Deux NULL ne sont pas le même arbre.
- **Ce que ça coûte :** le suivi d'un arbre d'une année à l'autre repose sur le rang et la reproductibilité du tour
  d'horizon (même nord, même sens, même règle de choix), non plus sur une marque sur l'arbre. Si un arbre disparaît ou
  si la règle de choix change, les rangs se décalent. C'est le prix de ne rien peindre ; Pascal l'assume.

## Ajout du 2026-10-30 (Pascal, mission 015) — corriger, c'est remplacer

Rien de ce qui précède n'est effacé ; ceci remplace le « Provisoire » de la rubrique du 2026-10-29.

- **Décision de Pascal (2026-10-30, « je valide tes réponses », sur la recommandation de l'orchestrateur) :** une
  correction **remplace** la ligne ; elle n'ajoute pas une seconde ligne « dont la plus récente ferait foi ».
- **Note d'arbre.** Enregistrer de nouveau un arbre rouvert écrit une note de **nouvel `uuid`**, même `plot_id`, même
  `rang`, et retire l'ancienne de la copie de travail, dans une seule transaction. Le journal ajoute une ligne `notation`
  (ou `contre_notation`) dont `remplace_uuid` est la ligne du journal de l'ancienne note ; rien n'y est effacé.
- **Photos.** Chaque vue de l'ancienne note passe à la nouvelle **sous le même numéro** (`photos/<nouvel uuid>_<n>.jpg`,
  même SHA-256), sauf si l'opérateur la reprend : la photo reprise prend ce numéro, l'ancienne sort du paquet (gardée
  sur l'appareil). Chaque vue de la nouvelle note a sa ligne `photo` au journal, rattachée à la nouvelle note, avec
  `remplace_uuid` = la ligne de la vue de même numéro : un `.ramsync` restauré garde le lien photo ↔ note.
- **Centre.** Relever de nouveau remplace l'ancien de la même façon : au plus un centre par placette.
- **Placette close.** Une placette « notee » se corrige (arbre ou centre) de la même façon, et reste close
  (arbitrage de l'orchestrateur, par délégation de Pascal, 2026-10-30).
- **`doublon_arbre`** reste un contrôle du rendu ; il signale un vrai doublon (deux lignes du même rang dans un paquet,
  par exemple après l'union de deux opérateurs), jamais une correction.
- **Ce que ça coûte :** la copie de travail ne garde pas l'historique des notes ; il est dans le journal seul (et dans
  son `.ramsync`). Une correction concurrente reste un conflit, signalé, jamais résolu (ADR 0005, l. 33).

## Sources

- Note DGAL/SDQSPV/2018-433 du DSF, « Quantifier l'état de santé de la forêt, méthode simplifiée » :
  <https://agriculture.gouv.fr/telecharger/90879>.
- Arbitrages de Pascal, journal du 2026-10-28.
- Manuel ICP Forests, partie IV, § 5.2.12 et 6.1.2.1.
- Purfürst 2022, PMC8838512, tableau 4 (cité par Surculus, ADR 0003).

## Question de contrôle

Cette décision tient-elle nos six valeurs, et que sommes-nous prêts à payer pour cela ?

## Ajout du 2026-12-01 (mission 135 ; décision de Pascal du 2026-11-25) — le seuil de 30 m est retenu

Rien de ce qui précède n'est effacé ; ceci remplace le « provisoire » de la rubrique « Ajout du 2026-10-28 »
(puce « Seuil de 30 m (G1) »).

- **Décision de Pascal (2026-11-25)** : le seuil « centre éloigné » de **30 m est retenu** ; il n'est plus provisoire.
  Elle nous revient par le brief de nemeton `specs/brief-ramulus-deperis-v1-retour.md` (§ 3, point 2).
- Le motif reste `centre_eloigne`, et le contrôle reste un **signal sans blocage** (verdict `signale`). Le texte du
  message **de nemeton** dit « seuil 30 m » ; celui du contrôleur de Ramulus dit encore « seuil provisoire »
  (`core/src/main/kotlin/io/github/pobsteta/ramulus/core/echange/Controle.kt`, l. 141, et la constante l. 26).
- Déduction de l'archiviste, à confirmer par Pascal : la mesure prévue (5 relevés du même piquet sous couvert, avec le
  téléphone de l'opérateur) ne serait plus une condition de ce seuil. Le brief de nemeton ne le dit pas.
- Le cas commun `fixtures/echange/S2-centre-eloigne/` porte encore « ADR 0004 (30 m, provisoire) » dans sa `source` :
  il n'est pas corrigé ici (copie partagée avec nemeton, vérifiée par empreinte ; une nouvelle version se recopie sur
  brief).

### Reste à faire (mission de suivi)

Relevé du 2026-12-01, lignes vérifiées une à une ; rien n'est corrigé par la mission 135.

- Seuil de 30 m encore dit « provisoire » :
  - `fixtures/echange/S2-centre-eloigne/attendu.json`, l. 4 (`source`) ;
  - `fixtures/echange/generer.py`, l. 583 (même texte, générateur de S2) ;
  - `fixtures/echange/deperis_v1.py`, l. 568 (« seuil provisoire … m » dans le message) ;
  - `core/src/main/kotlin/io/github/pobsteta/ramulus/core/echange/Controle.kt`, l. 26 (constante « PROVISOIRE ») et
    l. 141 (message) ;
  - `core/src/main/kotlin/io/github/pobsteta/ramulus/core/gnss/CentreGnss.kt`, l. 41 (« Valeur provisoire (ADR 0004,
    décision G1) ») ;
  - `app/src/main/kotlin/io/github/pobsteta/ramulus/gnss/ReleverLeCentre.kt`, l. 38 (« 30 m par défaut, provisoire ») ;
  - `app/src/main/kotlin/io/github/pobsteta/ramulus/accueil/Reglages.kt`, l. 41 (« Valeurs provisoires » de 007).
- Délai de contre-notation (Pascal, 2026-11-25 : aucun, champ vide) :
  - `docs/formats/deperis-v1.md`, l. 92 : « Valeur provisoire : non fixée par Pascal » ;
  - `fixtures/echange/README.md`, l. 46 : 15 jours « valeur provisoire » dans les exemples.
- Les fichiers de `fixtures/echange/` et le schéma sont des copies partagées avec nemeton (empreintes) : leur correction
  passe par un brief et une nouvelle version du format. Le code Kotlin demande une mission avec tests.

### Note du 2026-12-01 (mission 137) : le « Reste à faire » est fait

Sur les décisions de Pascal du 2026-11-25, confirmées le 2026-12-01 (seuil de 30 m retenu ; aucun délai de contre-notation ;
mesure des 5 relevés levée), la mission 137 a repris le relevé ci-dessus, ligne à ligne. Rien n'est effacé : le relevé reste
écrit plus haut.

- Fait : le mot « provisoire » du seuil de 30 m ôté de `Controle.kt` (l. 26 et message, qui dit désormais « seuil 30 m »),
  `CentreGnss.kt`, `ReleverLeCentre.kt`, `Reglages.kt`, `deperis_v1.py`, `generer.py` et `S2-centre-eloigne/attendu.json`
  (« 30 m, retenu »). La valeur de 30 m et le motif `centre_eloigne` n'ont pas changé.
- Fait : `delai_contre_notation_jours` vide dans les exemples (`generer.py`), `docs/formats/deperis-v1.md` (l. 92) et
  `fixtures/echange/README.md` ; les cas communs sont régénérés par le générateur du dépôt.
- Les copies partagées avec nemeton sont recopiées sur le brief `pilotage/briefs/vers-nemeton/2026-12-01-recopie-cas-deperis.md`.
- Pas fait, laissé à Pascal : d'autres lignes disent encore « provisoire » ou « non tranché » pour le seuil ou le délai
  (voir le rendu de la mission 137) ; elles n'étaient pas dans le relevé.

### Note du 2026-12-02 (mission 137, reprise 1) : les restes sont alignés

Pascal a décidé de **tout aligner** (2026-12-02). Rien n'est effacé : la note du 2026-12-01 ci-dessus reste écrite.

- Fait : « provisoire » et « non tranché » ôtés partout où ils portaient sur le seuil de 30 m, le délai de contre-notation ou
  la mesure des 5 relevés : `docs/formats/deperis-v1.md` (l. 15, 131, 299, 327), `docs/formats/deperis-v1.schema.json`
  (deux `description`, aucune structure), `docs/referentiels/gnss-telephone.yaml` et `regles-missions.csv` (source : décisions
  de Pascal des 2026-11-25 et 2026-12-01), et l'écran Paramètres (`EcranParametres.kt`).
- Constantes renommées, usages et tests compris : `SEUIL_PROVISOIRE_M` devient `SEUIL_CENTRE_ELOIGNE_M`,
  `NB_MESURES_PROVISOIRE` devient `NB_MESURES_PAR_DEFAUT`.
- **Reste provisoire** (non décidé par Pascal, donc gardé dit tel) : le nombre de mesures moyennées (10), les seuils des
  photos (mission 008) et PV1 (2 à 4 photos). L'écran Paramètres le dit.

### Note du 2026-12-02 (mission 137, reprise 2) : `version_schema` reste à 1

Les notes précédentes parlent d'une « nouvelle version du format » pour les copies partagées avec nemeton. Décision de
Pascal (2026-12-02) : on **garde `version_schema = 1`**. Les champs ajoutés sont facultatifs et les anciens lecteurs restent
valides ; le format n'est donc pas versionné à nouveau. Seules les copies partagées sont recopiées (brief vers nemeton).
Rien n'est effacé : les notes ci-dessus restent écrites. `docs/formats/deperis-v1.md` (l. 69, 87) et le schéma disent déjà
« 1 pour ce format » : rien de contraire.
