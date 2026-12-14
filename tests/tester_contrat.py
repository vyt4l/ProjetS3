#!/usr/bin/env python3
"""Suite de tests de contrat et de non-regression pour robot.jar."""

import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent.parent
JAR = ROOT / "robot.jar"
GSON = ROOT / "lib" / "gson.jar"
LEVELS_DIR = ROOT / "levels"
CUSTOM_LEVELS_DIR = ROOT / "tests" / "levels"
REF_ROOT = Path("/mnt/games/revision/fac_cmtm/eprel-cours/Programmation Java 3/ressources")

OFFICIELS = [
    ("01_premiere_livraison.json", "solution", 4, 1),
    ("02_deux_colis.json", "solution", 12, 2),
    ("03_recharge.json", "solution", 6, 1),
    ("04_porte.json", "solution", 8, 1),
    ("05_murs.json", "solution", 10, 1),
    ("06_portes_recharge.json", "solution", 14, 1),
    ("07_inaccessible.json", "aucune_solution", 0, 1),
    ("08_livraisons_multiples.json", "solution", 12, 2),
]

CUSTOMS = [
    ("sans_murs_bordure.json", "solution", 5, 1),
    ("energie_zero_actions.json", "solution", 7, 1),
    ("multi_zones_livraison.json", "solution", 11, 2),
    ("piege_energie_insoluble.json", "aucune_solution", 0, 1),
    ("recharge_multiple.json", "solution", 20, 2),
]

total = 0
echecs = []


def detecter_jdk():
    candidats = []
    if os.environ.get("JAVA_HOME"):
        candidats.append(Path(os.environ["JAVA_HOME"]) / "bin")
    javac_path = shutil.which("javac")
    if javac_path:
        candidats.append(Path(javac_path).resolve().parent)
    for motif in sorted(Path("/usr/lib/jvm").glob("java-21*/bin")) + sorted(Path("/usr/lib/jvm").glob("java-*/bin")):
        candidats.append(motif)
    for d in candidats:
        jc, jv = d / "javac", d / "java"
        if jc.is_file() and jv.is_file():
            r = subprocess.run([str(jc), "--release", "21", "-version"], capture_output=True)
            if r.returncode == 0:
                return d
    sys.exit("Erreur : aucun JDK >= 21 trouve.")


JDK_BIN = detecter_jdk()
JAVA = str(JDK_BIN / "java")
JAVAC = str(JDK_BIN / "javac")
ENV_JDK = dict(os.environ, PATH=f"{JDK_BIN}:{os.environ.get('PATH', '')}")


def check(nom, fn):
    global total
    total += 1
    try:
        fn()
        print(f"  [OK] {nom}")
    except Exception as exc:
        echecs.append((nom, str(exc)))
        print(f"  [ECHEC] {nom} -> {exc}")


def lancer_jar(args, stdin_text=None, cwd=None):
    return subprocess.run(
        [JAVA, "-jar", str(JAR)] + args,
        input=stdin_text,
        text=True,
        capture_output=True,
        timeout=15,
        cwd=cwd,
    )


def verifier_schema_etat(data):
    attendus = {
        "position": list,
        "energie": int,
        "colisPorte": bool,
        "colisAuSol": list,
        "colisLivres": int,
        "cles": int,
        "clesAuSol": list,
        "portesOuvertes": list,
        "gagne": bool,
    }
    assert set(data.keys()) == set(attendus.keys()), f"Cles inattendues: {data.keys()}"
    for k, t in attendus.items():
        assert type(data[k]) is t, f"Type invalide pour {k}: {type(data[k])}"


def verifier_niveau(dossier, fichier, statut_att, longueur_att, nb_colis, resume=None):
    chemin = dossier / fichier
    r = lancer_jar([str(chemin), "--solve"])
    assert r.returncode == 0 and r.stderr == "", f"code={r.returncode} stderr={r.stderr!r}"
    sol = json.loads(r.stdout)
    assert set(sol.keys()) == {"statut", "actions", "etatsExplores"}
    assert sol["statut"] == statut_att, f"{fichier}: attendu {statut_att}, obtenu {sol}"
    assert type(sol["etatsExplores"]) is int and sol["etatsExplores"] >= 1
    assert len(sol["actions"]) == longueur_att, f"{fichier}: longueur {len(sol['actions'])} != {longueur_att}"

    t = lancer_jar([str(chemin), "--test"], json.dumps({"actions": sol["actions"]}))
    assert t.returncode == 0 and t.stderr == "", f"--test echoue: {t.stderr!r}"
    etat = json.loads(t.stdout)
    verifier_schema_etat(etat)
    if statut_att == "solution":
        assert etat["gagne"] is True and etat["colisLivres"] == nb_colis
        assert etat["colisAuSol"] == [] and etat["colisPorte"] is False
    else:
        assert etat["gagne"] is False
    if resume is not None:
        resume.append((fichier, statut_att, len(sol["actions"]), sol["etatsExplores"], etat["energie"]))


