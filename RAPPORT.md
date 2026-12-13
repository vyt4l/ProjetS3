# Rapport de projet – Robot de livraison

## Membres du groupe

- Nom, prénom : `[À compléter : Prénom Nom]`
- Nom, prénom : `[À compléter : Prénom Nom]`
- Nom, prénom : `[À compléter : Prénom Nom]`

> **Note avant dépôt :** le fichier `LISEZ_MOI.md` et le modèle `RAPPORT.md` mentionnent un groupe de trois membres et le nom de fichier `RAPPORT.md`, tandis que `sujet_robot.pdf` (p. 1 et p. 8) évoque un groupe de quatre membres et `rapport.md` à la racine de l'archive ZIP. Ajoutez une quatrième ligne ci-dessus si votre groupe comporte quatre membres, et vérifiez la casse attendue pour le nom du fichier (`RAPPORT.md` ou `rapport.md`) selon les consignes finales de dépôt.

## 1. Présentation et état du projet

Ce projet implémente en Java 21 le jeu console **Robot de livraison**, dans lequel un robot autonome doit récupérer l'ensemble des colis d'une grille rectangulaire et les livrer dans des zones de livraison tout en gérant son énergie, des stations de recharge, des clés et des portes verrouillées.

### État d'avancement

L'ensemble des fonctionnalités demandées par `sujet_robot.pdf` et `CONTRAT.md` est réalisé et testé :

- **Jeu jouable en console (mode interactif)** : affichage de la grille, du tableau de bord du robot, du détail de la case courante et de la légende ; exécution des déplacements, du ramassage (colis et/ou clé), de la livraison et de l'ouverture de portes ; commandes d'aide, de réinitialisation et de sortie propre.
- **Chargement et validation stricte de niveaux JSON** : lecture de fichiers UTF-8 externes sans modification, vérification complète de la structure et des invariants métier avant construction du modèle.
- **Solveur optimal par recherche en largeur (BFS) et rejeu** : recherche d'une suite d'actions de longueur minimale, gestion des cas insolubles et d'une limite de ressources documentée (`200 000` états explorés par défaut), et rejeu automatique (`rejouer`) ou pas à pas (`rejouer pas`) dans le mode interactif.
- **Conformité complète au contrat CLI** : prise en charge des trois modes (interactif, `--test` et `--solve`), sortie JSON unique sur `stdout` pour les modes automatisés, erreurs exclusivement sur `stderr` avec code de sortie non nul.

### Environnement technique, compilation et lancement

- **Version de Java** : **Java 21** (compilation avec `javac --release 21 -encoding UTF-8 -Xlint:all`, produisant 0 erreur, 0 avertissement et 38 fichiers `.class` projet en bytecode Java 21, `major version: 65`).
- **Dépendance externe** : **Gson 2.10.1** (`lib/gson.jar`, SHA-1 `b3add478d4382b78ea20b1671390a858002feb6c`), empaquetée directement dans le JAR autonome `robot.jar` (sans Maven ni Gradle).
- **Compilation et assemblage du JAR autonome** :

```bash
bash ./construire.sh
# ou via le Makefile :
make
```

- **Exemples de lancement sur le niveau inclus `levels/01_premiere_livraison.json`** :

```bash
# 1. Mode interactif (clavier)
java -jar robot.jar levels/01_premiere_livraison.json

# 2. Mode --test (rejeu d'actions JSON sur stdin -> état JSON sur stdout)
printf '%s\n' '{"actions":["DROITE","RAMASSER","DROITE","DEPOSER"]}' \
  | java -jar robot.jar levels/01_premiere_livraison.json --test

# 3. Mode --solve (recherche BFS minimale -> résultat JSON sur stdout)
java -jar robot.jar levels/01_premiere_livraison.json --solve
```

- **Commandes interactives, solveur et rejeu** : en mode interactif, le joueur déplace le robot (`z`/`s`/`q`/`d` ou `haut`/`bas`/`gauche`/`droite`), ramasse (`r`/`ramasser`), dépose (`p`/`deposer`), ouvre une porte voisine (`oz`/`os`/`oq`/`od` ou `ouvrir <direction>`), réinitialise (`recommencer`), affiche l'aide (`aide`) ou quitte (`quitter`). Le solveur se lance par `resoudre` (ou `solve`) et la solution se rejoue depuis l'état initial via `rejouer` (continu) ou `rejouer pas` (étape par étape). Le tableau détaillé des commandes et alias figure dans `README.md`.

### Limites connues (synthèse)

Le programme ne comporte aucune fonctionnalité obligatoire incomplète. Trois limites techniques connues sont documentées en section 8 : le plafond par défaut du solveur à `200 000` états dépilés, la tolérance syntaxique de `JsonParser.parseString` dans Gson 2.10.1 sur certaines extensions hors RFC 8259 (commentaires, clés sans guillemets, guillemets simples) et l'absence de détection automatique d'impasse durant une partie manuelle (explicitement facultative dans le sujet).

## 2. Conception et responsabilités

### Séparation Modèle / Vue / Contrôleur et architecture par packages

