package war.policies;

/**
 * The three policies one army uses. Swapping this object is the whole difference
 * between Phase 1 and Phase 2: no "if (phase == 2)" anywhere in the code.
 *
 * @author Engineer 3
 */
public final class PolicySet {

    /** True for triage healing, false for FIFO. */
    private final boolean triage;
    /** True for rationed mana, false for greedy. */
    private final boolean rationedMana;
    /** True for terrain-aware movement, false for direct. */
    private final boolean terrainAware;

    /**
     * @param triage       use triage healing
     * @param rationedMana use rationed mana
     * @param terrainAware use terrain-aware movement
     */
    public PolicySet(boolean triage, boolean rationedMana, boolean terrainAware) {
        this.triage = triage; // healing choice
        this.rationedMana = rationedMana; // mana choice
        this.terrainAware = terrainAware; // movement choice
    }

    /** @return Phase 1 policies (the problem) */
    public static PolicySet baseline() {
        return new PolicySet(false, false, false); // all old processes
    }

    /** @return Phase 2 policies (the full solution) */
    public static PolicySet improved() {
        return new PolicySet(true, true, true); // all new processes
    }

    /** @return a new healing policy object of the chosen kind */
    public HealingPolicy createHealing() {
        if (triage) { // Phase 2 choice
            return new TriageHealing(); // most critical first
        }
        return new FifoHealing(); // Phase 1: first come, first served
    }

    /** @return a new mana policy object of the chosen kind */
    public ManaPolicy createMana() {
        if (rationedMana) { // Phase 2 choice
            return new RationedMana(); // smart targets + refill
        }
        return new GreedyMana(); // Phase 1: cast whenever possible
    }

    /** @return a new movement policy object of the chosen kind */
    public MovementPolicy createMovement() {
        if (terrainAware) { // Phase 2 choice
            return new TerrainAwareMovement(); // avoids hazards
        }
        return new DirectMovement(); // Phase 1: straight through hazards
    }

    /** @return copy with triage switched */
    public PolicySet toggleTriage() {
        return new PolicySet(!triage, rationedMana, terrainAware); // flip one choice
    }

    /** @return copy with mana rationing switched */
    public PolicySet toggleMana() {
        return new PolicySet(triage, !rationedMana, terrainAware); // flip one choice
    }

    /** @return copy with terrain awareness switched */
    public PolicySet toggleMovement() {
        return new PolicySet(triage, rationedMana, !terrainAware); // flip one choice
    }

    /** @return short label for tables, e.g. "Triage + Mana" */
    public String label() {
        if (!triage && !rationedMana && !terrainAware) { // nothing improved
            return "Baseline (Phase 1)"; // the problem
        }
        String text = ""; // label being built
        if (triage) { // healing improved
            text = text + "Triage"; // name it
        }
        if (rationedMana) { // mana improved
            if (!text.isEmpty()) { // something is already written
                text = text + " + "; // separator
            }
            text = text + "Mana"; // name it
        }
        if (terrainAware) { // movement improved
            if (!text.isEmpty()) { // something is already written
                text = text + " + "; // separator
            }
            text = text + "Terrain"; // name it
        }
        return text; // finished label
    }

    /** @return true if triage healing is on */
    public boolean isTriage() {
        return triage; // healing choice
    }

    /** @return true if mana rationing is on */
    public boolean isRationedMana() {
        return rationedMana; // mana choice
    }

    /** @return true if terrain-aware movement is on */
    public boolean isTerrainAware() {
        return terrainAware; // movement choice
    }
}
