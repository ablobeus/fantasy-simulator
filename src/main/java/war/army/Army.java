package war.army;

import war.policies.HealingPolicy;
import war.policies.ManaPolicy;
import war.policies.MovementPolicy;
import war.policies.PolicySet;
import war.sim.Config;
import war.sim.Simulation;
import war.spells.Spell;
import war.units.Attacker;
import war.units.Copyable;
import war.units.DeathCause;
import war.units.Healer;
import war.units.MagicUnit;
import war.units.Unit;
import war.units.UnitState;
import war.world.Camp;
import war.world.Cell;
import war.world.Grid;

import java.util.ArrayList;
import java.util.List;

/**
 * One side of the war: its units, its camp, the policies it follows and its statistics.
 *
 * @author Engineer 3
 */
public final class Army implements Copyable<Army> {

    /** Which army this is. */
    private final Side side;
    /** Every unit of this army that is still alive (on the grid or in the tent). */
    private final List<Unit> units = new ArrayList<>();
    /** Home zone (immutable, shared between copies). */
    private final Camp camp;
    /** The policy choices currently in use. */
    private PolicySet policies;
    /** Order in which patients are healed. */
    private HealingPolicy healingPolicy;
    /** How casters spend mana. */
    private ManaPolicy manaPolicy;
    /** How units choose their path. */
    private MovementPolicy movementPolicy;
    /** Running totals for the report. */
    private final ArmyStats stats = new ArmyStats();
    /** Consecutive steps an enemy has stood inside this camp. */
    private int campThreatSteps;

    /**
     * @param side     which army
     * @param camp     home zone
     * @param policies policies to follow
     */
    public Army(Side side, Camp camp, PolicySet policies) {
        this.side = side; // store the side
        this.camp = camp; // store the camp
        setPolicies(policies); // build the policy objects
    }

    /**
     * Deep copy: every unit is copied, the queue is rebuilt with the copies.
     * The camp is shared on purpose (shallow) because it never changes.
     * Statistics start fresh because a copy is only made before the battle starts.
     *
     * @return independent copy using the same policies
     */
    @Override
    public Army deepCopy() {
        return deepCopy(policies); // same policies
    }

    /**
     * @param newPolicies policies the copy should use
     * @return independent copy of this army
     */
    public Army deepCopy(PolicySet newPolicies) {
        Army copy = new Army(side, camp, newPolicies); // shallow-shared camp, new policies
        List<Unit> waiting = healingPolicy.getWaiting(); // who is in the tent
        for (Unit u : units) { // every unit
            Unit unitCopy = u.deepCopy(); // independent unit (polymorphic copy)
            copy.units.add(unitCopy); // add to the copy
            if (waiting.contains(u)) { // this unit was in the tent
                copy.healingPolicy.admit(unitCopy); // keep it in the copied tent
            }
        }
        int startCount = stats.getStartCount(); // our starting size
        copy.stats.setStartCount(startCount); // same starting size
        return copy; // the deep copy
    }

    /**
     * Replaces the policies. Patients already waiting move into the new queue.
     *
     * @param newPolicies the new choices
     */
    public void setPolicies(PolicySet newPolicies) {
        HealingPolicy oldHealing = healingPolicy; // may be null the first time
        this.policies = newPolicies; // remember the choices
        this.healingPolicy = newPolicies.createHealing(); // new healing object
        this.manaPolicy = newPolicies.createMana(); // new mana object
        this.movementPolicy = newPolicies.createMovement(); // new movement object
        if (oldHealing != null) { // switching during a run
            List<Unit> oldPatients = oldHealing.getWaiting(); // everyone in the old queue
            for (Unit patient : oldPatients) { // one patient at a time
                healingPolicy.admit(patient); // joins the new queue
            }
        }
    }

    /** @param unit unit joining this army */
    public void addUnit(Unit unit) {
        units.add(unit); // add to the list
    }

    /**
     * Step 4 of the main loop: every unit on the grid acts once.
     *
     * @param sim the running simulation
     */
    public void act(Simulation sim) {
        List<Unit> snapshot = new ArrayList<>(units); // copy: units may die during the loop
        for (Unit unit : snapshot) { // every unit of this army
            actUnit(unit, sim); // one action
        }
    }

