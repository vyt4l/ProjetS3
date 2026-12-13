# Robot de livraison — Projet L2 POO (Java 21)

Application Java en console modélisant un robot autonome chargé de collecter des colis et de les livrer dans des zones dédiées tout en gérant son énergie, des stations de recharge, des clés et des portes verrouillées. Le programme propose un mode interactif au clavier, un mode de rejeu automatisé (`--test`) et un solveur optimal en nombre d'actions par recherche en largeur (`--solve`), conformes au contrat commun de lancement (`CONTRAT.md`).

## Prérequis

- **Java 21 ou supérieur** : un JDK 21+ pour la compilation (`--release 21`) et un JRE/JDK 21+ pour exécuter `robot.jar` (les 38 fichiers `.class` du projet sont compilés en bytecode Java 21, `major version: 65`).
- **Gson 2.10.1** : présent localement dans `lib/gson.jar` (SHA-1 `b3add478d4382b78ea20b1671390a858002feb6c`) et déjà embarqué dans le JAR autonome `robot.jar` (aucune installation Maven ou Gradle n'est requise).
- **Outils optionnels** : `bash` (pour `construire.sh`), `make` (pour les raccourcis du `Makefile`) et `python3` (pour exécuter la suite de tests `tests/tester_contrat.py` et le script `verifier_exemple.py`).

## Construction du JAR autonome

### Via le script `construire.sh`

```bash
bash ./construire.sh
```

Le script :
1. détecte automatiquement un JDK ≥ 21 prenant en charge `--release 21` (en cherchant dans `$JAVA_HOME`, puis dans `$PATH`, puis dans `/usr/lib/jvm/java-21*/bin/javac` et `/usr/lib/jvm/*/bin/javac`) ;
2. compile les 32 fichiers sources Java de `src/` avec `javac --release 21 -encoding UTF-8 -Xlint:all -cp lib/gson.jar` (0 erreur, 0 avertissement) ;
3. assemble le JAR autonome `robot.jar` (point d'entrée `Main`) en incluant les classes de `lib/gson.jar` (sans fichiers de signature `META-INF/*.SF|RSA|DSA|EC`, ni `META-INF/versions`, ni `module-info.class`), puis nettoie automatiquement le répertoire temporaire `build/`.

### Via le `Makefile`

Le `Makefile` détecte automatiquement un JDK ≥ 21 de la même manière et propose les cibles suivantes :

| Commande | Description |
|---|---|
| `make` (ou `make all`, `make jar`, `make build`) | Compile les sources (`--release 21`) et construit le JAR autonome `robot.jar`. |
| `make test` | Construit `robot.jar` si nécessaire, puis exécute la suite complète (`python3 tests/tester_contrat.py`). |
| `make verifier` | Exécute le script officiel `verifier_exemple.py` contre `robot.jar` (chemin surchargeable via `VERIFIER=...`). |
| `make run [LEVEL=...]` | Lance le mode interactif (par défaut `LEVEL=levels/01_premiere_livraison.json`). |
| `make solve [LEVEL=...]` | Lance le solveur `--solve` sur un niveau (par défaut `LEVEL=levels/01_premiere_livraison.json`). |
| `make clean` | Supprime le dossier temporaire `build/` et l'archive `robot.jar`. |
| `make help` | Affiche l'aide des cibles disponibles. |

> **Note sur la version de Java :** si la commande `java` par défaut de votre machine pointe vers une version antérieure à Java 21, définissez `JAVA_HOME` (ou ajoutez le répertoire `bin/` d'un JDK 21+ au début de `PATH`), ou utilisez `make run` / `make solve` qui sélectionnent automatiquement un JDK ≥ 21.

## Utilisation des trois modes CLI

Le JAR `robot.jar` est autonome et ne modifie jamais les fichiers de niveau (encodés en UTF-8).

- **Code de sortie `0`** : exécution normale (y compris `aucune_solution` ou `limite` en mode `--solve`).
- **Code de sortie non nul** (`1` pour fichier inexistant, JSON/niveau invalide ou entrée `--test` invalide ; `2` pour arguments CLI invalides) : aucun texte sur `stdout`, message d'erreur explicite sur `stderr`.

### 1. Mode interactif

```bash
java -jar robot.jar levels/01_premiere_livraison.json
```

Affiche la grille, le tableau de bord du robot (position, énergie, colis porté, colis livrés, clés), les détails de la case courante et la légende, puis attend les commandes au clavier.

### 2. Mode `--test`

Lit un unique objet JSON `{"actions":[...]}` en UTF-8 sur l'entrée standard, applique chaque action dans l'ordre (une action impossible est sans effet et sans coût) et écrit un unique objet JSON d'état sur la sortie standard.

Chaînes d'actions autorisées (sensibles à la casse) : `HAUT`, `BAS`, `GAUCHE`, `DROITE`, `RAMASSER`, `DEPOSER`, `OUVRIR_HAUT`, `OUVRIR_BAS`, `OUVRIR_GAUCHE`, `OUVRIR_DROITE`. Une liste vide `{"actions":[]}` permet d'observer l'état initial du niveau.

Exemple :

```bash
printf '%s\n' '{"actions":["DROITE","RAMASSER","DROITE","DEPOSER"]}' \
  | java -jar robot.jar levels/01_premiere_livraison.json --test
```

Sortie JSON obtenue :

```json
{"position":[1,3],"energie":4,"colisPorte":false,"colisAuSol":[],"colisLivres":1,"cles":0,"clesAuSol":[],"portesOuvertes":[],"gagne":true}
```

### 3. Mode `--solve`

Lance une recherche en largeur (BFS) depuis l'état initial afin de trouver une suite d'actions de longueur minimale (chaque action réussie compte pour 1, même sans consommation d'énergie) et écrit un unique objet JSON sur la sortie standard.

Exemple sur un niveau soluble :

```bash
java -jar robot.jar levels/01_premiere_livraison.json --solve
```

```json
{"statut":"solution","actions":["DROITE","RAMASSER","DROITE","DEPOSER"],"etatsExplores":14}
```

Exemple sur un niveau insoluble :

```bash
java -jar robot.jar levels/07_inaccessible.json --solve
```

```json
{"statut":"aucune_solution","actions":[],"etatsExplores":1}
```

## Commandes du mode interactif et légende

Les saisies clavier sont insensibles à la casse et tolèrent les espaces en début, milieu ou fin de ligne.

### Commandes disponibles

| Catégorie | Commandes acceptées | Effet |
|---|---|---|
| **Déplacements** | `z`, `haut` | Se déplacer d'une case vers le haut (`-1` énergie). |
| | `s`, `bas` | Se déplacer d'une case vers le bas (`-1` énergie). |
| | `q`, `gauche` | Se déplacer d'une case vers la gauche (`-1` énergie). |
| | `d`, `droite` | Se déplacer d'une case vers la droite (`-1` énergie). |
| **Objets** | `r`, `ramasser` | Ramasser le colis (si mains vides) et/ou la clé présents sur la case du robot (coût `0`). |
| | `p`, `deposer`, `déposer` | Déposer définitivement le colis porté sur une zone de livraison `D` (coût `0`). |
| **Portes** | `oz`, `ouvrir_haut`, `ouvrir haut` | Ouvrir une porte fermée `X` immédiatement au-dessus en consommant 1 clé (coût `0` énergie). |
| | `os`, `ouvrir_bas`, `ouvrir bas` | Ouvrir une porte fermée `X` immédiatement en dessous. |
| | `oq`, `ouvrir_gauche`, `ouvrir gauche` | Ouvrir une porte fermée `X` immédiatement à gauche. |
| | `od`, `ouvrir_droite`, `ouvrir droite` | Ouvrir une porte fermée `X` immédiatement à droite. |
| **Solveur et rejeu** | `resoudre`, `résoudre`, `solve` | Lancer le solveur BFS depuis l'état initial du niveau et afficher la solution minimale trouvée. |
| | `rejouer` | Rejouer automatiquement la solution complète étape par étape depuis l'état initial (lance le solveur automatiquement s'il n'a pas encore été appelé). |
| | `rejouer pas` | Rejouer la solution pas à pas : appuyer sur `Entrée` pour avancer, saisir `x`, `quitter` ou `exit` pour interrompre le rejeu. |
| **Gestion de partie** | `recommencer`, `reset` | Réinitialiser la partie à l'état initial du niveau. |
| | `aide`, `?`, `help` | Afficher le rappel complet des commandes. |
| | `quitter`, `exit`, `x` | Quitter le programme proprement (également géré en cas de fin de flux `EOF`). |

### Légende de la grille affichée

| Symbole | Signification |
|---|---|
| `R` | Robot (prioritaire à l'affichage ; la ligne `Case actuelle` précise les éléments situés sous le robot) |
| `P` | Colis posé au sol |
| `K` | Clé posée au sol |
| `@` | Colis et clé présents simultanément sur la même case |
| `D` | Zone de livraison |
| `C` | Station de recharge (recharge l'énergie au maximum après paiement du pas d'entrée) |
| `X` | Porte fermée (infranchissable tant qu'elle n'est pas ouverte avec une clé) |
| `O` | Porte ouverte (franchissable définitivement) |
| `#` | Mur infranchissable |
| `.` | Sol libre |

## Limite de ressources du solveur

Afin d'éviter un épuisement de mémoire ou un temps d'exécution excessif sur des grilles arbitrairement grandes, le solveur (`solveur.Solveur`) impose par défaut une limite de **`LIMITE_ETATS_DEFAUT = 200_000`** états distincts dépilés de la file BFS (paramétrable programmatiquement via `new Solveur(int limiteEtats)` avec `limiteEtats >= 1`).

- Tant que la file reste non vide et que le compteur `etatsExplores` atteint `200 000` sans qu'un état gagnant ait été dépilé, la recherche s'interrompt proprement avant d'explorer davantage.
- Le programme retourne alors sur `stdout` avec le code de sortie `0` :

```json
{"statut":"limite","actions":[],"etatsExplores":200000}
```

- Conformément au contrat, le statut `"limite"` indique une interruption par plafond de ressources et **ne signifie pas** que le niveau est insoluble. Si la file se vide au moment même où la limite est atteinte, le solveur conclut correctement `"aucune_solution"`.
- À titre de repère, sur l'ensemble des 8 niveaux officiels de `levels/`, la recherche explore entre **1 état** (`07_inaccessible.json`) et **285 états** (`08_livraisons_multiples.json`), soit moins de 0,15 % du plafond par défaut.

## Exécution des tests

### Suite complète (tests unitaires Java + tests de contrat et cas limites)

```bash
make test
```

ou directement sans reconstruction :

```bash
python3 tests/tester_contrat.py
```

Cette suite exécute **115 vérifications** (115/115 réussies), couvrant :
- le script officiel `verifier_exemple.py` ;
- la compilation stricte de `src/` (`javac --release 21 -encoding UTF-8 -Xlint:all -Werror`) ;
- les **17 groupes de tests unitaires Java** autonomes dans `tests/TestsUnitaires.java` (sans JUnit) ;
- les 8 niveaux officiels (`--solve` + vérification aller-retour via `--test`) ;
- 5 niveaux synthétiques dans `tests/levels/` (grille sans murs de bordure, actions à énergie 0, zones de livraison multiples, piège d'énergie insoluble, recharges multiples) ;
- l'exécution hors-arbre depuis `/tmp` et la non-modification des fichiers de niveau ;
- les cas limites du mode `--test` (liste vide, actions après victoire, actions impossibles sans coût, sorties hors limites) ;
- 54 vérifications de fichiers de niveau invalides ou inaccessibles, 23 entrées `stdin` invalides pour `--test` et 9 invocations CLI invalides ;
- 6 sessions interactives automatisées via tubes (`subprocess`) ;
- l'intégrité SHA-256 des 8 niveaux officiels de `levels/`.

### Script de vérification d'exemple

```bash
make verifier
```

ou :

```bash
python3 /chemin/vers/verifier_exemple.py robot.jar
```

Sortie attendue :

```text
Mode --test : OK
Mode --solve : OK
Ces deux exemples ne remplacent pas vos autres tests.
```

## Arborescence du projet

```text
.
├── construire.sh                    # Script de compilation Java 21 et packaging du JAR autonome
├── Makefile                         # Cibles de build, test, vérification et exécution
├── README.md                        # Présente documentation d'installation et d'utilisation
├── RAPPORT.md                       # Rapport de projet complet
├── robot.jar                        # Archive JAR autonome exécutable (classes projet + Gson 2.10.1)
├── lib/
│   └── gson.jar                     # Bibliothèque Gson 2.10.1
├── levels/                          # 8 niveaux officiels communs (non modifiés)
│   ├── 01_premiere_livraison.json
│   ├── 02_deux_colis.json
│   ├── 03_recharge.json
│   ├── 04_porte.json
│   ├── 05_murs.json
│   ├── 06_portes_recharge.json
│   ├── 07_inaccessible.json
│   └── 08_livraisons_multiples.json
├── src/                             # 32 fichiers sources Java (packages MVC + IO + solveur)
│   ├── Main.java                    # Point d'entrée CLI (interactif, --test, --solve)
│   ├── controleur/
│   │   └── ControleurConsole.java   # Boucle interactive, interprétation des commandes, rejeu
│   ├── io/
│   │   ├── ChargeurNiveau.java      # Lecture UTF-8 et validation stricte des niveaux JSON
│   │   ├── ConstructeurJeu.java     # Conversion NiveauData -> Grille, Robot, Jeu
│   │   ├── ConvertisseurAction.java # Conversion bidirectionnelle noms JSON <-> Action
│   │   ├── EtatJeuJson.java         # Record DTO de sérialisation pour --test
│   │   ├── FormateurJson.java       # Sérialisation JSON (--test et --solve)
│   │   ├── LecteurActions.java      # Lecture et validation de {"actions":[...]} sur stdin
│   │   ├── NiveauData.java          # Record immuable des données brutes d'un niveau
│   │   └── ResultatResolutionJson.java # Record DTO de sérialisation pour --solve
│   ├── modele/
│   │   ├── Action.java              # Interface scellée des actions
│   │   ├── CaseTerrain.java         # Classe abstraite scellée des cases du terrain
│   │   ├── Colis.java               # Record représentant un colis identifié
│   │   ├── Deplacer.java            # Record action de déplacement
│   │   ├── Deposer.java             # Record action de dépôt
│   │   ├── Direction.java           # Enum des 4 directions cardinales et deltas
│   │   ├── Grille.java              # Terrain, objets au sol, copies défensives
│   │   ├── Jeu.java                 # État complet de la partie et règles du jeu
│   │   ├── Mur.java                 # Case mur infranchissable
│   │   ├── Ouvrir.java              # Record action d'ouverture de porte
│   │   ├── Porte.java               # Case porte ouvrable définitivement
│   │   ├── Position.java            # Record Position(ligne, colonne) Comparable
│   │   ├── Ramasser.java            # Record action de ramassage
│   │   ├── Robot.java               # Position, énergie, colis porté, clés
│   │   ├── Sol.java                 # Case de sol libre
│   │   ├── StationRecharge.java     # Case rechargeant le robot à l'entrée
│   │   └── ZoneLivraison.java       # Case permettant de livrer des colis
│   ├── solveur/
│   │   ├── EtatSolveur.java         # Record immuable d'état logique pour la déduplication BFS
│   │   ├── ResultatResolution.java  # Record résultat (statut, actions, etatsExplores)
│   │   ├── Solveur.java             # Solveur BFS optimal et borné (200 000 états par défaut)
│   │   └── StatutResolution.java    # Enum SOLUTION, AUCUNE_SOLUTION, LIMITE
│   └── vue/
│       └── VueConsole.java          # Affichage console de la grille, du statut et de l'aide
└── tests/
    ├── TestsUnitaires.java          # 17 groupes de tests unitaires Java autonomes
    ├── tester_contrat.py            # Suite de 115 vérifications de bout en bout
    └── levels/                      # 5 niveaux synthétiques dédiés aux cas limites
        ├── energie_zero_actions.json
        ├── multi_zones_livraison.json
        ├── piege_energie_insoluble.json
        ├── recharge_multiple.json
        └── sans_murs_bordure.json
```
