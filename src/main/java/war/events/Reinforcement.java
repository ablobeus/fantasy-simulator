package war.events;

import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.sim.Config;
import war.sim.Simulation;
import war.units.Unit;
import war.units.UnitType;
import war.world.Camp;
import war.world.Cell;
import war.world.Grid;

import java.util.Random;

/**
 * A wave of fresh units arrives at one army's camp.
 *
 * @author Engineer 1
 */
public final class Reinforcement extends WorldEvent {

    /** The army that receives the wave. */
    private final Side side;

    /** @param side the army that receives the wave */
    public Reinforcement(Side side) {
        this.side = side; // remember who gets the units
        setDuration(0); // instant event
    }

    @Override
    public String trigger(Simulation sim) {
        Army army = sim.getArmy(side); // receiving army
        Grid grid = sim.getGrid(); // the battlefield
        Camp camp = army.getCamp(); // where the wave arrives
        int wanted = randomBetween(sim, Config.REINFORCE_MIN, Config.REINFORCE_MAX); // wave size
        int arrived = 0; // units actually placed
        for (int i = 0; i < wanted; i++) { // one unit at a time
            UnitType type = pickType(sim); // rolled first so every run uses the same random numbers
            Cell cell = grid.findFreeCellNear(camp); // closest free spot
            if (cell == null) { // battlefield full
                continue; // this unit cannot arrive
            }
            int id = sim.nextUnitId(); // new unique id
            Unit unit = type.create(id, side); // build the unit
            grid.place(unit, cell); // put it on the grid
            army.addUnit(unit); // it now belongs to the army
            arrived++; // count it
        }
        ArmyStats stats = army.getStats(); // the army's statistics
        stats.recordReinforcement(sim.getStep(), arrived); // statistics
        return side.getDisplayName() + " reinforcement +" + arrived; // log line
    }

    /**
     * @param sim the running simulation
     * @return a random unit type: 50% warrior, 25% archer, 15% mage, 10% sorcerer
     */
    private UnitType pickType(Simulation sim) {
        Random eventRng = sim.getEventRng(); // random numbers for events
        int roll = eventRng.nextInt(100); // 0..99
        if (roll < 50) { // first half
            return UnitType.WARRIOR; // sword
        }
        if (roll < 75) { // next quarter
            return UnitType.ARCHER; // bow
        }
        if (roll < 90) { // next 15%
            return UnitType.MAGE; // fireball
        }
        return UnitType.SORCERER; // last 10%
    }

    @Override
    public String end(Simulation sim) {
        return null; // nothing to undo
    }
}
