package war.army;

/**
 * The two armies of the war.
 *
 * @author Engineer 3
 */
public enum Side {
    /** The army we advise; Phase 2 improves its policies. */
    KINGDOM("Kingdom", "kingdom"),
    /** The enemy army; always uses the Phase 1 policies. */
    HORDE("Horde", "horde");

    /** Name shown in reports. */
    private final String displayName;
    /** Sprite folder of this army's units. */
    private final String spriteFolder;

    /**
     * @param displayName  name shown in reports
     * @param spriteFolder sprite folder of this army
     */
    Side(String displayName, String spriteFolder) {
        this.displayName = displayName; // store the report name
        this.spriteFolder = spriteFolder; // store the sprite folder
    }

    /** @return the other army */
    public Side opponent() {
        if (this == KINGDOM) { // we are the Kingdom
            return HORDE; // the enemy is the Horde
        }
        return KINGDOM; // we are the Horde, the enemy is the Kingdom
    }

    /** @return name shown in reports */
    public String getDisplayName() {
        return displayName; // the report name
    }

    /** @return sprite folder name */
    public String getSpriteFolder() {
        return spriteFolder; // the folder
    }
}
