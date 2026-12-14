package modele;

public final class StationRecharge extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return true;
    }

    @Override
    public void apresEntree(Robot robot) {
        robot.recharger();
    }
}