L'architecture sépare strictement la logique métier (`modele`), la persistance/sérialisation (`io`), la recherche de solution (`solveur`), l'affichage (`vue`), l'interaction clavier (`controleur`) et le point d'entrée CLI (`Main`). En particulier, le package `modele` n'effectue aucune lecture sur `System.in`, aucun affichage sur `System.out`/`System.err` et ne dépend d'aucune bibliothèque JSON.

```mermaid
flowchart TD
    Main["Main (CLI)"] --> IO["io (JSON & construction)"]
    Main --> Modele["modele (état & règles)"]
    Main --> Solveur["solveur (BFS)"]
    Main --> Vue["vue (affichage console)"]
    Main --> Controleur["controleur (boucle interactive)"]
    Controleur --> Modele
    Controleur --> Vue
    Controleur --> Solveur
    Controleur --> IO
    Vue --> Modele
    Solveur --> Modele
    IO --> Modele
```

### Principales classes et responsabilités

| Package | Classe / type | Responsabilité principale |
|---|---|---|
| *(racine)* | `Main` | Analyse les arguments CLI (`interactif`, `--test`, `--solve`), charge le niveau, instancie `Jeu`, exécute le mode demandé et normalise les codes de sortie (`0`, `1`, `2`). |
| `modele` | `Jeu` | Encapsule l'état complet d'une partie (`nomNiveau`, `grille`, `robot`, `nombreInitialColis`, `colisLivres`), applique toutes les règles via `executer(Action)` et fournit `copieIndependante()`. |
| `modele` | `Grille` | Représente la matrice `CaseTerrain[][]` et les collections d'objets au sol (`colisAuSol`, `clesAuSol`), garantit l'encapsulation par copies défensives et expose `ouvrirCase(Position)` au package. |
| `modele` | `CaseTerrain` et sous-classes (`Sol`, `Mur`, `ZoneLivraison`, `StationRecharge`, `Porte`) | Hiérarchie scellée décrivant les comportements polymorphes de chaque type de case (`estFranchissable`, `apresEntree`, `estZoneLivraison`, `estPorteOuverte`, `ouvrir`, `copieIndependante`). |
| `modele` | `Robot` | Gère la position, l'énergie courante et maximale, l'unique emplacement privé `colisPorte` (`prendre`, `deposer`) et le compteur de clés illimité (`ajouterCle`, `consommerCle`). |
| `modele` | `Position`, `Direction`, `Colis` | Types valeur immuables : `record Position(int ligne, int colonne)` (`Comparable`, méthode `voisine`), `enum Direction` portant `deltaLigne`/`deltaColonne`, et `record Colis(int identifiant)`. |
| `modele` | `Action` et records (`Deplacer`, `Ramasser`, `Deposer`, `Ouvrir`) | Interface scellée modélisant l'ensemble fermé des actions du jeu. |
| `io` | `ChargeurNiveau`, `NiveauData`, `ConstructeurJeu` | Lecture UTF-8 et validation stricte du JSON de niveau, stockage immuable dans `NiveauData`, puis instanciation des objets métier (`Grille`, `Robot`, `Jeu`). |
| `io` | `ConvertisseurAction`, `LecteurActions`, `FormateurJson`, `EtatJeuJson`, `ResultatResolutionJson` | Conversion bidirectionnelle des 10 noms d'actions canoniques, lecture/validation de `{"actions":[...]}` sur `stdin`, et sérialisation JSON conforme à `CONTRAT.md`. |
| `solveur` | `Solveur`, `EtatSolveur`, `ResultatResolution`, `StatutResolution` | Recherche en largeur (BFS) bornée, instantané d'état immuable pour la déduplication, statuts (`solution`, `aucune_solution`, `limite`) et résultat immuable. |
| `vue` | `VueConsole` | Rendu console de la grille, du tableau de bord, de la description de la case sous le robot, de l'aide, du résumé du solveur et des étapes de rejeu. |
| `controleur` | `ControleurConsole` | Boucle de lecture des commandes utilisateur, normalisation/traduction en `Action`, réinitialisation (`recommencer`) et pilotage du solveur et du rejeu (`rejouer`, `rejouer pas`). |

### Représentation séparée du terrain, des objets et du robot

Conformément aux consignes du sujet, le modèle ne manipule pas une grille de caractères :

1. **Terrain (`CaseTerrain[][] cases` dans `Grille`)** : chaque cellule contient une instance typée de `CaseTerrain` (`Sol`, `Mur`, `ZoneLivraison`, `StationRecharge` ou `Porte`). Le terrain représente uniquement la structure fixe du niveau et l'état d'ouverture des portes.
2. **Objets au sol (`Map<Position, Colis> colisAuSol` et `Set<Position> clesAuSol` dans `Grille`)** : les colis et les clés sont stockés indépendamment du terrain. Cette séparation permet naturellement à un colis et une clé de coexister sur une même case (affichée `@` dans `VueConsole`), ou à un colis de reposer sur une `ZoneLivraison`. Les accesseurs (`positionsColisAuSol()`, `positionsClesAuSol()`, `positionsPortesOuvertes()`) renvoient des copies non modifiables (`Collections.unmodifiableSet`).
3. **Robot (`Robot` détenu par `Jeu`)** : le robot n'est pas stocké dans la grille ; sa position, son énergie, son colis porté (champ privé `private Colis colisPorte`, garantissant la limite d'un seul colis) et son nombre de clés sont encapsulés dans `Robot`. Aucun champ statique n'est utilisé pour l'état de la partie, ce qui autorise l'existence simultanée de plusieurs instances indépendantes de `Jeu`.