    /**
     * Decides and performs one unit's action for this step.
     *
     * @param unit the unit
     * @param sim  the running simulation
     */
    private void actUnit(Unit unit, Simulation sim) {
        if (!unit.isAlive() || !unit.isOnGrid()) { // dead or inside the tent
            return; // nothing to do
        }
        unit.tickCooldown(); // slow ground wears off
        if (unit instanceof Healer) { // healers stay home
            moveToCampIfAway(unit, sim); // walk back if displaced
            return; // healing happens in runHealing
        }
        updateState(unit); // retreat or recharge if needed
        if (unit.getState() == UnitState.RETREATING) { // wounded
            moveToward(unit, camp.getCenterRow(), camp.getCenterCol(), sim); // walk home
            return; // nothing else this step
        }
        if (unit.getState() == UnitState.RECHARGING) { // a caster refilling mana
            MagicUnit caster = (MagicUnit) unit; // only casters can recharge
            boolean ready = finishRecharge(caster, sim); // walk to the well or finish
            if (!ready) { // still refilling
                return; // stays at the well
            }
        }
        fightNearestEnemy(unit, sim); // normal fighting behaviour
    }

    /**
     * Switches a fighting unit to RETREATING or RECHARGING when needed.
     *
     * @param unit the unit
     */
    private void updateState(Unit unit) {
        if (unit.getState() != UnitState.FIGHTING) { // only fighters change here
            return; // keep the current state
        }
        if (unit.getHpRatio() < Config.RETREAT_RATIO) { // badly hurt
            unit.setState(UnitState.RETREATING); // go to the healer
            return; // retreat wins over recharge
        }
        if (unit instanceof MagicUnit) { // only casters use mana
            MagicUnit caster = (MagicUnit) unit; // treat the unit as a caster
            if (manaPolicy.shouldRecharge(caster)) { // policy says refill
                unit.setState(UnitState.RECHARGING); // go to the mana well
            }
        }
    }

    /**
     * Moves a recharging caster to camp and ends recharging when mana is high enough.
     *
     * @param caster the caster
     * @param sim    the running simulation
     * @return true if the caster is ready to fight again this step
     */
    private boolean finishRecharge(MagicUnit caster, Simulation sim) {
        if (isAtCamp(caster) && caster.getManaRatio() >= Config.RECHARGE_TARGET_RATIO) { // full enough
            caster.setState(UnitState.FIGHTING); // back to battle
            return true; // may fight now
        }
        moveToCampIfAway(caster, sim); // walk to the well if not there
        return false; // keep recharging
    }

    /**
     * Attacks the nearest enemy if possible, otherwise walks toward it.
     *
     * @param unit a fighting unit
     * @param sim  the running simulation
     */
    private void fightNearestEnemy(Unit unit, Simulation sim) {
        Unit target = findNearestEnemy(unit, sim); // closest enemy on the grid
        if (target == null) { // nobody to fight
            return; // idle
        }
        if (!(unit instanceof Attacker)) { // this unit cannot fight
            return; // idle
        }
        Attacker attacker = (Attacker) unit; // treat the unit as a fighter
        if (attacker.canAttack(target, sim)) { // in reach
            attacker.fight(target, sim); // attack (polymorphic: sword, arrow or spell)
        } else { // too far
            moveToward(unit, target.getRow(), target.getCol(), sim); // close the distance
        }
    }

    /**
     * @param unit the searching unit
     * @param sim  the running simulation
     * @return closest enemy on the grid (ties: lower HP, then lower id), or null
     */
    private Unit findNearestEnemy(Unit unit, Simulation sim) {
        Unit best = null; // best candidate so far
        int bestDist = Integer.MAX_VALUE; // its distance
        Side enemySide = side.opponent(); // the other army's side
        Army enemyArmy = sim.getArmy(enemySide); // the other army
        List<Unit> enemies = enemyArmy.getUnits(); // its units
        for (Unit enemy : enemies) { // every enemy
            if (!enemy.isAlive() || !enemy.isOnGrid()) { // dead or in the tent
                continue; // cannot be targeted
            }
            int d = Grid.distance(unit, enemy); // how far
            boolean closer = d < bestDist; // strictly closer
            boolean tieWeaker = d == bestDist && best != null && enemy.getHp() < best.getHp(); // same distance, weaker
            if (closer || tieWeaker) { // better target
                best = enemy; // remember it
                bestDist = d; // and its distance
            }
        }
        return best; // closest enemy or null
    }

    /**
     * Takes one step toward a goal using the movement policy.
     *
     * @param unit    the moving unit
     * @param goalRow goal row
     * @param goalCol goal column
     * @param sim     the running simulation
     */
    private void moveToward(Unit unit, int goalRow, int goalCol, Simulation sim) {
        if (!unit.canMove()) { // still slowed by terrain
            return; // wait this step
        }
        Cell next = movementPolicy.nextStep(unit, goalRow, goalCol, sim); // policy picks the cell
        if (next != null && next.isFree()) { // a free cell was chosen
            Grid grid = sim.getGrid(); // the battlefield
            grid.move(unit, next); // step into it
            unit.startCooldownFor(next); // slow ground costs extra steps
        }
    }

