package war.policies;

import war.world.Cell;

/**
 * Phase 1 movement: shortest route by number of cells. Ignores slow ground,
 * floods and cracks, so units walk straight through hazards.
 *
 * @author Engineer 3
 */
public class DirectMovement extends GridPathMovement {

    /** Creates a new DirectMovement. */
    public DirectMovement() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "Direct (ignores hazards)"; // report name
    }

    @Override
    protected int enterCost(Cell cell) {
        return 1; // every cell looks the same
    }
}
