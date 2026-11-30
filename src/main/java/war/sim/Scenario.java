package war.sim;

import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

import java.util.Random;

/**
 * The battle situations the simulation can run. Each scenario sets the map,
 * the starting armies and how often each random event happens.
 *
 * @author Engineer 1
 */
public enum Scenario {

    /** Balanced armies on open ground with some trees. Shows the base problem. */
    OPEN_FIELD("Open Field", "Open ground, few events",
            new int[]{18, 10, 6, 3, 3}, new int[]{16, 8, 4, 2, 2},
            0.010, 0.030, 0.004, 0.0, 0.010, 0.003),

    /** A river splits the field and floods often. */
    RIVER_VALLEY("River Valley", "A river crosses the middle and floods often",
            new int[]{18, 10, 6, 3, 3}, new int[]{16, 8, 4, 2, 2},
            0.010, 0.030, 0.004, 0.040, 0.010, 0.003),

    /** Mountains with a narrow pass; frequent earthquakes. */
    MOUNTAIN_PASS("Mountain Pass", "Narrow pass between mountains, frequent earthquakes",
            new int[]{18, 10, 6, 3, 3}, new int[]{16, 8, 4, 2, 2},
            0.010, 0.030, 0.030, 0.0, 0.010, 0.003),

    /** The Horde attacks with double reinforcements across a moat. */
    SIEGE("Siege", "Horde attacks with heavy reinforcements across a moat",
            new int[]{18, 10, 6, 3, 3}, new int[]{16, 8, 4, 2, 2},
            0.008, 0.060, 0.004, 0.020, 0.010, 0.003),

    /** Random map and mixed events. */
    RANDOM("Random", "Random trees, rocks and river",
            new int[]{18, 10, 6, 3, 3}, new int[]{16, 8, 4, 2, 2},
            0.010, 0.035, 0.012, 0.025, 0.015, 0.008);

    /** Name shown in menus and reports. */
    private final String displayName;
    /** One-line description. */
    private final String description;
    /** Kingdom units: warriors, archers, mages, sorcerers, healers. */
    private final int[] kingdomComposition;
    /** Horde units in the same order. */
    private final int[] hordeComposition;
    /** Chance per step of a Kingdom reinforcement. */
    private final double kingdomReinforceChance;
    /** Chance per step of a Horde reinforcement. */
    private final double hordeReinforceChance;
    /** Chance per step of an earthquake. */
    private final double quakeChance;
    /** Chance per step of a flood. */
    private final double floodChance;
    /** Chance per step of a mana storm. */
    private final double stormChance;
    /** Chance per step of an alien invasion. */
    private final double alienChance;

    /**
     * @param displayName            menu name
     * @param description            one-line description
     * @param kingdomComposition     Kingdom starting units
     * @param hordeComposition       Horde starting units
     * @param kingdomReinforceChance Kingdom wave chance per step
     * @param hordeReinforceChance   Horde wave chance per step
     * @param quakeChance            earthquake chance per step
     * @param floodChance            flood chance per step
     * @param stormChance            mana storm chance per step
     * @param alienChance            alien invasion chance per step
     */
    Scenario(String displayName, String description, int[] kingdomComposition, int[] hordeComposition,
             double kingdomReinforceChance, double hordeReinforceChance, double quakeChance,
             double floodChance, double stormChance, double alienChance) {
        this.displayName = displayName; // store the name
        this.description = description; // store the description
        this.kingdomComposition = kingdomComposition; // store Kingdom units
        this.hordeComposition = hordeComposition; // store Horde units
        this.kingdomReinforceChance = kingdomReinforceChance; // store the chance
        this.hordeReinforceChance = hordeReinforceChance; // store the chance
        this.quakeChance = quakeChance; // store the chance
        this.floodChance = floodChance; // store the chance
        this.stormChance = stormChance; // store the chance
        this.alienChance = alienChance; // store the chance
    }

    /**
     * Draws this scenario's permanent ground (camps are added afterwards by the simulation).
     *
     * @param grid an all-plain grid
     * @param rng  setup random generator
     */
    public void buildTerrain(Grid grid, Random rng) {
        if (this == OPEN_FIELD) { // open ground
            scatter(grid, rng, Terrain.FOREST, 25); // a few groups of trees
        } else if (this == RIVER_VALLEY) { // a river in the middle
            buildRiverValley(grid); // the bending river
            scatter(grid, rng, Terrain.FOREST, 15); // some trees
        } else if (this == MOUNTAIN_PASS) { // mountains with a gap
            buildMountainPass(grid); // the mountain band
            scatter(grid, rng, Terrain.FOREST, 10); // a few trees
        } else if (this == SIEGE) { // a moat
            buildMoat(grid); // the straight moat
            scatter(grid, rng, Terrain.FOREST, 20); // trees
        } else { // RANDOM
            buildRandomMap(grid, rng); // random trees, rocks and river
        }
    }