    /**
     * @param unit unit that should be at camp
     * @param sim  the running simulation
     */
    private void moveToCampIfAway(Unit unit, Simulation sim) {
        if (!isAtCamp(unit)) { // away from home
            moveToward(unit, camp.getCenterRow(), camp.getCenterCol(), sim); // walk home
        }
    }

    /**
     * @param unit a unit on the grid
     * @return true if it is inside the camp or right next to it
     */
    public boolean isAtCamp(Unit unit) {
        if (!unit.isOnGrid()) { // inside the tent or dead
            return false; // not standing at camp
        }
        int distance = camp.distanceTo(unit.getRow(), unit.getCol()); // steps from the camp
        return distance <= 1; // within one cell
    }

    /**
     * Step 6 of the main loop: retreating units that reached camp enter the tent and queue.
     *
     * @param sim the running simulation
     */
    public void admitWounded(Simulation sim) {
        for (Unit unit : units) { // every unit
            if (unit.isAlive() && unit.getState() == UnitState.RETREATING && isAtCamp(unit)) { // arrived home
                Grid grid = sim.getGrid(); // the battlefield
                grid.remove(unit); // goes inside the tent
                unit.setState(UnitState.WAITING_HEAL); // now waiting
                unit.resetWaiting(); // start the waiting clock
                healingPolicy.admit(unit); // join the queue (order decided by the policy)
                int queueLength = healingPolicy.size(); // patients now waiting
                stats.recordAdmission(queueLength); // count it
            }
        }
    }

    /**
     * Step 7 of the main loop: each healer with enough mana treats one patient.
     *
     * @param sim the running simulation
     */
    public void runHealing(Simulation sim) {
        if (!hasActiveHealer()) { // every healer is dead
            restWithoutHealers(sim); // patients slowly recover on their own
            return; // nothing else to do
        }
        for (Unit unit : units) { // look for healers
            if (!(unit instanceof Healer)) { // not a healer
                continue; // skip
            }
            Healer healer = (Healer) unit; // treat the unit as a healer
            if (!healer.isAlive() || !healer.isOnGrid()) { // not an active healer
                continue; // skip
            }
            Spell heal = healer.getMainSpell(); // the healer's heal spell
            int cost = heal.getManaCost(); // mana needed to heal
            if (healer.getMana() < cost || healingPolicy.size() == 0) { // cannot heal
                continue; // skip this healer
            }
            Unit patient = healingPolicy.nextPatient(); // policy picks who is next
            healer.spendMana(cost); // pay for the spell
            heal.cast(healer, patient, sim); // heal the patient
            if (patient.getHpRatio() >= healingPolicy.getDischargeRatio()) { // healthy enough for this policy
                discharge(patient, sim); // back to battle
            } else { // still hurt
                healingPolicy.admit(patient); // back into the queue
            }
        }
    }

    /** @return true if at least one living healer stands on the grid */
    private boolean hasActiveHealer() {
        for (Unit unit : units) { // every unit
            if (unit instanceof Healer && unit.isAlive() && unit.isOnGrid()) { // a working healer
                return true; // found one
            }
        }
        return false; // no healer left
    }

    /**
     * Without healers, patients rest: they recover a little each step and return when ready.
     *
     * @param sim the running simulation
     */
    private void restWithoutHealers(Simulation sim) {
        List<Unit> patients = healingPolicy.getWaiting(); // snapshot of the tent
        for (Unit patient : patients) { // every patient
            patient.heal(Config.REST_HEAL); // slow natural recovery
            if (patient.getHpRatio() >= healingPolicy.getDischargeRatio()) { // healthy enough
                healingPolicy.remove(patient); // leave the queue
                discharge(patient, sim); // back to battle (re-queued if no space)
            }
        }
    }

    /**
     * Puts a healed patient back on the grid near camp.
     *
     * @param patient the healed unit
     * @param sim     the running simulation
     */
    private void discharge(Unit patient, Simulation sim) {
        Grid grid = sim.getGrid(); // the battlefield
        Cell cell = grid.findFreeCellNear(camp); // closest free cell
        if (cell == null) { // nowhere to stand
            healingPolicy.admit(patient); // wait inside a bit longer
            return; // try again next step
        }
        grid.place(patient, cell); // back on the battlefield
        patient.setState(UnitState.FIGHTING); // ready to fight
        int waited = patient.getStepsWaiting(); // how long it waited
        stats.recordDischarge(waited); // count the wait
        patient.resetWaiting(); // clear the clock
    }

