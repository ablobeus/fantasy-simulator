package war.units;

import war.army.Side;
import war.spells.HealSpell;
import war.spells.Spell;

/**
 * Stays in camp and heals patients from the healing queue. Does not attack.
 *
 * @author Engineer 2
 */
public class Healer extends MagicUnit {

    /** Shared heal spell. */
    private static final Spell HEAL = new HealSpell();

    /**
     * Creates a healer at full health and mana.
     *
     * @param id   unique number
     * @param side owning army
     */
    public Healer(int id, Side side) {
        super(id, side, 50, 1, 2, 2, 0.5, 100); // hp, tiny attack (unused), defense, mana
    }

    /**
     * Copy constructor.
     *
     * @param other healer to copy
     */
    private Healer(Healer other) {
        super(other); // copy all fields
    }

    @Override
    public Unit deepCopy() {
        return new Healer(this); // independent copy
    }

    @Override
    public String getTypeName() {
        return "Healer"; // report name
    }

    @Override
    public Spell getMainSpell() {
        return HEAL; // the healer's only spell
    }
}