def tester_unitaires():
    with tempfile.TemporaryDirectory(prefix="tests_robot_") as tmp:
        sources = sorted(str(p) for p in (ROOT / "src").rglob("*.java"))
        r1 = subprocess.run(
            [JAVAC, "--release", "21", "-encoding", "UTF-8", "-Xlint:all", "-Werror",
             "-cp", str(GSON), "-d", tmp] + sources + [str(ROOT / "tests" / "TestsUnitaires.java")],
            capture_output=True, text=True,
        )
        assert r1.returncode == 0, f"Compilation echouee:\n{r1.stderr}"
        r2 = subprocess.run([JAVA, "-cp", f"{tmp}:{GSON}", "TestsUnitaires"], capture_output=True, text=True)
        assert r2.returncode == 0, f"TestsUnitaires echoue:\n{r2.stdout}\n{r2.stderr}"
        for ligne in r2.stdout.strip().splitlines():
            print(f"    {ligne}")


def verifier_erreur(args, stdin_text=None):
    r = lancer_jar(args, stdin_text=stdin_text)
    assert r.returncode != 0, f"Attendait une erreur, obtenu code 0 (stdout={r.stdout!r})"
    assert r.stdout == "", f"stdout non vide sur erreur: {r.stdout!r}"
    assert r.stderr.strip() != "", "stderr vide sur erreur"


