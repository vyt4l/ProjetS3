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
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Ouvrir;
import modele.Ramasser;

/** Conversion et lecture JSON des actions pour le mode --test et le formatage. */
public final class ActionsJson {

    private ActionsJson() {
    }

    public static Action depuisNom(String nom) {
        if (nom == null) {
            throw new IllegalArgumentException("Action nulle.");
        }
        return switch (nom) {
            case "HAUT" -> new Deplacer(Direction.HAUT);
            case "BAS" -> new Deplacer(Direction.BAS);
            case "GAUCHE" -> new Deplacer(Direction.GAUCHE);
            case "DROITE" -> new Deplacer(Direction.DROITE);
            case "RAMASSER" -> new Ramasser();
            case "DEPOSER" -> new Deposer();
            case "OUVRIR_HAUT" -> new Ouvrir(Direction.HAUT);
            case "OUVRIR_BAS" -> new Ouvrir(Direction.BAS);
            case "OUVRIR_GAUCHE" -> new Ouvrir(Direction.GAUCHE);
            case "OUVRIR_DROITE" -> new Ouvrir(Direction.DROITE);
            default -> throw new IllegalArgumentException("Action inconnue : " + nom);
        };
    }

    public static String versNom(Action action) {
        if (action == null) {
            throw new IllegalArgumentException("Action nulle.");
        }
        return switch (action) {
            case Deplacer(var dir) -> dir.name();
            case Ramasser r -> "RAMASSER";
            case Deposer d -> "DEPOSER";
            case Ouvrir(var dir) -> "OUVRIR_" + dir.name();
        };
    }

    public static List<Action> lireDepuisFlux(InputStream entree) throws IOException {
        if (entree == null) {
            throw new IllegalArgumentException("Flux d'entree nul.");
        }
        String texte = lireTout(entree);
        if (texte.isBlank()) {
            throw new IllegalArgumentException("Entree JSON vide.");
        }
        try {
            JsonElement racine = JsonParser.parseString(texte);
            if (!racine.isJsonObject()) {
                throw new IllegalArgumentException("La racine JSON doit etre un objet.");
            }
            JsonObject objet = racine.getAsJsonObject();
            JsonElement champ = objet.get("actions");
            if (!objet.has("actions") || champ == null || !champ.isJsonArray()) {
                throw new IllegalArgumentException("Le champ 'actions' doit etre un tableau JSON.");
            }
            JsonArray tableau = champ.getAsJsonArray();
            List<Action> actions = new ArrayList<>();
            for (JsonElement elem : tableau) {
                if (elem == null || !elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException("Chaque action doit etre une chaine.");
                }
                actions.add(depuisNom(elem.getAsString()));
            }
            return List.copyOf(actions);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("JSON d'actions invalide : " + e.getMessage(), e);
        }
    }

    private static String lireTout(InputStream entree) throws IOException {
        BufferedReader lecteur = new BufferedReader(new InputStreamReader(entree, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        char[] tampon = new char[4096];
        int lus;
        while ((lus = lecteur.read(tampon)) != -1) {
            sb.append(tampon, 0, lus);
        }
        return sb.toString();
    }
}
