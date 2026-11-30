package war.sim;

import war.army.Side;
import war.units.DeathCause;
import war.units.Unit;

/**
 * One thing that happened during a step (an attack, a spell, a hit, a death or a disaster),
 * with the positions involved. The simulation only stores these records; the GUI reads them
 * to play the matching animation. The console version does not need them.
 *
 * @author Engineer 3
 */
public final class ActionRecord {

    /** The kinds of actions the GUI can animate. */
    public enum Kind {
        /** Sword or staff strike. */
        MELEE,
        /** Arrow shot. */
        ARROW,
        /** Fireball cast. */
        FIREBALL,
        /** Meteor cast (area). */
        METEOR,
        /** Healer heals a patient. */
        HEAL,
        /** A unit lost HP. */
        HIT,
        /** A unit died. */
        DEATH,
        /** Earthquake opened the ground. */
        QUAKE,
        /** River flooded. */
        FLOOD,
        /** UFO arrived. */
        UFO_ARRIVE,
        /** UFO fired its beam at a cell. */
        ALIEN_BEAM,
        /** UFO took a unit away. */
        ABDUCT,
        /** UFO left. */
        UFO_LEAVE
    }

    /** What happened. */
    private final Kind kind;
    /** Id of the acting unit, or -1. */
    private final int actorId;
    /** Id of the unit acted on, or -1. */
    private final int targetId;
    /** Army of the actor (or of the target for HIT/DEATH), or null. */
    private final Side side;
    /** Start row (actor position or event centre). */
    private final int fromRow;
    /** Start column. */
    private final int fromCol;
    /** End row (target position). */
    private final int toRow;
    /** End column. */
    private final int toCol;
    /** Damage, radius or 0. */
    private final int amount;
    /** Death cause for DEATH records, otherwise null. */
    private final DeathCause cause;

    /**
     * @param kind     what happened
     * @param actorId  acting unit id or -1
     * @param targetId target unit id or -1
     * @param side     army involved or null
     * @param fromRow  start row
     * @param fromCol  start column
     * @param toRow    end row
     * @param toCol    end column
     * @param amount   damage, radius or 0
     * @param cause    death cause or null
     */
    private ActionRecord(Kind kind, int actorId, int targetId, Side side, int fromRow, int fromCol,
                         int toRow, int toCol, int amount, DeathCause cause) {
        this.kind = kind; // store the kind
        this.actorId = actorId; // store the actor
        this.targetId = targetId; // store the target
        this.side = side; // store the army
        this.fromRow = fromRow; // store the start row
        this.fromCol = fromCol; // store the start column
        this.toRow = toRow; // store the end row
        this.toCol = toCol; // store the end column
        this.amount = amount; // store the amount
        this.cause = cause; // store the cause
    }

    /**
     * @param kind   attack or spell kind
     * @param actor  the unit acting
     * @param target the unit aimed at
     * @return a record from the actor's cell to the target's cell
     */
    public static ActionRecord between(Kind kind, Unit actor, Unit target) {
        return new ActionRecord(kind, actor.getId(), target.getId(), actor.getSide(), actor.getRow(), actor.getCol(),
                target.getRow(), target.getCol(), 0, null); // actor to target
    }

    /**
     * @param attacker the unit causing the damage, or null for the environment
     * @param target   the unit hit (still on the grid)
     * @param amount   HP removed
     * @return a HIT record at the target's cell
     */
    public static ActionRecord hit(Unit attacker, Unit target, int amount) {
        int attackerId = -1; // -1 = environment
        if (attacker != null) { // a unit caused the damage
            attackerId = attacker.getId(); // its id
        }
        return new ActionRecord(Kind.HIT, attackerId, target.getId(), target.getSide(), target.getRow(), target.getCol(),
                target.getRow(), target.getCol(), amount, null); // at the target
    }

    /**
     * @param unit  the unit that died
     * @param row   its last row
     * @param col   its last column
     * @param cause why it died
     * @return a DEATH record at its last cell
     */
    public static ActionRecord death(Unit unit, int row, int col, DeathCause cause) {
        return new ActionRecord(Kind.DEATH, -1, unit.getId(), unit.getSide(), row, col, row, col, 0, cause); // last cell
    }

    /**
     * @param kind   QUAKE, FLOOD, UFO_ARRIVE, ALIEN_BEAM or UFO_LEAVE
     * @param row    centre row
     * @param col    centre column
     * @param radius area radius in cells
     * @return a record for a disaster centred on a cell
     */
    public static ActionRecord area(Kind kind, int row, int col, int radius) {
        return new ActionRecord(kind, -1, -1, null, row, col, row, col, radius, null); // centred event
    }

    /**
     * @param unit the unit taken away
     * @return an ABDUCT record at its cell
     */
    public static ActionRecord abduct(Unit unit) {
        return new ActionRecord(Kind.ABDUCT, -1, unit.getId(), unit.getSide(), unit.getRow(), unit.getCol(),
                unit.getRow(), unit.getCol(), 0, null); // at the unit
    }

    /** @return what happened */
    public Kind getKind() {
        return kind; // value
    }

    /** @return acting unit id, or -1 */
    public int getActorId() {
        return actorId; // value
    }

    /** @return target unit id, or -1 */
    public int getTargetId() {
        return targetId; // value
    }

    /** @return army involved, or null */
    public Side getSide() {
        return side; // value
    }

    /** @return start row */
    public int getFromRow() {
        return fromRow; // value
    }

    /** @return start column */
    public int getFromCol() {
        return fromCol; // value
    }

    /** @return end row */
    public int getToRow() {
        return toRow; // value
    }

    /** @return end column */
    public int getToCol() {
        return toCol; // value
    }

    /** @return damage, radius or 0 */
    public int getAmount() {
        return amount; // value
    }

    /** @return death cause, or null */
    public DeathCause getCause() {
        return cause; // value
    }
}
