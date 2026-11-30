package war.units;

import war.army.Side;
import war.sim.ActionRecord;
import war.sim.Config;
import war.sim.Simulation;
import war.world.Cell;
import war.world.Grid;

import java.util.Random;

/**
 * Base class of every soldier on the battlefield.
 * Holds the data all units share; each subclass adds its own way of fighting.
 *
 * @author Engineer 2
 */
public abstract class Unit implements Drawable, Copyable<Unit> {

    /** Unique number of this unit (copies keep the same id). */
    private final int id;
    /** Army this unit belongs to. */
    private final Side side;
    /** Current row, or -1 when the unit is not on the grid. */
    private int row;
    /** Current column, or -1 when the unit is not on the grid. */
    private int col;
    /** Current hit points. */
    private int hp;
    /** Maximum hit points. */
    private final int maxHp;
    /** Lowest damage of a basic attack. */
    private final int minAttack;
    /** Highest damage of a basic attack. */
    private final int maxAttack;
    /** Damage removed from every hit this unit takes. */
    private final int defense;
    /** Chance (0..1) that a basic attack hits. */
    private final double hitChance;
    /** What the unit is doing now. */
    private UnitState state;
    /** Steps left before the unit may move again (slow terrain). */
    private int moveCooldown;
    /** Steps spent waiting in the current healing queue visit. */
    private int stepsWaiting;

    /**
     * Creates a fresh unit at full health.
     *
     * @param id        unique number
     * @param side      owning army
     * @param maxHp     maximum hit points
     * @param minAttack lowest basic damage
     * @param maxAttack highest basic damage
     * @param defense   damage removed from each hit taken
     * @param hitChance chance that a basic attack hits
     */
    protected Unit(int id, Side side, int maxHp, int minAttack, int maxAttack, int defense, double hitChance) {
        this.id = id; // store the id
        this.side = side; // store the owning army
        this.maxHp = maxHp; // store the maximum health
        this.hp = maxHp; // start at full health
        this.minAttack = minAttack; // store the lowest damage
        this.maxAttack = maxAttack; // store the highest damage
        this.defense = defense; // store the defense
        this.hitChance = hitChance; // store the hit chance
        this.row = -1; // not placed yet
        this.col = -1; // not placed yet
        this.state = UnitState.FIGHTING; // new units go to fight
        this.moveCooldown = 0; // free to move
        this.stepsWaiting = 0; // never waited
    }

    /**
     * Copy constructor used by deepCopy in every subclass.
     *
     * @param other the unit to copy
     */
    protected Unit(Unit other) {
        this.id = other.id; // same id
        this.side = other.side; // same army (enum, safe to share)
        this.row = other.row; // same position
        this.col = other.col; // same position
        this.hp = other.hp; // same health
        this.maxHp = other.maxHp; // same maximum
        this.minAttack = other.minAttack; // same damage window
        this.maxAttack = other.maxAttack; // same damage window
        this.defense = other.defense; // same defense
        this.hitChance = other.hitChance; // same accuracy
        this.state = other.state; // same activity
        this.moveCooldown = other.moveCooldown; // same cooldown
        this.stepsWaiting = other.stepsWaiting; // same waiting time
    }

    /** @return short type name used in reports, e.g. "Mage" */
    public abstract String getTypeName();

    /**
     * Rolls one basic attack and applies it.
     *
     * @param target the enemy
     * @param sim    the running simulation
     */
    protected void basicStrike(Unit target, Simulation sim) {
        ActionRecord.Kind kind = attackKind(); // sword, staff or arrow
        ActionRecord action = ActionRecord.between(kind, this, target); // what the GUI should animate
        sim.record(action); // for the GUI: attack pose and effect
        Random rng = sim.getRng(); // shared random generator
        double roll = rng.nextDouble(); // random number from 0 to 1
        if (roll >= hitChance) { // roll for a miss
            return; // missed, nothing happens
        }
        int extra = rng.nextInt(maxAttack - minAttack + 1); // random part of the damage
        int raw = minAttack + extra; // damage inside the window
        int damage = target.reduceByDefense(raw, sim); // the target's armor absorbs part of it
        sim.applyDamage(this, target, damage, DeathCause.COMBAT); // hit the target
    }

    /** @return how this unit's basic attack is animated (archers override this to shoot arrows) */
    protected ActionRecord.Kind attackKind() {
        return ActionRecord.Kind.MELEE; // sword or staff strike
    }