    /**
     * Step 8 of the main loop: patients waiting in the queue lose HP; some die.
     *
     * @param sim the running simulation
     */
    public void bleedQueue(Simulation sim) {
        List<Unit> patients = healingPolicy.getWaiting(); // snapshot, deaths remove from the queue
        for (Unit patient : patients) { // every waiting patient
            patient.addWaitingStep(); // waited one more step
            int bleed = Config.BLEED_NORMAL; // normal bleeding
            if (patient.isCritical()) { // close to death
                bleed = Config.BLEED_CRITICAL; // critical patients bleed faster
            }
            sim.applyDamage(null, patient, bleed, DeathCause.BLED_IN_QUEUE); // lose HP
        }
    }

    /**
     * Step 9 of the main loop: casters regain mana (faster at the camp well).
     *
     * @param multiplier mana storm factor (1.0 normally)
     */
    public void regenerateMana(double multiplier) {
        for (Unit unit : units) { // every unit
            if (!(unit instanceof MagicUnit)) { // not a caster
                continue; // no mana to regain
            }
            MagicUnit caster = (MagicUnit) unit; // treat the unit as a caster
            if (caster.isAlive() && caster.isOnGrid()) { // active caster
                int base = regenFor(caster); // healer, well or field rate
                int amount = (int) (base * multiplier); // storm changes the amount
                caster.regenerateMana(amount); // refill
            }
        }
    }

    /**
     * @param caster a living caster on the grid
     * @return mana it regains per step before the storm factor
     */
    private int regenFor(MagicUnit caster) {
        if (caster instanceof Healer) { // healers have their own slow rate
            return Config.HEALER_MANA_REGEN; // tent supplies are limited
        }
        if (isAtCamp(caster)) { // standing at the mana well
            return Config.CAMP_MANA_REGEN; // fast refill
        }
        return Config.FIELD_MANA_REGEN; // slow refill in the field
    }

    /** Step 10 of the main loop: dead units leave the army list. */
    public void removeDead() {
        for (int i = units.size() - 1; i >= 0; i--) { // go backwards so removing is safe
            Unit u = units.get(i); // the unit at this position
            if (!u.isAlive()) { // dead
                units.remove(i); // take it out of the list
            }
        }
    }

    /**
     * Counts enemies standing in this camp and updates the capture timer.
     *
     * @param enemy the opposing army
     */
    public void updateCampThreat(Army enemy) {
        boolean threatened = false; // assume the camp is safe
        List<Unit> enemies = enemy.getUnits(); // the enemy's units
        for (Unit u : enemies) { // every enemy
            if (u.isAlive() && u.isOnGrid() && camp.contains(u.getRow(), u.getCol())) { // inside our camp
                threatened = true; // the camp is under attack
                break; // one is enough
            }
        }
        if (threatened) { // enemies inside
            campThreatSteps++; // one more step under attack
        } else { // camp is clear
            campThreatSteps = 0; // reset the timer
        }
    }

    /** @return true if enemies have held the camp long enough to capture it */
    public boolean isCampCaptured() {
        return campThreatSteps >= Config.CAMP_CAPTURE_STEPS; // held for the full time
    }

    /** @return number of living units (grid + tent) */
    public int getAliveCount() {
        return units.size(); // dead units are removed every step
    }

    /** @return number of living units standing on the grid */
    public int getOnGridCount() {
        int count = 0; // running count
        for (Unit u : units) { // every unit
            if (u.isAlive() && u.isOnGrid()) { // on the battlefield
                count++; // count it
            }
        }
        return count; // the total
    }

    /** @return the living units (read-only use please) */
    public List<Unit> getUnits() {
        return units; // the list
    }

    /** @return which army */
    public Side getSide() {
        return side; // the side
    }

    /** @return home zone */
    public Camp getCamp() {
        return camp; // the camp
    }

    /** @return current policy choices */
    public PolicySet getPolicies() {
        return policies; // the choices
    }

    /** @return healing policy */
    public HealingPolicy getHealingPolicy() {
        return healingPolicy; // the healing order
    }

    /** @return mana policy */
    public ManaPolicy getManaPolicy() {
        return manaPolicy; // the mana rules
    }

    /** @return movement policy */
    public MovementPolicy getMovementPolicy() {
        return movementPolicy; // the path rules
    }

    /** @return statistics */
    public ArmyStats getStats() {
        return stats; // the totals
    }
}
