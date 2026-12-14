package modele;

public sealed interface Action permits Deplacer, Ramasser, Deposer, Ouvrir {
}
