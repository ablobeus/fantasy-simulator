package war.sim;

import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.events.EventManager;
import war.policies.HealingPolicy;
import war.policies.PolicySet;
import war.report.ArmySnapshot;
import war.report.StepRecord;
import war.units.DeathCause;
import war.units.Unit;
import war.units.UnitState;
import war.units.UnitType;
import war.world.Camp;
import war.world.Cell;
import war.world.Grid;
import war.world.Terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * One battle: the grid, both armies, the random events and the step counter.
 * The public step methods are called by the main loop in {@link Main} in a fixed order;
 * {@link #runStep()} calls the same methods in the same order for the GUI and batch runs.
 *
 * @author Engineer 3
 */
public final class Simulation {

    /** The scenario being played. */
    private final Scenario scenario;
    /** Seed that makes the battle repeatable. */
    private final long seed;
    /** The battlefield. */
    private final Grid grid;
    /** Our army (left side). */
    private final Army kingdomArmy;
    /** The enemy army (right side). */
    private final Army hordeArmy;
    /** Rolls and runs the random events. */
    private final EventManager eventManager;
    /** Random numbers for combat and the environment. */
    private final Random rng;
    /** Separate random numbers for events, so every run gets the same events at the same steps. */
    private final Random eventRng;
    /** Current step (1 step = 1 battle minute). */
    private int step = 1;
    /** Mana regeneration factor (changed by mana storms). */
    private double manaMultiplier = 1.0;
    /** Event lines of the current step. */
    private final List<String> stepEvents = new ArrayList<>();
    /** Every event line of the battle. */
    private final List<String> fullLog = new ArrayList<>();
    /** One record per finished step. */
    private final List<StepRecord> history = new ArrayList<>();
    /** True once the battle is over. */
    private boolean finished;
    /** Sentence describing how the battle ended. */
    private String outcome = "Battle in progress";
    /** The winning side, or null for a draw / unfinished battle. */
    private Side winner;
    /** Next free unit id. */
    private int nextUnitId = 1;
    /** True when the GUI wants every action recorded for animation (off for console/batch runs). */
    private boolean recordActions;
    /** Every recorded action of the battle, in order (only filled when recordActions is true). */
    private final List<ActionRecord> actions = new ArrayList<>();

    /**
     * Builds a new battle from a scenario and a seed.
     *
     * @param scenario        the scenario
     * @param seed            seed for all random numbers
     * @param kingdomPolicies policies of the Kingdom (the Horde always uses the baseline)
     */
    public Simulation(Scenario scenario, long seed, PolicySet kingdomPolicies) {
        this.scenario = scenario; // remember the scenario
        this.seed = seed; // remember the seed
        Random setupRng = new Random(seed); // random numbers for building the map
        this.grid = new Grid(Config.GRID_ROWS, Config.GRID_COLS); // empty battlefield
        scenario.buildTerrain(grid, setupRng); // draw the scenario's ground
        int hordeCampCol = Config.GRID_COLS - Config.CAMP_WIDTH; // first column of the right camp
        Camp kingdomCamp = new Camp(Config.CAMP_ROW_START, 0, Config.CAMP_HEIGHT, Config.CAMP_WIDTH); // left camp
        Camp hordeCamp = new Camp(Config.CAMP_ROW_START, hordeCampCol, Config.CAMP_HEIGHT, Config.CAMP_WIDTH); // right camp
        markCamp(kingdomCamp); // camp ground on the left
        markCamp(hordeCamp); // camp ground on the right
        PolicySet hordePolicies = PolicySet.baseline(); // the enemy never improves
        this.kingdomArmy = new Army(Side.KINGDOM, kingdomCamp, kingdomPolicies); // our army
        this.hordeArmy = new Army(Side.HORDE, hordeCamp, hordePolicies); // the enemy
        int[] kingdomUnits = scenario.getKingdomComposition(); // how many of each type
        int[] hordeUnits = scenario.getHordeComposition(); // how many of each type
        deploy(kingdomArmy, kingdomUnits, 3, 8, setupRng); // Kingdom start zone
        deploy(hordeArmy, hordeUnits, Config.GRID_COLS - 9, Config.GRID_COLS - 4, setupRng); // Horde zone
        this.eventManager = new EventManager(scenario); // event roller
        this.rng = new Random(seed * 7919L + 1); // combat random numbers
        this.eventRng = new Random(seed * 104729L + 2); // event random numbers
    }

    /**
     * Deep-copy constructor: same map, same units, same seeds, new Kingdom policies.
     *
     * @param template        the battle to copy (must not have started)
     * @param kingdomPolicies policies for the copy's Kingdom
     */
    private Simulation(Simulation template, PolicySet kingdomPolicies) {
        this.scenario = template.scenario; // same scenario (enum, safe to share)
        this.seed = template.seed; // same seed
        this.grid = template.grid.copyTerrain(); // deep copy of the ground
        this.kingdomArmy = template.kingdomArmy.deepCopy(kingdomPolicies); // copied units, new policies
        this.hordeArmy = template.hordeArmy.deepCopy(); // copied units, same policies
        placeCopiedUnits(kingdomArmy); // put the copied Kingdom units on the copied grid
        placeCopiedUnits(hordeArmy); // put the copied Horde units on the copied grid
        this.eventManager = new EventManager(scenario); // fresh event roller
        this.rng = new Random(seed * 7919L + 1); // same combat numbers as the template
        this.eventRng = new Random(seed * 104729L + 2); // same event numbers as the template
        this.nextUnitId = template.nextUnitId; // ids continue the same way
    }

    /**
     * Puts every copied unit that stood on the grid onto the copied grid.
     *
     * @param army a freshly copied army
     */
    private void placeCopiedUnits(Army army) {
        List<Unit> units = army.getUnits(); // the copied units
        for (Unit u : units) { // every copied unit
            if (u.isOnGrid()) { // it stood on the grid
                Cell cell = grid.getCell(u.getRow(), u.getCol()); // same position on the copied grid
                grid.place(u, cell); // put it there
            }
        }
    }

    /**
     * Creates an independent copy of this battle with other Kingdom policies.
     * Only allowed before the first step, so both runs start from exactly the same state.
     *
     * @param kingdomPolicies policies for the copy
     * @return the deep copy
     */
    public Simulation deepCopy(PolicySet kingdomPolicies) {
        if (step != 1) { // the battle already started
            throw new IllegalStateException("Copy the battle before it starts"); // programming error
        }
        return new Simulation(this, kingdomPolicies); // build the copy
    }

    /**
     * Sets the ground of every camp cell to CAMP.
     *
     * @param camp the camp
     */
    private void markCamp(Camp camp) {
        for (int r = camp.getRowStart(); r <= camp.getRowEnd(); r++) { // camp rows
            for (int c = camp.getColStart(); c <= camp.getColEnd(); c++) { // camp columns
                Cell cell = grid.getCell(r, c); // a camp cell
                cell.setGround(Terrain.CAMP); // camp ground
            }
        }
    }

    /**
     * Creates the starting units of one army. Healers go to the camp, others to the start zone.
     *
     * @param army        the army to fill
     * @param composition counts per UnitType
     * @param colMin      first column of the start zone
     * @param colMax      last column of the start zone
     * @param setupRng    random numbers for placement
     */
    private void deploy(Army army, int[] composition, int colMin, int colMax, Random setupRng) {
        UnitType[] types = UnitType.values(); // same order as the composition
        Camp camp = army.getCamp(); // where healers stand
        for (int t = 0; t < types.length; t++) { // every unit type
            for (int i = 0; i < composition[t]; i++) { // the number of that type
                int id = nextUnitId(); // new unique id
                Unit unit = types[t].create(id, army.getSide()); // new unit
                Cell cell; // where the unit will stand
                if (types[t] == UnitType.HEALER) { // healers stay at home
                    cell = grid.findFreeCellNear(camp); // next to the camp
                } else { // fighters start in the zone
                    cell = randomFreeCell(colMin, colMax, setupRng); // random cell in the zone
                }
                grid.place(unit, cell); // stand on the grid
                army.addUnit(unit); // join the army
            }
        }
        ArmyStats stats = army.getStats(); // the army's statistics
        stats.setStartCount(army.getAliveCount()); // remember the starting size
    }

    /**
     * @param colMin   first column
     * @param colMax   last column
     * @param setupRng random numbers
     * @return a random free cell in the column band (falls back to scanning if crowded)
     */
    private Cell randomFreeCell(int colMin, int colMax, Random setupRng) {
        for (int attempt = 0; attempt < 200; attempt++) { // random tries first
            int r = setupRng.nextInt(grid.getRows()); // random row
            int c = colMin + setupRng.nextInt(colMax - colMin + 1); // random column in the band
            Cell cell = grid.getCell(r, c); // the cell
            if (cell.isFree() && cell.getGround() != Terrain.RIVER) { // free dry cell
                return cell; // use it
            }
        }
        for (int r = 0; r < grid.getRows(); r++) { // crowded: scan in order
            for (int c = colMin; c <= colMax; c++) { // every column in the band
                Cell cell = grid.getCell(r, c); // the cell
                if (cell.isFree()) { // first free cell
                    return cell; // use it
                }
            }
        }
        Camp camp = kingdomArmy.getCamp(); // last resort: near the Kingdom camp
        return grid.findFreeCellNear(camp); // any free cell
    }

    // ===================== Main loop steps (called in this order) =====================

    /** Step 1: start new random events. */
    public void rollEvents() {
        stepEvents.clear(); // a new step starts with no events
        eventManager.rollEvents(this); // roll every event type
    }

    /** Step 2: count down running events and undo finished ones. */
    public void updateEvents() {
        eventManager.updateActive(this); // tick floods, cracks and storms
    }

    /** Step 3: units standing on floods or cracks lose HP. */
    public void applyEnvironment() {
        applyEnvironmentTo(kingdomArmy); // Kingdom first
        applyEnvironmentTo(hordeArmy); // then the Horde
    }

    /**
     * Hurts every unit of one army that stands on a hazard.
     *
     * @param army the army
     */
    private void applyEnvironmentTo(Army army) {
        List<Unit> snapshot = new ArrayList<>(army.getUnits()); // copy: units may die
        ArmyStats stats = army.getStats(); // the army's statistics
        for (Unit u : snapshot) { // every unit
            Cell cell = grid.getCell(u.getRow(), u.getCol()); // null when in the tent
            if (cell == null || !cell.hasHazard()) { // safe
                continue; // next unit
            }
            stats.addHazardUnitStep(); // exposure statistic
            int damage = cell.rollEnvironmentDamage(rng); // hazard damage
            applyDamage(null, u, damage, DeathCause.ENVIRONMENT); // hurt the unit
        }
    }

    /** Step 4: both armies act; the army that goes first alternates every step for fairness. */
    public void armiesAct() {
        if (step % 2 == 0) { // even minute
            kingdomArmy.act(this); // Kingdom first
            hordeArmy.act(this); // then the Horde
        } else { // odd minute
            hordeArmy.act(this); // Horde first
            kingdomArmy.act(this); // then the Kingdom
        }
    }

    /** Step 5: wounded units that reached camp enter the healer tent. */
    public void admitWounded() {
        kingdomArmy.admitWounded(this); // Kingdom queue
        hordeArmy.admitWounded(this); // Horde queue
    }

    /** Step 6: healers treat patients in the order chosen by the healing policy. */
    public void runHealing() {
        kingdomArmy.runHealing(this); // Kingdom healers
        hordeArmy.runHealing(this); // Horde healers
    }

    /** Step 7: waiting patients bleed. */
    public void bleedQueues() {
        kingdomArmy.bleedQueue(this); // Kingdom patients
        hordeArmy.bleedQueue(this); // Horde patients
    }

    /** Step 8: casters regain mana. */
    public void regenerateMana() {
        kingdomArmy.regenerateMana(manaMultiplier); // Kingdom casters
        hordeArmy.regenerateMana(manaMultiplier); // Horde casters
    }

    /** Step 9: dead units leave their armies. */
    public void removeDead() {
        kingdomArmy.removeDead(); // clean the Kingdom list
        hordeArmy.removeDead(); // clean the Horde list
    }

    /** Step 10: store this step's numbers for the tables and the GUI. */
    public void recordStep() {
        ArmySnapshot k = new ArmySnapshot(kingdomArmy, grid); // Kingdom numbers
        ArmySnapshot h = new ArmySnapshot(hordeArmy, grid); // Horde numbers
        markManaEmptyIfNeeded(kingdomArmy, k); // mana timeline (Kingdom)
        markManaEmptyIfNeeded(hordeArmy, h); // mana timeline (Horde)
        StepRecord record = new StepRecord(step, k, h, stepEvents); // this minute's row
        history.add(record); // keep the row
    }

    /** Step 11: decide whether the battle is over. */
    public void checkEndConditions() {
        kingdomArmy.updateCampThreat(hordeArmy); // enemies in our camp?
        hordeArmy.updateCampThreat(kingdomArmy); // our units in their camp?
        if (kingdomArmy.getAliveCount() == 0) { // Kingdom wiped out
            endBattle(Side.HORDE, "The Kingdom army was destroyed"); // Horde wins
        } else if (hordeArmy.getAliveCount() == 0) { // Horde wiped out
            endBattle(Side.KINGDOM, "The Horde army was destroyed"); // Kingdom wins
        } else if (kingdomArmy.isCampCaptured()) { // our camp lost
            endBattle(Side.HORDE, "The Horde captured the Kingdom camp"); // Horde wins
        } else if (hordeArmy.isCampCaptured()) { // their camp taken
            endBattle(Side.KINGDOM, "The Kingdom captured the Horde camp"); // Kingdom wins
        } else if (step >= Config.MAX_STEPS) { // time limit
            endByTimeLimit(); // compare strength
        }
    }

    /** Step 12: move the clock forward one minute. */
    public void advanceClock() {
        if (!finished) { // only while the battle runs
            step++; // next minute
        }
    }

    /** Runs one full step in the same order as the main loop (used by the GUI and batch runs). */
    public void runStep() {
        rollEvents(); // 1
        updateEvents(); // 2
        applyEnvironment(); // 3
        armiesAct(); // 4
        admitWounded(); // 5
        runHealing(); // 6
        bleedQueues(); // 7
        regenerateMana(); // 8
        removeDead(); // 9
        recordStep(); // 10
        checkEndConditions(); // 11
        advanceClock(); // 12
    }

    /** Runs steps until the battle ends (no printing). */
    public void runToEnd() {
        while (!finished) { // until an end condition
            runStep(); // one minute
        }
    }

    // ===================== Helpers used by units, policies and events =====================

    /**
     * Applies damage and handles death in one place, so every death is counted with its cause.
     *
     * @param attacker the unit causing the damage, or null for the environment / bleeding
     * @param target   the unit being hurt
     * @param amount   HP to remove
     * @param cause    death cause if the hit is fatal
     */
    public void applyDamage(Unit attacker, Unit target, int amount, DeathCause cause) {
        if (!target.isAlive() || amount <= 0) { // already dead or no damage
            return; // nothing to do
        }
        int before = target.getHp(); // HP before the hit
        target.takeDamage(amount); // remove HP
        int dealt = before - target.getHp(); // HP actually removed
        if (target.isOnGrid()) { // only units on the battlefield can be animated
            ActionRecord hit = ActionRecord.hit(attacker, target, dealt); // damage number and hurt pose
            record(hit); // for the GUI
        }
        Army targetArmy = getArmy(target.getSide()); // the army that was hurt
        ArmyStats targetStats = targetArmy.getStats(); // its statistics
        if (cause == DeathCause.FRIENDLY_FIRE && attacker != null) { // own spell hit own unit
            Army attackerArmy = getArmy(attacker.getSide()); // the caster's army
            ArmyStats attackerStats = attackerArmy.getStats(); // its statistics
            attackerStats.addFriendlyFire(dealt); // count it
        }
        if (cause == DeathCause.ENVIRONMENT) { // flood, crack or quake
            targetStats.addEnvironmentDamage(dealt); // count it
        }
        if (!target.isAlive()) { // the hit was fatal
            target.setState(UnitState.DEAD); // mark as dead
            if (target.isOnGrid()) { // died on the battlefield (not inside the tent)
                ActionRecord death = ActionRecord.death(target, target.getRow(), target.getCol(), cause); // dead pose
                record(death); // for the GUI
            }
            grid.remove(target); // free its cell
            HealingPolicy queue = targetArmy.getHealingPolicy(); // the army's healing queue
            queue.remove(target); // leave the queue if waiting
            targetStats.recordDeath(cause); // count the death and its cause
        }
    }

    /**
     * Stores an action for the GUI animations (ignored unless recording is switched on).
     *
     * @param action what happened
     */
    public void record(ActionRecord action) {
        if (recordActions) { // only the GUI needs this
            actions.add(action); // keep it
        }
    }

    /** @param on true to record every action (the GUI switches this on) */
    public void setRecordActions(boolean on) {
        this.recordActions = on; // remember the choice
    }

    /** @return every recorded action so far (the GUI remembers how many it has already played) */
    public List<ActionRecord> getActions() {
        return actions; // the list
    }

    /**
     * Adds an event line to the step log and the battle log.
     *
     * @param text the line (null is ignored)
     */
    public void log(String text) {
        if (text == null) { // nothing to log
            return; // ignore
        }
        String line = "[min " + step + "] " + text; // prefix with the step
        stepEvents.add(line); // this step's events
        fullLog.add(line); // whole battle
    }

    /**
     * Marks the first step at which at least half of an army's fighting casters are dry.
     *
     * @param army     the army
     * @param snapshot its numbers this step
     */
    private void markManaEmptyIfNeeded(Army army, ArmySnapshot snapshot) {
        int casters = snapshot.getCasters(); // fighting casters
        int dry = snapshot.getCastersEmpty(); // casters out of mana
        if (casters > 0 && dry * 2 >= casters) { // half or more dry
            ArmyStats stats = army.getStats(); // the army's statistics
            stats.markManaEmpty(step); // remember the first time
        }
    }

    /**
     * @param winningSide the winner
     * @param reason      how it ended
     */
    private void endBattle(Side winningSide, String reason) {
        finished = true; // stop the loop
        winner = winningSide; // store the winner
        outcome = reason + " at minute " + step; // describe the end
    }

    /** Ends the battle at the time limit; the side with the larger share of its army alive leads. */
    private void endByTimeLimit() {
        ArmyStats kStats = kingdomArmy.getStats(); // Kingdom statistics
        ArmyStats hStats = hordeArmy.getStats(); // Horde statistics
        double kShare = (double) kingdomArmy.getAliveCount() / kStats.getTotalFielded(); // Kingdom share alive
        double hShare = (double) hordeArmy.getAliveCount() / hStats.getTotalFielded(); // Horde share alive
        finished = true; // stop the loop
        if (kShare > hShare) { // Kingdom stronger
            winner = Side.KINGDOM; // Kingdom leads
        } else if (hShare > kShare) { // Horde stronger
            winner = Side.HORDE; // Horde leads
        }
        if (winner == null) { // equal shares
            outcome = "Time limit reached at minute " + step + " (draw)"; // describe
        } else { // one side leads
            outcome = "Time limit reached at minute " + step + ", "
                    + winner.getDisplayName() + " holds the field"; // describe
        }
    }

    /** @return a new unique unit id */
    public int nextUnitId() {
        int id = nextUnitId; // hand out the current id
        nextUnitId++; // the next unit gets the following number
        return id; // the id
    }

    /** @return the battlefield */
    public Grid getGrid() {
        return grid; // value
    }

    /** @return combat random generator */
    public Random getRng() {
        return rng; // value
    }

    /** @return event random generator */
    public Random getEventRng() {
        return eventRng; // value
    }

    /**
     * @param side which army
     * @return that army
     */
    public Army getArmy(Side side) {
        if (side == Side.KINGDOM) { // our army
            return kingdomArmy; // left side
        }
        return hordeArmy; // the enemy
    }

    /** @return the event manager (the user menu can force events) */
    public EventManager getEventManager() {
        return eventManager; // value
    }

    /** @return current step */
    public int getStep() {
        return step; // value
    }

    /** @return the scenario */
    public Scenario getScenario() {
        return scenario; // value
    }

    /** @return the seed */
    public long getSeed() {
        return seed; // value
    }

    /** @return true once the battle is over */
    public boolean isFinished() {
        return finished; // value
    }

    /** @return how the battle ended */
    public String getOutcome() {
        return outcome; // value
    }

    /** @return winner, or null */
    public Side getWinner() {
        return winner; // value
    }

    /** @return all step records */
    public List<StepRecord> getHistory() {
        return history; // value
    }

    /** @return the latest step record, or null before the first step */
    public StepRecord getLastRecord() {
        if (history.isEmpty()) { // no step has run yet
            return null; // nothing recorded
        }
        int last = history.size() - 1; // index of the newest row
        return history.get(last); // last row
    }

    /** @return every event line of the battle */
    public List<String> getFullLog() {
        return fullLog; // value
    }

    /** @return mana regeneration factor */
    public double getManaMultiplier() {
        return manaMultiplier; // value
    }

    /** @param manaMultiplier new mana regeneration factor */
    public void setManaMultiplier(double manaMultiplier) {
        this.manaMultiplier = manaMultiplier; // store it
    }
}
