package io;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lecture et validation stricte des fichiers de niveaux au format JSON.
 */
public final class ChargeurNiveau {

    private static final String SYMBOLES_AUTORISES = "#.RPDCKX";

    private ChargeurNiveau() {
    }

    /**
     * Charge et valide un niveau depuis un fichier JSON encodé en UTF-8.
     *
     * @param fichier chemin vers le fichier JSON du niveau
     * @return données validées du niveau
     * @throws IOException              en cas d'erreur de lecture du fichier
     * @throws IllegalArgumentException si le contenu JSON ou la structure du niveau est invalide
     */
    public static NiveauData charger(Path fichier) throws IOException {
        if (fichier == null) {
            throw new IllegalArgumentException("Le chemin du fichier de niveau ne doit pas être nul.");
        }
        String contenu = Files.readString(fichier, StandardCharsets.UTF_8);
        if (contenu.isBlank()) {
            throw new IllegalArgumentException("JSON de niveau invalide : fichier vide.");
        }
        try {
            JsonElement racine = JsonParser.parseString(contenu);
            if (!racine.isJsonObject()) {
                throw new IllegalArgumentException("La racine JSON du niveau doit être un objet.");
            }
            JsonObject objet = racine.getAsJsonObject();
            String nom = lireChaine(objet.get("nom"), "nom");
            if (nom.isBlank()) {
                throw new IllegalArgumentException("Le champ 'nom' ne doit pas être vide.");
            }
            int energieMax = lireEntierPositif(objet.get("energieMax"));
            List<String> grille = lireGrille(objet.get("grille"));
            return new NiveauData(nom, energieMax, grille);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("JSON de niveau invalide : " + e.getMessage(), e);
        }
    }

    private static String lireChaine(JsonElement element, String nomChamp) {
        if (element == null
                || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(
                    "Le champ '" + nomChamp + "' doit être une chaîne de caractères.");
        }
        return element.getAsString();
    }

    private static int lireEntierPositif(JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            throw new IllegalArgumentException(
                    "Le champ 'energieMax' doit être un entier strictement positif.");
        }
        JsonPrimitive valeur = element.getAsJsonPrimitive();
        String texte = valeur.toString();
        if (!valeur.isNumber() || !texte.matches("-?(0|[1-9][0-9]*)")) {
            throw new IllegalArgumentException(
                    "Le champ 'energieMax' doit être un entier strictement positif.");
        }
        try {
            int energieMax = new BigInteger(texte).intValueExact();
            if (energieMax <= 0) {
                throw new IllegalArgumentException(
                        "Le champ 'energieMax' doit être strictement positif.");
            }
            return energieMax;
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Le champ 'energieMax' dépasse la plage des entiers 32 bits.", e);
        }
    }

    private static List<String> lireGrille(JsonElement element) {
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException(
                    "Le champ 'grille' doit être un tableau de chaînes de caractères.");
        }
        JsonArray lignes = element.getAsJsonArray();
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("La grille du niveau ne doit pas être vide.");
        }
        List<String> grille = new ArrayList<>(lignes.size());
        CompteursGrille compteurs = new CompteursGrille();
        int largeurAttendue = -1;
        for (JsonElement ligneElement : lignes) {
            String ligne = lireChaine(ligneElement, "ligne de grille");
            largeurAttendue = verifierLargeurLigne(ligne, largeurAttendue);
            analyserSymbolesLigne(ligne, compteurs);
            grille.add(ligne);
        }
        verifierCompteurs(compteurs);
        return grille;
    }

    private static int verifierLargeurLigne(String ligne, int largeurAttendue) {
        int largeur = (largeurAttendue == -1) ? ligne.length() : largeurAttendue;
        if (largeur == 0 || ligne.length() != largeur) {
            throw new IllegalArgumentException(
                    "La grille doit être rectangulaire et contenir des lignes non vides.");
        }
        return largeur;
    }

    private static void analyserSymbolesLigne(String ligne, CompteursGrille compteurs) {
        for (int colonne = 0; colonne < ligne.length(); colonne++) {
            char symbole = ligne.charAt(colonne);
            if (SYMBOLES_AUTORISES.indexOf(symbole) < 0) {
                throw new IllegalArgumentException("Symbole inconnu dans la grille : " + symbole);
            }
            compteurs.compter(symbole);
        }
    }

    private static void verifierCompteurs(CompteursGrille compteurs) {
        if (compteurs.robots != 1 || compteurs.colis < 1 || compteurs.livraisons < 1) {
            throw new IllegalArgumentException(
                    "La grille doit contenir exactement un robot (R), au moins un colis (P)"
                            + " et au moins une zone de livraison (D).");
        }
    }

    private static final class CompteursGrille {

        private int robots;
        private int colis;
        private int livraisons;

        private void compter(char symbole) {
            switch (symbole) {
                case 'R' -> robots++;
                case 'P' -> colis++;
                case 'D' -> livraisons++;
                default -> {
                }
            }
        }
    }
}
