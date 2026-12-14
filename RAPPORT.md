# Rapport de projet – Robot de livraison

## Membres du groupe

- Clément 1
- Clément 2
- Thomas
- Maxime

## 1. Présentation et état du projet

Ce projet implémente en **Java 21** le jeu en console **Robot de livraison**. Un robot doit ramasser tous les colis d'une grille rectangulaire et les livrer sur des zones de livraison tout en gérant son énergie, des stations de recharge, des clés et des portes fermées.

Toutes les fonctionnalités demandées sont implémentées et testées :
- mode interactif au clavier avec affichage de la grille, statut du robot, aide, réinitialisation et arrêt propre ;
- chargement et validation stricte de niveaux JSON externes (UTF-8, jamais modifiés) ;
- mode `--test` (lecture de `{"actions":[...]}` sur `stdin` et sortie de l'état final en JSON sur `stdout`) ;
- solveur optimal en nombre d'actions par recherche en largeur (`--solve`) et rejeu de la solution dans le mode interactif (`rejouer` / `rejouer pas`).

### Compilation et lancement

- **Version Java :** Java 21 (`javac --release 21 -encoding UTF-8 -Xlint:all`, 0 erreur, 0 avertissement).
- **Dépendance :** Gson 2.10.1 (`lib/gson.jar`), intégré dans le JAR autonome `robot.jar` sans Maven ni Gradle.
- **Construction :** `./construire.sh` ou `make`.
- **Exemples sur `levels/01_premiere_livraison.json` :**

```bash
java -jar robot.jar levels/01_premiere_livraison.json
printf '%s\n' '{"actions":["DROITE","RAMASSER","DROITE","DEPOSER"]}' \
  | java -jar robot.jar levels/01_premiere_livraison.json --test
java -jar robot.jar levels/01_premiere_livraison.json --solve
```

En mode interactif, les déplacements se font avec `z/s/q/d` (ou `haut/bas/gauche/droite`), `r` pour ramasser, `p` pour déposer, `oz/os/oq/od` pour ouvrir une porte, `resoudre` pour lancer le solveur et `rejouer` (ou `rejouer pas`) pour rejouer la solution étape par étape.

## 2. Conception et responsabilités

Le projet suit une séparation **Modèle / Vue / Contrôleur** découpée en packages :

| Package | Classes principales | Responsabilité |
|---|---|---|
| *(racine)* | `Main` | Analyse des options CLI (`interactif`, `--test`, `--solve`), lancement et gestion des codes de sortie (`0`, `1`, `2`). |
| `modele` | `Jeu`, `Grille`, `Robot`, `CaseTerrain` (`Sol`, `Mur`, `ZoneLivraison`, `StationRecharge`, `Porte`), `Action` (`Deplacer`, `Ramasser`, `Deposer`, `Ouvrir`), `Position`, `Direction`, `Colis` | État complet de la partie et exécution des règles. Aucune lecture clavier, aucun affichage console, aucune dépendance JSON. |
| `io` | `NiveauData`, `ChargeurNiveau`, `ActionsJson`, `FormateurJson` | Lecture/validation des fichiers JSON de niveau, conversion des 10 noms d'actions, lecture de `stdin` (`--test`) et formatage JSON (`--test`, `--solve`). |
| `solveur` | `Solveur`, `EtatSolveur`, `ResultatResolution`, `StatutResolution` | Recherche en largeur (BFS) réutilisant `Jeu` sans dupliquer les règles. |
| `vue` | `VueConsole` | Affichage texte de la grille, du statut, de l'aide, du résumé du solveur et des étapes de rejeu. |
| `controleur` | `ControleurConsole` | Boucle interactive, interprétation des saisies utilisateur, appel du modèle, de la vue et du solveur. |

### Représentation du terrain, des objets et du robot

Le terrain et les objets sont séparés dans le modèle (on ne manipule pas une grille de `char`) :
- **Terrain (`CaseTerrain[][]` dans `Grille`)** : chaque case est un objet (`Sol`, `Mur`, `ZoneLivraison`, `StationRecharge` ou `Porte`).
- **Objets au sol (`Map<Position, Colis>` et `Set<Position>` dans `Grille`)** : un colis et une clé peuvent coexister sur la même case, et les accesseurs renvoient des copies non modifiables (`Collections.unmodifiableSet`).
- **Robot (`Robot` dans `Jeu`)** : encapsule la position, l'énergie, l'unique colis porté (`private Colis colisPorte`, manipulé via `prendre`/`deposer`) et le compteur de clés. Aucun champ `static` mutable n'est utilisé.

## 3. Héritage, polymorphisme et actions

### Hiérarchie de terrain (`CaseTerrain`)

`CaseTerrain` est une classe abstraite scellée :

```java
public abstract sealed class CaseTerrain
        permits Sol, Mur, ZoneLivraison, StationRecharge, Porte
```

Chaque sous-classe redéfinit uniquement ce qui lui est propre :
- `estFranchissable()` : `true` pour `Sol`, `ZoneLivraison`, `StationRecharge` ; `false` pour `Mur` ; dépend de `ouverte` pour `Porte`.
- `apresEntree(Robot)` : ne fait rien par défaut ; redéfinie dans `StationRecharge` pour appeler `robot.recharger()`.
- `estZoneLivraison()` : `true` uniquement dans `ZoneLivraison`.
- `estPorteOuverte()`, `ouvrir()` et `copier()` : redéfinies dans `Porte` (les autres cases étant immuables, `copier()` renvoie simplement `this`).

### Exemple d'appel polymorphe pendant un déplacement

Extrait de `src/modele/Jeu.java` (aucun `instanceof`) :

```java
    private boolean deplacer(Direction dir) {
        if (robot.energie() <= 0) {
            return false;
        }
        Position ciblePos = robot.position().voisine(dir);
        if (!grille.estDansLimites(ciblePos)) {
            return false;
        }
        CaseTerrain cible = grille.caseA(ciblePos);
        if (!cible.estFranchissable()) { // appel polymorphe (Mur, Porte, etc.)
            return false;
        }
        robot.deplacerVers(ciblePos);
        robot.consommerEnergie();        // on paie 1 d'energie avant l'effet d'entree
        cible.apresEntree(robot);        // appel polymorphe (recharge si StationRecharge)
        return true;
    }
```

### Actions et `switch` exhaustif

Les actions sont modélisées par l'interface scellée `Action` (`Deplacer(Direction)`, `Ramasser()`, `Deposer()`, `Ouvrir(Direction)`). Le `switch` par filtrage de motif est utilisé dans `Jeu.executer(Action)` :

```java
    public boolean executer(Action action) {
        if (action == null) {
            throw new IllegalArgumentException("Action nulle.");
        }
        return switch (action) {
            case Deplacer(var dir) -> deplacer(dir);
            case Ramasser r -> ramasser();
            case Deposer d -> deposer();
            case Ouvrir(var dir) -> ouvrir(dir);
        };
    }
```

Un `switch` exhaustif est aussi utilisé dans `ActionsJson.versNom(Action)` et dans `VueConsole.symboleTerrain(CaseTerrain)` pour choisir le caractère affiché sans mélanger l'affichage dans le modèle.

### Passage du JSON aux objets du modèle

`ChargeurNiveau.charger(Path)` lit le fichier UTF-8 avec `JsonParser.parseString`, vérifie tous les types et invariants (chaîne `nom` non vide, entier strict `energieMax > 0` via `BigInteger.intValueExact()`, grille rectangulaire, symboles dans `#.RPDCKX`, 1 `R`, au moins 1 `P` et 1 `D`) et construit un `NiveauData`. Ensuite, `ChargeurNiveau.construireJeu(NiveauData)` convertit chaque caractère en `CaseTerrain` et place le robot, les colis et les clés dans `Grille` et `Robot`.

## 4. Solveur

Le solveur (`solveur.Solveur`) utilise une **recherche en largeur (BFS)** dans une file `ArrayDeque`, ce qui garantit de trouver une suite de longueur minimale en nombre d'actions (chaque action réussie compte pour 1, y compris celles qui coûtent 0 énergie).

- **État mémorisé (`EtatSolveur`)** : `record` immuable contenant `positionRobot`, `energie`, `colisPorte`, `colisLivres`, `cles`, `colisAuSol`, `clesAuSol` et `portesOuvertes`.
- **Successeurs et déduplication** : pour chaque état dépilé (incrémentant `etatsExplores`, état gagnant inclus), on teste les 10 actions dans un ordre fixe. Si une action réussit et que l'état obtenu n'est pas encore dans le `HashSet<EtatSolveur> visites`, on l'ajoute à la file et on enregistre `(etatPrecedent, action)` dans un `HashMap`.
- **Reconstruction du chemin** : dès qu'un état dépilé vérifie `estGagne()`, on remonte la table `parents` jusqu'à l'état initial puis on inverse la liste avec `Collections.reverse`.
- **Règles partagées et indépendance des branches** : le solveur n'implémente aucune règle de son côté ; il appelle `courant.jeu().copieIndependante()` puis `suivant.executer(action)`. Comme `copieIndependante()` duplique la grille, les portes (`Porte.copier()`), les objets au sol et le robot, deux branches ne peuvent jamais se modifier entre elles.
- **Limite de ressources** : la recherche s'arrête par défaut après `200 000` états dépilés (`statut = "limite"`).

### Résultats sur les 8 niveaux fournis

| Niveau | Résultat | Longueur de la solution | États explorés | Remarques |
|---|---|---:|---:|---|
| `01_premiere_livraison.json` | `solution` | 4 | 14 | Trajet direct (`DROITE, RAMASSER, DROITE, DEPOSER`), énergie finale 4/6 |
| `02_deux_colis.json` | `solution` | 12 | 133 | Deux colis livrés l'un après l'autre sur la même zone `D`, énergie finale 4/12 |
| `03_recharge.json` | `solution` | 6 | 14 | Passage obligé par `C` à énergie 1 puis recharge à 3, énergie finale 1/3 |
| `04_porte.json` | `solution` | 8 | 37 | Ramassage clé, ouverture de `X`, livraison, énergie finale 4/8 |
| `05_murs.json` | `solution` | 10 | 65 | Contournement de murs en 2D, énergie finale 8/16 |
| `06_portes_recharge.json` | `solution` | 14 | 71 | Enchaînement de 2 clés, 2 stations `C` et 2 portes `X`, énergie finale 2/5 |
| `07_inaccessible.json` | `aucune_solution` | 0 | 1 | Robot enfermé par des murs, aucun coup légal |
| `08_livraisons_multiples.json` | `solution` | 12 | 285 | Deux colis en 2D vers la même destination `D`, énergie finale 12/20 |

## 5. Tests et validation

Nous avons vérifié le projet à trois niveaux :
1. Le script officiel `verifier_exemple.py` (`Mode --test : OK`, `Mode --solve : OK`).
2. `tests/TestsUnitaires.java` (9 groupes de tests Java autonomes sans JUnit, compilés avec `--release 21 -Xlint:all -Werror`).
3. `tests/tester_contrat.py` (**54/54 tests réussis** : les 8 niveaux officiels en aller-retour `--solve` puis `--test`, 5 niveaux synthétiques dans `tests/levels/`, exécution depuis `/tmp`, 20 fichiers de niveaux invalides, 9 entrées `stdin` invalides, 6 commandes CLI invalides, sessions interactives et intégrité SHA-256 des niveaux).

| Test | Niveau et actions | Résultat attendu | Résultat obtenu |
|---|---|---|---|
| Livraison simple (`--test`) | `01_premiere_livraison.json` : `DROITE, RAMASSER, DROITE, DEPOSER` | `position=[1,3]`, `energie=4`, `colisLivres=1`, `gagne=true` | Conforme (vérifié par `verifier_exemple.py`) |
| Actions impossibles sans coût | `01_premiere_livraison.json` : `HAUT, RAMASSER, DEPOSER, OUVRIR_DROITE` | État initial inchangé (`energie=6`, `position=[1,1]`) | Conforme |
| Recharge à énergie 1 puis 0 | `TestsUnitaires` sur `#R.CPD#` (énergie 2 puis 1) | Entrée sur `C` à énergie 1 recharge au max ; bloquée à énergie 0 | Conforme |
| Actions gratuites à énergie 0 | `tests/levels/energie_zero_actions.json` (`--solve` + `--test`) | `RAMASSER`, `OUVRIR_DROITE`, `DEPOSER` réussissent à énergie 0 (7 actions) | Conforme (`gagne=true`, `energie=0`) |
| Colis + clé sur la même case | `TestsUnitaires` (grille dédiée) | Mains vides : prend les deux ; mains pleines : prend seulement la clé | Conforme |
| Grille sans murs de bordure | `tests/levels/sans_murs_bordure.json` | Sorties bloquées sans coût ; solution optimale en 5 actions | Conforme |
| Niveau insoluble | `07_inaccessible.json` (`--solve`) | `statut="aucune_solution"`, `actions=[]`, `etatsExplores=1` | Conforme |
| Limite du solveur | `TestsUnitaires` (`new Solveur(2)` sur niveau 01) | `statut="limite"`, `actions=[]`, `etatsExplores=2` | Conforme |
| Entrées / niveaux invalides | 20 JSON invalides (flottant `4.0`, 0 `R`, etc.), 9 `stdin`, 6 CLI | `stdout` vide, erreur sur `stderr`, code de sortie ≠ 0 | Conforme (35/35) |
| Rejeu interactif | `01_premiere_livraison.json` (`resoudre`, `rejouer`, `rejouer pas`, `quitter`) | Affiche les 4 étapes, la victoire et quitte avec code 0 | Conforme |

## 6. Difficultés rencontrées

1. **Isolation des copies pour le solveur BFS** : au début, `Porte` étant mutable, une simple copie de référence dans le tableau `CaseTerrain[][]` faisait qu'ouvrir une porte dans une branche BFS l'ouvrait aussi dans d'autres branches. Nous avons ajouté `copier()` dans `CaseTerrain` (redéfini dans `Porte`) et renvoyé une copie dans `Grille.caseA()` pour empêcher toute mutation extérieure.
2. **Validation stricte du JSON avec Gson** : `Gson.fromJson` convertit trop facilement des flottants ou des chaînes en entiers. En suivant le tutoriel du cours, nous avons utilisé `JsonParser.parseString` avec une vérification explicite sur chaque champ et `BigInteger.intValueExact()` pour `energieMax`, ainsi que le nettoyage de `META-INF` dans `construire.sh` pour produire un JAR autonome propre en Java 21.
3. **Comptage exact de `etatsExplores` et limite** : il fallait compter exactement les états distincts dépilés de la file (y compris l'état gagnant) sans confondre une recherche qui termine exactement sur la limite (`aucune_solution` avec 1 état sur `07_inaccessible.json`) avec une recherche interrompue (`limite`). Placer le test `explores >= limiteEtats` au début de la boucle `while (!file.isEmpty())` règle proprement les deux cas.

## 7. Organisation du groupe

Nous avons commencé par fixer ensemble la structure des packages et les méthodes publiques du modèle (`Jeu`, `CaseTerrain`, `Action`) afin de pouvoir avancer en parallèle sans se bloquer, puis nous avons relu et testé l'ensemble du code ensemble :

- **Clément 1** : conception et implémentation du modèle (`src/modele/` : hiérarchie `CaseTerrain`, `Grille`, `Robot`, `Jeu`, règles et copie indépendante).
- **Clément 2** : chargement et validation JSON, formatage des sorties et point d'entrée CLI (`src/io/`, `src/Main.java`, `construire.sh`, `Makefile`).
- **Thomas** : solveur par recherche en largeur (`src/solveur/` : `Solveur`, `EtatSolveur`, `ResultatResolution`, `StatutResolution`) et vérification sur les niveaux fournis.
- **Maxime** : interface console et rejeu (`src/vue/VueConsole.java`, `src/controleur/ControleurConsole.java`), rédaction des tests (`tests/`) et mise en forme du rapport.

## 8. Bilan et limites

Le projet fonctionne sur tous les modes du contrat (`interactif`, `--test`, `--solve`), passe l'intégralité des tests automatisés et respecte les principes vus en cours (MVC, polymorphisme sans `instanceof`, types scellés, `record`, filtrage de motif, gestion propre des exceptions).

**Limites connues et améliorations possibles :**
- **Espace d'états du BFS** : sur de très grandes grilles avec beaucoup de colis et de portes, le nombre d'états croît vite ; le plafond par défaut de `200 000` états évite de saturer la mémoire mais peut interrompre la recherche sur des grilles artificiellement géantes.
- **Mode interactif** : la détection automatique d'impasse pendant une partie manuelle (facultative dans le sujet) n'a pas été ajoutée ; le joueur peut toutefois utiliser `recommencer` ou `resoudre` à tout moment.
- **Évolutions facilitées** : grâce à `CaseTerrain` et `Action` scellées, ajouter un nouveau type de case ou une nouvelle action oblige le compilateur à signaler chaque `switch` à mettre à jour.