## 3. Héritage, polymorphisme et actions

### Hiérarchie des cases du terrain (`CaseTerrain`)

La hiérarchie est définie par la classe abstraite scellée `CaseTerrain` (`src/modele/CaseTerrain.java`) :

```java
public abstract sealed class CaseTerrain permits Sol, Mur, ZoneLivraison, StationRecharge, Porte
```

Chaque sous-classe redéfinit uniquement les comportements qui la caractérisent :

| Méthode de `CaseTerrain` | Comportement par défaut | Redéfinitions concrètes |
|---|---|---|
| `estFranchissable()` *(abstraite)* | — | `Sol`, `ZoneLivraison`, `StationRecharge` → `true` ; `Mur` → `false` ; `Porte` → retourne le champ `ouverte`. |
| `apresEntree(Robot robot)` | Aucun effet | `StationRecharge` → appelle `robot.recharger()` (ramène l'énergie à `energieMax`). |
| `estZoneLivraison()` | `false` | `ZoneLivraison` → `true`. |
| `estPorteOuverte()` | `false` | `Porte` → retourne `ouverte`. |
| `ouvrir()` | `false` | `Porte` → si `!ouverte`, passe `ouverte = true` et retourne `true`, sinon `false`. |
| `copieIndependante()` *(abstraite)* | — | `Sol`, `Mur`, `ZoneLivraison`, `StationRecharge` → retournent `this` (immuables) ; `Porte` → retourne `new Porte(ouverte)`. |

### Appel polymorphe effectif lors d'un déplacement

Voici la méthode `executerDeplacement` telle qu'elle figure dans `src/modele/Jeu.java` (lignes 78 à 94) :

```java
    private boolean executerDeplacement(Direction direction) {
        if (robot.energie() <= 0) {
            return false;
        }
        Position destination = robot.position().voisine(direction);
        if (!grille.estDansLimites(destination)) {
            return false;
        }
        CaseTerrain cible = grille.caseA(destination);
        if (!cible.estFranchissable()) {
            return false;
        }
        robot.deplacerVers(destination);
        robot.consommerEnergie();
        cible.apresEntree(robot);
        return true;
    }
```

Commentaire de conception :
- **Sorties anticipées** : chaque précondition (énergie disponible, limites de la grille, franchissabilité) est vérifiée en tête de méthode, évitant les conditions imbriquées et garantissant qu'un déplacement impossible ne consomme ni énergie ni mouvement.
- **Liaison dynamique sans `instanceof`** : l'appel `cible.estFranchissable()` délègue au type réel de la case (`Mur` bloque, `Porte` consulte son état `ouverte`, les autres autorisent l'entrée). Après déplacement et paiement d'une unité d'énergie, l'appel polymorphe `cible.apresEntree(robot)` déclenche automatiquement `robot.recharger()` si et seulement si la cible est une `StationRecharge`, sans aucun test de type.
- **Ordre des règles respecté** : `consommerEnergie()` précède `apresEntree(robot)`. Ainsi, un robot disposant de `1` point d'énergie peut entrer sur une `StationRecharge` (paie `1` → passe à `0` → recharge à `energieMax`), tandis qu'à énergie `0`, le garde-fou initial `robot.energie() <= 0` interdit l'entrée.

### Représentation des actions et `switch` avec pattern matching (Java 21)

Les actions sont modélisées par une interface scellée (`src/modele/Action.java`) implémentée par quatre `record` :

- `Deplacer(Direction direction)` (vérifie `direction != null` dans son constructeur compact) ;
- `Ramasser()` ;
- `Deposer()` ;
- `Ouvrir(Direction direction)` (vérifie `direction != null` dans son constructeur compact).

L'aiguillage central s'effectue dans `Jeu.executer(Action)` (`src/modele/Jeu.java`, lignes 68 à 76) au moyen d'une expression `switch` avec filtrage par motif et déconstruction de records :

```java
    public boolean executer(Action action) {
        Objects.requireNonNull(action, "L'action ne doit pas être nulle.");
        return switch (action) {
            case Deplacer(var direction) -> executerDeplacement(direction);
            case Ramasser ramasser -> executerRamassage();
            case Deposer deposer -> executerDepot();
            case Ouvrir(var direction) -> executerOuverture(direction);
        };
    }
```

Parce que `Action` est `sealed` et n'autorise que ces quatre records, le compilateur Java 21 vérifie l'exhaustivité du `switch` sans clause `default` : l'ajout d'une nouvelle action imposerait sa prise en charge dans `Jeu.executer` ainsi que dans `ConvertisseurAction.versNom(Action)`, qui utilise le même `switch` exhaustif pour convertir les actions vers les chaînes JSON du contrat. Par ailleurs, `VueConsole` emploie également un `switch` exhaustif sur la hiérarchie scellée `CaseTerrain` (`symboleTerrain` et `descriptionCaseActuelle`).

