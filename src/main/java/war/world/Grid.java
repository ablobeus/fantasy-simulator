package war.world;

import war.units.Unit;

import java.util.ArrayList;
import java.util.List;

/**
 * The battlefield: a 2D array of cells plus helpers for placing and moving units.
 *
 * @author Engineer 1
 */
public class Grid {

    /** The cells of the battlefield, indexed [row][col]. */
    private final Cell[][] cells;
    /** Number of rows. */
    private final int rows;
    /** Number of columns. */
    private final int cols;

    /**
     * Creates a grid of plain cells.
     *
     * @param rows number of rows
     * @param cols number of columns
     */
    public Grid(int rows, int cols) {
        this.rows = rows; // store the height
        this.cols = cols; // store the width
        this.cells = new Cell[rows][cols]; // allocate the 2D array
        for (int r = 0; r < rows; r++) { // every row
            for (int c = 0; c < cols; c++) { // every column
                cells[r][c] = new Cell(r, c); // create a plain cell
            }
        }
    }

    /**
     * Deep copy of the terrain only (no units). The caller places copied units afterwards.
     *
     * @return an independent grid with the same ground and hazards
     */
    public Grid copyTerrain() {
        Grid copy = new Grid(rows, cols); // new grid of the same size
        for (int r = 0; r < rows; r++) { // every row
            for (int c = 0; c < cols; c++) { // every column
                Cell original = cells[r][c]; // the cell to copy
                copy.cells[r][c] = original.copyTerrain(); // independent cell copy
            }
        }
        return copy; // return the deep copy
    }

    /**
     * @param row row index
     * @param col column index
     * @return true if the position is on the grid
     */
    public boolean inBounds(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols; // all four edges checked
    }

    /**
     * @param row row index
     * @param col column index
     * @return the cell at the position, or null when outside the grid
     */
    public Cell getCell(int row, int col) {
        if (!inBounds(row, col)) { // outside the battlefield
            return null; // nothing there
        }
        return cells[row][col]; // the requested cell
    }

    /**
     * @param a first cell
     * @param b second cell
     * @return Manhattan distance between the two cells
     */
    public static int distance(Cell a, Cell b) {
        int rowDiff = Math.abs(a.getRow() - b.getRow()); // rows apart
        int colDiff = Math.abs(a.getCol() - b.getCol()); // columns apart
        return rowDiff + colDiff; // |dr| + |dc|
    }

    /**
     * @param a first unit
     * @param b second unit
     * @return Manhattan distance between the two units
     */
    public static int distance(Unit a, Unit b) {
        int rowDiff = Math.abs(a.getRow() - b.getRow()); // rows apart
        int colDiff = Math.abs(a.getCol() - b.getCol()); // columns apart
        return rowDiff + colDiff; // |dr| + |dc|
    }

    /**
     * @param cell centre cell
     * @return the up to four cells next to it (up, down, left, right)
     */
    public List<Cell> neighbors(Cell cell) {
        List<Cell> result = new ArrayList<>(); // at most four neighbours
        int[] rowSteps = {-1, 1, 0, 0}; // up, down, left, right (row change)
        int[] colSteps = {0, 0, -1, 1}; // up, down, left, right (column change)
        for (int i = 0; i < 4; i++) { // try each direction
            int nextRow = cell.getRow() + rowSteps[i]; // row of the neighbour
            int nextCol = cell.getCol() + colSteps[i]; // column of the neighbour
            Cell next = getCell(nextRow, nextCol); // neighbour or null
            if (next != null) { // ignore positions outside the grid
                result.add(next); // keep the neighbour
            }
        }
        return result; // all valid neighbours
    }

