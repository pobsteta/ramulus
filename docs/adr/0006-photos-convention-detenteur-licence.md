# ADR 0006 — Photos : convention de prise de vue, détenteur, licence, sortie de l'appareil

- **Date :** 2026-10-28
- **Statut :** acceptée par Pascal (2026-10-28, porte n° 1), après critique du `contradicteur`
- **Proposée par :** Claude (orchestrateur), après critique du `contradicteur`
- **Tranchée par :** Pascal

## La décision en une phrase

Avant la tranche 1, Ramulus fixe une convention de prise de vue dont chaque règle dit sa source ; les photos ne
sortent de l'appareil que dans le paquet rendu à Nemeton et par la sauvegarde, sans EXIF dans le jeu publié, et
leurs droits (cession, producteur, licence, entraînement) sont tranchés par Pascal avant la collecte.

## Contexte

- Brief validé : la note d'abord, photo sur échantillon (1 par arbre, 2 à 4 sur les placettes « collecte »).
- Pascal, 2026-10-28 : convention de prise de vue et ADR photos **avant** la tranche 1.
- `CLAUDE.md` : aucune photo n'est envoyée à un service distant sans décision de Pascal en ADR.
- L'entraînement (ADR 0002) oblige les photos à quitter l'appareil.

## Convention de prise de vue (proposition ; chaque règle dit si elle est sourcée)

| Règle | Source |
|---|---|
| Une photo par arbre, cadrée sur le houppier entier | Kälin et al. (une photo par arbre) — sourcée |
| Observer depuis environ une hauteur d'arbre, en plein jour | ICP Forests, partie IV, § 6.1.4 (pour l'observation, pas pour la photo) — sourcée par analogie |
| Éviter le contre-jour : il fait surestimer la défoliation des résineux | Kälin et al. — sourcée |
| Photos 2 à 4 à 90° les unes des autres (placettes « collecte ») | non sourcée |
| Même direction d'une année à l'autre | non sourcée |
| Toute saison ; la saison est gardée avec la photo et le test est découpé par saison | Pascal, 2026-10-28 (ADR 0002) |
| Horodatage, position et azimut de visée gardés dans le GeoPackage ; **EXIF retiré** des photos versées au jeu | règle de confidentialité (ci-dessous) |
| Contrôles à la prise (flou, contre-jour, houppier coupé), signalés sans bloquer | Pascal, 2026-10-28 |

Les « photo guides » d'ICP Forests sont des photos de référence pour former les notateurs (§ 4.1, 6.1.3), pas un
protocole de prise de vue : l'`acquereur` lira le formulaire PHOT d'ICP avant la tranche 1.

## Droits et confidentialité

- **Auteur** : le droit d'auteur, s'il existe sur une photo technique, naît chez l'opérateur qui photographie ; le
  contrat de travail ne le transfère pas sans cession écrite (CPI L111-1). Le cas des agents publics (ONF) n'est pas
  vérifié.
- **Producteur du jeu** : celui qui investit dans la constitution du jeu peut détenir un droit de producteur de base
  de données (CPI L341-1, non vérifié).
- **Licence** : Etalab 2.0 (compatible CC BY) suppose que le donneur garantisse l'absence de droits de tiers et
  signale les données personnelles.
