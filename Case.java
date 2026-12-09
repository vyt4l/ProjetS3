abstract class Case {

    abstract boolean estFranchissable();

    // Retourne le caractère représentant le terrain.
    abstract char symbole();

    // Indique si la case accepte une livraison.
    boolean accepteLivraison() {
        return false;
    }

    // Ouvre la case si elle correspond à une porte.
    boolean ouvrir() {
        return false;
    }

    // Effet déclenché lorsque le robot entre sur la case.
    void apresEntree(Robot robot) {
        // Par défaut, aucun effet particulier.
    }
}

class Sol extends Case {

    @Override
    boolean estFranchissable() {
        return true;
    }

    @Override
    char symbole() {
        return '.';
    }
}

class Mur extends Case {

    @Override
    boolean estFranchissable() {
        return false;
    }

    @Override
    char symbole() {
        return '#';
    }
}

class ZoneLivraison extends Case {

    @Override
    boolean estFranchissable() {
        return true;
    }

    @Override
    boolean accepteLivraison() {
        return true;
    }

    @Override
    char symbole() {
        return 'D';
    }
}

class StationRecharge extends Case {

    @Override
    boolean estFranchissable() {
        return true;
    }

    @Override
    char symbole() {
        return 'C';
    }

    @Override
    void apresEntree(Robot robot) {
        robot.recharger();
    }
}

class Porte extends Case {
    private boolean ouverte = false;

    @Override
    boolean estFranchissable() {
        return ouverte;
    }

    @Override
    char symbole() {
        return ouverte ? '/' : 'X';
    }

    @Override
    boolean ouvrir() {
        if (ouverte) {
            return false;
        }

        ouverte = true;
        return true;
    }
}
