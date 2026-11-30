package war.events;

import war.sim.Config;
import war.sim.Simulation;

import java.util.Random;

/**
 * A magical storm doubles or halves mana regeneration for both armies for a while.
 *
 * @author Engineer 1
 */
public class ManaStorm extends WorldEvent {

    /** Creates a new ManaStorm. */
    public ManaStorm() {
        super(); // nothing extra to set up
    }

    @Override
    public String trigger(Simulation sim) {
        Random eventRng = sim.getEventRng(); // random numbers for events
        boolean strong = eventRng.nextBoolean(); // flip a coin
        double factor = 0.5; // weak storm
        if (strong) { // heads
            factor = 2.0; // strong storm
        }
        sim.setManaMultiplier(factor); // affects every caster
        setDuration(Config.STORM_DURATION); // fixed length
        return "MANA STORM: regeneration x" + factor; // log line
    }

    @Override
    public String end(Simulation sim) {
        sim.setManaMultiplier(1.0); // back to normal
        return "Mana storm ended"; // log line
    }
}