- **Opérateur** : position et heure attachées à une photo sont des données de localisation d'un salarié (RGPD,
  art. 4.1) ; on reprend la règle de Surculus (ADR 0005) : finalité écrite (traçabilité de la note, non le contrôle
  de l'agent), fichiers sans nom d'agent, employeurs informés.
- **Biens et personnes visibles** : visages et plaques floutés ou photos écartées avant toute diffusion ; un
  propriétaire peut s'opposer à un usage de l'image de son bien qui lui cause un trouble anormal (Cass. ass. plén.,
  7 mai 2004) : le jeu publié ne dit jamais quelle forêt est « dégradée » sans l'accord de Nemeton.
- **Stockage sur l'appareil** : photos sous `Documents/Ramulus/` (MediaStore), avec un `.nomedia`, pour qu'aucune
  galerie ne les indexe ni ne les envoie dans un nuage ; vérifié par un test sur appareil.

## Tranché par Pascal (2026-10-28)

1. **Cession** : les opérateurs cèdent par écrit leurs droits sur les photos **au projet Nemeton**.
2. **Producteur du jeu** : **le projet Nemeton**.
3. **Licence du jeu** : **ouverte, Etalab 2.0** ; EXIF retiré, visages et plaques floutés, aucune forêt désignée
   « dégradée » sans l'accord de Nemeton.

## Reste à trancher par Pascal (avant la tranche 2)

4. **Entraînement** : où les photos sont rassemblées, et qui entraîne.

## Le crible FRANCE

| Lettre | Réponse | Ce que ça coûte | Prêts à payer ? |
|---|---|---|---|
| **F** | Une convention simple, signalée sans bloquer | un peu de temps par arbre | à mesurer (spec, critère 7) |
| **R** | Le projet Nemeton détient le jeu et en répond | une cession à faire signer à chaque opérateur | oui (Pascal) |
| **A** | Visages, véhicules, propriétés privées dans le champ : à flouter ou à écarter avant toute diffusion | traitement avant partage | à trancher |
| **N** | Drone, photos hémisphériques : non examinés en v1 | — | dit |
| **C** | Stockage des photos (quelques Mo par arbre) | volume à prévoir chez Nemeton | à chiffrer |
| **É** | Jeu ouvert sous Etalab 2.0, réutilisable par la recherche | nettoyage avant publication | oui (Pascal) |

## Valeurs sacrifiées

- **« Les photos ne quittent pas l'appareil »** : elles en sortent pour l'entraînement, dans les limites de cette
  ADR.
- **La vie privée de l'opérateur** : réduite par la règle de confidentialité, pas supprimée.
- **Le temps de nettoyer le jeu** (floutage, EXIF) avant de l'ouvrir.

## Ajout du 2026-10-28 (Pascal, après la mission 001)

La colonne « Source » de la convention ci-dessus est corrigée d'après `docs/referentiels/prise-de-vue-houppier.yaml`.
La table d'origine est gardée, et cet ajout la corrige (PV2) :

| Règle | Source, corrigée |
|---|---|
| Une photo par arbre | **suggérée** : Kälin et al. parlent de « photos of individual trees », sans en fixer le nombre |
| Une hauteur d'arbre de distance, plein jour | **sourcée pour l'observation** : ICP partie IV, § 6.1.4 p. 44 ; note DSF 2018-433, p. 5 |
| Éviter le contre-jour | **plausible** : trois exemples de résineux chez Kälin, où c'est le réseau de neurones qui surestime, pas l'opérateur |
| 2 à 4 photos à 90° ; même direction d'une année à l'autre | **non sourcées** : gardées comme **valeurs provisoires** nommées (PV1), à mesurer sur le terrain avant le gel de la mission 008 |

## Sources

- Manuel ICP Forests, partie IV (2020), § 4.1, 6.1.3, 6.1.4 ; Kälin et al., bioRxiv 441733 ; CPI L111-1 ;
  RGPD art. 4.1 ; Cass. ass. plén., 7 mai 2004 ; licence Etalab 2.0 (data.gouv.fr) ; Surculus ADR 0005 ;
  `CLAUDE.md` de Ramulus.

## Question de contrôle

Cette décision tient-elle nos six valeurs, et que sommes-nous prêts à payer pour cela ?

## Ajout du 2026-12-29 : l'écart provisoire de la mission 008 est levé (mission 023)

Les photos sont rangées sous `Documents/Ramulus/<code_tournee>/photos/`, avec un `.nomedia` au-dessus, et les photos
reprises ou sans note sous `.../photos-remplacees/`. Elles ne sont jamais effacées, survivent à une désinstallation et
ne sont envoyées nulle part. Un dossier par tournée garde la forme attendue par le rendu (`photos/<uuid>_<n>.jpg`).
Les photos déjà prises sont migrées au lancement : copie, empreinte SHA-256 vérifiée, puis seulement retrait de
l'original.

Limites, sans permission nouvelle : si `Documents/Ramulus/` n'est pas inscriptible (Android 10 ; Android 8 et 9 tant
que l'autorisation de stockage, demandée au rendu, n'est pas accordée), les photos restent dans l'application et
l'opérateur est averti. Non essayé sur téléphone. Une photo sous `Documents/` est visible d'un gestionnaire de
fichiers, qui peut aussi la supprimer.

## Ajout du 2026-12-29 (reprise) : ce que ce stockage implique

- Les photos sont écrites **par chemin de fichier**, et non par MediaStore : c'est pourquoi Android 10, qui refuse ce
  chemin sans attribut de manifeste, garde les photos dans l'application (repli privé, avec avertissement).
- Sous `Documents/`, **d'autres applications** autorisées à lire les fichiers, et les **synchronisations** de ce dossier
  (nuage, sauvegarde) peuvent lire les photos et les emporter. `.nomedia` les écarte des galeries, pas de ces accès.
- Après une **désinstallation**, les photos restent sur l'appareil, mais un Ramulus réinstallé ne les relit pas ; les
  notes de travail, elles, partent avec l'application (elles sont dans son stockage privé).