### Conversion des caractères du fichier JSON en objets du modèle

La conversion est découpée en deux étapes distinctes dans le package `io` afin de dissocier la syntaxe JSON de la construction du modèle :

1. **Lecture et validation (`ChargeurNiveau.charger(Path)`)** : le fichier est lu en UTF-8 puis analysé avec Gson (`JsonParser.parseString`). La méthode contrôle que la racine est un objet JSON, que `nom` est une chaîne non vide, que `energieMax` est un entier 32 bits strictement positif (validé par expression régulière `-?(0|[1-9][0-9]*)` et `BigInteger.intValueExact()`), et que `grille` est un tableau rectangulaire non vide de chaînes ne contenant que les symboles autorisés `#.RPDCKX` avec exactement un `R`, au moins un `P` et au moins un `D`. Elle retourne un `record NiveauData(String nom, int energieMax, List<String> grille)` immuable.
2. **Instanciation métier (`ConstructeurJeu.construire(NiveauData)`)** : un `AccumulateurGrille` parcourt chaque `(ligne, colonne)` et traduit le caractère via un `switch` :
   - `#` → `new Mur()`, `.` → `new Sol()`, `D` → `new ZoneLivraison()`, `C` → `new StationRecharge()`, `X` → `new Porte()` ;
   - `R` → place `new Sol()` sur le terrain et mémorise `positionRobot` ;
   - `P` → place `new Sol()` sur le terrain et ajoute un nouveau `Colis` (identifiant incrémenté à partir de `0`) dans `colisAuSol` ;
   - `K` → place `new Sol()` sur le terrain et ajoute la `Position` dans `clesAuSol`.
   Enfin, `ConstructeurJeu` vérifie les invariants et instancie `new Grille(...)`, `new Robot(positionRobot, donnees.energieMax())` puis `new Jeu(donnees.nom(), grille, robot)`.

## 4. Solveur

### Représentation d'un état (`EtatSolveur`)

Le solveur (`src/solveur/Solveur.java`) modélise l'état logique d'une partie par le record immuable `EtatSolveur` (`src/solveur/EtatSolveur.java`) :

- `Position positionRobot` : coordonnées courantes du robot ;
- `int energie` : énergie restante ;
- `boolean colisPorte` : indique si le robot transporte actuellement un colis ;
- `int colisLivres` : nombre de colis déjà livrés ;
- `int cles` : nombre de clés portées ;
- `Set<Position> colisAuSol` : ensemble immuable des positions des colis restants au sol ;
- `Set<Position> clesAuSol` : ensemble immuable des positions des clés restantes au sol ;
- `Set<Position> portesOuvertes` : ensemble immuable des positions des portes ouvertes.

Le constructeur compact copie défensivement chaque ensemble (`Collections.unmodifiableSet`), rejette tout élément `null` et tout compteur négatif. La méthode fabrique `EtatSolveur.depuisJeu(Jeu)` capture cet instantané sans exposer l'état interne mutable de `Jeu`. Comme `EtatSolveur` est un `record` et que `Set.equals` / `Set.hashCode` comparent les ensembles par contenu indépendamment de l'ordre d'itération, deux parties dans exactement la même situation logique produisent des `EtatSolveur` égaux avec le même code de hachage.

### Construction des successeurs, déduplication et reconstruction du chemin

La recherche en largeur (`Solveur.resoudre(Jeu)`) utilise trois structures classiques :

1. **File FIFO de frontière** : `ArrayDeque<NoeudFile> file`, où `NoeudFile(EtatSolveur etat, Jeu jeu)` associe l'instantané logique à la copie `Jeu` correspondante. Dès qu'un nœud est dépilé et ses voisins générés, sa référence `Jeu` n'est plus retenue, limitant l'empreinte mémoire de `Jeu` à la seule frontière courante.
2. **Ensemble des états déjà rencontrés** : `Set<EtatSolveur> visites = new HashSet<>()`. L'état initial est inséré avant la boucle, puis chaque successeur est testé avec `visites.add(etatSuivant)` **au moment de sa découverte** (avant mise en file), évitant d'enfiler plusieurs fois un même état.
3. **Table des prédécesseurs** : `Map<EtatSolveur, Transition> predecesseurs = new HashMap<>()`, où `Transition(EtatSolveur precedent, Action action)` mémorise l'état parent et l'action ayant produit le nouvel état.

Pour chaque nœud dépilé (`etatsExplores++`), le solveur teste d'abord `courant.jeu().estGagne()`. Comme la recherche en largeur explore les états par nombre croissant d'actions, le premier état gagnant dépilé garantit une suite d'actions **minimale**. `reconstruireChemin` remonte alors `predecesseurs` jusqu'à l'état initial, inverse la liste avec `Collections.reverse(chemin)` et retourne `List.copyOf(chemin)`.

