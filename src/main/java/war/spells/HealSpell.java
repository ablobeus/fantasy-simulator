package war.spells;

import war.army.Army;
import war.army.ArmyStats;
import war.sim.ActionRecord;
import war.sim.Simulation;
import war.units.MagicUnit;
import war.units.Unit;

import java.util.Random;

/**
 * Restores HP to one patient in the healer tent.
 *
 * @author Engineer 2
 */
public class HealSpell extends Spell {

    /** Creates the heal spell: cost 20, heals 10-18. */
    public HealSpell() {
        super("Heal", 20, 10, 18, 0); // range 0: patients are inside the tent
    }

    @Override
    public void cast(MagicUnit caster, Unit target, Simulation sim) {
        ActionRecord action = ActionRecord.between(ActionRecord.Kind.HEAL, caster, target); // what the GUI shows
        sim.record(action); // for the GUI (sparkles on the healer)
        Random rng = sim.getRng(); // shared random generator
        int amount = rollPower(rng); // healing inside the window
        target.heal(amount); // restore the patient's HP
        Army army = sim.getArmy(caster.getSide()); // the healer's army
        ArmyStats stats = army.getStats(); // its statistics
        stats.recordHeal(); // count the heal
    }
}
