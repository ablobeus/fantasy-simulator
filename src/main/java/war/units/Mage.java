package war.units;

import war.army.Side;
import war.spells.Fireball;
import war.spells.Spell;

/**
 * Fire caster: single-target fireballs from 3 cells away.
 *
 * @author Engineer 2
 */
public class Mage extends CombatCaster {

    /** Shared fireball spell (spells hold no changing data). */
    private static final Spell FIREBALL = new Fireball();
    /** The mage's spells, strongest first. */
    private static final Spell[] SPELLS = {FIREBALL};

    /**
     * Creates a mage at full health and mana.
     *
     * @param id   unique number
     * @param side owning army
     */
    public Mage(int id, Side side) {
        super(id, side, 60, 3, 6, 2, 100); // hp, staff window, defense, mana
    }

    /**
     * Copy constructor.
     *
     * @param other mage to copy
     */
    private Mage(Mage other) {
        super(other); // copy all fields
    }

    @Override
    public Unit deepCopy() {
        return new Mage(this); // independent copy
    }

    @Override
    public String getTypeName() {
        return "Mage"; // report name
    }

    @Override
    protected Spell[] getAttackSpells() {
        return SPELLS; // fireball only
    }

    @Override
    public Spell getMainSpell() {
        return FIREBALL; // the everyday spell
    }
}
