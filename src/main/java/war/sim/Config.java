package war.sim;

/**
 * Holds every tuning number of the simulation in one place.
 * Changing a value here changes the behaviour without touching the logic.
 * All random values in the simulation are drawn inside the MIN/MAX windows below.
 *
 * @author Engineer 3
 */
public final class Config {

    /** Private constructor because this class only holds constants. */
    private Config() {
    }

    // ---------------- Grid ----------------
    /** Number of rows in the battlefield grid. */
    public static final int GRID_ROWS = 20;
    /** Number of columns in the battlefield grid. */
    public static final int GRID_COLS = 30;
    /** First row of each camp (camps are 4 rows tall). */
    public static final int CAMP_ROW_START = 8;
    /** Number of rows a camp covers. */
    public static final int CAMP_HEIGHT = 4;
    /** Number of columns a camp covers. */
    public static final int CAMP_WIDTH = 3;

    // ---------------- Time ----------------
    /** Default maximum number of steps (1 step = 1 battle minute). */
    public static final int MAX_STEPS = 300;
    /** A table row is printed every this many steps. */
    public static final int PRINT_INTERVAL = 10;
    /** The interactive run pauses for user options every this many steps. */
    public static final int PAUSE_INTERVAL = 50;
    /** Steps an enemy must hold a camp cell before that camp is captured. */
    public static final int CAMP_CAPTURE_STEPS = 10;

    // ---------------- Wounds and healing ----------------
    /** A fighter retreats to camp when its HP ratio drops below this. */
    public static final double RETREAT_RATIO = 0.40;
    /** A patient is discharged back to the battle at or above this HP ratio. */
    public static final double DISCHARGE_RATIO = 0.80;
    /** Triage sends a stabilised patient back at or above this HP ratio. */
    public static final double TRIAGE_DISCHARGE_RATIO = 0.65;
    /** Below this HP ratio a waiting patient counts as critical. */
    public static final double CRITICAL_RATIO = 0.20;
    /** HP a patient recovers per step by resting when the army has no healer left. */
    public static final int REST_HEAL = 1;
    /** HP a normal patient loses per step while waiting in the queue. */
    public static final int BLEED_NORMAL = 0;
    /** HP a critical patient loses per step while waiting in the queue. */
    public static final int BLEED_CRITICAL = 2;

    // ---------------- Mana ----------------
    /** Mana a caster regenerates per step on the battlefield. */
    public static final int FIELD_MANA_REGEN = 1;
    /** Mana a caster regenerates per step inside its camp (mana well). */
    public static final int CAMP_MANA_REGEN = 8;
    /** Mana a healer regenerates per step (healers live in camp). */
    public static final int HEALER_MANA_REGEN = 5;
    /** A recharging caster returns to battle at or above this mana ratio. */
    public static final double RECHARGE_TARGET_RATIO = 0.80;
    /** Minimum enemies inside a meteor area for the rationed policy to cast it. */
    public static final int METEOR_MIN_ENEMIES = 2;

    // ---------------- Movement ----------------
    /** Extra path weight the terrain-aware policy gives to hazard cells. */
    public static final int HAZARD_PATH_PENALTY = 12;
    /** Extra path weight for cells occupied by another unit. */
    public static final int OCCUPIED_PATH_PENALTY = 4;

    // ---------------- Environment damage windows ----------------
    /** Minimum HP lost per step on a flooded cell. */
    public static final int FLOOD_MIN_DAMAGE = 2;
    /** Maximum HP lost per step on a flooded cell. */
    public static final int FLOOD_MAX_DAMAGE = 5;
    /** Minimum HP lost per step on a cracked cell. */
    public static final int CRACK_MIN_DAMAGE = 1;
    /** Maximum HP lost per step on a cracked cell. */
    public static final int CRACK_MAX_DAMAGE = 3;
    /** Minimum direct damage of an earthquake hit. */
    public static final int QUAKE_MIN_DAMAGE = 10;
    /** Maximum direct damage of an earthquake hit. */
    public static final int QUAKE_MAX_DAMAGE = 30;

    // ---------------- Event sizes and durations ----------------
    /** Radius of the earthquake area (2 means a 5x5 square). */
    public static final int QUAKE_RADIUS = 2;
    /** Minimum steps cracked ground lasts. */
    public static final int QUAKE_MIN_DURATION = 10;
    /** Maximum steps cracked ground lasts. */
    public static final int QUAKE_MAX_DURATION = 20;
    /** Minimum flood radius around the river cell. */
    public static final int FLOOD_MIN_RADIUS = 2;
    /** Maximum flood radius around the river cell. */
    public static final int FLOOD_MAX_RADIUS = 3;
    /** Minimum steps a flood lasts. */
    public static final int FLOOD_MIN_DURATION = 8;
    /** Maximum steps a flood lasts. */
    public static final int FLOOD_MAX_DURATION = 15;
    /** Minimum units in one reinforcement wave. */
    public static final int REINFORCE_MIN = 3;
    /** Maximum units in one reinforcement wave. */
    public static final int REINFORCE_MAX = 6;
    /** Steps a mana storm lasts. */
    public static final int STORM_DURATION = 10;

    // ---------------- Alien invasion ----------------
    /** Minimum minutes the UFO stays. */
    public static final int ALIEN_MIN_DURATION = 6;
    /** Maximum minutes the UFO stays. */
    public static final int ALIEN_MAX_DURATION = 10;
    /** Radius of the UFO beam (1 means a 3x3 square). */
    public static final int ALIEN_BEAM_RADIUS = 1;
    /** Minimum laser damage. */
    public static final int ALIEN_MIN_DAMAGE = 8;
    /** Maximum laser damage. */
    public static final int ALIEN_MAX_DAMAGE = 15;
}
