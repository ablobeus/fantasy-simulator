package war.units;

import war.army.Side;
import war.spells.Fireball;
import war.spells.Meteor;
import war.spells.Spell;

/**
 * Powerful caster: meteor (area damage, hits allies too) and fireball.
 *
 * @author Engineer 2
 */
public class Sorcerer extends CombatCaster {

    /** Shared meteor spell. */
    private static final Spell METEOR = new Meteor();
    /** Shared fireball spell. */
    private static final Spell FIREBALL = new Fireball();
    /** The sorcerer's spells, strongest first. */
    private static final Spell[] SPELLS = {METEOR, FIREBALL};

    /**
     * Creates a sorcerer at full health and mana.
     *
     * @param id   unique number
     * @param side owning army
     */
    public Sorcerer(int id, Side side) {
        super(id, side, 55, 3, 6, 2, 150); // hp, staff window, defense, mana
    }

    /**
     * Copy constructor.
     *
     * @param other sorcerer to copy
     */
    private Sorcerer(Sorcerer other) {
        super(other); // copy all fields
    }

    @Override
    public Unit deepCopy() {
        return new Sorcerer(this); // independent copy
    }

    @Override
    public String getTypeName() {
        return "Sorcerer"; // report name
    }

    @Override
    protected Spell[] getAttackSpells() {
        return SPELLS; // meteor first, then fireball
    }

    @Override
    public Spell getMainSpell() {
        return FIREBALL; // out of mana = cannot even cast a fireball
    }
}
