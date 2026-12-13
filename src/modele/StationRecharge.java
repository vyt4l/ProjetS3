package modele;

import java.util.Objects;

/**
 * Station de recharge restaurant l'énergie maximale du robot lors de son entrée.
 */
public final class StationRecharge extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return true;
    }

    @Override
    public void apresEntree(Robot robot) {
        Objects.requireNonNull(robot, "Le robot ne doit pas être nul.");
        robot.recharger();
    }

    @Override
    public CaseTerrain copieIndependante() {
        return this;
    }
}
