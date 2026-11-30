package war.units;

import war.sim.Simulation;

/**
 * Units that can damage enemies. Healers do not implement this interface.
 *
 * @author Engineer 2
 */
public interface Attacker {

    /**
     * @param target the enemy
     * @param sim    the running simulation
     * @return true if this unit can hit the target from where it stands right now
     */
    boolean canAttack(Unit target, Simulation sim);

    /**
     * Performs this step's attack on the target. Call only when canAttack is true.
     *
     * @param target the enemy
     * @param sim    the running simulation
     */
    void fight(Unit target, Simulation sim);
}
