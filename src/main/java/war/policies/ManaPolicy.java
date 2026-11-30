package war.policies;

import war.sim.Simulation;
import war.spells.Spell;
import war.units.MagicUnit;
import war.units.Unit;

/**
 * Decides how casters spend mana.
 * Phase 1 uses {@link GreedyMana}; Phase 2 uses {@link RationedMana}.
 *
 * @author Engineer 3
 */
public interface ManaPolicy {

    /** @return policy name shown in reports */
    String getName();

    /**
     * @param caster the caster
     * @param spell  the spell it could cast (already in range and affordable)
     * @param target the enemy aimed at
     * @param sim    the running simulation
     * @return true if the spell should be cast now
     */
    boolean shouldCast(MagicUnit caster, Spell spell, Unit target, Simulation sim);

    /**
     * @param caster a fighting caster
     * @return true if it should walk back to the mana well now
     */
    boolean shouldRecharge(MagicUnit caster);
}
