package war.events;

import war.sim.ActionRecord;
import war.sim.Config;
import war.sim.Simulation;
import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A river overflows: cells around a random river cell become flooded for a while.
 * Maps without a river cannot flood.
 *
 * @author Engineer 1
 */
public class Flood extends WorldEvent {

    /** Cells this flood covered (dried when it ends). */
    private final List<Cell> floodedCells = new ArrayList<>();
    /** The river cell where the flood started, for the log. */
    private Cell source;

    /** Creates a new Flood. */
    public Flood() {
        super(); // nothing extra to set up
    }

    @Override
    public String trigger(Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        List<Cell> rivers = grid.riverCells(); // possible flood sources
        if (rivers.isEmpty()) { // no river on this map
            return null; // the flood cannot happen
        }
        Random eventRng = sim.getEventRng(); // random numbers for events
        int index = eventRng.nextInt(rivers.size()); // random position in the list
        source = rivers.get(index); // random river cell
        int radius = randomBetween(sim, Config.FLOOD_MIN_RADIUS, Config.FLOOD_MAX_RADIUS); // flood size
        List<Cell> area = grid.cellsInArea(source.getRow(), source.getCol(), radius); // flood area
        for (Cell cell : area) { // every cell in the flood area
            boolean changed = cell.applyHazard(Terrain.FLOODED); // water covers the cell
            if (changed) { // the cell is now flooded
                floodedCells.add(cell); // remember to dry it later
            }
        }
        int duration = randomBetween(sim, Config.FLOOD_MIN_DURATION, Config.FLOOD_MAX_DURATION); // how long it lasts
        setDuration(duration); // store it
        ActionRecord action = ActionRecord.area(ActionRecord.Kind.FLOOD, source.getRow(), source.getCol(), radius);
        sim.record(action); // for the GUI
        return "FLOOD at river (" + source.getRow() + "," + source.getCol() + "), radius " + radius; // log line
    }

    @Override
    public String end(Simulation sim) {
        for (Cell cell : floodedCells) { // every flooded cell
            cell.clearHazard(Terrain.FLOODED); // the water goes down
        }
        return "Flood at (" + source.getRow() + "," + source.getCol() + ") receded"; // log line
    }
}
