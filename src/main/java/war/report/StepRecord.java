package war.report;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything recorded about one step: both armies' numbers and the events that happened.
 *
 * @author Engineer 4
 */
public class StepRecord {

    /** Step number. */
    private final int step;
    /** Kingdom numbers. */
    private final ArmySnapshot kingdom;
    /** Horde numbers. */
    private final ArmySnapshot horde;
    /** Event log lines of this step. */
    private final List<String> events;

    /**
     * @param step    step number
     * @param kingdom Kingdom numbers
     * @param horde   Horde numbers
     * @param events  event lines of this step
     */
    public StepRecord(int step, ArmySnapshot kingdom, ArmySnapshot horde, List<String> events) {
        this.step = step; // store the step
        this.kingdom = kingdom; // store Kingdom numbers
        this.horde = horde; // store Horde numbers
        this.events = new ArrayList<>(events); // own copy (the simulation clears its list every step)
    }

    /** @return step number */
    public int getStep() {
        return step; // value
    }

    /** @return Kingdom numbers */
    public ArmySnapshot getKingdom() {
        return kingdom; // value
    }

    /** @return Horde numbers */
    public ArmySnapshot getHorde() {
        return horde; // value
    }

    /** @return event lines of this step */
    public List<String> getEvents() {
        return events; // value
    }
}
