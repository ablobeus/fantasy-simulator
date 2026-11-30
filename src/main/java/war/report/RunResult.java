package war.report;

import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.policies.PolicySet;
import war.sim.Simulation;
import war.units.DeathCause;

/**
 * The Kingdom's key numbers from one finished battle, used in comparison tables.
 *
 * @author Engineer 4
 */
public class RunResult {

    /** Policies the Kingdom used. */
    private final PolicySet policies;
    /** Kingdom deaths. */
    private final int deaths;
    /** Kingdom units fielded. */
    private final int fielded;
    /** Deaths while waiting for a healer. */
    private final int diedWaiting;
    /** HP lost to own spells. */
    private final int friendlyFireHp;
    /** HP lost to floods and quakes. */
    private final int environmentHp;
    /** How the battle ended. */
    private final String outcome;

    /**
     * Reads the numbers from a finished battle.
     *
     * @param sim      the finished battle
     * @param policies the Kingdom policies used
     */
    public RunResult(Simulation sim, PolicySet policies) {
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        ArmyStats k = kingdom.getStats(); // Kingdom totals
        this.policies = policies; // store the policies
        this.deaths = k.getTotalDeaths(); // deaths
        this.fielded = k.getTotalFielded(); // fielded
        this.diedWaiting = k.getDeaths(DeathCause.BLED_IN_QUEUE); // queue deaths
        this.friendlyFireHp = k.getFriendlyFireDamage(); // friendly fire
        this.environmentHp = k.getEnvironmentDamage(); // environment
        Side winner = sim.getWinner(); // who won, or null
        if (winner == null) { // nobody won
            this.outcome = "Draw"; // short result
        } else { // one side won
            this.outcome = winner.getDisplayName() + " wins"; // short result
        }
    }

    /** @return Kingdom loss percentage */
    public double getLossPercent() {
        if (fielded == 0) { // avoid dividing by zero
            return 0.0; // no units, no losses
        }
        return 100.0 * deaths / fielded; // deaths over fielded
    }

    /** @return policies used */
    public PolicySet getPolicies() {
        return policies; // value
    }

    /** @return deaths */
    public int getDeaths() {
        return deaths; // value
    }

    /** @return fielded */
    public int getFielded() {
        return fielded; // value
    }

    /** @return queue deaths */
    public int getDiedWaiting() {
        return diedWaiting; // value
    }

    /** @return friendly fire HP */
    public int getFriendlyFireHp() {
        return friendlyFireHp; // value
    }

    /** @return environment HP */
    public int getEnvironmentHp() {
        return environmentHp; // value
    }

    /** @return short result */
    public String getOutcome() {
        return outcome; // value
    }
}
