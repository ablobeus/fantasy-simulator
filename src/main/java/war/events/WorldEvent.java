package war.events;

import war.sim.Simulation;

import java.util.Random;

/**
 * Base class of every random event (reinforcements and natural disasters).
 * Life cycle: trigger() once, onStep() every step while active, end() once when finished.
 *
 * @author Engineer 1
 */
public abstract class WorldEvent {

    /** Steps the event stays active after it triggers (0 = instant event). */
    private int remainingSteps;

    /** Creates a new WorldEvent. */
    protected WorldEvent() {
        super(); // nothing extra to set up
    }

    /**
     * Applies the event to the battlefield.
     *
     * @param sim the running simulation
     * @return a log line describing what happened, or null if the event could not happen
     */
    public abstract String trigger(Simulation sim);

    /**
     * Undoes the temporary effects when the event finishes.
     *
     * @param sim the running simulation
     * @return a log line, or null if nothing worth logging
     */
    public abstract String end(Simulation sim);

    /**
     * Counts one active step down. Events that act every step override this and call super.
     *
     * @param sim the running simulation
     */
    public void onStep(Simulation sim) {
        if (remainingSteps > 0) { // still active
            remainingSteps--; // one step less
        }
    }

    /** @return true once the event has no active steps left */
    public boolean isFinished() {
        return remainingSteps == 0; // nothing left
    }

    /** @param steps how long the event lasts */
    protected void setDuration(int steps) {
        this.remainingSteps = steps; // store the duration
    }

    /**
     * @param sim the running simulation
     * @param min lowest value
     * @param max highest value
     * @return random whole number in [min, max]
     */
    protected static int randomBetween(Simulation sim, int min, int max) {
        Random eventRng = sim.getEventRng(); // random numbers for events
        int extra = eventRng.nextInt(max - min + 1); // random number from 0 to (max - min)
        return min + extra; // value inside the window
    }
}
