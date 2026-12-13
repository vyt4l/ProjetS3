package io;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import modele.Action;

/**
 * Lecture et validation d'une liste d'actions JSON depuis un flux d'entrée (mode {@code --test}).
 */
public final class LecteurActions {

    private static final int TAILLE_TAMPON = 4096;

    private LecteurActions() {
    }

    /**
     * Lit intégralement un flux UTF-8 contenant un objet JSON {@code {"actions":[...]}} et
     * convertit chaque nom d'action en instance d'{@link Action}.
     *
     * @param entree flux d'entrée contenant l'objet JSON
     * @return liste immuable des actions à exécuter dans l'ordre
     * @throws IOException              en cas d'erreur de lecture du flux
     * @throws IllegalArgumentException si l'entrée JSON ou l'une des actions est invalide
     */
    public static List<Action> lireDepuisFlux(InputStream entree) throws IOException {
        if (entree == null) {
            throw new IllegalArgumentException("Le flux d'entrée ne doit pas être nul.");
        }
        String texte = lireTexte(entree);
        if (texte.isBlank()) {
            throw new IllegalArgumentException("Entrée JSON vide.");
        }
        return analyserActions(texte);
    }

    private static String lireTexte(InputStream entree) throws IOException {
        BufferedReader lecteur = new BufferedReader(
                new InputStreamReader(entree, StandardCharsets.UTF_8));
        StringBuilder contenu = new StringBuilder();
        char[] tampon = new char[TAILLE_TAMPON];
        int caracteresLus;
        while ((caracteresLus = lecteur.read(tampon)) != -1) {
            contenu.append(tampon, 0, caracteresLus);
        }
        return contenu.toString();
    }

    private static List<Action> analyserActions(String texte) {
        try {
            JsonElement racine = JsonParser.parseString(texte);
            if (!racine.isJsonObject()) {
                throw new IllegalArgumentException("La racine JSON doit être un objet.");
            }
            JsonObject objet = racine.getAsJsonObject();
            JsonElement actionsElement = objet.get("actions");
            if (!objet.has("actions") || actionsElement == null || !actionsElement.isJsonArray()) {
                throw new IllegalArgumentException(
                        "Le champ 'actions' est obligatoire et doit être un tableau JSON.");
            }
            return extraireActions(actionsElement.getAsJsonArray());
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("JSON d'actions invalide : " + e.getMessage(), e);
        }
    }

    private static List<Action> extraireActions(JsonArray tableauActions) {
        List<Action> actions = new ArrayList<>(tableauActions.size());
        for (JsonElement element : tableauActions) {
            if (element == null
                    || !element.isJsonPrimitive()
                    || !element.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException(
                        "Chaque action du tableau 'actions' doit être une chaîne de caractères.");
            }
            actions.add(ConvertisseurAction.depuisNom(element.getAsString()));
        }
        return List.copyOf(actions);
    }
}
