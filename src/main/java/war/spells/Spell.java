package war.spells;

import war.sim.Simulation;
import war.units.MagicUnit;
import war.units.Unit;

import java.util.Random;

/**
 * Base class of every spell. A spell has a mana cost, a power window and a range.
 * Spells hold no changing data, so one object can be shared by all casters.
 *
 * @author Engineer 2
 */
public abstract class Spell {

    /** Name shown in logs. */
    private final String name;
    /** Mana needed to cast. */
    private final int manaCost;
    /** Lowest damage or healing. */
    private final int minPower;
    /** Highest damage or healing. */
    private final int maxPower;
    /** Longest casting distance. */
    private final int range;

    /**
     * @param name     name shown in logs
     * @param manaCost mana needed
     * @param minPower lowest power
     * @param maxPower highest power
     * @param range    longest casting distance
     */
    protected Spell(String name, int manaCost, int minPower, int maxPower, int range) {
        this.name = name; // store the name
        this.manaCost = manaCost; // store the cost
        this.minPower = minPower; // store the lowest power
        this.maxPower = maxPower; // store the highest power
        this.range = range; // store the range
    }

    /**
     * Applies the spell's effect. The caller has already paid the mana.
     *
     * @param caster the unit casting
     * @param target the unit aimed at
     * @param sim    the running simulation
     */
    public abstract void cast(MagicUnit caster, Unit target, Simulation sim);

    /**
     * @param rng random generator
     * @return a power value inside the window
     */
    protected int rollPower(Random rng) {
        return minPower + rng.nextInt(maxPower - minPower + 1); // value inside [min, max]
    }

    /** @return spell name */
    public String getName() {
        return name; // the name
    }

    /** @return mana cost */
    public int getManaCost() {
        return manaCost; // the cost
    }

    /** @return casting range */
    public int getRange() {
        return range; // the range
    }
}
