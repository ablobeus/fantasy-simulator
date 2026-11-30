package war.units;

import war.army.Side;
import war.sim.Simulation;
import war.world.Grid;

/**
 * Front-line sword fighter: strong, armored, attacks only adjacent enemies.
 *
 * @author Engineer 2
 */
public class Warrior extends Unit implements Attacker {

    /**
     * Creates a warrior at full health.
     *
     * @param id   unique number
     * @param side owning army
     */
    public Warrior(int id, Side side) {
        super(id, side, 100, 12, 20, 6, 0.85); // hp, attack window, defense, hit chance
    }

    /**
     * Copy constructor.
     *
     * @param other warrior to copy
     */
    private Warrior(Warrior other) {
        super(other); // copy the shared fields
    }

    @Override
    public Unit deepCopy() {
        return new Warrior(this); // independent copy
    }

    @Override
    public String getTypeName() {
        return "Warrior"; // report name
    }

    @Override
    public boolean canAttack(Unit target, Simulation sim) {
        return Grid.distance(this, target) <= 1; // adjacent only
    }

    @Override
    public void fight(Unit target, Simulation sim) {
        basicStrike(target, sim); // one sword swing
    }
}
