# Brief de Ramulus vers Nemeton — recopie des cas communs de `deperis-v1` (seuil de 30 m retenu, délai vide)

- **Émetteur :** Ramulus (orchestrateur), mission 137, sur les décisions de Pascal du 2026-11-25, confirmées le 2026-12-01
- **Cible :** Nemeton (paquet R) : sa copie des cas communs, vérifiée par empreinte, ne change que sur ce brief
- **Source de vérité :** `fixtures/echange/` de Ramulus. Ce brief **renvoie** aux fichiers et ne les recopie pas : en cas
  de désaccord, ce sont eux qui font foi.
- **Commit d'origine :** Ramulus, `d90186471239ba463322f89589db4ff3ae6434e9` (reprise 1 ; cas régénérés au commit `ab564697f07421197516955107ed4df35c91373a`, inchangés depuis) (branche `claude/intelligent-clarke-z0ja2p`,
  repartie de `main` dc1caa6). **Fusionné** dans `main` de Ramulus au commit `da2bd675069a9dbe63808391d9e1310271977d95`
  (PR #28, 2026-12-02, sur l'accord de Pascal) ; les cas de `fixtures/` y sont identiques à ceux de `ab56469`.
- **État :** prêt à envoyer (mission 137 fusionnée le 2026-12-02) ; Pascal le dépose dans `~/dev/briefs/vers-nemeton/`.

## Ce qui change, et pourquoi

Rien ne change dans la **structure** du format : ni les colonnes, ni les contraintes, ni les motifs, ni la valeur de
30 m, ni `version_schema` (reste 1). Seules deux `description` du schéma changent (voir « Le schéma »). Deux décisions de
Pascal atteignent les cas d'exemple :

1. **Délai de contre-notation : aucun.** `tournee.delai_contre_notation_jours` est **vide** (`null` dans les
   instantanés) dans les exemples, comme l'écrit Nemeton. Avant : 15, « valeur provisoire ». Un fichier qui renseigne un
   entier ≥ 1 reste lu (le schéma n'a pas changé).
2. **Seuil de 30 m retenu.** Le cas `S2-centre-eloigne` dit `"source": "ADR 0004 (30 m, retenu)"` dans son
   `attendu.json` (avant : « 30 m, provisoire »). Le verdict (`signale`) et le motif (`centre_eloigne`) sont inchangés.

## Les cas changés

- **Tous les cas qui portent une tournée** (39 dossiers, 44 fichiers `.gpkg` ou `.zip`) : la ligne de `tournee` a un
  délai vide au lieu de 15 ; leur `*.instantane.json` change d'une seule ligne
  (`"delai_contre_notation_jours": 15` devient `null`). Les `attendu.json` ne changent pas, sauf S2.
- **`S2-centre-eloigne/attendu.json`** : le texte de `source`.
- Les cas sont **régénérés par le générateur du dépôt** (`python3 fixtures/echange/generer.py`, puis
  `python3 -I fixtures/echange/generer_complements.py`), jamais à la main.

## À faire côté Nemeton

- Recopier les fichiers ci-dessous, puis comparer à ces empreintes.
- **Comparer par le contenu, pas par l'octet** : les paquets `.gpkg` et `.zip` dépendent de la version de SQLite
  (Surculus ADR 0011 ; `fixtures/echange/README.md`, « Les GeoPackages sont écrits avec le module `sqlite3`… »).
  Les empreintes des `.gpkg` et `.zip` ci-dessous sont celles produites par Python 3.13.18 et SQLite 3.53.1 ;
  celles des `*.instantane.json` et de `attendu.json` ne dépendent d'aucune bibliothèque et font foi.
- Rejouer les cas : les verdicts attendus ne changent pas.

## Le schéma (copie partagée, ADR 0003 § 7)

`docs/formats/deperis-v1.schema.json` : **deux `description` seulement** changent (motif `centre_eloigne` : « seuil de
30 m retenu par Pascal » au lieu de « provisoire, non tranché » ; colonne `delai_contre_notation_jours` : « vide par
décision de Pascal ; une valeur renseignée reste lue » au lieu de « valeur provisoire »). Aucune structure, aucun type,
aucune contrainte ne change.

| fichier | SHA-256 |
|---|---|
| `deperis-v1.schema.json` (avant) | `ac3f778d023008ed59ab1f05a1a70a260107c664cdc204e3b9593ad3081c8827` |
| `deperis-v1.schema.json` (après) | `7d0511628b4e0e6306ddd845469042940b685241c03a59fd1a4ef480e2ba235b` |

## Les nouvelles empreintes (SHA-256)

**A1-tournee-depart**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `d2263226f630500efef74ed39ddfb803ee1a24eac76fef4e3b73bd489ba18595` |
| `deperis.instantane.json` | `2603868016f9d8109f3214c10058d66e35f23ef6583f3421163edebec99dd895` |

**A2-tournee-contre-notation**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `cb3931658c2285768d56bd0f93862f03ff7dc6ed18edfc0232379fc286a1692d` |
| `deperis.instantane.json` | `fe26a5728df50c6db14e21dbd313c0d7c2aec5ff62a56c9739cc8f1a9763eb05` |

**A3-rendu**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `e73505720f8dd101969387bee5d53a07c89d107c688fe2d75ac91e543dd2fc9f` |
| `EXEMPLE-2027-01.zip` | `8b725fb49352a5fd47d01467897a2a8609aafda8b3817ffe8c67be06fc8fb86c` |

**A4-rendu-contre-notation**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01-CN.instantane.json` | `b1a6a416d9c96eff2e9e785a43980df83838617292e1f2e776a0ee2a7a8b55c7` |
| `EXEMPLE-2027-01-CN.zip` | `3dd078a7f5ec4fa0e41488c937e49e07a7ab076eae2e62ffd7c9cdd0b04a5977` |

**A5-fusion-deux-operateurs**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01-1.instantane.json` | `23b000adec9e1992c9fe9f586248d3650626000319b40ee9fd39d6c2143e98aa` |
| `EXEMPLE-2027-01-1.zip` | `2b2f4795a0f053573017d4e64cb75c4a66122077b1c965cf5c19921058b9c762` |
| `EXEMPLE-2027-01-2.instantane.json` | `369cb82ec386c99824d004d1621e8516909b6d0e08ea9a38c59c66d36ea3b756` |
| `EXEMPLE-2027-01-2.zip` | `955b4aeb8e12255a18c82ac893db9a3f55388504b4de7933d9229e238765aca3` |

**A6-version-suivante**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `45fb75bc8dad86741ebe5b0c428805341d499dea1f0c952395cc6c5e66c1bf6c` |
| `deperis.instantane.json` | `550e1a9b620654ac04b108d4356253604e79a49a340c7a6acca2442a2247e204` |

**A7-notation-sans-repere**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `84e75fdb6e1853ddfb5f768bd556373e662eb9f563aa2215fd56885014c08054` |
| `EXEMPLE-2027-01.zip` | `2480402cd5ffc4d36cc41fb524cf710a9255380ac8965ce1dc7a7a8981c9c814` |

**F1-fusion-conflit-centre**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01-1.instantane.json` | `e73505720f8dd101969387bee5d53a07c89d107c688fe2d75ac91e543dd2fc9f` |
| `EXEMPLE-2027-01-1.zip` | `8b725fb49352a5fd47d01467897a2a8609aafda8b3817ffe8c67be06fc8fb86c` |
| `EXEMPLE-2027-01-2.instantane.json` | `523fd8d1273b767c4a029e6ba337b840ffc3d5187a044971cc041ced7a5e9efe` |
| `EXEMPLE-2027-01-2.zip` | `c8025946f66d4b2eeba5f4d827c90e4cc9a5d67330b9fb354bb3b0c711618bd0` |
| `EXEMPLE-2027-01.instantane.json` | `6308391863c6e21e458eba55c06a170f4278f2142fa784fecc5c630ac4bdcf90` |
| `EXEMPLE-2027-01.zip` | `e95a677ee32505fb0d4fceca69587ebb6aa43d7bca60a9194aebe2d1becdb427` |

**R10a-photo-absente**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `d948c8c8b293b09b37aa0db3bf8a48468d105b8ddda8c4de4644381d96be6007` |
| `EXEMPLE-2027-01.zip` | `3907d58b5d34bf866855fbdba6ced3686b128a8c254709f3818e827b7f6bca60` |

**R10b-empreinte-photo-differente**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `4d49c944082d1dea35d51ed09b6fa4728f73dba9b4d7c938043bc33daf4fc9cb` |
| `EXEMPLE-2027-01.zip` | `6f99824e098d730bb975d6ef9ef257afb249bcbdf6ab5bcf178c4e05d4c36d2d` |

**R10c-photo-non-citee**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `a89e596a49e7a43b28a09f8696cdb2cc02d1644e81cf8f63ea1416622e5df1f0` |
| `EXEMPLE-2027-01.zip` | `1d1bf50bbc9223cded292b6dc84ea6e91362e31774f11bc8bee100a6632f80f1` |

**R11-repere-autre-que-2154**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `44990200212c63479a1821fc9443f27bb31f9c01119e82042f95b4bfd113730f` |
| `deperis.instantane.json` | `8ba39290f2ae320632201e2348fe6f2622f2e6a54a947099dd677580854c03e4` |

**R12-texte-non-nfc**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `ff2ac825773e1143189ea4e6a4c155ed1d3c9dd3d5d5661c9387ec40310f12e9` |
| `deperis.instantane.json` | `3169d3cc6f92b89db5c00364ad1633e50c1682aac6ec9b733566423219d7b975` |

**R1a-plan-valeur-modifiee**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `7291ef70225061483ce09cd3db17da7ec3fcc92abfc3025f3d1c2859c982f8da` |
| `EXEMPLE-2027-01.zip` | `6a891d12c6b3a1df8c211904285dd70f1fc2e3f6af7df0c4f2dd46c05c73d5fe` |

**R1b-plan-colonne-renommee**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `1600d0de623a8726af479d767692c6d4b7595a719963f7149879f9238dd5d041` |
| `EXEMPLE-2027-01.zip` | `caad0667a231860e67d083b2be49aaae7fb37f208ce3668088621fb543653126` |

**R1c-plan-colonne-supprimee**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `c30b83d06496bb30930c80d68b92a168324ad80542bbeb17b6f3038f0e532a67` |
| `EXEMPLE-2027-01.zip` | `8ff0693d30158072f7c5eb7fcaffca6e5f111184e8f7df74f352bce21b053b53` |

**R1d-centre-contre-notation-modifie**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01-CN.instantane.json` | `af55596443e52eb0f9238a936f08f7dd3b556e9249d343446d26127fd2bcad68` |
| `EXEMPLE-2027-01-CN.zip` | `efffc432a9393d60d08aa25e042c006e88265e606112d7be24c9e5fb34902513` |

**R2-classe-differente-abaque**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `3a4d03d1d939752d70139270fdfd3c3b3983e0a9d55f643bc56935c38de0d308` |
| `EXEMPLE-2027-01.zip` | `f35e42d86cb9cf140e09cf54f054f22080d965ff1037f645089edf1a8e1ccea2` |

**R3a-centre-mogadiscio**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `586db53150e7ce93f3d81024134be8ddbcfe6edbecd4cc2449ff22c4c7e2ae4f` |
| `EXEMPLE-2027-01.zip` | `7c1950a365b1b54873173cd5a8e2f448e02b3198bdfe33a3bf38147f5dfdf6eb` |

**R3b-centre-xy-inverses**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `3f743e1ae071f325aed50b266747d13862330628564a2258c0ada234c29712d5` |
| `EXEMPLE-2027-01.zip` | `88a2d977afa918393b1dc426d6643d151c90e02f8d46b71f2ab8a626d7081b61` |

**R5a-index-spatial-placettes**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `8d4c4446138c78dd1434f8938811c5c35726800a7f71021a54ad2b5cd3c6dc3b` |
| `deperis.instantane.json` | `23b347d310f8728a556b04f340b795c1948c5374d219d5ed02acfa8ab2593bf0` |

**R5b-index-spatial-centres**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `93f06d907a3583e6d2a47daaa0a35fb7f358b416a10b809a03a6f7420e702e48` |
| `deperis.instantane.json` | `b082fb6cfeb9fd815bf3d0158e1af1fb948ddcad8782cbcd4ec1a089f3b62e30` |

**R6-contre-notation-avec-notations**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `a6ae0b281b5ca08d6221991d99f119425b94d71ea0552f9543de2e9d1f406ae0` |
| `deperis.instantane.json` | `88da9b6c20c0ed9df841fa1f4a07f1fe48b89a75a0b747bbb726b222d15bd6fa` |

**R7-essence-hors-referentiel**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `8c687e2f0a69fc8bac568697021e53778c1737a101f0983ad4a6dd76f63186d1` |
| `EXEMPLE-2027-01.zip` | `dee03a1d9e6466fdaa769b2cf4d97b39296e6f16d30ac439286777895ce4eba5` |

**R8a-note-hors-bornes**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `b7a4ee22e2dfa4f11f62430c501e0d4522c6a53f914437c129ece69db80a82aa` |
| `EXEMPLE-2027-01.zip` | `0416758622f6127a49fd855ce3f88dfaf3a2bc3bb0713c839889511bb2c27e61` |

**R8b-critere-incoherent**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `1524d90e3df949b7944c20778d7074d8f6a27fdab305eb786abef9b8ff7f0c8b` |
| `EXEMPLE-2027-01.zip` | `01aa8a50d8aa075a0fd66fdd71e09c249af6508056d055e2c097038ac50f6954` |

**R9-colonne-date**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `9449cd047ebacf998dbc5dd4fd95bd0854bdd46f6b93cec6671ac725e7f8216f` |
| `deperis.instantane.json` | `a8743995dfa71271cc5b75258fa620c57ec4e16c2b3a389c192ff90ad5ca8bc4` |

**S1-doublon-arbre**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `21e0df31a933de5288906a70ed097cd706798f2742cf1b56005d83365768efff` |
| `EXEMPLE-2027-01.zip` | `f9100e862310bc7adbec7617444ace2c2a22c7306dbf77347dd0c78626efc209` |

**S2-centre-eloigne**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `0d830ce633faa2c22b08c4d8940f549a8e7ff62fd091978a4cb55c9c3962ac06` |
| `EXEMPLE-2027-01.zip` | `93c346482afbe6b93daa652e97ae97d62bbd05c210b857bd4ecd92390ac754b0` |
| `attendu.json` | `c732aa417887807ab624b1d1afd56c9fc9f4e6d2b7950082b2cd0f1e13e5d64a` |

**S3-fusion-conflit-uuid**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01-1.instantane.json` | `23b000adec9e1992c9fe9f586248d3650626000319b40ee9fd39d6c2143e98aa` |
| `EXEMPLE-2027-01-1.zip` | `2b2f4795a0f053573017d4e64cb75c4a66122077b1c965cf5c19921058b9c762` |
| `EXEMPLE-2027-01-2.instantane.json` | `4298e5fc4b4ca346cea3d3b25be455a92dcc087b3abddac94545f5e66e1b6c2b` |
| `EXEMPLE-2027-01-2.zip` | `7d0a5d87fdb7b97855602ea36a9c4ab397d50b626a7308bc8754991b78137efb` |
| `EXEMPLE-2027-01.instantane.json` | `8d0186b3446ae5e16300dd15286a83482f19ea9d314e846c5875e9946fd63513` |
| `EXEMPLE-2027-01.zip` | `a81f9c9a5cd5aca6d0f03f1f071742a8cad6005fc120b153556aafd037e25b7d` |

**T2-classe-saisie**

| fichier | SHA-256 |
|---|---|
| `deperis.gpkg` | `d2263226f630500efef74ed39ddfb803ee1a24eac76fef4e3b73bd489ba18595` |
| `deperis.instantane.json` | `2603868016f9d8109f3214c10058d66e35f23ef6583f3421163edebec99dd895` |

**X1-pas-un-geopackage**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `c4ff0c8dd872f9c43ec07e192650b34c8a905338918cef65f8724f175a0792aa` |
| `EXEMPLE-2027-01.zip` | `f2d5cfc59181be912c0cced016c590f32ff3954bede44687c695b3a88c9f0549` |

**X2-version-illisible**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `5baa7e03b11e709443905da79d335edf0e7b2cdcd91da0412f842fb86c8a7779` |
| `EXEMPLE-2027-01.zip` | `41f56589b2ebc2072b000a12c18249560fb5c92f0cf4142836dd88adaae558eb` |

**X3-valeur-hors-liste**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `d092136cfbd1be20661bcb25638f73c20b1f7e32596569170cc095695a23f943` |
| `EXEMPLE-2027-01.zip` | `15298358851021142cfd4386e1b00e8011a5bca57a6212c3744fe8b321bb59fb` |

**X4-type-incoherent**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `2266771185f77b5a1a40dc1d45779521970f9e6118caeb49b1c2395f7c7c423e` |
| `EXEMPLE-2027-01.zip` | `351553ef324b21b65af3fae8830be936648b069a8dda07c75ccf436a44923952` |

**X5-ia-incomplete**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `76d4dd3949f3b1b6f475149b24c2776c0dc46515e8c841c389c0927223c145de` |
| `EXEMPLE-2027-01.zip` | `b43d9ea7626204fe96d9113026f8a2f919d6e9a63fa59868b43ed8699f05b030` |

**X6-uuid-duplique**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `ae9fc3e9745b0e14ffc052eddf1a95b9ae924ed01a8b0d0ab403c9a1f5681ef8` |
| `EXEMPLE-2027-01.zip` | `0021b86dad9f70f4894dc4814da29a901823785809d8cc020bd6ccf37bd22f0f` |

**X7a-plot-inconnu**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `5ebd3cbdddcb8c9fa1a5021107eda13d3641898323ec12a5a863f44eb4c12569` |
| `EXEMPLE-2027-01.zip` | `cc43ab5693cf36378f15a95753d65e30864eb8e9554c6aabee74d98db276f5d3` |

**X7b-rang-trop-grand**

| fichier | SHA-256 |
|---|---|
| `EXEMPLE-2027-01.instantane.json` | `64a6d7fc7f34a0f24f74be5c7fbc46ff8dd84a1cfeef38c8f32925c0973dbb14` |
| `EXEMPLE-2027-01.zip` | `c599fff82d1cec095a83d61ff5e8b155a5ba7af8a0ad4786b59386de8a423210` |

## Questions pour Nemeton (à poser par Pascal)

1. Nemeton compare-t-il sa copie par empreinte de chaque fichier, ou par instantané ? Si c'est par empreinte des
   `.gpkg` et `.zip`, il faut recopier ces fichiers tels quels, pas les régénérer.
