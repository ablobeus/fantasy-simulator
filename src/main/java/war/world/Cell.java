package war.world;

import war.sim.Config;
import war.units.Unit;

import java.util.Random;

/**
 * One square of the battlefield grid.
 * A cell has permanent ground, an optional temporary hazard and at most one unit.
 *
 * @author Engineer 1
 */
public class Cell {

    /** Row index of this cell in the grid. */
    private final int row;
    /** Column index of this cell in the grid. */
    private final int col;
    /** Permanent ground of this cell. */
    private Terrain ground;
    /** Temporary hazard (FLOODED or CRACKED), or null when there is none. */
    private Terrain hazard;
    /** Unit standing on this cell, or null when the cell is empty. */
    private Unit occupant;

    /**
     * Creates a cell with plain ground.
     *
     * @param row row index
     * @param col column index
     */
    public Cell(int row, int col) {
        this.row = row; // remember the row
        this.col = col; // remember the column
        this.ground = Terrain.PLAIN; // every cell starts as plain ground
        this.hazard = null; // no hazard at the start
        this.occupant = null; // no unit at the start
    }

    /**
     * Deep copy of the terrain of this cell. The occupant is NOT copied;
     * the grid copy re-places the copied units itself.
     *
     * @return a new cell with the same ground and hazard
     */
    public Cell copyTerrain() {
        Cell copy = new Cell(row, col); // new cell at the same position
        copy.ground = ground; // same permanent ground (enum values are safe to share)
        copy.hazard = hazard; // same temporary hazard
        return copy; // give back the independent copy
    }

    /** @return the terrain that currently decides movement and drawing */
    public Terrain getEffectiveTerrain() {
        if (hazard != null) { // a hazard covers the ground while it lasts
            return hazard; // flood or crack
        }
        return ground; // normal ground
    }

    /** @return true if no unit stands here and the ground can be entered */
    public boolean isFree() {
        return occupant == null && isPassable(); // empty and walkable
    }

    /** @return true if units can stand on this cell */
    public boolean isPassable() {
        return ground.isPassable(); // hazards never block, only the ground can
    }

    /** @return steps needed to enter this cell */
    public int getMoveCost() {
        Terrain current = getEffectiveTerrain(); // hazard or ground
        return current.getMoveCost(); // the hazard cost wins while active
    }

    /** @return defense fraction bonus for a unit standing here */
    public double getDefenseBonus() {
        Terrain current = getEffectiveTerrain(); // hazard or ground
        return current.getDefenseBonus(); // hazards give no cover
    }

    /** @return true if this cell currently has a flood or crack */
    public boolean hasHazard() {
        return hazard != null; // null means no hazard
    }

    /**
     * Rolls the environment damage a unit on this cell takes this step.
     *
     * @param rng the simulation random generator
     * @return HP to remove (0 when there is no hazard)
     */
    public int rollEnvironmentDamage(Random rng) {
        if (hazard == Terrain.FLOODED) { // flood water hurts the most
            return randomBetween(rng, Config.FLOOD_MIN_DAMAGE, Config.FLOOD_MAX_DAMAGE); // flood window
        }
        if (hazard == Terrain.CRACKED) { // cracked ground hurts a little
            return randomBetween(rng, Config.CRACK_MIN_DAMAGE, Config.CRACK_MAX_DAMAGE); // crack window
        }
        return 0; // safe ground
    }

    /**
     * Puts a temporary hazard on this cell. Mountains and camps are never covered.
     *
     * @param newHazard FLOODED or CRACKED
     * @return true if the hazard was applied
     */
    public boolean applyHazard(Terrain newHazard) {
        if (ground == Terrain.MOUNTAIN || ground == Terrain.CAMP) { // protected ground
            return false; // nothing changed
        }
        hazard = newHazard; // the hazard now covers the ground
        return true; // report that the cell changed
    }

    /**
     * Removes the hazard only if it is still the given type
     * (another event may have replaced it in the meantime).
     *
     * @param oldHazard the hazard type the ending event created
     */
    public void clearHazard(Terrain oldHazard) {
        if (hazard == oldHazard) { // only remove our own hazard
            hazard = null; // ground is visible again
        }
    }

    /**
     * Draws a whole number between min and max (both included).
     *
     * @param rng random generator
     * @param min lowest value
     * @param max highest value
     * @return the random value
     */
    private static int randomBetween(Random rng, int min, int max) {
        return min + rng.nextInt(max - min + 1); // shift a 0-based draw into the window
    }

    /** @return row index */
    public int getRow() {
        return row; // return the row
    }

    /** @return column index */
    public int getCol() {
        return col; // return the column
    }

    /** @return permanent ground */
    public Terrain getGround() {
        return ground; // return the ground
    }

    /** @param ground new permanent ground (used while building a map) */
    public void setGround(Terrain ground) {
        this.ground = ground; // replace the ground
    }

    /** @return current hazard or null */
    public Terrain getHazard() {
        return hazard; // return the hazard
    }

    /** @return the unit on this cell or null */
    public Unit getOccupant() {
        return occupant; // return the occupant
    }

    /** @param occupant unit to place here, or null to empty the cell */
    public void setOccupant(Unit occupant) {
        this.occupant = occupant; // store the new occupant
    }
}
