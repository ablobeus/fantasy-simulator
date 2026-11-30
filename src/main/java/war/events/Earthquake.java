package war.events;

import war.sim.ActionRecord;
import war.sim.Config;
import war.sim.Simulation;
import war.units.DeathCause;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

import java.util.ArrayList;
import java.util.List;

/**
 * Shakes a 5x5 area: damages every unit inside and leaves cracked ground for a while.
 *
 * @author Engineer 1
 */
public class Earthquake extends WorldEvent {

    /** Cells this quake cracked (restored when it ends). */
    private final List<Cell> crackedCells = new ArrayList<>();
    /** Centre row, for the log. */
    private int centerRow;
    /** Centre column, for the log. */
    private int centerCol;

    /** Creates a new Earthquake. */
    public Earthquake() {
        super(); // nothing extra to set up
    }

    @Override
    public String trigger(Simulation sim) {
        int margin = Config.CAMP_WIDTH + 1; // keep the quake out of the camps
        Grid grid = sim.getGrid(); // the battlefield
        centerRow = randomBetween(sim, 0, grid.getRows() - 1); // random row
        centerCol = randomBetween(sim, margin, grid.getCols() - 1 - margin); // random middle column
        int hits = 0; // units hit
        List<Cell> area = grid.cellsInArea(centerRow, centerCol, Config.QUAKE_RADIUS); // 5x5 area
        for (Cell cell : area) { // every shaken cell
            int dmg = randomBetween(sim, Config.QUAKE_MIN_DAMAGE, Config.QUAKE_MAX_DAMAGE); // rolled for every cell so runs stay comparable
            Unit victim = cell.getOccupant(); // unit there
            if (victim != null) { // someone is standing here
                sim.applyDamage(null, victim, dmg, DeathCause.ENVIRONMENT); // hurt the unit
                hits++; // count it
            }
            boolean changed = cell.applyHazard(Terrain.CRACKED); // crack the ground
            if (changed) { // the cell is now cracked
                crackedCells.add(cell); // remember to repair later
            }
        }
        int duration = randomBetween(sim, Config.QUAKE_MIN_DURATION, Config.QUAKE_MAX_DURATION); // how long cracks last
        setDuration(duration); // store it
        ActionRecord action = ActionRecord.area(ActionRecord.Kind.QUAKE, centerRow, centerCol, Config.QUAKE_RADIUS);
        sim.record(action); // for the GUI
        return "EARTHQUAKE at (" + centerRow + "," + centerCol + "), " + hits + " units hit"; // log line
    }

    @Override
    public String end(Simulation sim) {
        for (Cell cell : crackedCells) { // every cracked cell
            cell.clearHazard(Terrain.CRACKED); // repair it
        }
        return "Ground at (" + centerRow + "," + centerCol + ") settled"; // log line
    }
}
