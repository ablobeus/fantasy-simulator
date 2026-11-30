package war.policies;

import war.sim.Config;
import war.sim.Simulation;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;

import java.util.List;
import java.util.PriorityQueue;

/**
 * Shared shortest-path movement (Dijkstra's algorithm on the grid).
 * Subclasses only decide how "expensive" entering a cell is; that single difference
 * is what separates the Phase 1 and Phase 2 movement.
 *
 * @author Engineer 3
 */
public abstract class GridPathMovement implements MovementPolicy {

    /**
     * @param cell a passable cell
     * @return path weight of entering this cell (at least 1)
     */
    protected abstract int enterCost(Cell cell);

    /** Creates a new GridPathMovement. */
    protected GridPathMovement() {
        super(); // nothing extra to set up
    }

    @Override
    public Cell nextStep(Unit unit, int goalRow, int goalCol, Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        Cell start = grid.getCell(unit.getRow(), unit.getCol()); // where the unit is
        Cell goal = grid.getCell(goalRow, goalCol); // where it wants to go
        if (start == null || goal == null || start == goal) { // nothing to do
            return null; // stay
        }
        int rows = grid.getRows(); // grid height
        int cols = grid.getCols(); // grid width
        int[][] dist = new int[rows][cols]; // best known cost to each cell
        Cell[][] parent = new Cell[rows][cols]; // previous cell on the best path
        for (int r = 0; r < rows; r++) { // every row of the cost table
            for (int c = 0; c < cols; c++) { // every column
                dist[r][c] = Integer.MAX_VALUE; // unknown = infinite
            }
        }
        dist[start.getRow()][start.getCol()] = 0; // start costs nothing
        PriorityQueue<PathNode> open = new PriorityQueue<>(); // cheapest node first (see PathNode.compareTo)
        PathNode first = new PathNode(0, start.getRow(), start.getCol()); // the start position
        open.add(first); // begin at the start
        while (!open.isEmpty()) { // until every reachable cell is settled
            PathNode top = open.poll(); // cheapest open cell
            int topRow = top.getRow(); // its row
            int topCol = top.getCol(); // its column
            Cell cur = grid.getCell(topRow, topCol); // its cell object
            if (top.getCost() > dist[topRow][topCol]) { // an outdated queue entry
                continue; // skip it
            }
            if (cur == goal) { // reached the goal
                break; // the best path is known
            }
            List<Cell> neighbors = grid.neighbors(cur); // the four cells around cur
            for (Cell next : neighbors) { // try the four neighbours
                if (!next.isPassable()) { // mountain
                    continue; // cannot enter
                }
                boolean occupied = next.getOccupant() != null && next != goal; // someone stands there
                if (cur == start && occupied) { // the very first step must be free right now
                    continue; // cannot step into a unit
                }
                int weight = enterCost(next); // cost to enter the cell
                if (occupied) { // a unit is in the way
                    weight = weight + Config.OCCUPIED_PATH_PENALTY; // prefer going around it
                }
                int newCost = top.getCost() + weight; // total cost through cur
                int nextRow = next.getRow(); // neighbour row
                int nextCol = next.getCol(); // neighbour column
                if (newCost < dist[nextRow][nextCol]) { // a cheaper path
                    dist[nextRow][nextCol] = newCost; // remember the cost
                    parent[nextRow][nextCol] = cur; // remember how we came
                    PathNode node = new PathNode(newCost, nextRow, nextCol); // new search entry
                    open.add(node); // explore it later
                }
            }
        }
        if (dist[goal.getRow()][goal.getCol()] == Integer.MAX_VALUE) { // goal unreachable
            return null; // stay
        }
        Cell step = goal; // walk back from the goal
        while (parent[step.getRow()][step.getCol()] != start) { // until the cell right after start
            step = parent[step.getRow()][step.getCol()]; // one cell back
        }
        if (step.isFree()) { // the first step is empty
            return step; // move into it
        }
        return null; // blocked: stay this step
    }
}
