package war.units;

import war.army.Side;

/**
 * The kinds of units, with a factory method that builds the right subclass.
 *
 * @author Engineer 2
 */
public enum UnitType {
    /** Sword fighter. */
    WARRIOR,
    /** Bow fighter. */
    ARCHER,
    /** Fireball caster. */
    MAGE,
    /** Meteor caster. */
    SORCERER,
    /** Camp healer. */
    HEALER;

    /**
     * Builds a new unit of this type.
     *
     * @param id   unique number
     * @param side owning army
     * @return the new unit
     */
    public Unit create(int id, Side side) {
        if (this == WARRIOR) { // sword fighter
            return new Warrior(id, side); // new warrior
        } else if (this == ARCHER) { // bow fighter
            return new Archer(id, side); // new archer
        } else if (this == MAGE) { // fireball caster
            return new Mage(id, side); // new mage
        } else if (this == SORCERER) { // meteor caster
            return new Sorcerer(id, side); // new sorcerer
        } else { // the only type left
            return new Healer(id, side); // new healer
        }
    }
}
