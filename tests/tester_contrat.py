#!/usr/bin/env python3
"""Suite complète et adversariale de validation du contrat pour Robot de livraison."""

from __future__ import annotations

import glob
import hashlib
import json
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import Any, Callable

PROJET_DIR = Path(__file__).resolve().parent.parent
TESTS_DIR = Path(__file__).resolve().parent
JAR_PATH = PROJET_DIR / "robot.jar"
SRC_DIR = PROJET_DIR / "src"
LIB_GSON = PROJET_DIR / "lib" / "gson.jar"
LEVELS_DIR = PROJET_DIR / "levels"
CUSTOM_LEVELS_DIR = TESTS_DIR / "levels"
TESTS_UNITAIRES_JAVA = TESTS_DIR / "TestsUnitaires.java"

REF_RESSOURCES_DIR = Path(
    "/mnt/games/revision/fac_cmtm/eprel-cours/Programmation Java 3/ressources"
)
REF_VERIFIER = REF_RESSOURCES_DIR / "verifier_exemple.py"
REF_LEVELS_DIR = REF_RESSOURCES_DIR / "levels"

ACTIONS_CANONIQUES = {
    "HAUT",
    "BAS",
    "GAUCHE",
    "DROITE",
    "RAMASSER",
    "DEPOSER",
    "OUVRIR_HAUT",
    "OUVRIR_BAS",
    "OUVRIR_GAUCHE",
    "OUVRIR_DROITE",
}

CLES_ETAT_TEST = {
    "position",
    "energie",
    "colisPorte",
    "colisAuSol",
    "colisLivres",
    "cles",
    "clesAuSol",
    "portesOuvertes",
    "gagne",
}

CLES_SOLVE = {"statut", "actions", "etatsExplores"}

# (fichier, statut_attendu, longueur_attendue, colis_attendus)
NIVEAUX_OFFICIELS = [
    ("01_premiere_livraison.json", "solution", 4, 1),
    ("02_deux_colis.json", "solution", 12, 2),
    ("03_recharge.json", "solution", 6, 1),
    ("04_porte.json", "solution", 8, 1),
    ("05_murs.json", "solution", 10, 1),
    ("06_portes_recharge.json", "solution", 14, 1),
    ("07_inaccessible.json", "aucune_solution", 0, 1),
    ("08_livraisons_multiples.json", "solution", 12, 2),
]


class SuiteResultats:
    def __init__(self) -> None:
        self.total = 0
        self.reussis = 0
        self.echecs: list[str] = []

    def verifier(self, nom: str, fn: Callable[[], None]) -> None:
        self.total += 1
        try:
            fn()
            self.reussis += 1
            print(f"  [OK] {nom}")
        except AssertionError as err:
            self.echecs.append(f"{nom} : {err}")
            print(f"  [ECHEC] {nom} -> {err}")
        except Exception as err:  # noqa: BLE001
            self.echecs.append(f"{nom} : {type(err).__name__}: {err}")
            print(f"  [ECHEC] {nom} -> {type(err).__name__}: {err}")


def detecter_jdk_21() -> tuple[str, str, dict[str, str]]:
    """Auto-détecte un JDK >= 21 supportant --release 21."""
    candidats: list[Path] = []
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        candidats.append(Path(java_home) / "bin" / "javac")

    javac_path = shutil.which("javac")
    if javac_path:
        candidats.append(Path(javac_path))

    for motif in (
        "/usr/lib/jvm/java-21*/bin/javac",
        "/usr/lib/jvm/java-27-openjdk/bin/javac",
        "/usr/lib/jvm/*/bin/javac",
    ):
        for match in sorted(glob.glob(motif)):
            candidats.append(Path(match))

    vus: set[Path] = set()
    for candidat in candidats:
        try:
            reel = candidat.resolve()
        except OSError:
            continue
        if reel in vus or not reel.is_file() or not os.access(reel, os.X_OK):
            continue
        vus.add(reel)

        java_candidat = reel.parent / "java"
        if not java_candidat.is_file() or not os.access(java_candidat, os.X_OK):
            continue

        proc = subprocess.run(
            [str(reel), "--release", "21", "-version"],
            capture_output=True,
            text=True,
            timeout=10,
            check=False,
        )
        if proc.returncode == 0:
            env = os.environ.copy()
            bin_dir = str(reel.parent)
            env["PATH"] = bin_dir + os.pathsep + env.get("PATH", "")
            env["JAVA_HOME"] = str(reel.parent.parent)
            return str(java_candidat), str(reel), env

    raise RuntimeError(
        "Aucun JDK >= 21 supportant '--release 21' n'a été trouvé "
        "(vérifié JAVA_HOME, PATH et /usr/lib/jvm/*)."
    )


def executer_jar(
    java_bin: str,
    env: dict[str, str],
    args: list[str],
    entree: str | None = None,
    cwd: Path | str | None = None,
    timeout: int = 20,
) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [java_bin, "-jar", str(JAR_PATH), *args],
        input=entree,
        text=True,
        capture_output=True,
        cwd=str(cwd) if cwd is not None else None,
        env=env,
        timeout=timeout,
        check=False,
    )


def assert_eq(attendu: Any, obtenu: Any, contexte: str) -> None:
    if attendu != obtenu:
        raise AssertionError(f"{contexte} (attendu={attendu!r}, obtenu={obtenu!r})")


def assert_est_int(valeur: Any, nom: str) -> None:
    if type(valeur) is not int:
        raise AssertionError(
            f"Le champ '{nom}' doit être un int exact, reçu {type(valeur).__name__}: {valeur!r}"
        )


def assert_est_bool(valeur: Any, nom: str) -> None:
    if type(valeur) is not bool:
        raise AssertionError(
            f"Le champ '{nom}' doit être un bool exact, reçu {type(valeur).__name__}: {valeur!r}"
        )


def valider_position(pos: Any, nom: str) -> tuple[int, int]:
    if type(pos) is not list or len(pos) != 2:
        raise AssertionError(f"Position invalide pour '{nom}': {pos!r}")
    assert_est_int(pos[0], f"{nom}[0]")
    assert_est_int(pos[1], f"{nom}[1]")
    return (pos[0], pos[1])


