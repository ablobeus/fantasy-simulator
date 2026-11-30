package war.units;

import war.army.Army;
import war.army.Side;
import war.policies.ManaPolicy;
import war.sim.Simulation;
import war.spells.Spell;
import war.world.Grid;

/**
 * A caster that fights: tries its spells from strongest to weakest, and when no
 * spell is possible it hits with its staff (weak, adjacent only).
 * The army's ManaPolicy decides whether a spell is worth casting.
 *
 * @author Engineer 2
 */
public abstract class CombatCaster extends MagicUnit implements Attacker {

    /**
     * @param id        unique number
     * @param side      owning army
     * @param maxHp     maximum hit points
     * @param minStaff  lowest staff damage
     * @param maxStaff  highest staff damage
     * @param defense   defense value
     * @param maxMana   maximum mana
     */
    protected CombatCaster(int id, Side side, int maxHp, int minStaff, int maxStaff, int defense, int maxMana) {
        super(id, side, maxHp, minStaff, maxStaff, defense, 0.8, maxMana); // staff hits 80% of the time
    }

    /**
     * Copy constructor.
     *
     * @param other caster to copy
     */
    protected CombatCaster(CombatCaster other) {
        super(other); // copy all caster data
    }

    /** @return attack spells ordered from strongest to weakest */
    protected abstract Spell[] getAttackSpells();

    /**
     * Picks the first spell that is in range, affordable and approved by the mana policy.
     *
     * @param target the enemy
     * @param sim    the running simulation
     * @return the spell to cast, or null if none fits
     */
    private Spell chooseSpell(Unit target, Simulation sim) {
        Army myArmy = sim.getArmy(getSide()); // the army this caster belongs to
        ManaPolicy policy = myArmy.getManaPolicy(); // this army's mana rules
        int dist = Grid.distance(this, target); // distance to the target
        Spell[] spells = getAttackSpells(); // this caster's spells, strongest first
        for (Spell spell : spells) { // strongest spell first
            boolean inRange = dist <= spell.getRange(); // close enough?
            boolean affordable = getMana() >= spell.getManaCost(); // enough mana?
            if (inRange && affordable && policy.shouldCast(this, spell, target, sim)) { // all three checks pass
                return spell; // use this spell
            }
        }
        return null; // no spell fits
    }

    @Override
    public boolean canAttack(Unit target, Simulation sim) {
        Spell spell = chooseSpell(target, sim); // best allowed spell, or null
        if (spell != null) { // a spell can reach
            return true; // attack from here
        }
        return Grid.distance(this, target) <= 1; // otherwise only the staff, adjacent
    }

    @Override
    public void fight(Unit target, Simulation sim) {
        Spell spell = chooseSpell(target, sim); // best allowed spell
        if (spell != null) { // a spell is possible
            spendMana(spell.getManaCost()); // pay first
            spell.cast(this, target, sim); // then cast
            return; // one action per step
        }
        basicStrike(target, sim); // out of options: staff hit
    }
}
