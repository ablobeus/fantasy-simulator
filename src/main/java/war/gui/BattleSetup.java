package war.gui;

import war.policies.PolicySet;
import war.sim.Scenario;

/**
 * The choices made on the start screen.
 *
 * @author Engineer 4
 */
public final class BattleSetup {

    /** Chosen battlefield. */
    private final Scenario scenario;
    /** True for Phase 2 (improved Kingdom policies). */
    private final boolean phase2;
    /** True if the player typed a seed. */
    private final boolean hasSeed;
    /** The typed seed (only used when hasSeed is true). */
    private final long seed;

    /**
     * @param scenario chosen battlefield
     * @param phase2   true for Phase 2
     * @param hasSeed  true if a seed was typed
     * @param seed     the typed seed (ignored when hasSeed is false)
     */
    public BattleSetup(Scenario scenario, boolean phase2, boolean hasSeed, long seed) {
        this.scenario = scenario; // store the scenario
        this.phase2 = phase2; // store the phase
        this.hasSeed = hasSeed; // store whether a seed was typed
        this.seed = seed; // store the seed
    }

    /** @return chosen battlefield */
    public Scenario getScenario() {
        return scenario; // value
    }

    /** @return true for Phase 2 */
    public boolean isPhase2() {
        return phase2; // value
    }

    /** @return the typed seed, or a new random one when none was typed */
    public long resolveSeed() {
        if (hasSeed) { // a seed was typed
            return seed; // use it
        }
        return System.currentTimeMillis() % 100000; // random-looking seed from the clock
    }

    /** @return Kingdom policies for the chosen phase */
    public PolicySet policies() {
        if (phase2) { // Phase 2 chosen
            return PolicySet.improved(); // all new processes
        }
        return PolicySet.baseline(); // Phase 1: all old processes
    }
}
