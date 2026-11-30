package war.policies;

import war.sim.Config;
import war.sim.Simulation;
import war.spells.Meteor;
import war.spells.Spell;
import war.units.MagicUnit;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;

import java.util.List;

/**
 * Phase 2 mana use: meteors only on enemy groups with no allies inside,
 * and casters go back to the mana well when they cannot afford their everyday spell.
 *
 * @author Engineer 3
 */
public class RationedMana implements ManaPolicy {

    /** Creates a new RationedMana. */
    public RationedMana() {
        super(); // nothing extra to set up
    }

    @Override
    public String getName() {
        return "Rationed (smart targets + refill)"; // report name
    }

    @Override
    public boolean shouldCast(MagicUnit caster, Spell spell, Unit target, Simulation sim) {
        if (!(spell instanceof Meteor)) { // only the area spell needs checking
            return true; // single-target spells are always fine
        }
        int enemies = 0; // enemies inside the blast
        int allies = 0; // own soldiers inside the blast
        Grid grid = sim.getGrid(); // the battlefield
        List<Cell> area = grid.cellsInArea(target.getRow(), target.getCol(), Meteor.AREA_RADIUS); // 3x3 area
        for (Cell cell : area) { // every cell the meteor would hit
            Unit u = cell.getOccupant(); // unit in the cell
            if (u == null) { // empty cell
                continue; // nothing to count
            }
            if (u.getSide() == caster.getSide()) { // own soldier
                allies++; // would be hurt
            } else { // enemy soldier
                enemies++; // would be hit
            }
        }
        return enemies >= Config.METEOR_MIN_ENEMIES && allies == 0; // worth it and safe
    }

    @Override
    public boolean shouldRecharge(MagicUnit caster) {
        return caster.isOutOfMana(); // refill instead of fighting with a staff
    }
}
