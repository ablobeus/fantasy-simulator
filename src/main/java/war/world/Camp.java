package war.world;

/**
 * The rectangular home zone of one army: healer tent, mana well and reinforcement spawn.
 * A camp's position never changes, so copies of the simulation may share it
 * (a safe shallow copy, because the object is immutable).
 *
 * @author Engineer 1
 */
public final class Camp {

    /** First row of the camp. */
    private final int rowStart;
    /** Last row of the camp (included). */
    private final int rowEnd;
    /** First column of the camp. */
    private final int colStart;
    /** Last column of the camp (included). */
    private final int colEnd;

    /**
     * Creates a camp rectangle.
     *
     * @param rowStart first row
     * @param colStart first column
     * @param height   number of rows
     * @param width    number of columns
     */
    public Camp(int rowStart, int colStart, int height, int width) {
        this.rowStart = rowStart; // top edge
        this.rowEnd = rowStart + height - 1; // bottom edge
        this.colStart = colStart; // left edge
        this.colEnd = colStart + width - 1; // right edge
    }

    /**
     * @param row row index
     * @param col column index
     * @return true if the position is inside the camp
     */
    public boolean contains(int row, int col) {
        return row >= rowStart && row <= rowEnd && col >= colStart && col <= colEnd; // inside all four edges
    }

    /**
     * Manhattan distance from a position to the nearest camp cell.
     *
     * @param row row index
     * @param col column index
     * @return 0 inside the camp, otherwise the number of steps to reach it
     */
    public int distanceTo(int row, int col) {
        int dr = Math.max(0, Math.max(rowStart - row, row - rowEnd)); // rows outside the camp
        int dc = Math.max(0, Math.max(colStart - col, col - colEnd)); // columns outside the camp
        return dr + dc; // Manhattan distance
    }

    /** @return row of the camp centre (used as a movement goal) */
    public int getCenterRow() {
        return (rowStart + rowEnd) / 2; // middle row
    }

    /** @return column of the camp centre (used as a movement goal) */
    public int getCenterCol() {
        return (colStart + colEnd) / 2; // middle column
    }

    /** @return first row */
    public int getRowStart() {
        return rowStart; // top edge
    }

    /** @return last row */
    public int getRowEnd() {
        return rowEnd; // bottom edge
    }

    /** @return first column */
    public int getColStart() {
        return colStart; // left edge
    }

    /** @return last column */
    public int getColEnd() {
        return colEnd; // right edge
    }
}
