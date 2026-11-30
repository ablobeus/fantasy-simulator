package war.policies;

import war.sim.Simulation;
import war.spells.Spell;
import war.units.MagicUnit;
import war.units.Unit;

/**
 * Phase 1 mana use: cast the strongest spell whenever possible and never go back to refill.
 * Casters run dry mid-battle and end up fighting with a staff; meteors hit allies.
 *
 * @author Engineer 3
 */
public class GreedyMana implements ManaPolicy {

    /** Creates a new GreedyMana. */
    public GreedyMana() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "Greedy (cast whenever possible)"; // report name
    }

    @Override
    public boolean shouldCast(MagicUnit caster, Spell spell, Unit target, Simulation sim) {
        return true; // always cast
    }

    @Override
    public boolean shouldRecharge(MagicUnit caster) {
        return false; // never leave the fight
    }
}
