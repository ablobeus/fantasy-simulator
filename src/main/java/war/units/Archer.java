package war.units;

import war.army.Side;
import war.sim.ActionRecord;
import war.sim.Simulation;
import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

/**
 * Ranged fighter: weak armor, shoots from up to 4 cells away.
 * Trees block long shots: a target in a forest must be one cell closer.
 *
 * @author Engineer 2
 */
public class Archer extends Unit implements Attacker {

    /** Longest shooting distance on open ground. */
    private static final int RANGE = 4;

    /**
     * Creates an archer at full health.
     *
     * @param id   unique number
     * @param side owning army
     */
    public Archer(int id, Side side) {
        super(id, side, 70, 8, 14, 3, 0.70); // hp, attack window, defense, hit chance
    }

    /**
     * Copy constructor.
     *
     * @param other archer to copy
     */
    private Archer(Archer other) {
        super(other); // copy the shared fields
    }

    @Override
    public Unit deepCopy() {
        return new Archer(this); // independent copy
    }

    @Override
    public String getTypeName() {
        return "Archer"; // report name
    }

    @Override
    public boolean canAttack(Unit target, Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        Cell targetCell = grid.getCell(target.getRow(), target.getCol()); // where the target stands
        int range = RANGE; // start with the full range
        if (targetCell != null) { // the target stands on the grid
            Terrain ground = targetCell.getEffectiveTerrain(); // what the target stands on
            if (ground == Terrain.FOREST) { // trees in the way
                range = RANGE - 1; // forest cover shortens the shot
            }
        }
        return Grid.distance(this, target) <= range; // inside the effective range
    }

    @Override
    protected ActionRecord.Kind attackKind() {
        return ActionRecord.Kind.ARROW; // archers shoot
    }

    @Override
    public void fight(Unit target, Simulation sim) {
        basicStrike(target, sim); // one arrow
    }
}