def valider_liste_positions(liste: Any, nom: str) -> list[tuple[int, int]]:
    if type(liste) is not list:
        raise AssertionError(f"Le champ '{nom}' doit être une liste, reçu {type(liste).__name__}")
    positions = [valider_position(item, f"{nom}[{idx}]") for idx, item in enumerate(liste)]
    if len(set(positions)) != len(positions):
        raise AssertionError(f"Positions en double détectées dans '{nom}': {positions}")
    return positions


def valider_json_etat_test(sortie_stdout: str) -> dict[str, Any]:
    try:
        donnees = json.loads(sortie_stdout)
    except json.JSONDecodeError as err:
        raise AssertionError(f"Sortie --test non JSON valide : {err} ; stdout={sortie_stdout!r}")
    if type(donnees) is not dict:
        raise AssertionError(f"La sortie --test doit être un objet JSON, reçu {type(donnees).__name__}")
    if set(donnees.keys()) != CLES_ETAT_TEST:
        raise AssertionError(
            f"Clés JSON --test inattendues : attendu={sorted(CLES_ETAT_TEST)}, "
            f"obtenu={sorted(donnees.keys())}"
        )
    valider_position(donnees["position"], "position")
    assert_est_int(donnees["energie"], "energie")
    if donnees["energie"] < 0:
        raise AssertionError(f"energie négative : {donnees['energie']}")
    assert_est_bool(donnees["colisPorte"], "colisPorte")
    valider_liste_positions(donnees["colisAuSol"], "colisAuSol")
    assert_est_int(donnees["colisLivres"], "colisLivres")
    if donnees["colisLivres"] < 0:
        raise AssertionError(f"colisLivres négatif : {donnees['colisLivres']}")
    assert_est_int(donnees["cles"], "cles")
    if donnees["cles"] < 0:
        raise AssertionError(f"cles négatif : {donnees['cles']}")
    valider_liste_positions(donnees["clesAuSol"], "clesAuSol")
    valider_liste_positions(donnees["portesOuvertes"], "portesOuvertes")
    assert_est_bool(donnees["gagne"], "gagne")
    return donnees


def valider_json_solve(sortie_stdout: str) -> dict[str, Any]:
    try:
        donnees = json.loads(sortie_stdout)
    except json.JSONDecodeError as err:
        raise AssertionError(f"Sortie --solve non JSON valide : {err} ; stdout={sortie_stdout!r}")
    if type(donnees) is not dict:
        raise AssertionError(f"La sortie --solve doit être un objet JSON, reçu {type(donnees).__name__}")
    if set(donnees.keys()) != CLES_SOLVE:
        raise AssertionError(
            f"Clés JSON --solve inattendues : attendu={sorted(CLES_SOLVE)}, "
            f"obtenu={sorted(donnees.keys())}"
        )
    statut = donnees["statut"]
    if type(statut) is not str or statut not in {"solution", "aucune_solution", "limite"}:
        raise AssertionError(f"Statut --solve invalide : {statut!r}")
    actions = donnees["actions"]
    if type(actions) is not list:
        raise AssertionError(f"Champ 'actions' doit être une liste : {actions!r}")
    for idx, action in enumerate(actions):
        if type(action) is not str or action not in ACTIONS_CANONIQUES:
            raise AssertionError(f"Action invalide à l'indice {idx} : {action!r}")
    assert_est_int(donnees["etatsExplores"], "etatsExplores")
    if donnees["etatsExplores"] < 1:
        raise AssertionError(f"etatsExplores doit être >= 1, reçu {donnees['etatsExplores']}")
    return donnees


def verifier_erreur_propre(proc: subprocess.CompletedProcess[str], contexte: str) -> None:
    if proc.returncode == 0:
        raise AssertionError(
            f"{contexte} : code retour attendu != 0, obtenu 0 (stdout={proc.stdout!r}, stderr={proc.stderr!r})"
        )
    if proc.stdout != "":
        raise AssertionError(
            f"{contexte} : stdout doit être vide en cas d'erreur, obtenu {proc.stdout!r}"
        )
    if proc.stderr.strip() == "":
        raise AssertionError(
            f"{contexte} : stderr doit contenir un diagnostic non vide (code={proc.returncode})"
        )


def verifier_succes_json(proc: subprocess.CompletedProcess[str], contexte: str) -> None:
    if proc.returncode != 0:
        raise AssertionError(
            f"{contexte} : code retour attendu 0, obtenu {proc.returncode} (stderr={proc.stderr!r})"
        )
    if proc.stderr != "":
        raise AssertionError(
            f"{contexte} : stderr doit être vide en cas de succès, obtenu {proc.stderr!r}"
        )


def sha256_fichier(chemin: Path) -> str:
    h = hashlib.sha256()
    with chemin.open("rb") as flux:
        for bloc in iter(lambda: flux.read(65536), b""):
            h.update(bloc)
    return h.hexdigest()


def section(titre: str) -> None:
    print(f"\n=== {titre} ===")


