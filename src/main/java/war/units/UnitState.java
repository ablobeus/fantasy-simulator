package war.units;

/**
 * What a unit is currently doing.
 *
 * @author Engineer 2
 */
public enum UnitState {
    /** Moving toward or attacking enemies. */
    FIGHTING,
    /** Wounded and walking back to camp. */
    RETREATING,
    /** Inside the healer tent, waiting in the healing queue. */
    WAITING_HEAL,
    /** A caster walking to the mana well or refilling mana there. */
    RECHARGING,
    /** Killed; removed at the end of the step. */
    DEAD
}