Sinon, `explorerVoisins` essaie successivement les 10 actions de la liste fixe `ACTIONS_POSSIBLES` (`Deplacer` dans les 4 directions, `Ramasser`, `Deposer`, `Ouvrir` dans les 4 directions). Si une action échoue (`executer` retourne `false`), aucun état n'est produit. Si la file se vide sans état gagnant, le solveur retourne `ResultatResolution.aucuneSolution(etatsExplores)`.

### Partage des règles et indépendance entre états explorés

Le solveur ne réimplémente aucune règle du jeu : pour chaque action candidate dans `explorerVoisins` (`src/solveur/Solveur.java`, lignes 113 à 116), il exécute :

```java
Jeu suivant = courant.jeu().copieIndependante();
if (!suivant.executer(action)) {
    continue;
}
```

C'est donc la même méthode `Jeu.executer(Action)` qui régit le mode interactif, le mode `--test`, la recherche BFS et le rejeu de la solution.

Deux états explorés ne se modifient jamais mutuellement car `Jeu.copieIndependante()` effectue une **copie profonde complète** :
- `Robot.copieIndependante()` crée une nouvelle instance de `Robot` avec sa position, son énergie, son colis porté et son compteur de clés ;
- `Grille.copieIndependante()` alloue une nouvelle matrice `CaseTerrain[][]`, copie chaque case par polymorphisme via `CaseTerrain.copieIndependante()` (instanciant une nouvelle `Porte(ouverte)` pour chaque porte et réutilisant `this` pour les cases immuables), et duplique les collections `colisAuSol` (`new HashMap<>`) et `clesAuSol` (`new HashSet<>`).

De plus, `Solveur.resoudre` commence par copier `jeuInitial.copieIndependante()`, garantissant que l'instance passée par l'appelant (par exemple `ControleurConsole`) reste intacte.

### Limite de ressources

Le solveur applique par défaut un plafond de **`Solveur.LIMITE_ETATS_DEFAUT = 200_000`** états distincts dépilés (configurable via `new Solveur(int limiteEtats)`). Tant que la file est non vide, si `etatsExplores >= limiteEtats` avant le dépilement suivant, la recherche s'arrête proprement et retourne `ResultatResolution.limite(etatsExplores)` (`{"statut":"limite","actions":[],"etatsExplores":200000}`, code de sortie `0`).

### Résultats obtenus sur les 8 niveaux officiels

Mesures obtenues via `java -jar robot.jar levels/<fichier> --solve` et vérifiées en aller-retour par `--test` :

| Niveau | Résultat | Longueur de la solution | États explorés | Remarques |
|---|---|---:|---:|---|
| `01_premiere_livraison.json` (*Première livraison*) | `solution` | 4 | 14 | `DROITE, RAMASSER, DROITE, DEPOSER` ; énergie finale `4/6`. |
| `02_deux_colis.json` (*Deux colis*) | `solution` | 12 | 133 | Deux allers-retours (un seul colis porté à la fois) ; énergie finale `4/12`. |
| `03_recharge.json` (*Recharge*) | `solution` | 6 | 14 | Entrée sur `C` à énergie `1` (recharge à `3/3`) puis livraison ; énergie finale `1/3`. |
| `04_porte.json` (*Clé et porte*) | `solution` | 8 | 37 | Collecte de `K`, ouverture de `X` en `[1, 3]`, livraison ; énergie finale `4/8`. |
| `05_murs.json` (*Un détour*) | `solution` | 10 | 65 | Contournement des murs par le bas vers `P` puis remontée vers `D` ; énergie finale `8/16`. |
| `06_portes_recharge.json` (*Deux clés*) | `solution` | 14 | 71 | Enchaînement de 2 clés, 2 recharges et 2 portes (`[1, 4]`, `[1, 7]`) ; énergie finale `2/5`. |
| `07_inaccessible.json` (*Colis inaccessible*) | `aucune_solution` | 0 | 1 | Robot entouré de murs : aucun déplacement possible, 1 seul état dépilé (énergie `8/8`). |
| `08_livraisons_multiples.json` (*Même destination*) | `solution` | 12 | 285 | Deux colis livrés successivement sur la même zone `D` en `[2, 4]` ; énergie finale `12/20`. |

## 5. Tests et validation

La validation repose sur trois niveaux complémentaires, tous exécutables automatiquement :

1. **Script officiel `verifier_exemple.py`** : vérifie le contrat minimal sur `01_premiere_livraison.json` (`Mode --test : OK`, `Mode --solve : OK`).
2. **Tests unitaires Java autonomes (`tests/TestsUnitaires.java`)** : compilés sans framework externe avec `--release 21 -Xlint:all -Werror`, **17/17 groupes réussis** couvrant toutes les règles du modèle, les cas limites (énergie 0, recharge multiple, `P`+`K` simultanés, colis sur `D`, portes dans les 4 directions), l'encapsulation défensive (`Grille.caseA`, ensembles non modifiables, `copieIndependante`), les invariants de `EtatSolveur`, le solveur BFS (optimalité, exactitude de `etatsExplores`, frontière de `limite`), la couche `io` et la simulation en mémoire de `ControleurConsole` et `VueConsole`.
3. **Suite de bout en bout et adversariale (`tests/tester_contrat.py`, via `make test`)** : **115/115 vérifications réussies**, incluant la compilation stricte de `src/`, les 17 groupes de `TestsUnitaires`, les 8 niveaux officiels en aller-retour `--solve`/`--test`, 5 niveaux synthétiques dédiés dans `tests/levels/`, l'exécution hors-arbre depuis `/tmp`, 54 cas de niveaux invalides ou inaccessibles, 23 entrées `stdin` invalides pour `--test`, 9 invocations CLI invalides, 6 sessions interactives automatisées par tubes, et le contrôle SHA-256 des 8 niveaux officiels.

