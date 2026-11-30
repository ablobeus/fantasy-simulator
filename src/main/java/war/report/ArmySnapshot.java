package war.report;

import war.army.Army;
import war.army.ArmyStats;
import war.policies.HealingPolicy;
import war.units.CombatCaster;
import war.units.DeathCause;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;

import java.util.List;

/**
 * The numbers of one army at the end of one step (one row of the step table).
 *
 * @author Engineer 4
 */
public class ArmySnapshot {

    /** Living units (grid + tent). */
    private final int alive;
    /** Patients waiting in the healing queue. */
    private final int inQueue;
    /** All deaths so far. */
    private final int deaths;
    /** Deaths in the healing queue so far. */
    private final int bledOut;
    /** Average mana of fighting casters, in percent. */
    private final double avgManaPercent;
    /** Fighting casters that cannot afford their everyday spell. */
    private final int castersEmpty;
    /** Fighting casters alive. */
    private final int casters;
    /** Units standing on a flood or crack right now. */
    private final int onHazard;

    /**
     * Reads the current numbers of an army.
     *
     * @param army the army
     * @param grid the battlefield
     */
    public ArmySnapshot(Army army, Grid grid) {
        int manaSum = 0; // total mana percent of casters
        int casterCount = 0; // fighting casters
        int emptyCount = 0; // casters out of mana
        int hazardCount = 0; // units on hazards
        List<Unit> units = army.getUnits(); // every living unit
        for (Unit u : units) { // one unit at a time
            if (u instanceof CombatCaster) { // a fighting caster
                CombatCaster caster = (CombatCaster) u; // treat the unit as a caster
                casterCount++; // count it
                double percent = caster.getManaRatio() * 100; // its mana percent
                manaSum += (int) Math.round(percent); // add it rounded
                if (caster.isOutOfMana()) { // cannot cast
                    emptyCount++; // count it
                }
            }
            Cell cell = grid.getCell(u.getRow(), u.getCol()); // null when in the tent
            if (cell != null && cell.hasHazard()) { // standing in water or cracks
                hazardCount++; // count it
            }
        }
        HealingPolicy queue = army.getHealingPolicy(); // the healing queue
        ArmyStats stats = army.getStats(); // the army's totals
        this.alive = army.getAliveCount(); // living units
        this.inQueue = queue.size(); // waiting patients
        this.deaths = stats.getTotalDeaths(); // all deaths
        this.bledOut = stats.getDeaths(DeathCause.BLED_IN_QUEUE); // queue deaths
        this.casters = casterCount; // fighting casters
        if (casterCount == 0) { // no fighting casters
            this.avgManaPercent = 0.0; // avoid dividing by zero
        } else { // at least one caster
            this.avgManaPercent = (double) manaSum / casterCount; // average mana
        }
        this.castersEmpty = emptyCount; // dry casters
        this.onHazard = hazardCount; // units on hazards
    }

    /** @return living units */
    public int getAlive() {
        return alive; // value
    }

    /** @return patients waiting */
    public int getInQueue() {
        return inQueue; // value
    }

    /** @return deaths so far */
    public int getDeaths() {
        return deaths; // value
    }

    /** @return queue deaths so far */
    public int getBledOut() {
        return bledOut; // value
    }

    /** @return average caster mana percent */
    public double getAvgManaPercent() {
        return avgManaPercent; // value
    }

    /** @return casters out of mana */
    public int getCastersEmpty() {
        return castersEmpty; // value
    }

    /** @return fighting casters alive */
    public int getCasters() {
        return casters; // value
    }

    /** @return units on hazards */
    public int getOnHazard() {
        return onHazard; // value
    }
}
