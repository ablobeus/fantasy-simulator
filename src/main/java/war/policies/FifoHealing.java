package war.policies;

import war.sim.Config;
import war.units.Unit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * Phase 1 healing: first come, first served.
 * A critically wounded soldier waits behind lightly wounded ones.
 *
 * @author Engineer 3
 */
public class FifoHealing implements HealingPolicy {

    /** Waiting patients in arrival order. */
    private final Queue<Unit> queue = new ArrayDeque<>();

    /** Creates a new FifoHealing. */
    public FifoHealing() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "FIFO (first come, first served)"; // report name
    }

    @Override
    public double getDischargeRatio() {
        return Config.DISCHARGE_RATIO; // heal everyone to the full discharge level
    }

    @Override
    public void admit(Unit patient) {
        queue.add(patient); // join the back of the line
    }

    @Override
    public Unit nextPatient() {
        return queue.poll(); // front of the line, or null when empty
    }

    @Override
    public void remove(Unit patient) {
        queue.remove(patient); // take the dead patient out
    }

    @Override
    public int size() {
        return queue.size(); // number waiting
    }

    @Override
    public List<Unit> getWaiting() {
        return new ArrayList<>(queue); // copy in arrival order
    }
}
