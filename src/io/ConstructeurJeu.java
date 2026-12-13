package io;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import modele.CaseTerrain;
import modele.Colis;
import modele.Grille;
import modele.Jeu;
import modele.Mur;
import modele.Porte;
import modele.Position;
import modele.Robot;
import modele.Sol;
import modele.StationRecharge;
import modele.ZoneLivraison;

/**
 * Construit une instance du modèle {@link Jeu} à partir de données de niveau chargées.
 */
public final class ConstructeurJeu {

    private ConstructeurJeu() {
    }

    /**
     * Convertit des données de niveau en une partie initiale prête à être exécutée.
     *
     * @param donnees données validées du niveau
     * @return nouvelle instance de {@link Jeu}
     * @throws IllegalArgumentException si les données ou la grille sont invalides
     */
    public static Jeu construire(NiveauData donnees) {
        if (donnees == null) {
            throw new IllegalArgumentException("Les données du niveau ne doivent pas être nulles.");
        }
        List<String> lignes = donnees.grille();
        int hauteur = lignes.size();
        int largeur = lignes.get(0).length();
        if (largeur == 0) {
            throw new IllegalArgumentException("Les lignes de la grille ne doivent pas être vides.");
        }
        AccumulateurGrille accumulateur = new AccumulateurGrille(hauteur, largeur);
        for (int ligne = 0; ligne < hauteur; ligne++) {
            remplirLigne(ligne, lignes.get(ligne), largeur, accumulateur);
        }
        accumulateur.verifierInvariants();
        Grille grille = new Grille(
                accumulateur.cases, accumulateur.colisAuSol, accumulateur.clesAuSol);
        Robot robot = new Robot(accumulateur.positionRobot, donnees.energieMax());
        return new Jeu(donnees.nom(), grille, robot);
    }

    private static void remplirLigne(
            int ligne, String texteLigne, int largeur, AccumulateurGrille accumulateur) {
        if (texteLigne.length() != largeur) {
            throw new IllegalArgumentException(
                    "Toutes les lignes de la grille doivent avoir la même longueur.");
        }
        for (int colonne = 0; colonne < largeur; colonne++) {
            char symbole = texteLigne.charAt(colonne);
            accumulateur.placerSymbole(new Position(ligne, colonne), symbole);
        }
    }

    private static final class AccumulateurGrille {

        private final CaseTerrain[][] cases;
        private final Map<Position, Colis> colisAuSol;
        private final Set<Position> clesAuSol;
        private Position positionRobot;
        private int nombreLivraisons;
        private int prochainIdentifiantColis;

        private AccumulateurGrille(int hauteur, int largeur) {
            this.cases = new CaseTerrain[hauteur][largeur];
            this.colisAuSol = new HashMap<>();
            this.clesAuSol = new HashSet<>();
            this.positionRobot = null;
            this.nombreLivraisons = 0;
            this.prochainIdentifiantColis = 0;
        }

        private void placerSymbole(Position position, char symbole) {
            cases[position.ligne()][position.colonne()] = creerCaseTerrain(position, symbole);
        }

        private CaseTerrain creerCaseTerrain(Position position, char symbole) {
            return switch (symbole) {
                case '#' -> new Mur();
                case '.' -> new Sol();
                case 'R' -> enregistrerRobot(position);
                case 'P' -> enregistrerColis(position);
                case 'D' -> enregistrerLivraison();
                case 'C' -> new StationRecharge();
                case 'K' -> enregistrerCle(position);
                case 'X' -> new Porte();
                default -> throw new IllegalArgumentException(
                        "Symbole inconnu dans la grille : " + symbole);
            };
        }

        private CaseTerrain enregistrerRobot(Position position) {
            if (positionRobot != null) {
                throw new IllegalArgumentException(
                        "La grille ne doit contenir qu'un seul robot (R).");
            }
            positionRobot = position;
            return new Sol();
        }

        private CaseTerrain enregistrerColis(Position position) {
            colisAuSol.put(position, new Colis(prochainIdentifiantColis));
            prochainIdentifiantColis++;
            return new Sol();
        }

        private CaseTerrain enregistrerLivraison() {
            nombreLivraisons++;
            return new ZoneLivraison();
        }

        private CaseTerrain enregistrerCle(Position position) {
            clesAuSol.add(position);
            return new Sol();
        }

        private void verifierInvariants() {
            if (positionRobot == null) {
                throw new IllegalArgumentException(
                        "La grille doit contenir exactement un robot (R).");
            }
            if (colisAuSol.isEmpty()) {
                throw new IllegalArgumentException(
                        "La grille doit contenir au moins un colis (P).");
            }
            if (nombreLivraisons < 1) {
                throw new IllegalArgumentException(
                        "La grille doit contenir au moins une zone de livraison (D).");
            }
        }
    }
}
