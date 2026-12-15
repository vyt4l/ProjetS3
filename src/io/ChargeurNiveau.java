package io;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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

/** Lecture, validation et construction d'un niveau depuis un fichier JSON. */
public final class ChargeurNiveau {

    private static final String SYMBOLES = "#.RPDCKX";

    private ChargeurNiveau() {
    }

    public static NiveauData charger(Path fichier) throws IOException {
        if (fichier == null) {
            throw new IllegalArgumentException("Chemin de fichier nul.");
        }
        String texte = Files.readString(fichier, StandardCharsets.UTF_8);
        if (texte.isBlank()) {
            throw new IllegalArgumentException("Fichier JSON vide.");
        }
        try {
            JsonElement racine = JsonParser.parseString(texte);
            if (!racine.isJsonObject()) {
                throw new IllegalArgumentException("La racine doit etre un objet JSON.");
            }
            JsonObject objet = racine.getAsJsonObject();
            String nom = lireChaine(objet.get("nom"), "nom");
            if (nom.isBlank()) {
                throw new IllegalArgumentException("Le nom ne peut pas etre vide.");
            }
            int energieMax = lireEntierPositif(objet.get("energieMax"));
            List<String> grille = lireGrille(objet.get("grille"));
            return new NiveauData(nom, energieMax, grille);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Fichier JSON invalide : " + e.getMessage(), e);
        }
    }

    public static Jeu chargerJeu(Path fichier) throws IOException {
        return construireJeu(charger(fichier));
    }

    public static Jeu construireJeu(NiveauData donnees) {
        if (donnees == null) {
            throw new IllegalArgumentException("Donnees nulles.");
        }
        List<String> lignes = donnees.grille();
        int hauteur = lignes.size();
        int largeur = lignes.get(0).length();
        CaseTerrain[][] cases = new CaseTerrain[hauteur][largeur];
        Map<Position, Colis> colis = new HashMap<>();
        Set<Position> cles = new HashSet<>();
        Position posRobot = null;
        int idColis = 0;

        for (int l = 0; l < hauteur; l++) {
            String ligne = lignes.get(l);
            if (ligne.length() != largeur) {
                throw new IllegalArgumentException("La grille doit etre rectangulaire.");
            }
            for (int c = 0; c < largeur; c++) {
                Position pos = new Position(l, c);
                char ch = ligne.charAt(c);
                cases[l][c] = creerCase(ch);
                if (ch == 'R') {
                    if (posRobot != null) {
                        throw new IllegalArgumentException("Plusieurs robots dans la grille.");
                    }
                    posRobot = pos;
                } else if (ch == 'P') {
                    colis.put(pos, new Colis(idColis++));
                } else if (ch == 'K') {
                    cles.add(pos);
                }
            }
        }
        if (posRobot == null) {
            throw new IllegalArgumentException("Aucun robot dans la grille.");
        }
        return new Jeu(donnees.nom(), new Grille(cases, colis, cles), new Robot(posRobot, donnees.energieMax()));
    }

    private static CaseTerrain creerCase(char symbole) {
        return switch (symbole) {
            case '#' -> new Mur();
            case '.', 'R', 'P', 'K' -> new Sol();
            case 'D' -> new ZoneLivraison();
            case 'C' -> new StationRecharge();
            case 'X' -> new Porte();
            default -> throw new IllegalArgumentException("Symbole inconnu : " + symbole);
        };
    }

    private static String lireChaine(JsonElement element, String nomChamp) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(nomChamp + " doit etre une chaine.");
        }
        return element.getAsString();
    }

    private static int lireEntierPositif(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            throw new IllegalArgumentException("energieMax doit etre un entier positif.");
        }
        JsonPrimitive valeur = element.getAsJsonPrimitive();
        String texte = valeur.toString();
        if (!valeur.isNumber() || !estEntierEcrit(texte)) {
            throw new IllegalArgumentException("energieMax doit etre un entier positif.");
        }
        try {
            int energie = Integer.parseInt(texte);
            if (energie <= 0) {
                throw new IllegalArgumentException("energieMax doit etre strictement positif.");
            }
            return energie;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("energieMax depasse la plage int.");
        }
    }

    // Vrai si le texte est un entier ecrit sans point, sans exposant et sans zero en tete
    // (un signe '-' eventuel est accepte, la valeur sera ensuite refusee si elle est negative).
    private static boolean estEntierEcrit(String texte) {
        int debut = texte.startsWith("-") ? 1 : 0;
        if (debut == texte.length()) {
            return false;
        }
        if (texte.charAt(debut) == '0' && texte.length() - debut > 1) {
            return false;
        }
        for (int i = debut; i < texte.length(); i++) {
            if (texte.charAt(i) < '0' || texte.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    private static List<String> lireGrille(JsonElement element) {
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException("grille doit etre un tableau de chaines.");
        }
        JsonArray lignes = element.getAsJsonArray();
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("La grille ne peut pas etre vide.");
        }
        List<String> grille = new ArrayList<>();
        int largeur = -1;
        int robots = 0;
        int colis = 0;
        int livraisons = 0;
        for (JsonElement elem : lignes) {
            String ligne = lireChaine(elem, "ligne de grille");
            if (largeur == -1) {
                largeur = ligne.length();
            }
            if (largeur == 0 || ligne.length() != largeur) {
                throw new IllegalArgumentException("La grille doit etre rectangulaire et non vide.");
            }
            for (int i = 0; i < ligne.length(); i++) {
                char s = ligne.charAt(i);
                if (SYMBOLES.indexOf(s) < 0) {
                    throw new IllegalArgumentException("Symbole inconnu : " + s);
                }
                if (s == 'R') {
                    robots++;
                } else if (s == 'P') {
                    colis++;
                } else if (s == 'D') {
                    livraisons++;
                }
            }
            grille.add(ligne);
        }
        if (robots != 1 || colis < 1 || livraisons < 1) {
            throw new IllegalArgumentException("Il faut exactement 1 robot, au moins 1 colis et 1 zone D.");
        }
        return grille;
    }
}
