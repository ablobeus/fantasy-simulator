package war.units;

import war.army.Side;
import war.spells.Spell;

/**
 * Base class of every unit that uses mana (mages, sorcerers and healers).
 *
 * @author Engineer 2
 */
public abstract class MagicUnit extends Unit implements SpellCaster {

    /** Current mana. */
    private int mana;
    /** Maximum mana. */
    private final int maxMana;

    /**
     * Creates a caster with full mana.
     *
     * @param id        unique number
     * @param side      owning army
     * @param maxHp     maximum hit points
     * @param minAttack lowest staff damage
     * @param maxAttack highest staff damage
     * @param defense   defense value
     * @param hitChance staff hit chance
     * @param maxMana   maximum mana
     */
    protected MagicUnit(int id, Side side, int maxHp, int minAttack, int maxAttack, int defense,
                        double hitChance, int maxMana) {
        super(id, side, maxHp, minAttack, maxAttack, defense, hitChance); // shared unit data
        this.maxMana = maxMana; // store the mana limit
        this.mana = maxMana; // start with full mana
    }

    /**
     * Copy constructor.
     *
     * @param other caster to copy
     */
    protected MagicUnit(MagicUnit other) {
        super(other); // copy the shared unit data
        this.maxMana = other.maxMana; // same mana limit
        this.mana = other.mana; // same current mana
    }

    @Override
    public int getMana() {
        return mana; // current mana
    }

    @Override
    public int getMaxMana() {
        return maxMana; // mana limit
    }

    @Override
    public void spendMana(int amount) {
        mana = Math.max(0, mana - amount); // never below zero
    }

    @Override
    public void regenerateMana(int amount) {
        mana = Math.min(maxMana, mana + amount); // never above the limit
    }

    /** @return mana as a fraction of the maximum */
    public double getManaRatio() {
        return (double) mana / maxMana; // 1.0 is full
    }

    /** @return true if the caster cannot afford its everyday spell */
    public boolean isOutOfMana() {
        Spell main = getMainSpell(); // everyday spell
        return main != null && mana < main.getManaCost(); // cannot pay for it
    }
}
