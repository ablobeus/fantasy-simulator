package war.policies;

/**
 * One entry of the shortest-path search: a cell position and the cost to reach it.
 * It implements Comparable so a PriorityQueue always gives back the cheapest node first.
 *
 * @author Engineer 3
 */
public class PathNode implements Comparable<PathNode> {

    /** Total path cost from the start to this cell. */
    private final int cost;
    /** Row of the cell. */
    private final int row;
    /** Column of the cell. */
    private final int col;

    /**
     * @param cost total path cost to reach the cell
     * @param row  row of the cell
     * @param col  column of the cell
     */
    public PathNode(int cost, int row, int col) {
        this.cost = cost; // store the cost
        this.row = row; // store the row
        this.col = col; // store the column
    }

    /**
     * Orders nodes by cost; equal costs are ordered by row, then by column,
     * so every run of the same seed explores the cells in the same order.
     *
     * @param other the node to compare with
     * @return negative if this node comes first, positive if the other comes first, 0 if equal
     */
    @Override
    public int compareTo(PathNode other) {
        if (cost != other.cost) { // different costs
            return Integer.compare(cost, other.cost); // cheaper first
        }
        if (row != other.row) { // same cost, different rows
            return Integer.compare(row, other.row); // upper row first
        }
        return Integer.compare(col, other.col); // same row: left column first
    }

    /** @return total path cost */
    public int getCost() {
        return cost; // the cost
    }

    /** @return row of the cell */
    public int getRow() {
        return row; // the row
    }

    /** @return column of the cell */
    public int getCol() {
        return col; // the column
    }
}