def main() -> int:
    print("Détection du JDK >= 21...")
    java_bin, javac_bin, env = detecter_jdk_21()
    ver_proc = subprocess.run(
        [java_bin, "-version"], capture_output=True, text=True, check=False
    )
    premiere_ligne_ver = (ver_proc.stderr or ver_proc.stdout).strip().splitlines()[0]
    print(f"JDK détecté : {java_bin} ({premiere_ligne_ver})")

    if not JAR_PATH.is_file():
        print(f"ERREUR FATALE : JAR introuvable : {JAR_PATH}", file=sys.stderr)
        return 1

    suite = SuiteResultats()

    # ------------------------------------------------------------------
    # 1. Script officiel verifier_exemple.py
    # ------------------------------------------------------------------
    section("1. Script officiel verifier_exemple.py")

    def test_verifier_exemple() -> None:
        if not REF_VERIFIER.is_file():
            raise AssertionError(f"Script officiel introuvable : {REF_VERIFIER}")
        proc = subprocess.run(
            [sys.executable, str(REF_VERIFIER), str(JAR_PATH)],
            capture_output=True,
            text=True,
            env=env,
            timeout=20,
            check=False,
        )
        if proc.returncode != 0:
            raise AssertionError(
                f"verifier_exemple.py a échoué (code {proc.returncode}) : "
                f"stdout={proc.stdout!r}, stderr={proc.stderr!r}"
            )
        if "Mode --test : OK" not in proc.stdout or "Mode --solve : OK" not in proc.stdout:
            raise AssertionError(f"Sortie inattendue de verifier_exemple.py : {proc.stdout!r}")

    suite.verifier("verifier_exemple.py contre robot.jar", test_verifier_exemple)

    # ------------------------------------------------------------------
    # 2. Compilation stricte (--release 21 -Xlint:all) et TestsUnitaires.java
    # ------------------------------------------------------------------
    section("2. Compilation --release 21 -Xlint:all et TestsUnitaires.java")

    build_tests_dir = Path("/tmp/tests_robot_build")
    build_src_dir = Path("/tmp/tests_robot_build_src")

    def test_compilation_sources_sans_warning() -> None:
        shutil.rmtree(build_src_dir, ignore_errors=True)
        build_src_dir.mkdir(parents=True, exist_ok=True)
        try:
            sources = sorted(str(p) for p in SRC_DIR.rglob("*.java"))
            if not sources:
                raise AssertionError(f"Aucun fichier .java trouvé dans {SRC_DIR}")
            proc = subprocess.run(
                [
                    javac_bin,
                    "--release",
                    "21",
                    "-encoding",
                    "UTF-8",
                    "-Xlint:all",
                    "-Werror",
                    "-cp",
                    str(LIB_GSON),
                    "-d",
                    str(build_src_dir),
                    *sources,
                ],
                capture_output=True,
                text=True,
                env=env,
                timeout=30,
                check=False,
            )
            if proc.returncode != 0 or proc.stderr.strip() != "":
                raise AssertionError(
                    f"Compilation src/ avec warnings ou erreurs (code {proc.returncode}) : "
                    f"{proc.stderr}"
                )
        finally:
            shutil.rmtree(build_src_dir, ignore_errors=True)

    def test_unitaires_java() -> None:
        shutil.rmtree(build_tests_dir, ignore_errors=True)
        build_tests_dir.mkdir(parents=True, exist_ok=True)
        try:
            comp = subprocess.run(
                [
                    javac_bin,
                    "--release",
                    "21",
                    "-encoding",
                    "UTF-8",
                    "-Xlint:all",
                    "-Werror",
                    "-cp",
                    str(JAR_PATH),
                    "-d",
                    str(build_tests_dir),
                    str(TESTS_UNITAIRES_JAVA),
                ],
                capture_output=True,
                text=True,
                env=env,
                timeout=30,
                check=False,
            )
            if comp.returncode != 0 or comp.stderr.strip() != "":
                raise AssertionError(
                    f"Compilation TestsUnitaires.java échouée (code {comp.returncode}) : "
                    f"{comp.stderr}"
                )
            run = subprocess.run(
                [
                    java_bin,
                    "-cp",
                    f"{build_tests_dir}{os.pathsep}{JAR_PATH}",
                    "TestsUnitaires",
                ],
                capture_output=True,
                text=True,
                env=env,
                timeout=30,
                check=False,
            )
            if run.returncode != 0 or run.stderr.strip() != "":
                raise AssertionError(
                    f"TestsUnitaires a échoué (code {run.returncode}) :\n"
                    f"STDOUT:\n{run.stdout}\nSTDERR:\n{run.stderr}"
                )
            for ligne in run.stdout.strip().splitlines():
                print(f"    {ligne}")
        finally:
            shutil.rmtree(build_tests_dir, ignore_errors=True)

    suite.verifier("Compilation propre de src/ (--release 21 -Xlint:all -Werror)", test_compilation_sources_sans_warning)
    suite.verifier("Compilation et exécution de TestsUnitaires.java", test_unitaires_java)

    # ------------------------------------------------------------------
    # 3. Les 8 niveaux officiels (--solve + aller-retour --test)
    # ------------------------------------------------------------------
    section("3. Les 8 niveaux officiels (--solve + aller-retour --test)")

    metriques_officiels: list[tuple[str, str, str, int, int, str]] = []

    for fichier, statut_attendu, longueur_attendue, colis_attendus in NIVEAUX_OFFICIELS:
        chemin_niveau = LEVELS_DIR / fichier
        nom_niveau = json.loads(chemin_niveau.read_text(encoding="utf-8"))["nom"]

        def make_test_officiel(
            p: Path = chemin_niveau,
            f: str = fichier,
            nom: str = nom_niveau,
            st_att: str = statut_attendu,
            len_att: int = longueur_attendue,
            colis_att: int = colis_attendus,
        ) -> None:
            proc_solve = executer_jar(java_bin, env, [str(p), "--solve"])
            verifier_succes_json(proc_solve, f"{f} --solve")
            sol = valider_json_solve(proc_solve.stdout)

            assert_eq(st_att, sol["statut"], f"{f} statut")
            assert_eq(len_att, len(sol["actions"]), f"{f} longueur optimale")

            if st_att == "aucune_solution":
                assert_eq([], sol["actions"], f"{f} actions vides")
                assert_eq(1, sol["etatsExplores"], f"{f} etatsExplores == 1")
                proc_test = executer_jar(
                    java_bin, env, [str(p), "--test"], entree=json.dumps({"actions": []})
                )
                verifier_succes_json(proc_test, f"{f} --test initial")
                etat = valider_json_etat_test(proc_test.stdout)
                assert_eq(False, etat["gagne"], f"{f} gagne == False")
                metriques_officiels.append(
                    (f, nom, sol["statut"], len(sol["actions"]), sol["etatsExplores"], str(etat["energie"]))
                )
            else:
                proc_test = executer_jar(
                    java_bin,
                    env,
                    [str(p), "--test"],
                    entree=json.dumps({"actions": sol["actions"]}),
                )
                verifier_succes_json(proc_test, f"{f} --test round-trip")
                etat = valider_json_etat_test(proc_test.stdout)
                assert_eq(True, etat["gagne"], f"{f} gagne == True")
                assert_eq([], etat["colisAuSol"], f"{f} colisAuSol vide")
                assert_eq(False, etat["colisPorte"], f"{f} colisPorte == False")
                assert_eq(colis_att, etat["colisLivres"], f"{f} colisLivres")
                metriques_officiels.append(
                    (f, nom, sol["statut"], len(sol["actions"]), sol["etatsExplores"], str(etat["energie"]))
                )

        suite.verifier(f"Officiel {fichier} (--solve + --test)", make_test_officiel)

    print("\n  Tableau récapitulatif des 8 niveaux officiels :")
    en_tete = f"  {'Fichier':<30} | {'Nom':<20} | {'Statut':<15} | {'Actions':>7} | {'Etats':>6} | {'Energie':>7}"
    print(en_tete)
    print("  " + "-" * (len(en_tete) - 2))
    for f, nom, st, nb_act, etats, nrj in metriques_officiels:
        print(f"  {f:<30} | {nom:<20} | {st:<15} | {nb_act:>7} | {etats:>6} | {nrj:>7}")

    # ------------------------------------------------------------------
    # 4. Les 5 niveaux synthétiques personnalisés (tests/levels/)
    # ------------------------------------------------------------------
    section("4. Niveaux synthétiques personnalisés (tests/levels/)")

    niveaux_custom = [
        ("sans_murs_bordure.json", "solution", 5, 1, None),
        ("energie_zero_actions.json", "solution", 7, 1, 0),
        ("multi_zones_livraison.json", "solution", 11, 2, None),
        ("piege_energie_insoluble.json", "aucune_solution", 0, 1, None),
        ("recharge_multiple.json", "solution", 20, 2, 2),
    ]

    for fichier, statut_att, len_att, colis_att, nrj_att in niveaux_custom:
        chemin = CUSTOM_LEVELS_DIR / fichier

        def make_test_custom(
            p: Path = chemin,
            f: str = fichier,
            st_att: str = statut_att,
            l_att: int = len_att,
            c_att: int = colis_att,
            e_att: int | None = nrj_att,
        ) -> None:
            proc_solve = executer_jar(java_bin, env, [str(p), "--solve"])
            verifier_succes_json(proc_solve, f"{f} --solve")
            sol = valider_json_solve(proc_solve.stdout)
            assert_eq(st_att, sol["statut"], f"{f} statut")
            assert_eq(l_att, len(sol["actions"]), f"{f} longueur optimale")

            if st_att == "aucune_solution":
                assert_eq([], sol["actions"], f"{f} actions vides")
                if sol["etatsExplores"] <= 1:
                    raise AssertionError(
                        f"{f} devrait explorer > 1 état avant de conclure, reçu {sol['etatsExplores']}"
                    )
                proc_test = executer_jar(
                    java_bin, env, [str(p), "--test"], entree=json.dumps({"actions": []})
                )
                verifier_succes_json(proc_test, f"{f} --test initial")
                etat = valider_json_etat_test(proc_test.stdout)
                assert_eq(False, etat["gagne"], f"{f} gagne == False")
            else:
                proc_test = executer_jar(
                    java_bin,
                    env,
                    [str(p), "--test"],
                    entree=json.dumps({"actions": sol["actions"]}),
                )
                verifier_succes_json(proc_test, f"{f} --test round-trip")
                etat = valider_json_etat_test(proc_test.stdout)
                assert_eq(True, etat["gagne"], f"{f} gagne == True")
                assert_eq([], etat["colisAuSol"], f"{f} colisAuSol vide")
                assert_eq(False, etat["colisPorte"], f"{f} colisPorte == False")
                assert_eq(c_att, etat["colisLivres"], f"{f} colisLivres")
                if e_att is not None:
                    assert_eq(e_att, etat["energie"], f"{f} énergie finale")

        suite.verifier(f"Custom {fichier} (--solve + --test)", make_test_custom)

    def test_energie_zero_ramasser_et_ouvrir_cli() -> None:
        niv = CUSTOM_LEVELS_DIR / "energie_zero_actions.json"
        # A. Arriver sur P (2,3) à énergie 0 -> RAMASSER colis à énergie 0
        actions_p = ["DROITE", "DROITE", "BAS", "RAMASSER"]
        proc_p = executer_jar(
            java_bin, env, [str(niv), "--test"], entree=json.dumps({"actions": actions_p})
        )
        verifier_succes_json(proc_p, "energie_zero RAMASSER colis")
        etat_p = valider_json_etat_test(proc_p.stdout)
        assert_eq([2, 3], etat_p["position"], "position sur P")
        assert_eq(0, etat_p["energie"], "énergie == 0")
        assert_eq(True, etat_p["colisPorte"], "colis ramassé à énergie 0")
        assert_eq([], etat_p["colisAuSol"], "plus de colis au sol")

        # B. Arriver sur K (3,2) à énergie 0 -> RAMASSER clé + OUVRIR_DROITE (3,3) à énergie 0
        #    puis DROITE échoue (énergie 0 même si porte ouverte)
        actions_kx = ["BAS", "BAS", "DROITE", "RAMASSER", "OUVRIR_DROITE", "DROITE"]
        proc_kx = executer_jar(
            java_bin, env, [str(niv), "--test"], entree=json.dumps({"actions": actions_kx})
        )
        verifier_succes_json(proc_kx, "energie_zero RAMASSER cle + OUVRIR")
        etat_kx = valider_json_etat_test(proc_kx.stdout)
        assert_eq([3, 2], etat_kx["position"], "position bloquée à énergie 0 devant porte ouverte")
        assert_eq(0, etat_kx["energie"], "énergie == 0")
        assert_eq(0, etat_kx["cles"], "clé consommée")
        assert_eq([], etat_kx["clesAuSol"], "clé retirée du sol")
        assert_eq([[3, 3]], etat_kx["portesOuvertes"], "porte (3,3) ouverte à énergie 0")

    suite.verifier(
        "Custom energie_zero_actions.json : RAMASSER & OUVRIR à énergie 0 + blocage déplacement",
        test_energie_zero_ramasser_et_ouvrir_cli,
    )

    # ------------------------------------------------------------------
    # 5. Exécution hors-arbre (cwd=/tmp) et non-modification du fichier niveau
    # ------------------------------------------------------------------
    section("5. Exécution hors-arbre (cwd=/tmp)")

    def test_hors_arbre() -> None:
        niv01 = LEVELS_DIR / "01_premiere_livraison.json"
        hash_avant = sha256_fichier(niv01)

        proc_solve = executer_jar(java_bin, env, [str(niv01), "--solve"], cwd="/tmp")
        verifier_succes_json(proc_solve, "cwd=/tmp --solve")
        sol = valider_json_solve(proc_solve.stdout)
        assert_eq("solution", sol["statut"], "cwd=/tmp statut")
        assert_eq(4, len(sol["actions"]), "cwd=/tmp longueur")

        proc_test = executer_jar(
            java_bin,
            env,
            [str(niv01), "--test"],
            entree=json.dumps({"actions": sol["actions"]}),
            cwd="/tmp",
        )
        verifier_succes_json(proc_test, "cwd=/tmp --test")
        etat = valider_json_etat_test(proc_test.stdout)
        assert_eq(True, etat["gagne"], "cwd=/tmp gagne")
        assert_eq([1, 3], etat["position"], "cwd=/tmp position")
        assert_eq(4, etat["energie"], "cwd=/tmp energie")

        hash_apres = sha256_fichier(niv01)
        assert_eq(hash_avant, hash_apres, "Le JAR ne doit pas modifier le fichier de niveau")

    suite.verifier("Exécution --solve et --test depuis cwd=/tmp", test_hors_arbre)

    # ------------------------------------------------------------------
    # 6. Cas limites du mode --test
    # ------------------------------------------------------------------
    section("6. Cas limites du mode --test")

    def test_actions_vides_etat_initial() -> None:
        niv01 = LEVELS_DIR / "01_premiere_livraison.json"
        proc = executer_jar(java_bin, env, [str(niv01), "--test"], entree='{"actions":[]}')
        verifier_succes_json(proc, "--test actions vides")
        etat = valider_json_etat_test(proc.stdout)
        attendu = {
            "position": [1, 1],
            "energie": 6,
            "colisPorte": False,
            "colisAuSol": [[1, 2]],
            "colisLivres": 0,
            "cles": 0,
            "clesAuSol": [],
            "portesOuvertes": [],
            "gagne": False,
        }
        for cle, val in attendu.items():
            assert_eq(type(val), type(etat[cle]), f"type de '{cle}'")
            assert_eq(val, etat[cle], f"valeur initiale de '{cle}'")

    def test_actions_apres_victoire() -> None:
        niv01 = LEVELS_DIR / "01_premiere_livraison.json"
        # Après victoire en [1,3] (énergie 4), DROITE -> [1,4] (énergie 3), gagne reste True
        actions = ["DROITE", "RAMASSER", "DROITE", "DEPOSER", "DROITE"]
        proc = executer_jar(
            java_bin, env, [str(niv01), "--test"], entree=json.dumps({"actions": actions})
        )
        verifier_succes_json(proc, "--test actions après victoire")
        etat = valider_json_etat_test(proc.stdout)
        assert_eq(True, etat["gagne"], "gagne reste True")
        assert_eq([1, 4], etat["position"], "déplacement après victoire appliqué")
        assert_eq(3, etat["energie"], "énergie décrémentée normalement")
        assert_eq(1, etat["colisLivres"], "colisLivres inchangé")

    def test_actions_impossibles_cout_nul() -> None:
        niv04 = LEVELS_DIR / "04_porte.json"
        # R=(1,1), K=(1,2), X=(1,3), P=(1,4), D=(1,5), e=8
        # Actions impossibles au départ : HAUT (mur), RAMASSER (vide), DEPOSER (sans colis),
        # OUVRIR_DROITE (sans clé), puis prend K, tente OUVRIR_HAUT (mur) avec clé -> clé conservée !
        actions = [
            "HAUT",
            "GAUCHE",
            "BAS",
            "RAMASSER",
            "DEPOSER",
            "OUVRIR_DROITE",
            "DROITE",
            "RAMASSER",
            "OUVRIR_HAUT",
            "OUVRIR_GAUCHE",
            "OUVRIR_DROITE",
            "OUVRIR_DROITE",
        ]
        proc = executer_jar(
            java_bin, env, [str(niv04), "--test"], entree=json.dumps({"actions": actions})
        )
        verifier_succes_json(proc, "--test actions impossibles")
        etat = valider_json_etat_test(proc.stdout)
        assert_eq([1, 2], etat["position"], "position après un seul déplacement réussi")
        assert_eq(7, etat["energie"], "un seul point d'énergie dépensé")
        assert_eq(0, etat["cles"], "1 clé dépensée uniquement pour l'ouverture valide")
        assert_eq([[1, 3]], etat["portesOuvertes"], "porte (1,3) ouverte")
        assert_eq(False, etat["gagne"], "pas encore gagné")

    def test_hors_limites_sans_bordure() -> None:
        niv = CUSTOM_LEVELS_DIR / "sans_murs_bordure.json"
        # Grille 2x3, R=(0,0), e=4
        # HAUT et GAUCHE hors-limites en (0,0) -> e reste 4
        # DROITE, DROITE, BAS -> (1,2), e=1
        # DROITE et BAS hors-limites en (1,2) -> e reste 1
        actions = ["HAUT", "GAUCHE", "DROITE", "DROITE", "BAS", "DROITE", "BAS"]
        proc = executer_jar(
            java_bin, env, [str(niv), "--test"], entree=json.dumps({"actions": actions})
        )
        verifier_succes_json(proc, "--test hors-limites sans bordure")
        etat = valider_json_etat_test(proc.stdout)
        assert_eq([1, 2], etat["position"], "position finale coin bas-droit")
        assert_eq(1, etat["energie"], "les 4 tentatives hors-limites coûtent 0 énergie")

    suite.verifier("--test liste vide -> état initial exact (9 clés + types)", test_actions_vides_etat_initial)
    suite.verifier("--test actions supplémentaires après gagne == true", test_actions_apres_victoire)
    suite.verifier("--test actions impossibles sans effet et sans coût", test_actions_impossibles_cout_nul)
    suite.verifier("--test sorties hors-limites sur grille sans murs de bordure", test_hors_limites_sans_bordure)

    # ------------------------------------------------------------------
    # 7. Validation stricte des fichiers de niveaux JSON invalides
    # ------------------------------------------------------------------
    section("7. Fichiers de niveaux JSON invalides (stderr != '', stdout == '', code != 0)")

    with tempfile.TemporaryDirectory(prefix="tests_robot_invalid_levels_") as tmpdir_str:
        tmpdir = Path(tmpdir_str)

        # Fichier inexistant + dossier au lieu de fichier
        inexistant = tmpdir / "n_existe_pas.json"
        suite.verifier(
            "Niveau inexistant (--solve)",
            lambda: verifier_erreur_propre(
                executer_jar(java_bin, env, [str(inexistant), "--solve"]),
                "niveau inexistant --solve",
            ),
        )
        suite.verifier(
            "Niveau inexistant (--test)",
            lambda: verifier_erreur_propre(
                executer_jar(java_bin, env, [str(inexistant), "--test"], entree='{"actions":[]}'),
                "niveau inexistant --test",
            ),
        )
        suite.verifier(
            "Chemin dossier au lieu de fichier",
            lambda: verifier_erreur_propre(
                executer_jar(java_bin, env, [str(tmpdir), "--solve"]),
                "chemin dossier",
            ),
        )

        cas_niveaux_invalides: list[tuple[str, str]] = [
            ("fichier vide", ""),
            ("fichier blancs uniquement", "   \n\t  "),
            ("JSON malformé", '{"nom":"A","energieMax":4,'),
            ("virgule finale objet", '{"nom":"A","energieMax":4,"grille":["RPD"],}'),
            ("virgule finale grille", '{"nom":"A","energieMax":4,"grille":["RPD",]}'),
            ("texte parasite après JSON", '{"nom":"A","energieMax":4,"grille":["RPD"]} extra'),
            ("deux objets JSON concaténés", '{"nom":"A","energieMax":4,"grille":["RPD"]}{"nom":"B","energieMax":4,"grille":["RPD"]}'),
            ("racine tableau JSON", '[]'),
            ("racine entier JSON", '42'),
            ("racine chaîne JSON", '"bonjour"'),
            ("racine booléen JSON", 'true'),
            ("racine null JSON", 'null'),
            # nom invalide
            ("nom absent", '{"energieMax":4,"grille":["RPD"]}'),
            ("nom null", '{"nom":null,"energieMax":4,"grille":["RPD"]}'),
            ("nom vide", '{"nom":"","energieMax":4,"grille":["RPD"]}'),
            ("nom espaces uniquement", '{"nom":"   ","energieMax":4,"grille":["RPD"]}'),
            ("nom numérique", '{"nom":123,"energieMax":4,"grille":["RPD"]}'),
            ("nom booléen", '{"nom":true,"energieMax":4,"grille":["RPD"]}'),
            ("nom tableau", '{"nom":["A"],"energieMax":4,"grille":["RPD"]}'),
            # energieMax invalide
            ("energieMax absent", '{"nom":"A","grille":["RPD"]}'),
            ("energieMax 0", '{"nom":"A","energieMax":0,"grille":["RPD"]}'),
            ("energieMax -0", '{"nom":"A","energieMax":-0,"grille":["RPD"]}'),
            ("energieMax négatif -5", '{"nom":"A","energieMax":-5,"grille":["RPD"]}'),
            ("energieMax signe +4", '{"nom":"A","energieMax":+4,"grille":["RPD"]}'),
            ("energieMax zéro initial 04", '{"nom":"A","energieMax":04,"grille":["RPD"]}'),
            ("energieMax flottant 4.0", '{"nom":"A","energieMax":4.0,"grille":["RPD"]}'),
            ("energieMax flottant 4.5", '{"nom":"A","energieMax":4.5,"grille":["RPD"]}'),
            ("energieMax scientifique 1e2", '{"nom":"A","energieMax":1e2,"grille":["RPD"]}'),
            ("energieMax scientifique 4e0", '{"nom":"A","energieMax":4e0,"grille":["RPD"]}'),
            ("energieMax NaN", '{"nom":"A","energieMax":NaN,"grille":["RPD"]}'),
            ("energieMax Infinity", '{"nom":"A","energieMax":Infinity,"grille":["RPD"]}'),
            ("energieMax chaîne '4'", '{"nom":"A","energieMax":"4","grille":["RPD"]}'),
            ("energieMax booléen true", '{"nom":"A","energieMax":true,"grille":["RPD"]}'),
            ("energieMax null", '{"nom":"A","energieMax":null,"grille":["RPD"]}'),
            ("energieMax dépassement int 2147483648", '{"nom":"A","energieMax":2147483648,"grille":["RPD"]}'),
            ("energieMax dépassement négatif -2147483649", '{"nom":"A","energieMax":-2147483649,"grille":["RPD"]}'),
            # grille invalide
            ("grille absente", '{"nom":"A","energieMax":4}'),
            ("grille tableau vide []", '{"nom":"A","energieMax":4,"grille":[]}'),
            ("grille non tableau", '{"nom":"A","energieMax":4,"grille":"RPD"}'),
            ("grille ligne vide ''", '{"nom":"A","energieMax":4,"grille":[""]}'),
            ("grille non rectangulaire", '{"nom":"A","energieMax":4,"grille":["RPD",".."]}'),
            ("grille élément numérique", '{"nom":"A","energieMax":4,"grille":["RPD",123]}'),
            ("grille élément null", '{"nom":"A","energieMax":4,"grille":["RPD",null]}'),
            ("grille caractère inconnu '?'", '{"nom":"A","energieMax":4,"grille":["R?PD"]}'),
            ("grille minuscule 'r'", '{"nom":"A","energieMax":4,"grille":["rPD"]}'),
            ("grille 0 robot R", '{"nom":"A","energieMax":4,"grille":[".PD"]}'),
            ("grille 2 robots R", '{"nom":"A","energieMax":4,"grille":["RRPD"]}'),
            ("grille 0 colis P", '{"nom":"A","energieMax":4,"grille":["R.D"]}'),
            ("grille 0 zone livraison D", '{"nom":"A","energieMax":4,"grille":["RP."]}'),
        ]

        for idx, (libelle, contenu) in enumerate(cas_niveaux_invalides):
            chemin_bad = tmpdir / f"bad_{idx:02d}.json"
            chemin_bad.write_text(contenu, encoding="utf-8")

            def make_bad_level_test(p: Path = chemin_bad, lbl: str = libelle) -> None:
                proc = executer_jar(java_bin, env, [str(p), "--solve"])
                verifier_erreur_propre(proc, f"niveau invalide ({lbl})")

            suite.verifier(f"Niveau invalide : {libelle}", make_bad_level_test)

        # Fichier contenant des octets UTF-8 invalides
        bad_utf8 = tmpdir / "bad_utf8.json"
        bad_utf8.write_bytes(b'\xff\xfe{"nom":"A","energieMax":4,"grille":["RPD"]}')
        suite.verifier(
            "Niveau invalide : octets UTF-8 invalides",
            lambda: verifier_erreur_propre(
                executer_jar(java_bin, env, [str(bad_utf8), "--solve"]),
                "niveau octets UTF-8 invalides",
            ),
        )

        # Vérifier aussi que --test rejette un niveau invalide avant/indépendamment de stdin
        bad_sample = tmpdir / "bad_00.json"
        suite.verifier(
            "Niveau invalide rejeté aussi en mode --test",
            lambda: verifier_erreur_propre(
                executer_jar(java_bin, env, [str(bad_sample), "--test"], entree='{"actions":[]}'),
                "niveau invalide --test",
            ),
        )

    # ------------------------------------------------------------------
    # 8. Validation stricte des entrées stdin invalides en mode --test
    # ------------------------------------------------------------------
    section("8. Entrées stdin invalides en mode --test")

    niv01 = LEVELS_DIR / "01_premiere_livraison.json"
    cas_stdin_invalides: list[tuple[str, str]] = [
        ("stdin vide", ""),
        ("stdin blancs uniquement", "   \n\t "),
        ("JSON malformé", '{"actions":['),
        ("virgule finale dans actions", '{"actions":["DROITE",]}'),
        ("texte parasite après JSON", '{"actions":[]} extra'),
        ("deux objets JSON concaténés", '{"actions":[]}{"actions":[]}'),
        ("racine tableau", '["DROITE"]'),
        ("racine chaîne", '"DROITE"'),
        ("racine entier", '123'),
        ("racine null", 'null'),
        ("champ actions absent", '{}'),
        ("actions null", '{"actions":null}'),
        ("actions chaîne", '{"actions":"DROITE"}'),
        ("actions entier", '{"actions":123}'),
        ("actions objet", '{"actions":{}}'),
        ("actions contient null", '{"actions":[null]}'),
        ("actions contient entier", '{"actions":[123]}'),
        ("actions contient booléen", '{"actions":[true]}'),
        ("actions minuscule 'droite'", '{"actions":["droite"]}'),
        ("actions espace final 'DROITE '", '{"actions":["DROITE "]}'),
        ("actions espace initial ' DROITE'", '{"actions":[" DROITE"]}'),
        ("actions inconnue 'SAUTER'", '{"actions":["SAUTER"]}'),
        ("actions chaîne vide ''", '{"actions":[""]}'),
    ]

    for libelle, payload in cas_stdin_invalides:

        def make_bad_stdin_test(data: str = payload, lbl: str = libelle) -> None:
            proc = executer_jar(java_bin, env, [str(niv01), "--test"], entree=data)
            verifier_erreur_propre(proc, f"--test stdin invalide ({lbl})")

        suite.verifier(f"--test stdin invalide : {libelle}", make_bad_stdin_test)

    # ------------------------------------------------------------------
    # 9. Invocations CLI invalides
    # ------------------------------------------------------------------
    section("9. Invocations CLI invalides")

    cas_cli_invalides: list[tuple[str, list[str]]] = [
        ("0 argument", []),
        ("3 arguments", [str(niv01), "--solve", "--test"]),
        ("<niveau> --unknown", [str(niv01), "--unknown"]),
        ("--test seul", ["--test"]),
        ("--solve seul", ["--solve"]),
        ("--help seul", ["--help"]),
        ("-h seul", ["-h"]),
        ("--test <niveau> (ordre inversé)", ["--test", str(niv01)]),
        ("--solve <niveau> (ordre inversé)", ["--solve", str(niv01)]),
    ]

    for libelle, cli_args in cas_cli_invalides:

        def make_bad_cli_test(a: list[str] = cli_args, lbl: str = libelle) -> None:
            proc = executer_jar(java_bin, env, a, entree="")
            verifier_erreur_propre(proc, f"CLI invalide ({lbl})")

        suite.verifier(f"CLI invalide : {libelle}", make_bad_cli_test)

    # ------------------------------------------------------------------
    # 10. Mode interactif via tubes (subprocess pipes)
    # ------------------------------------------------------------------
    section("10. Mode interactif via tubes (subprocess pipes)")

    def verifier_sans_stacktrace(proc: subprocess.CompletedProcess[str], contexte: str) -> None:
        if proc.returncode != 0:
            raise AssertionError(
                f"{contexte} : code retour attendu 0, obtenu {proc.returncode} (stderr={proc.stderr!r})"
            )
        if proc.stderr.strip() != "":
            raise AssertionError(f"{contexte} : stderr inattendu : {proc.stderr!r}")
        for marqueur in ("Exception", "java.lang.", "at controleur.", "at modele.", "at Main."):
            if marqueur in proc.stdout or marqueur in proc.stderr:
                raise AssertionError(f"{contexte} : trace de pile détectée ({marqueur})")

    def test_interactif_victoire_manuelle() -> None:
        proc = executer_jar(java_bin, env, [str(niv01)], entree="d\nr\nd\np\nquitter\n")
        verifier_sans_stacktrace(proc, "interactif victoire manuelle")
        if "Victoire !" not in proc.stdout:
            raise AssertionError(f"Message de victoire absent : {proc.stdout!r}")
        if "À bientôt !" not in proc.stdout:
            raise AssertionError(f"Message de sortie absent : {proc.stdout!r}")

    def test_interactif_commandes_et_rejeu() -> None:
        commandes = (
            "commande_invalide\n"
            "z\n"
            "aide\n"
            "d\n"
            "recommencer\n"
            "resoudre\n"
            "rejouer\n"
            "rejouer pas\n"
            "\n"
            "x\n"
            "quitter\n"
        )
        proc = executer_jar(java_bin, env, [str(niv01)], entree=commandes)
        verifier_sans_stacktrace(proc, "interactif commandes + rejeu")
        attendus = [
            "Commande inconnue",
            "Action impossible",
            "Commandes disponibles",
            "Partie réinitialisée",
            "Solution trouvée en 4 actions",
            "--- Étape 4/4 : DEPOSER ---",
            "Rejeu interrompu",
            "À bientôt !",
        ]
        for texte in attendus:
            if texte not in proc.stdout:
                raise AssertionError(f"Texte attendu absent ({texte!r}) dans stdout")

    def test_interactif_eof_brutal() -> None:
        proc = executer_jar(java_bin, env, [str(niv01)], entree="")
        verifier_sans_stacktrace(proc, "interactif EOF brutal")
        if "Fin de l'entrée" not in proc.stdout:
            raise AssertionError(f"Message EOF attendu absent : {proc.stdout!r}")

    def test_interactif_insoluble() -> None:
        niv07 = LEVELS_DIR / "07_inaccessible.json"
        proc = executer_jar(java_bin, env, [str(niv07)], entree="resoudre\nrejouer\nquitter\n")
        verifier_sans_stacktrace(proc, "interactif niveau 07 insoluble")
        if "Aucune solution trouvée" not in proc.stdout:
            raise AssertionError("Message d'absence de solution absent")
        if "Aucune solution disponible à rejouer" not in proc.stdout:
            raise AssertionError("Message de refus de rejeu absent")

    def test_interactif_porte_et_cle() -> None:
        niv04 = LEVELS_DIR / "04_porte.json"
        proc = executer_jar(
            java_bin, env, [str(niv04)], entree="d\nr\nod\nd\nd\nr\nd\np\nquitter\n"
        )
        verifier_sans_stacktrace(proc, "interactif 04_porte")
        if "Victoire !" not in proc.stdout:
            raise AssertionError("Victoire non atteinte sur 04_porte.json en mode interactif")

    def test_interactif_rejouer_direct_et_alias() -> None:
        # rejouer sans avoir appelé resoudre d'abord + alias majuscules/espaces
        proc = executer_jar(
            java_bin,
            env,
            [str(niv01)],
            entree="  REJOUER  \n  DROITE \n RAMASSER \n droite \n déposer \n EXIT \n",
        )
        verifier_sans_stacktrace(proc, "interactif rejouer direct + alias")
        if "Solution trouvée en 4 actions" not in proc.stdout:
            raise AssertionError("rejouer direct devrait lancer la résolution automatiquement")
        if "--- Étape 4/4 : DEPOSER ---" not in proc.stdout:
            raise AssertionError("rejouer direct devrait exécuter toutes les étapes")
        if "Victoire !" not in proc.stdout or "À bientôt !" not in proc.stdout:
            raise AssertionError("Messages finaux absents lors des alias interactifs")

    suite.verifier("Interactif : partie manuelle gagnante (01)", test_interactif_victoire_manuelle)
    suite.verifier(
        "Interactif : erreur + impossible + aide + recommencer + resoudre + rejouer + rejouer pas",
        test_interactif_commandes_et_rejeu,
    )
    suite.verifier("Interactif : EOF brutal (stdin vide)", test_interactif_eof_brutal)
    suite.verifier("Interactif : niveau insoluble 07 (resoudre + rejouer)", test_interactif_insoluble)
    suite.verifier("Interactif : clé et ouverture de porte (04)", test_interactif_porte_et_cle)
    suite.verifier("Interactif : rejouer direct sans resoudre + alias et casse", test_interactif_rejouer_direct_et_alias)

    # ------------------------------------------------------------------
    # 11. Intégrité SHA-256 des 8 niveaux officiels
    # ------------------------------------------------------------------
    section("11. Intégrité SHA-256 des 8 niveaux officiels")

    def test_integrite_levels_sha256() -> None:
        if not REF_LEVELS_DIR.is_dir():
            raise AssertionError(f"Dossier de référence introuvable : {REF_LEVELS_DIR}")
        ref_files = sorted(p.name for p in REF_LEVELS_DIR.glob("*.json"))
        loc_files = sorted(p.name for p in LEVELS_DIR.glob("*.json"))
        assert_eq(ref_files, loc_files, "Liste des fichiers JSON dans levels/")
        assert_eq(8, len(loc_files), "Exactement 8 niveaux officiels")
        for nom in ref_files:
            h_ref = sha256_fichier(REF_LEVELS_DIR / nom)
            h_loc = sha256_fichier(LEVELS_DIR / nom)
            assert_eq(h_ref, h_loc, f"SHA-256 différent pour {nom}")

    suite.verifier("Comparaison SHA-256 octet par octet des 8 niveaux officiels", test_integrite_levels_sha256)

    # ------------------------------------------------------------------
    # Bilan global
    # ------------------------------------------------------------------
    print("\n============================================================")
    print(f"BILAN GLOBAL : {suite.reussis}/{suite.total} tests réussis, {len(suite.echecs)} échec(s)")
    print("============================================================")
    if suite.echecs:
        print("Détail des échecs :")
        for echec in suite.echecs:
            print(f"  - {echec}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
