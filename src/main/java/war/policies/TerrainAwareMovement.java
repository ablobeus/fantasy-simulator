package war.policies;

import war.sim.Config;
import war.world.Cell;

/**
 * Phase 2 movement: prefers fast ground and avoids floods and cracks when a detour exists.
 *
 * @author Engineer 3
 */
public class TerrainAwareMovement extends GridPathMovement {

    /** Creates a new TerrainAwareMovement. */
    public TerrainAwareMovement() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "Terrain-aware (avoids hazards)"; // report name
    }

    @Override
    protected int enterCost(Cell cell) {
        int cost = cell.getMoveCost(); // slow ground costs more
        if (cell.hasHazard()) { // flood or crack
            cost += Config.HAZARD_PATH_PENALTY; // strongly avoid it
        }
        return cost; // total weight
    }
}
