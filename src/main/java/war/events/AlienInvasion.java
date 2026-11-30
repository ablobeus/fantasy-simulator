package war.events;

import war.sim.ActionRecord;
import war.sim.Config;
import war.sim.Simulation;
import war.units.DeathCause;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;

import java.util.List;

/**
 * A UFO appears over the battlefield for several minutes. Every minute it flies to a random
 * spot and fires its beam: every unit in the 3x3 area under it takes laser damage (both armies),
 * and the unit in the centre cell is abducted. The UFO picks its spot without looking at the
 * units, so every policy set meets the same invasion (fair Phase 1 / Phase 2 comparison).
 *
 * @author Engineer 1
 */
public final class AlienInvasion extends WorldEvent {

    /** Row the UFO is hovering over. */
    private int ufoRow;
    /** Column the UFO is hovering over. */
    private int ufoCol;
    /** True during the minute the UFO arrived (it already fired once that minute). */
    private boolean justArrived;
    /** Furthest the UFO drifts in one minute, in cells. */
    private static final int DRIFT = 4;

    /** Creates a new invasion (it starts when triggered). */
    public AlienInvasion() {
        super(); // nothing extra to set up
    }

    @Override
    public String trigger(Simulation sim) {
        int duration = randomBetween(sim, Config.ALIEN_MIN_DURATION, Config.ALIEN_MAX_DURATION); // how long it stays
        setDuration(duration); // store it
        pickFirstSpot(sim); // first hovering position
        justArrived = true; // do not fire twice in the arrival minute
        ActionRecord action = ActionRecord.area(ActionRecord.Kind.UFO_ARRIVE, ufoRow, ufoCol, Config.ALIEN_BEAM_RADIUS);
        sim.record(action); // for the GUI
        String beamResult = fireBeam(sim); // first beam right away
        return "ALIEN INVASION! A UFO appears over (" + ufoRow + "," + ufoCol + ") - " + beamResult; // log line
    }

    @Override
    public void onStep(Simulation sim) {
        super.onStep(sim); // count down
        if (justArrived) { // the arrival minute already had its beam
            justArrived = false; // fire normally from next minute
            return; // nothing more this minute
        }
        if (isFinished()) { // its time is over
            return; // end() sends it away
        }
        drift(sim); // fly a little to a new spot
        int row = ufoRow; // position before the beam (for the log)
        int col = ufoCol; // position before the beam (for the log)
        String beamResult = fireBeam(sim); // fire at the new spot
        sim.log("UFO beam at (" + row + "," + col + ") - " + beamResult); // log line
    }

    @Override
    public String end(Simulation sim) {
        ActionRecord action = ActionRecord.area(ActionRecord.Kind.UFO_LEAVE, ufoRow, ufoCol, 0); // the UFO leaves
        sim.record(action); // for the GUI
        return "The UFO flew away"; // log line
    }

    /** @param sim the running simulation; chooses a random cell between the two camps */
    private void pickFirstSpot(Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        ufoRow = randomBetween(sim, 1, grid.getRows() - 2); // random row
        ufoCol = randomBetween(sim, minCol(), maxCol(sim)); // random column away from the camps
    }

    /** @param sim the running simulation; moves the UFO up to DRIFT cells in each direction */
    private void drift(Simulation sim) {
        int newRow = ufoRow + randomBetween(sim, -DRIFT, DRIFT); // random step up/down
        int newCol = ufoCol + randomBetween(sim, -DRIFT, DRIFT); // random step left/right
        Grid grid = sim.getGrid(); // the battlefield
        int lowestRow = 1; // first row the UFO may use
        int highestRow = grid.getRows() - 2; // last row the UFO may use
        if (newRow < lowestRow) { // too far up
            newRow = lowestRow; // stop at the edge
        }
        if (newRow > highestRow) { // too far down
            newRow = highestRow; // stop at the edge
        }
        int lowestCol = minCol(); // first column the UFO may use
        int highestCol = maxCol(sim); // last column the UFO may use
        if (newCol < lowestCol) { // too close to the Kingdom camp
            newCol = lowestCol; // stop there
        }
        if (newCol > highestCol) { // too close to the Horde camp
            newCol = highestCol; // stop there
        }
        ufoRow = newRow; // stay on the battlefield
        ufoCol = newCol; // stay away from the camps
    }

    /** @return first column the UFO may hover over */
    private static int minCol() {
        return Config.CAMP_WIDTH + 1; // right of the Kingdom camp
    }

    /**
     * @param sim the running simulation
     * @return last column the UFO may hover over
     */
    private static int maxCol(Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        return grid.getCols() - 2 - Config.CAMP_WIDTH; // left of the Horde camp
    }

    /**
     * Fires the beam at the current spot.
     *
     * @param sim the running simulation
     * @return what the beam did, for the log
     */
    private String fireBeam(Simulation sim) {
        ActionRecord beam = ActionRecord.area(ActionRecord.Kind.ALIEN_BEAM, ufoRow, ufoCol, Config.ALIEN_BEAM_RADIUS);
        sim.record(beam); // for the GUI
        Grid grid = sim.getGrid(); // the battlefield
        Cell center = grid.getCell(ufoRow, ufoCol); // cell under the UFO
        Unit taken = center.getOccupant(); // unit that will be abducted, if any
        int hits = 0; // units hit by lasers
        List<Cell> area = grid.cellsInArea(ufoRow, ufoCol, Config.ALIEN_BEAM_RADIUS); // beam area
        for (Cell cell : area) { // every cell under the beam
            int dmg = randomBetween(sim, Config.ALIEN_MIN_DAMAGE, Config.ALIEN_MAX_DAMAGE); // rolled for every cell (fair runs)
            Unit victim = cell.getOccupant(); // unit there
            if (victim != null && victim != taken) { // someone else is standing here
                sim.applyDamage(null, victim, dmg, DeathCause.ALIEN); // laser hit
                hits++; // count it
            }
        }
        if (taken == null) { // nobody under the UFO
            return hits + " units zapped"; // log text
        }
        ActionRecord abduction = ActionRecord.abduct(taken); // the unit floats up into the UFO
        sim.record(abduction); // for the GUI
        int allHp = taken.getHp(); // everything it has left
        sim.applyDamage(null, taken, allHp, DeathCause.ALIEN); // gone
        return hits + " units zapped, " + taken + " abducted"; // log text
    }
}
