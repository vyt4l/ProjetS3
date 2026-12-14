package vue;

import java.util.List;
import modele.CaseTerrain;
import modele.Jeu;
import modele.Mur;
import modele.Porte;
import modele.Position;
import modele.Sol;
import modele.StationRecharge;
import modele.ZoneLivraison;

/** Affichage en console de la grille, du statut du robot et des messages de partie. */
public final class VueConsole {

    public void afficherBienvenue(Jeu jeu) {
        System.out.println("=== Robot de livraison : " + jeu.nomNiveau() + " ===");
        System.out.println("Tapez 'aide' pour les commandes, 'quitter' pour sortir.");
        System.out.println();
        afficherEtat(jeu);
    }

    public void afficherEtat(Jeu jeu) {
        for (int l = 0; l < jeu.hauteurGrille(); l++) {
            StringBuilder ligne = new StringBuilder();
            for (int c = 0; c < jeu.largeurGrille(); c++) {
                ligne.append(symboleCase(jeu, new Position(l, c)));
            }
            System.out.println(ligne);
        }
        Position pos = jeu.positionRobot();
        System.out.println("Niveau : " + jeu.nomNiveau()
                + " | Position : (" + pos.ligne() + ", " + pos.colonne() + ")");
        System.out.println("Energie : " + jeu.energieRobot() + "/" + jeu.energieMaxRobot()
                + " | Colis porte : " + (jeu.robotPorteColis() ? "oui" : "non")
                + " | Colis livres : " + jeu.colisLivres() + "/" + jeu.nombreInitialColis()
                + " | Cles : " + jeu.clesRobot());
        afficherInfoCaseCourante(jeu);
        System.out.println("Legende : R=robot P=colis K=cle @=colis+cle D=livraison C=recharge X=porte O=ouverte #=mur .=sol");
    }

    public void afficherAide() {
        System.out.println("Commandes :");
        System.out.println("  Deplacements : z / haut, s / bas, q / gauche, d / droite");
        System.out.println("  Objets       : r / ramasser, p / deposer");
        System.out.println("  Portes       : oz / ouvrir haut, os / ouvrir bas, oq / ouvrir gauche, od / ouvrir droite");
        System.out.println("  Solveur      : resoudre, rejouer, rejouer pas");
        System.out.println("  Partie       : recommencer, aide, quitter (ou x)");
    }

    public void afficherMessage(String message) {
        System.out.println(message);
    }

    public void afficherInvite() {
        System.out.print("> ");
        System.out.flush();
    }

    public void afficherResolution(String statutJson, List<String> nomsActions, int etatsExplores) {
        switch (statutJson) {
            case "solution" -> {
                System.out.println("Solution trouvee en " + nomsActions.size()
                        + " action(s) (" + etatsExplores + " etat(s) explore(s)).");
                System.out.println("Actions : " + String.join(", ", nomsActions));
            }
            case "aucune_solution" ->
                    System.out.println("Aucune solution trouvee (" + etatsExplores + " etat(s) explore(s)).");
            default ->
                    System.out.println("Limite atteinte avant de conclure (" + etatsExplores + " etat(s) explore(s)).");
        }
    }

    public void afficherEtapeRejeu(int numero, int total, String nomAction, Jeu jeu) {
        System.out.println("--- Etape " + numero + "/" + total + " : " + nomAction + " ---");
        afficherEtat(jeu);
    }

    public void afficherVictoire(Jeu jeu) {
        System.out.println("Victoire ! Tous les colis ("
                + jeu.colisLivres() + "/" + jeu.nombreInitialColis() + ") ont ete livres.");
    }

    private char symboleCase(Jeu jeu, Position pos) {
        if (pos.equals(jeu.positionRobot())) {
            return 'R';
        }
        boolean colis = jeu.aColisAuSol(pos);
        boolean cle = jeu.aCleAuSol(pos);
        if (colis && cle) {
            return '@';
        }
        if (colis) {
            return 'P';
        }
        if (cle) {
            return 'K';
        }
        return symboleTerrain(jeu.caseA(pos));
    }

    private char symboleTerrain(CaseTerrain caseTerrain) {
        return switch (caseTerrain) {
            case Sol s -> '.';
            case Mur m -> '#';
            case ZoneLivraison z -> 'D';
            case StationRecharge c -> 'C';
            case Porte p -> p.estPorteOuverte() ? 'O' : 'X';
        };
    }

    private void afficherInfoCaseCourante(Jeu jeu) {
        Position pos = jeu.positionRobot();
        String info = switch (jeu.caseA(pos)) {
            case ZoneLivraison z -> "zone de livraison";
            case StationRecharge c -> "station de recharge";
            case Porte p -> p.estPorteOuverte() ? "porte ouverte" : "porte fermee";
            case Sol s -> "";
            case Mur m -> "";
        };
        if (jeu.aColisAuSol(pos)) {
            info = info.isEmpty() ? "colis au sol" : info + ", colis au sol";
        }
        if (jeu.aCleAuSol(pos)) {
            info = info.isEmpty() ? "cle au sol" : info + ", cle au sol";
        }
        if (!info.isEmpty()) {
            System.out.println("Case actuelle : " + info);
        }
    }
}
