# Mission 029 — La photo se range sur l'arbre où l'on a touché « Prendre la photo »

## Mission

**En une phrase (quoi, et pourquoi) :** fixer l'arbre cible au toucher de « Prendre la photo » pour qu'une capture
tardive (rotation, traitement lent) ne range jamais sa photo sur l'arbre suivant, parce qu'une photo sur le mauvais
arbre fausse la note sans que l'opérateur en forêt puisse le voir.

**Redite par l'agent :** _à compléter par l'agent avant d'agir — s'il n'y arrive pas, il s'arrête._

## Les trois questions (règle de staffing)

| Question | Réponse | Conséquence |
|---|---|---|
| Peut-il redire la mission en une phrase, avec son but ? | oui | |
| Sait-il comment faire ? | oui | défaut présent depuis 008, relevé à la relecture de 017 (journal du 2026-10-30) |
| A-t-il les moyens ? | oui, après 017 | `SuiviCapture` et l'exécuteur photo du ViewModel sont ceux de 017 |

**Temps de la main :** lâcher (fiche à confirmer par Pascal avant lancement).

## Ma réponse d'abord

_Rempli par Pascal seul, avant de lire le travail de l'agent._

## L'Homme

- **Agent :** `dev` · **Modèle :** sonnet
- **Ce qui ne lui est pas demandé :** l'écran de confirmation d'abandon (024), le stockage des photos (023).

## Harnais

- **Peut :** modifier `SuiviCapture`, le ViewModel et `ControleurTournee.ajouterPhoto` (arbre passé à l'appel) ; ajouter des tests JVM.
- **Ne doit pas :** toucher au format d'échange ; changer la règle de remplacement de 015 ; toucher à `main` hors PR.

## Dépend de / rouge attendu jusqu'à

- **Dépend de :** 017 (fusionnée). **CI rouge attendue :** aucune.

## Tests

- **Comment saura-t-on que c'est juste :** un test JVM : capture lancée sur l'arbre 1, arbre 2 ouvert avant la fin de
  la capture, la photo finit sur l'arbre 1 ; contre-épreuve sur l'ancien comportement. `.claude/test-command` vert.