    /** @param grid the grid; draws a two-cell-wide river that bends a little */
    private static void buildRiverValley(Grid grid) {
        for (int r = 0; r < grid.getRows(); r++) { // every row
            int col = 14 + (r / 5) % 2; // the river bends a little
            Cell left = grid.getCell(r, col); // first river cell of this row
            left.setGround(Terrain.RIVER); // river cell
            Cell right = grid.getCell(r, col + 1); // second river cell of this row
            right.setGround(Terrain.RIVER); // two cells wide
        }
    }

    /** @param grid the grid; draws a band of mountains with an open gap in rows 7 to 12 */
    private static void buildMountainPass(Grid grid) {
        for (int r = 0; r < grid.getRows(); r++) { // every row
            boolean inPass = r >= 7 && r <= 12; // the open gap
            if (inPass) { // this row is the pass
                continue; // leave it open
            }
            for (int c = 13; c <= 16; c++) { // mountain band
                Cell cell = grid.getCell(r, c); // cell in the band
                cell.setGround(Terrain.MOUNTAIN); // rock
            }
        }
    }

    /** @param grid the grid; draws a straight moat in column 10 */
    private static void buildMoat(Grid grid) {
        for (int r = 0; r < grid.getRows(); r++) { // every row
            Cell cell = grid.getCell(r, 10); // moat cell
            cell.setGround(Terrain.RIVER); // the moat
        }
    }

    /**
     * Random trees, random rocks and (half of the time) a wandering river.
     *
     * @param grid the grid
     * @param rng  setup random generator
     */
    private static void buildRandomMap(Grid grid, Random rng) {
        int trees = 20 + rng.nextInt(20); // 20..39 trees
        scatter(grid, rng, Terrain.FOREST, trees); // place them
        int rocks = 5 + rng.nextInt(10); // 5..14 rocks
        scatter(grid, rng, Terrain.MOUNTAIN, rocks); // place them
        boolean hasRiver = rng.nextBoolean(); // half of the maps get a river
        if (!hasRiver) { // no river this time
            return; // map finished
        }
        int col = 10 + rng.nextInt(10); // somewhere in the middle
        for (int r = 0; r < grid.getRows(); r++) { // every row
            int wander = rng.nextInt(3) - 1; // -1, 0 or +1
            col = col + wander; // wander left/right
            if (col < 9) { // too far left
                col = 9; // stay in the middle area
            }
            if (col > 20) { // too far right
                col = 20; // stay in the middle area
            }
            Cell cell = grid.getCell(r, col); // river cell of this row
            cell.setGround(Terrain.RIVER); // river cell
        }
    }

    /**
     * Turns random middle cells (away from the camps and start zones) into the given terrain.
     *
     * @param grid    the grid
     * @param rng     setup random generator
     * @param terrain terrain to place
     * @param count   number of cells
     */
    private static void scatter(Grid grid, Random rng, Terrain terrain, int count) {
        int minCol = 10; // keep the Kingdom start zone clear
        int maxCol = grid.getCols() - 11; // keep the Horde start zone clear
        for (int i = 0; i < count; i++) { // one cell at a time
            int r = rng.nextInt(grid.getRows()); // random row
            int c = minCol + rng.nextInt(maxCol - minCol + 1); // random middle column
            Cell cell = grid.getCell(r, c); // the chosen cell
            if (cell.getGround() == Terrain.PLAIN) { // do not overwrite rivers or rocks
                cell.setGround(terrain); // place the terrain
            }
        }
    }

    /** @return menu name */
    public String getDisplayName() {
        return displayName; // the name
    }

    @Override
    public String toString() {
        return displayName; // nice text in menus and the GUI list
    }

    /** @return one-line description */
    public String getDescription() {
        return description; // the description
    }

    /** @return copy of the Kingdom composition */
    public int[] getKingdomComposition() {
        return kingdomComposition.clone(); // copy so callers cannot change the scenario
    }

    /** @return copy of the Horde composition */
    public int[] getHordeComposition() {
        return hordeComposition.clone(); // copy so callers cannot change the scenario
    }

    /** @return Kingdom wave chance per step */
    public double getKingdomReinforceChance() {
        return kingdomReinforceChance; // the chance
    }

    /** @return Horde wave chance per step */
    public double getHordeReinforceChance() {
        return hordeReinforceChance; // the chance
    }

    /** @return earthquake chance per step */
    public double getQuakeChance() {
        return quakeChance; // the chance
    }

    /** @return flood chance per step */
    public double getFloodChance() {
        return floodChance; // the chance
    }

    /** @return alien invasion chance per step */
    public double getAlienChance() {
        return alienChance; // the chance
    }

    /** @return mana storm chance per step */
    public double getStormChance() {
        return stormChance; // the chance
    }
}