    /**
     * @param centerRow centre row
     * @param centerCol centre column
     * @param radius    1 gives 3x3, 2 gives 5x5
     * @return all cells inside the square area
     */
    public List<Cell> cellsInArea(int centerRow, int centerCol, int radius) {
        List<Cell> result = new ArrayList<>(); // collected cells
        for (int r = centerRow - radius; r <= centerRow + radius; r++) { // rows of the square
            for (int c = centerCol - radius; c <= centerCol + radius; c++) { // columns of the square
                Cell cell = getCell(r, c); // may be outside the grid
                if (cell != null) { // keep only real cells
                    result.add(cell); // add the cell
                }
            }
        }
        return result; // the area
    }

    /**
     * Puts a unit on a cell and updates the unit's position.
     *
     * @param unit the unit
     * @param cell the free target cell
     */
    public void place(Unit unit, Cell cell) {
        cell.setOccupant(unit); // the cell now holds the unit
        unit.setPosition(cell.getRow(), cell.getCol()); // the unit knows where it is
    }

    /**
     * Moves a unit from its current cell to another free cell.
     *
     * @param unit the unit to move
     * @param to   the free target cell
     */
    public void move(Unit unit, Cell to) {
        Cell from = getCell(unit.getRow(), unit.getCol()); // current cell
        if (from != null && from.getOccupant() == unit) { // only clear our own cell
            from.setOccupant(null); // leave the old cell
        }
        place(unit, to); // occupy the new cell
    }

    /**
     * Takes a unit off the grid (death or entering the healer tent).
     *
     * @param unit the unit to remove
     */
    public void remove(Unit unit) {
        Cell cell = getCell(unit.getRow(), unit.getCol()); // the unit's cell
        if (cell != null && cell.getOccupant() == unit) { // make sure it is this unit
            cell.setOccupant(null); // free the cell
        }
        unit.setPosition(-1, -1); // -1 means "not on the grid"
    }

    /**
     * Finds the free cell closest to a camp, searching outward ring by ring.
     *
     * @param camp the camp
     * @return a free cell, or null if the whole grid is full
     */
    public Cell findFreeCellNear(Camp camp) {
        int maxRing = rows + cols; // a ring this large covers the whole grid
        for (int ring = 0; ring <= maxRing; ring++) { // grow the search outward
            for (int r = 0; r < rows; r++) { // scan every row
                for (int c = 0; c < cols; c++) { // scan every column
                    int distance = camp.distanceTo(r, c); // steps from the camp
                    if (distance == ring && cells[r][c].isFree()) { // free cell in this ring
                        return cells[r][c]; // closest free cell found
                    }
                }
            }
        }
        return null; // grid completely full
    }

    /** @return every cell whose permanent ground is river */
    public List<Cell> riverCells() {
        List<Cell> result = new ArrayList<>(); // collected river cells
        for (int r = 0; r < rows; r++) { // every row
            for (int c = 0; c < cols; c++) { // every cell in the row
                Cell cell = cells[r][c]; // the current cell
                if (cell.getGround() == Terrain.RIVER) { // river ground
                    result.add(cell); // keep it
                }
            }
        }
        return result; // all river cells
    }

    /** @return the grid drawn with characters, units shown by their letter */
    public String toConsoleString() {
        String text = ""; // picture being built
        for (int r = 0; r < rows; r++) { // every row
            for (int c = 0; c < cols; c++) { // every cell
                Cell cell = cells[r][c]; // the current cell
                Unit u = cell.getOccupant(); // unit on the cell, if any
                char ch; // character for this cell
                if (u != null) { // a unit stands here
                    ch = u.getSymbol(); // the unit's letter wins
                } else { // empty cell
                    Terrain ground = cell.getEffectiveTerrain(); // what the cell looks like
                    ch = ground.getSymbol(); // the ground's character
                }
                text = text + ch; // add the character
            }
            text = text + "\n"; // next row on a new line
        }
        return text; // finished picture
    }

    /** @return number of rows */
    public int getRows() {
        return rows; // height
    }

    /** @return number of columns */
    public int getCols() {
        return cols; // width
    }
}