### Tableau récapitulatif de tests significatifs

| Test | Niveau et actions | Résultat attendu | Résultat obtenu |
|---|---|---|---|
| Exemple officiel (`--test`) | `levels/01_premiere_livraison.json` ; `["DROITE","RAMASSER","DROITE","DEPOSER"]` | `position:[1,3]`, `energie:4`, `colisPorte:false`, `colisAuSol:[]`, `colisLivres:1`, `gagne:true`, code `0` | Conforme (`verifier_exemple.py` : `Mode --test : OK`, sortie JSON exacte) |
| Actions impossibles sans effet ni coût (`--test`) | `levels/04_porte.json` ; murs (`HAUT`,`GAUCHE`,`BAS`), `RAMASSER` vide, `DEPOSER` vide, `OUVRIR_DROITE` sans clé, puis `DROITE`, `RAMASSER`, `OUVRIR_HAUT`, `OUVRIR_GAUCHE`, `OUVRIR_DROITE` ×2 | Seuls `DROITE`, `RAMASSER` (clé) et la 1re `OUVRIR_DROITE` réussissent : `position:[1,2]`, `energie:7`, `cles:0`, `portesOuvertes:[[1,3]]`, `gagne:false` | Conforme : `{"position":[1,2],"energie":7,"colisPorte":false,"colisAuSol":[[1,4]],"colisLivres":0,"cles":0,"clesAuSol":[],"portesOuvertes":[[1,3]],"gagne":false}` |
| Sorties hors limites sans murs de bordure (`--test`) | `tests/levels/sans_murs_bordure.json` (2×3, `energieMax:4`) ; `["HAUT","GAUCHE","DROITE","DROITE","BAS","DROITE","BAS"]` | Les 4 sorties hors grille sont ignorées sans coût ; seuls 3 pas internes réussissent : `position:[1,2]`, `energie:1`, `gagne:false` | Conforme : `position:[1,2]`, `energie:1`, `colisAuSol:[[0,1]]`, `gagne:false` |
| `RAMASSER` et `OUVRIR` à énergie 0 + blocage déplacement (`--test`) | `tests/levels/energie_zero_actions.json` (`energieMax:3`) ; `["BAS","BAS","DROITE","RAMASSER","OUVRIR_DROITE","DROITE"]` | Arrivée sur `K` en `[3,2]` à énergie `0`, prise de clé et ouverture de `[3,3]` réussies, puis `DROITE` vers porte ouverte bloqué à énergie `0` | Conforme : `position:[3,2]`, `energie:0`, `cles:0`, `portesOuvertes:[[3,3]]`, `gagne:false` |
| Livraison (`DEPOSER`) à énergie 0 (`--solve` + `--test`) | `tests/levels/energie_zero_actions.json` (`energieMax:3`) ; solution BFS en 7 actions (`BAS, DROITE, DROITE, RAMASSER, HAUT, DROITE, DEPOSER`) | Recharge sur `C` (`[2,2]`), prise de `P`, arrivée sur `D` (`[1,4]`) à énergie `0`, puis `DEPOSER` réussit et gagne la partie | Conforme : `statut:"solution"`, 7 actions, `etatsExplores:51` ; rejeu `--test` donne `position:[1,4]`, `energie:0`, `colisLivres:1`, `gagne:true` |
| Ramassage simultané `P` + `K` sur une même case (unitaire) | `TestsUnitaires.testerRamassageColisEtCleSimultanes` : grille en mémoire avec colis et clé sur `(0,1)` (mains vides) puis `(0,2)` (en portant déjà un colis) | Mains vides : 1 seul `Ramasser` prend colis + clé ; mains pleines : prend uniquement la clé et laisse le second colis au sol | Conforme (`[OK] Ramassage simultane colis et cle sur meme case`) |
| Station de recharge à énergie 1 (visites multiples) vs énergie 0 (unitaire) | `TestsUnitaires.testerStationRechargeEnergieUnEtMultiple` (`energieMax:2`) et `testerStationRechargeEnergieZero` (`energieMax:1`) | À énergie `1` : entrée sur `C` réussit et recharge à `2/2` (y compris lors d'une 2e visite) ; à énergie `0` : entrée sur `C` refusée, position et énergie `0` inchangées | Conforme (`[OK]` sur les deux groupes unitaires) |
| Solveur BFS optimal, insoluble et limite exacte (`--solve` + unitaire) | `06_portes_recharge.json`, `07_inaccessible.json`, `tests/levels/piege_energie_insoluble.json`, et `TestsUnitaires` (`Solveur(limite)` sur corridor `RPD`) | `06` : 14 actions (`71` états) ; `07` : `aucune_solution` (`1` état) ; `piege_energie_insoluble` : `aucune_solution` (`9` états) ; `RPD` : `LIMITE` à `7` états, `SOLUTION` à `8` états | Conforme sur tous les niveaux et sur les bornes exactes `limite - 1` / `limite` |
| Rejet strict des erreurs JSON, `stdin` et CLI | 54 niveaux invalides/inexistants (`energieMax: 4.0`, `1e2`, `0`, 2 robots, UTF-8 invalide…), `--test` avec `{"actions":["droite"]}`, CLI `--inconnu` | Code de sortie non nul (`1` ou `2`), `stdout` strictement vide, diagnostic explicite sur `stderr` | Conforme (54/54 niveaux, 23/23 `stdin`, 9/9 CLI ; ex. `Erreur : Action inconnue : droite`, code `1` ; `Utilisation : ...`, code `2`) |
| Session interactive complète avec solveur et rejeu | `levels/01_premiere_livraison.json` ; saisie pipée : commande invalide, mur `z`, `aide`, `d`, `recommencer`, `resoudre`, `rejouer`, `rejouer pas` + `Entrée` + `x`, `quitter` | Messages clairs sans trace d'exception, solution en 4 actions affichée, rejeu jusqu'à `--- Étape 4/4 : DEPOSER ---`, interruption propre sur `x`, sortie code `0` | Conforme (`6/6` sessions interactives automatisées réussies dans `tester_contrat.py`) |

## 6. Difficultés rencontrées

### 1. Isolation profonde des états du solveur sans `instanceof` (`Porte` mutable et `Grille.caseA`)

Parmi les cinq sous-classes de `CaseTerrain`, `Porte` est la seule à posséder un état mutable (`private boolean ouverte`). Un piège classique en recherche en largeur consiste à copier le tableau `CaseTerrain[][]` par référence, ou à exposer directement la référence interne dans `Grille.caseA(Position)` : une porte ouverte dans une branche du BFS (ou mutée par un appelant externe) se retrouverait alors ouverte dans d'autres états.

**Solution retenue :** nous avons ajouté la méthode polymorphe abstraite `copieIndependante()` dans `CaseTerrain`. Les quatre types immuables (`Sol`, `Mur`, `ZoneLivraison`, `StationRecharge`) retournent simplement `this` sans allocation superflue, tandis que `Porte` retourne `new Porte(ouverte)`. `Grille` s'appuie sur cette méthode dans son constructeur, dans `copieIndependante()` et dans `caseA(Position)` (copie défensive), sans jamais recourir à `instanceof`. En contrepartie, l'ouverture effective d'une porte par le jeu passe par une méthode package-private dédiée, `Grille.ouvrirCase(Position)`, qui délègue directement à `cases[ligne][colonne].ouvrir()`.

### 2. Validation stricte des types JSON, portabilité bytecode Java 21 et packaging fat-JAR

Deux contraintes d'intégration se sont présentées autour de Gson et de la construction de `robot.jar` :

- **Coercitions implicites de Gson :** sur un champ numérique, Gson peut convertir silencieusement `"4"`, `4.0`, `1e2`, voire tronquer un débordement lors d'un appel direct à `getAsInt()`. Pour respecter strictement `CONTRAT.md`, `ChargeurNiveau` contrôle explicitement `isString()` sur les champs textuels et valide `energieMax` via `valeur.isNumber()`, l'expression régulière `-?(0|[1-9][0-9]*)` et `new BigInteger(texte).intValueExact()` (avec `energieMax > 0`). De même, `LecteurActions` vérifie que chaque élément du tableau `actions` est bien une chaîne primitive avant appel à `ConvertisseurAction.depuisNom`.
- **Portabilité Java 21 et JAR autonome :** sur une machine où le `javac` système peut être d'une autre version (par exemple JDK 17 par défaut avec un JDK 27 installé dans `/usr/lib/jvm`), compiler sans option cible produirait un bytecode illisible sous Java 21. De plus, l'inclusion de `lib/gson.jar` dans un fat-JAR nécessite de retirer les métadonnées conflictuelles (`META-INF/MANIFEST.MF`, `META-INF/versions`, `module-info.class` et signatures `*.SF`/`*.RSA`/`*.DSA`/`*.EC`). `construire.sh` (et `Makefile`) détectent donc automatiquement un JDK ≥ 21 supportant `--release 21`, compilent avec `-encoding UTF-8 -Xlint:all`, nettoient les métadonnées extraites de Gson et génèrent un `robot.jar` dont les 38 classes du projet sont toutes en bytecode Java 21 (`major version: 65`).

### 3. Sémantique exacte de `etatsExplores` et frontière entre `limite` et `aucune_solution`

`CONTRAT.md` impose que `etatsExplores` compte le nombre exact d'états distincts dépilés de la file, **état gagnant inclus** (donc au moins `1`), et que `limite` ne soit renvoyé que si la recherche est interrompue avant sa conclusion. Une vérification mal placée (par exemple après le dépilement ou en comptant les états enfilés plutôt que dépilés) peut soit fausser le compteur, soit retourner `limite` alors que la file vient précisément de se vider (niveau insoluble conclu au dernier état autorisé) ou que le dernier état dépilé est gagnant.

**Solution retenue :** dans `Solveur.resoudre`, le test `if (etatsExplores >= limiteEtats)` s'effectue **à l'intérieur** de `while (!file.isEmpty())` et **avant** `file.poll()`, puis `etatsExplores++` est exécuté immédiatement après le dépilement et avant `if (courant.jeu().estGagne())`. Ainsi :
- si la file est vide après le `limite`-ième état, la boucle se termine normalement et renvoie `aucune_solution` ;
- si le `limite`-ième état est gagnant, il est dépilé et renvoie `solution` ;
- si la file reste non vide après `limite` dépilements sans victoire, la recherche renvoie `limite`.
Ce comportement aux bornes exactes (`limite - 1` vs `limite`) est vérifié par des tests dédiés dans `TestsUnitaires.java`.

## 7. Organisation du groupe

### Organisation générale

`[À compléter par l'équipe : décrire la répartition du travail, la méthode de coordination, les outils utilisés (Git, réunions, revues de code) et la manière dont chaque membre s'est approprié l'ensemble du projet.]`

### Contribution individuelle de chaque membre

- **`[À compléter : Prénom Nom — Membre 1]`** : `[À compléter : contributions détaillées]`
- **`[À compléter : Prénom Nom — Membre 2]`** : `[À compléter : contributions détaillées]`
- **`[À compléter : Prénom Nom — Membre 3]`** : `[À compléter : contributions détaillées]`

> **Note :** ajoutez une quatrième entrée si votre groupe comprend quatre membres conformément à `sujet_robot.pdf`.

## 8. Bilan et limites

### Bilan

Le projet répond à l'intégralité du cahier des charges (`sujet_robot.pdf` et `CONTRAT.md`) avec une séparation claire des responsabilités, une compilation propre sans aucun avertissement (`-Xlint:all -Werror` en Java 21) et une validation automatisée de **115/115 vérifications** (dont les 17 groupes unitaires Java et les 8 niveaux officiels résolus de façon optimale).

### Limites connues

1. **Complexité combinatoire du BFS et plafond de `200 000` états** : le solveur en largeur garantit l'optimalité en nombre d'actions, mais le nombre d'états croît exponentiellement avec le nombre de colis, de clés, de portes et de cycles de recharge. Le plafond `LIMITE_ETATS_DEFAUT = 200_000` protège la mémoire (d'autant que chaque `NoeudFile` de la frontière conserve sa copie `Jeu`) et garantit un arrêt propre avec le statut `"limite"`, au prix d'une impossibilité de conclure sur des grilles artificiellement gigantesques.
2. **Tolérance syntaxique de Gson 2.10.1 (`JsonParser.parseString`)** : bien que `ChargeurNiveau` et `LecteurActions` rejettent strictement les mauvais types, les virgules finales, les jetons après l'objet racine et les nombres non entiers, `JsonParser.parseString` active en interne un `JsonReader` permissif (*lenient*) qui tolère quelques extensions hors RFC 8259 (commentaires `//` ou `/* ... */`, clés sans guillemets, chaînes entre apostrophes).
3. **Détection des blocages en partie manuelle** : conformément au sujet où elle est facultative, aucune détection automatique d'impasse (ex. énergie à `0` loin de `D` et sans action utile) n'est exécutée après chaque coup manuel ; le joueur dispose toutefois à tout moment des commandes `resoudre`, `recommencer` et `quitter`.