    /**
     * Applies this unit's defense (plus terrain cover) to raw damage.
     *
     * @param raw damage before defense
     * @param sim the running simulation (to look up the cell)
     * @return damage after defense, at least 1
     */
    public int reduceByDefense(int raw, Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        Cell cell = grid.getCell(row, col); // where this unit stands
        double bonus = 0.0; // no cover by default
        if (cell != null) { // the unit stands on the grid
            bonus = cell.getDefenseBonus(); // forest or camp cover
        }
        int effective = (int) Math.round(defense * (1.0 + bonus)); // defense with cover
        return Math.max(1, raw - effective); // a hit always does at least 1 damage
    }

    /**
     * Removes HP (never below zero).
     *
     * @param amount damage to take
     */
    public void takeDamage(int amount) {
        hp = Math.max(0, hp - amount); // clamp at zero
    }

    /**
     * Adds HP (never above the maximum).
     *
     * @param amount health to restore
     */
    public void heal(int amount) {
        hp = Math.min(maxHp, hp + amount); // clamp at the maximum
    }

    /** @return true while HP is above zero */
    public boolean isAlive() {
        return hp > 0; // zero HP means dead
    }

    /** @return true if the unit stands on the grid (not in the tent, not dead) */
    public boolean isOnGrid() {
        return row >= 0; // -1 marks "off the grid"
    }

    /** @return current HP as a fraction of maximum HP */
    public double getHpRatio() {
        return (double) hp / maxHp; // 1.0 is full health
    }

    /** @return true if HP is below the critical threshold */
    public boolean isCritical() {
        return getHpRatio() < Config.CRITICAL_RATIO; // close to death
    }

    /**
     * @param row new row (-1 when off the grid)
     * @param col new column (-1 when off the grid)
     */
    public void setPosition(int row, int col) {
        this.row = row; // store the row
        this.col = col; // store the column
    }

    /** Counts down the movement cooldown by one step. */
    public void tickCooldown() {
        if (moveCooldown > 0) { // only while waiting
            moveCooldown--; // one step less to wait
        }
    }

    /** @return true if the unit is allowed to move this step */
    public boolean canMove() {
        return moveCooldown == 0; // no slow terrain penalty left
    }

    /** @param cell the cell just entered; slow ground makes the unit wait */
    public void startCooldownFor(Cell cell) {
        moveCooldown = cell.getMoveCost() - 1; // cost 1 means no waiting
    }

    /** Adds one step to the waiting counter. */
    public void addWaitingStep() {
        stepsWaiting++; // waited one more step
    }

    /** Resets the waiting counter when a unit leaves the queue. */
    public void resetWaiting() {
        stepsWaiting = 0; // waiting is over
    }

    @Override
    public String getSpriteName() {
        String name = getTypeName(); // e.g. "Mage"
        return name.toLowerCase(); // e.g. "Mage" -> "mage"
    }

    @Override
    public char getSymbol() {
        String name = getTypeName(); // e.g. "Mage"
        char letter = name.charAt(0); // first letter of the type
        if (side == Side.KINGDOM) { // Kingdom units use capital letters
            return Character.toUpperCase(letter); // e.g. 'M'
        } else { // Horde units use small letters
            return Character.toLowerCase(letter); // e.g. 'm'
        }
    }

    /** @return unique id */
    public int getId() {
        return id; // the id
    }

    /** @return owning army */
    public Side getSide() {
        return side; // the army
    }

    /** @return current row */
    public int getRow() {
        return row; // the row
    }

    /** @return current column */
    public int getCol() {
        return col; // the column
    }

    /** @return current HP */
    public int getHp() {
        return hp; // the health
    }

    /** @return maximum HP */
    public int getMaxHp() {
        return maxHp; // the maximum health
    }

    /** @return defense value */
    public int getDefense() {
        return defense; // the defense
    }

    /** @return current state */
    public UnitState getState() {
        return state; // the state
    }

    /** @param state new state */
    public void setState(UnitState state) {
        this.state = state; // store the new state
    }

    /** @return steps waited in the queue during this visit */
    public int getStepsWaiting() {
        return stepsWaiting; // the waiting time
    }

    @Override
    public String toString() {
        String sideName = side.getDisplayName(); // e.g. "Kingdom"
        String typeName = getTypeName(); // e.g. "Mage"
        return sideName + " " + typeName + "#" + id; // e.g. "Kingdom Mage#12"
    }
}