def main():
    print(f"JDK detecte : {JAVA}")

    print("\n=== 1. Script officiel verifier_exemple.py ===")
    verifier_py = REF_ROOT / "verifier_exemple.py"
    if verifier_py.is_file():
        def run_verif():
            r = subprocess.run([sys.executable, str(verifier_py), str(JAR)], capture_output=True, text=True, env=ENV_JDK)
            assert r.returncode == 0 and "Mode --test : OK" in r.stdout and "Mode --solve : OK" in r.stdout, r.stdout + r.stderr
        check("verifier_exemple.py", run_verif)

    print("\n=== 2. Compilation stricte et TestsUnitaires.java ===")
    check("javac --release 21 -Xlint:all -Werror + TestsUnitaires", tester_unitaires)

    print("\n=== 3. Les 8 niveaux officiels (--solve + --test) ===")
    resume = []
    for fichier, statut, longueur, nb_colis in OFFICIELS:
        check(f"Officiel {fichier}", lambda f=fichier, s=statut, l=longueur, n=nb_colis: verifier_niveau(LEVELS_DIR, f, s, l, n, resume))
    print("\n  Fichier                        | Statut          | Actions | Etats | Energie")
    print("  " + "-" * 76)
    for f, s, a, e, en in resume:
        print(f"  {f:<30} | {s:<15} | {a:>7} | {e:>5} | {en:>7}")

    print("\n=== 4. Niveaux synthetiques et execution depuis /tmp ===")
    for fichier, statut, longueur, nb_colis in CUSTOMS:
        check(f"Custom {fichier}", lambda f=fichier, s=statut, l=longueur, n=nb_colis: verifier_niveau(CUSTOM_LEVELS_DIR, f, s, l, n))

    def test_tmp():
        niv = str(LEVELS_DIR / "01_premiere_livraison.json")
        r = lancer_jar([niv, "--solve"], cwd="/tmp")
        assert r.returncode == 0 and json.loads(r.stdout)["statut"] == "solution"
    check("Execution hors-arbre depuis /tmp", test_tmp)

    def test_cas_limites():
        niv = str(LEVELS_DIR / "01_premiere_livraison.json")
        r0 = lancer_jar([niv, "--test"], '{"actions":[]}')
        assert r0.returncode == 0
        e0 = json.loads(r0.stdout)
        verifier_schema_etat(e0)
        assert e0["position"] == [1, 1] and e0["energie"] == 6 and e0["gagne"] is False

        r1 = lancer_jar([niv, "--test"], '{"actions":["HAUT","RAMASSER","DEPOSER","OUVRIR_DROITE"]}')
        assert json.loads(r1.stdout) == e0

        r2 = lancer_jar([niv, "--test"], '{"actions":["DROITE","RAMASSER","DROITE","DEPOSER","DROITE"]}')
        e2 = json.loads(r2.stdout)
        assert e2["gagne"] is True and e2["position"] == [1, 4] and e2["energie"] == 3
    check("Mode --test : liste vide, actions impossibles, actions apres victoire", test_cas_limites)

    print("\n=== 5. Niveaux invalides, stdin invalides et CLI invalides ===")
    check("Fichier niveau inexistant", lambda: verifier_erreur([str(ROOT / "inexistant.json"), "--solve"]))
    cas_niveaux_invalides = [
        ("vide", ""),
        ("json malforme", "{nom:"),
        ("texte parasite", '{"nom":"A","energieMax":5,"grille":["RPD"]} extra'),
        ("racine tableau", "[]"),
        ("nom absent", '{"energieMax":5,"grille":["RPD"]}'),
        ("nom vide", '{"nom":"   ","energieMax":5,"grille":["RPD"]}'),
        ("energie 0", '{"nom":"A","energieMax":0,"grille":["RPD"]}'),
        ("energie negative", '{"nom":"A","energieMax":-3,"grille":["RPD"]}'),
        ("energie flottant 4.0", '{"nom":"A","energieMax":4.0,"grille":["RPD"]}'),
        ("energie scientifique", '{"nom":"A","energieMax":1e2,"grille":["RPD"]}'),
        ("energie chaine", '{"nom":"A","energieMax":"4","grille":["RPD"]}'),
        ("energie overflow", '{"nom":"A","energieMax":2147483648,"grille":["RPD"]}'),
        ("grille vide", '{"nom":"A","energieMax":5,"grille":[]}'),
        ("grille non rectangulaire", '{"nom":"A","energieMax":5,"grille":["RPD",".."]}'),
        ("symbole inconnu", '{"nom":"A","energieMax":5,"grille":["R?PD"]}'),
        ("0 robot", '{"nom":"A","energieMax":5,"grille":["..PD"]}'),
        ("2 robots", '{"nom":"A","energieMax":5,"grille":["RRPD"]}'),
        ("0 colis", '{"nom":"A","energieMax":5,"grille":["R..D"]}'),
        ("0 livraison", '{"nom":"A","energieMax":5,"grille":["R..P"]}'),
    ]
    with tempfile.TemporaryDirectory(prefix="niv_invalides_") as tmp:
        for i, (label, contenu) in enumerate(cas_niveaux_invalides):
            p = Path(tmp) / f"bad_{i}.json"
            p.write_text(contenu, encoding="utf-8")
            check(f"Niveau invalide ({label})", lambda chemin=str(p): verifier_erreur([chemin, "--solve"]))

    niv1 = str(LEVELS_DIR / "01_premiere_livraison.json")
    for label, flux in [
        ("vide", ""),
        ("malforme", "{bad"),
        ("tableau racine", "[]"),
        ("champ absent", "{}"),
        ("actions non tableau", '{"actions":"DROITE"}'),
        ("element null", '{"actions":[null]}'),
        ("element entier", '{"actions":[123]}'),
        ("minuscule", '{"actions":["droite"]}'),
        ("inconnue", '{"actions":["SAUTER"]}'),
    ]:
        check(f"--test stdin invalide ({label})", lambda f=flux: verifier_erreur([niv1, "--test"], f))

    for label, args in [
        ("0 arg", []),
        ("3 args", [niv1, "--test", "--solve"]),
        ("option inconnue", [niv1, "--bad"]),
        ("--test seul", ["--test"]),
        ("--solve seul", ["--solve"]),
        ("ordre inverse", ["--solve", niv1]),
    ]:
        check(f"CLI invalide ({label})", lambda a=args: verifier_erreur(a))

    print("\n=== 6. Mode interactif et integrite des niveaux officiels ===")
    def test_interactif():
        r = lancer_jar([niv1], "inconnu\nz\naide\nd\nr\nd\np\nrecommencer\nresoudre\nrejouer\nrejouer pas\nx\nquitter\n")
        assert r.returncode == 0 and r.stderr == "", r.stderr
        assert "Victoire" in r.stdout and "Etape 4/4" in r.stdout
        r_eof = lancer_jar([niv1], "")
        assert r_eof.returncode == 0
        r_ins = lancer_jar([str(LEVELS_DIR / "07_inaccessible.json")], "resoudre\nrejouer\nquitter\n")
        assert r_ins.returncode == 0 and "Aucune solution" in r_ins.stdout
    check("Sessions interactives (jeu manuel, erreurs, solveur, rejeu, EOF)", test_interactif)

    if (REF_ROOT / "levels").is_dir():
        def test_sha():
            for fichier, *_ in OFFICIELS:
                h1 = hashlib.sha256((LEVELS_DIR / fichier).read_bytes()).hexdigest()
                h2 = hashlib.sha256((REF_ROOT / "levels" / fichier).read_bytes()).hexdigest()
                assert h1 == h2, f"{fichier} modifie"
        check("Integrite SHA-256 des 8 niveaux officiels", test_sha)

    print(f"\nBILAN : {total - len(echecs)}/{total} tests reussis, {len(echecs)} echec(s)")
    if echecs:
        sys.exit(1)


if __name__ == "__main__":
    main()
