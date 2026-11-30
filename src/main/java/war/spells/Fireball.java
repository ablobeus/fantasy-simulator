package war.spells;

import war.sim.ActionRecord;
import war.sim.Simulation;
import war.units.DeathCause;
import war.units.MagicUnit;
import war.units.Unit;

import java.util.Random;

/**
 * Single-target fire spell. Magic ignores armor.
 *
 * @author Engineer 2
 */
public class Fireball extends Spell {

    /** Chance that the fireball hits. */
    private static final double HIT_CHANCE = 0.9;

    /** Creates the fireball spell: cost 20, damage 25-35, range 3. */
    public Fireball() {
        super("Fireball", 20, 25, 35, 3); // name, cost, power window, range
    }

    @Override
    public void cast(MagicUnit caster, Unit target, Simulation sim) {
        ActionRecord action = ActionRecord.between(ActionRecord.Kind.FIREBALL, caster, target); // what the GUI shows
        sim.record(action); // for the GUI
        Random rng = sim.getRng(); // shared random generator
        double roll = rng.nextDouble(); // random number from 0 to 1
        if (roll >= HIT_CHANCE) { // roll for a miss
            return; // the fireball missed
        }
        int damage = rollPower(rng); // damage inside the window
        sim.applyDamage(caster, target, damage, DeathCause.COMBAT); // burn the target
    }
}
