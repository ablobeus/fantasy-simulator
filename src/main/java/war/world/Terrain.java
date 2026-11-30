package war.world;

/**
 * Types of ground a cell can have.
 * The first five are permanent ground; FLOODED and CRACKED are temporary hazards
 * laid on top of the ground by events.
 *
 * @author Engineer 1
 */
public enum Terrain {

    /** Open ground: normal movement, no bonus. */
    PLAIN(1, 0.0, true, '.', "plain"),
    /** Trees: units inside get +20% defense. */
    FOREST(1, 0.2, true, '"', "forest"),
    /** Rock: nobody can enter. */
    MOUNTAIN(1, 0.0, false, '^', "mountain"),
    /** Water: slow to cross, floods start here. */
    RIVER(2, 0.0, true, '~', "river"),
    /** An army's home zone: healing and reinforcements. */
    CAMP(1, 0.1, true, '+', "camp"),
    /** Temporary hazard after a flood: very slow and damaging. */
    FLOODED(3, 0.0, true, '=', "flooded"),
    /** Temporary hazard after an earthquake: slow and damaging. */
    CRACKED(2, 0.0, true, '%', "cracked");

    /** Steps needed to enter a cell of this terrain. */
    private final int moveCost;
    /** Fraction added to a unit's defense while it stands here. */
    private final double defenseBonus;
    /** True if units are allowed to stand on this terrain. */
    private final boolean passable;
    /** Character used when the grid is printed in the console. */
    private final char symbol;
    /** Name of the PNG file (without extension) for the GUI. */
    private final String spriteName;

    /**
     * Creates a terrain type.
     *
     * @param moveCost     steps needed to enter
     * @param defenseBonus defense fraction bonus
     * @param passable     whether units can stand here
     * @param symbol       console character
     * @param spriteName   sprite file name
     */
    Terrain(int moveCost, double defenseBonus, boolean passable, char symbol, String spriteName) {
        this.moveCost = moveCost; // store the movement cost
        this.defenseBonus = defenseBonus; // store the defense bonus
        this.passable = passable; // store whether units may enter
        this.symbol = symbol; // store the console character
        this.spriteName = spriteName; // store the sprite name
    }

    /** @return steps needed to enter a cell of this terrain */
    public int getMoveCost() {
        return moveCost; // return the stored movement cost
    }

    /** @return defense fraction bonus for units standing here */
    public double getDefenseBonus() {
        return defenseBonus; // return the stored defense bonus
    }

    /** @return true if units can stand on this terrain */
    public boolean isPassable() {
        return passable; // return the stored passable flag
    }

    /** @return console character for this terrain */
    public char getSymbol() {
        return symbol; // return the stored console character
    }

    /** @return sprite file name for this terrain */
    public String getSpriteName() {
        return spriteName; // return the stored sprite name
    }

    /** @return true if this terrain is a temporary hazard (flood or crack) */
    public boolean isHazard() {
        return this == FLOODED || this == CRACKED; // only these two damage units each step
    }
}