### Améliorations possibles

- **Nouveaux types de terrain par polymorphisme** : l'architecture basée sur `CaseTerrain` permet d'ajouter facilement des cases spécialisées (téléporteur, zone coûteuse en énergie, porte à interrupteur) en ajoutant une sous-classe sans modifier la logique générale de `Jeu.executerDeplacement`.
- **Solveur heuristique (A\*) et reconstruction légère** : pour résoudre des niveaux dépassant le seuil BFS, une recherche A\* avec heuristique admissible (distances de Manhattan entre robot, colis et zones `D`) ou un stockage plus compact des états en frontière réduirait fortement le nombre d'états explorés et la mémoire consommée.
- **Analyse JSON strictement RFC 8259** : remplacer `JsonParser.parseString` par un `JsonReader` configuré en mode strict (`setLenient(false)`) suivie de la vérification `peek() == JsonToken.END_DOCUMENT`.
- **Ergonomie console étendue** : ajout d'une commande `annuler` (historique de copies `Jeu.copieIndependante()`) et d'une option pour résoudre depuis l'état courant plutôt que depuis l'état initial.

### Ce que le projet a permis d'apprendre

Ce projet a permis de mettre concrètement en pratique la conception orientée objet en Java 21 : séparation MVC stricte, polymorphisme comme alternative propre aux chaînes de `instanceof`, types algébriques modernes (`sealed`, `record` et `switch` exhaustif avec filtrage par motif), encapsulation défensive face au partage involontaire d'état mutable, conception d'un solveur BFS réutilisant exactement les règles du modèle, et mise en place d'une chaîne de tests automatisés garantissant la conformité à un contrat d'interface.
