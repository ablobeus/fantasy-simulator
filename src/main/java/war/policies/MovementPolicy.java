package war.policies;

import war.sim.Simulation;
import war.units.Unit;
import war.world.Cell;

/**
 * Decides which neighbouring cell a unit steps into on its way to a goal.
 * Phase 1 uses {@link DirectMovement}; Phase 2 uses {@link TerrainAwareMovement}.
 *
 * @author Engineer 3
 */
public interface MovementPolicy {

    /** @return policy name shown in reports */
    String getName();

    /**
     * @param unit    the moving unit
     * @param goalRow goal row
     * @param goalCol goal column
     * @param sim     the running simulation
     * @return the free neighbouring cell to step into, or null to stay
     */
    Cell nextStep(Unit unit, int goalRow, int goalCol, Simulation sim);
}
