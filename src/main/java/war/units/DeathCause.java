package war.units;

/**
 * Why a unit died. The Phase 1 report counts deaths per cause to show the source of the problem.
 *
 * @author Engineer 2
 */
public enum DeathCause {
    /** Killed by an enemy attack or spell. */
    COMBAT("Killed in combat"),
    /** Killed by a spell cast by its own army. */
    FRIENDLY_FIRE("Friendly fire"),
    /** Bled out while waiting in the healing queue. */
    BLED_IN_QUEUE("Died waiting for healer"),
    /** Killed by a flood, cracked ground or an earthquake. */
    ENVIRONMENT("Killed by flood/quake"),
    /** Zapped or abducted by the alien UFO. */
    ALIEN("Killed by aliens");

    /** Text used in the report tables. */
    private final String label;

    /**
     * @param label text used in the report tables
     */
    DeathCause(String label) {
        this.label = label; // store the table text
    }

    /** @return text used in the report tables */
    public String getLabel() {
        return label; // return the table text
    }
}
