package war.units;

import war.spells.Spell;

/**
 * Units that use mana to cast spells (mages, sorcerers, healers).
 *
 * @author Engineer 2
 */
public interface SpellCaster {

    /** @return current mana */
    int getMana();

    /** @return maximum mana */
    int getMaxMana();

    /** @param amount mana to remove (never below zero) */
    void spendMana(int amount);

    /** @param amount mana to add (never above the maximum) */
    void regenerateMana(int amount);

    /** @return the caster's everyday spell; having less mana than its cost means "out of mana" */
    Spell getMainSpell();
}
