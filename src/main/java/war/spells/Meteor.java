package war.spells;

import war.sim.ActionRecord;
import war.sim.Simulation;
import war.units.DeathCause;
import war.units.MagicUnit;
import war.units.Unit;
import war.world.Cell;
import war.world.Grid;

import java.util.List;
import java.util.Random;

/**
 * Area spell: hits EVERY unit in the 3x3 square around the target, allies included.
 * Casting it into a melee fight therefore hurts the caster's own soldiers.
 *
 * @author Engineer 2
 */
public class Meteor extends Spell {

    /** 1 means a 3x3 square. */
    public static final int AREA_RADIUS = 1;

    /** Creates the meteor spell: cost 50, damage 15-25 per unit, range 4. */
    public Meteor() {
        super("Meteor", 50, 15, 25, 4); // name, cost, power window, range
    }

    @Override
    public void cast(MagicUnit caster, Unit target, Simulation sim) {
        ActionRecord action = ActionRecord.between(ActionRecord.Kind.METEOR, caster, target); // what the GUI shows
        sim.record(action); // for the GUI
        Grid grid = sim.getGrid(); // the battlefield
        List<Cell> area = grid.cellsInArea(target.getRow(), target.getCol(), AREA_RADIUS); // 3x3 area
        for (Cell cell : area) { // every cell in the area
            Unit victim = cell.getOccupant(); // unit in this cell, if any
            if (victim == null || !victim.isAlive()) { // empty cell or already dead
                continue; // nothing to hit
            }
            DeathCause cause = DeathCause.COMBAT; // normally an enemy is hit
            if (victim.getSide() == caster.getSide()) { // own soldier?
                cause = DeathCause.FRIENDLY_FIRE; // the caster hurt its own army
            }
            Random rng = sim.getRng(); // shared random generator
            int damage = rollPower(rng); // damage inside the window
            sim.applyDamage(caster, victim, damage, cause); // hit the victim
        }
    }
}
