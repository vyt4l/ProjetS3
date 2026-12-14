# Robot de livraison (Projet L2 – Java)

Application console en **Java 21** qui simule un robot de livraison sur une grille avec gestion d'énergie, stations de recharge, clés et portes. Le programme fonctionne en mode interactif, en mode `--test` et avec un solveur optimal par recherche en largeur (`--solve`).

## Prérequis

- **Java 21 ou supérieur** (le JAR est compilé avec `--release 21`).
- **Gson 2.10.1** dans `lib/gson.jar` (déjà inclus dans le JAR autonome `robot.jar`, sans Maven ni Gradle).
- `bash`, `make` (optionnel) et `python3` pour lancer les scripts de tests.

## Compilation et création du JAR

Avec le script shell :

```bash
./construire.sh
```

Ou avec le `Makefile` :

```bash
make          # compile et génère robot.jar
make test     # lance toute la suite de tests
make run      # lance le mode interactif (par défaut levels/01_premiere_livraison.json)
make solve    # lance le solveur sur LEVEL (par défaut levels/01_premiere_livraison.json)
make clean    # supprime build/ et robot.jar
```

On peut choisir un autre niveau avec `LEVEL`, par exemple :

```bash
make run LEVEL=levels/04_porte.json
make solve LEVEL=levels/08_livraisons_multiples.json
```

> Si la commande `java` par défaut de la machine est inférieure à Java 21 (par exemple Java 17), `construire.sh` et le `Makefile` cherchent automatiquement un JDK 21+ dans `JAVA_HOME` et `/usr/lib/jvm/`. Pour lancer `java -jar` directement, utilisez un JVM 21+.

## Utilisation (les 3 modes)

### 1. Mode interactif

```bash
java -jar robot.jar levels/01_premiere_livraison.json
```

### 2. Mode `--test`

Lit un objet JSON `{"actions":[...]}` sur l'entrée standard et affiche un unique objet JSON d'état sur la sortie standard :

```bash
printf '%s\n' '{"actions":["DROITE","RAMASSER","DROITE","DEPOSER"]}' \
  | java -jar robot.jar levels/01_premiere_livraison.json --test
```

Sortie attendue :

```json
{"position":[1,3],"energie":4,"colisPorte":false,"colisAuSol":[],"colisLivres":1,"cles":0,"clesAuSol":[],"portesOuvertes":[],"gagne":true}
```

### 3. Mode `--solve`

Cherche une suite minimale d'actions par recherche en largeur (BFS) :

```bash
java -jar robot.jar levels/01_premiere_livraison.json --solve
```

Sortie attendue :

```json
{"statut":"solution","actions":["DROITE","RAMASSER","DROITE","DEPOSER"],"etatsExplores":14}
```

Sur un niveau impossible (`levels/07_inaccessible.json`) :

```json
{"statut":"aucune_solution","actions":[],"etatsExplores":1}
```

En cas d'erreur (arguments invalides, fichier absent, JSON malformé ou action inconnue), le programme n'affiche rien sur `stdout`, écrit un message sur `stderr` et termine avec un code non nul (`2` pour la ligne de commande, `1` pour le reste).

## Commandes du mode interactif

| Action | Commandes acceptées |
|---|---|
| Déplacements | `z` / `haut`, `s` / `bas`, `q` / `gauche`, `d` / `droite` |
| Ramasser (colis et/ou clé) | `r` / `ramasser` |
| Déposer (sur une zone `D`) | `p` / `deposer` |
| Ouvrir une porte voisine | `oz` / `ouvrir haut`, `os` / `ouvrir bas`, `oq` / `ouvrir gauche`, `od` / `ouvrir droite` (ou `ouvrir_haut`, etc.) |
| Lancer le solveur | `resoudre` (ou `solve`) |
| Rejouer la solution | `rejouer` (tout afficher) ou `rejouer pas` (étape par étape avec `Entrée`, `x` pour arrêter) |
| Divers | `recommencer`, `aide`, `quitter` (ou `x`) |

Légende affichée : `R` robot, `P` colis, `K` clé, `@` colis + clé sur la même case, `D` livraison, `C` recharge, `X` porte fermée, `O` porte ouverte, `#` mur, `.` sol.

## Limite de ressources du solveur

Le solveur (`solveur.Solveur`) limite la recherche à **`200 000` états distincts dépilés** par défaut (`LIMITE_ETATS_DEFAUT`). Si cette limite est atteinte avant que la file BFS soit vide, le programme renvoie `{"statut":"limite","actions":[],"etatsExplores":200000}` avec le code de sortie `0`. Sur les 8 niveaux fournis, le solveur explore au maximum 285 états.

## Tests

```bash
make test
# ou :
python3 tests/tester_contrat.py
```

Cela vérifie `verifier_exemple.py`, les tests unitaires Java (`tests/TestsUnitaires.java`), les 8 niveaux officiels, 5 niveaux supplémentaires dans `tests/levels/`, l'exécution depuis `/tmp`, les fichiers/entrées invalides et le mode interactif.

## Organisation du projet

```text
.
├── construire.sh          # Compilation Java 21 et création du JAR autonome
├── Makefile               # Raccourcis de build, test et lancement
├── README.md
├── RAPPORT.md
├── robot.jar              # JAR autonome exécutable
├── lib/gson.jar           # Gson 2.10.1
├── levels/                # Les 8 niveaux officiels (non modifiés)
├── src/
│   ├── Main.java
│   ├── modele/            # Jeu, Grille, Robot, CaseTerrain + 5 sous-classes, Action + 4 records, Position, Direction, Colis
│   ├── io/                # NiveauData, ChargeurNiveau, ActionsJson, FormateurJson
│   ├── solveur/           # Solveur, EtatSolveur, ResultatResolution, StatutResolution
│   ├── vue/               # VueConsole
│   └── controleur/        # ControleurConsole
└── tests/                 # TestsUnitaires.java, tester_contrat.py et tests/levels/
```
