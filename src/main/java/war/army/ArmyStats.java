package war.army;

import war.units.DeathCause;

/**
 * Running totals for one army, used by the report tables.
 *
 * @author Engineer 4
 */
public class ArmyStats {

    /** Units the army started the battle with. */
    private int startCount;
    /** Units that arrived later as reinforcements. */
    private int reinforcements;
    /** Deaths counted per cause; the index is the cause number (cause.ordinal()). */
    private final int[] deaths = new int[DeathCause.values().length];
    /** Heal spells cast. */
    private int healsCast;
    /** Patients who entered the healer tent. */
    private int admissions;
    /** Patients sent back to battle healed. */
    private int discharged;
    /** Sum of waiting steps of discharged patients. */
    private int totalWaitSteps;
    /** Longest healing queue seen. */
    private int maxQueueLength;
    /** HP this army's spells removed from its own units. */
    private int friendlyFireDamage;
    /** HP this army lost to floods, cracks and quakes. */
    private int environmentDamage;
    /** Unit-steps spent standing on a hazard. */
    private int hazardUnitSteps;
    /** First step at which half or more of the fighting casters were out of mana (-1 = never). */
    private int firstManaEmptyStep = -1;
    /** Step of the biggest reinforcement wave (-1 = none). */
    private int biggestWaveStep = -1;
    /** Size of the biggest reinforcement wave. */
    private int biggestWaveSize;

    /** Creates empty statistics (Java fills the new arrays and numbers with zero). */
    public ArmyStats() {
    }

    /** @param count number of units at the start of the battle */
    public void setStartCount(int count) {
        this.startCount = count; // store the starting size
    }

    /**
     * @param step  step of the wave
     * @param count units that arrived
     */
    public void recordReinforcement(int step, int count) {
        reinforcements += count; // add to the total
        if (count > biggestWaveSize) { // a new biggest wave
            biggestWaveSize = count; // remember its size
            biggestWaveStep = step; // remember when
        }
    }

    /** @param cause why a unit died */
    public void recordDeath(DeathCause cause) {
        int index = cause.ordinal(); // position of this cause in the array
        deaths[index]++; // add one death for this cause
    }

    /** Counts one heal spell. */
    public void recordHeal() {
        healsCast++; // one more heal
    }

    /** @param queueLength queue length right after the admission */
    public void recordAdmission(int queueLength) {
        admissions++; // one more patient
        if (queueLength > maxQueueLength) { // a new longest queue
            maxQueueLength = queueLength; // remember it
        }
    }

    /** @param waitSteps how long the discharged patient waited in total */
    public void recordDischarge(int waitSteps) {
        discharged++; // one more healed soldier back in battle
        totalWaitSteps += waitSteps; // add the wait
    }

    /** @param amount HP removed from own units by own spells */
    public void addFriendlyFire(int amount) {
        friendlyFireDamage += amount; // add to the total
    }

    /** @param amount HP lost to the environment */
    public void addEnvironmentDamage(int amount) {
        environmentDamage += amount; // add to the total
    }

    /** Counts one unit standing on a hazard for one step. */
    public void addHazardUnitStep() {
        hazardUnitSteps++; // one more unit-step on a hazard
    }

    /** @param step the step at which casters ran dry (only the first call counts) */
    public void markManaEmpty(int step) {
        if (firstManaEmptyStep < 0) { // not marked before
            firstManaEmptyStep = step; // remember the first time
        }
    }

    /**
     * @param cause a death cause
     * @return deaths for that cause
     */
    public int getDeaths(DeathCause cause) {
        int index = cause.ordinal(); // position of this cause in the array
        return deaths[index]; // the count
    }

    /** @return all deaths */
    public int getTotalDeaths() {
        int total = 0; // running sum
        for (int i = 0; i < deaths.length; i++) { // every cause
            total += deaths[i]; // add it
        }
        return total; // the sum
    }

    /** @return every unit that ever fought for this army */
    public int getTotalFielded() {
        return startCount + reinforcements; // starters plus arrivals
    }

    /** @return deaths as a percentage of all units fielded */
    public double getLossPercent() {
        int fielded = getTotalFielded(); // denominator
        if (fielded == 0) { // avoid dividing by zero
            return 0.0; // no units, no losses
        }
        int totalDeaths = getTotalDeaths(); // numerator
        return 100.0 * totalDeaths / fielded; // percentage lost
    }

    /** @return average waiting steps of discharged patients */
    public double getAverageWait() {
        if (discharged == 0) { // avoid dividing by zero
            return 0.0; // nobody discharged yet
        }
        return (double) totalWaitSteps / discharged; // average wait
    }

    /** @return units at the start */
    public int getStartCount() {
        return startCount; // the starting size
    }

    /** @return reinforcements received */
    public int getReinforcements() {
        return reinforcements; // the arrivals
    }

    /** @return heal spells cast */
    public int getHealsCast() {
        return healsCast; // heals
    }

    /** @return patients admitted */
    public int getAdmissions() {
        return admissions; // admissions
    }

    /** @return patients discharged */
    public int getDischarged() {
        return discharged; // discharges
    }

    /** @return longest queue seen */
    public int getMaxQueueLength() {
        return maxQueueLength; // longest queue
    }

    /** @return friendly fire HP */
    public int getFriendlyFireDamage() {
        return friendlyFireDamage; // friendly fire
    }

    /** @return environment HP lost */
    public int getEnvironmentDamage() {
        return environmentDamage; // environment damage
    }

    /** @return unit-steps on hazards */
    public int getHazardUnitSteps() {
        return hazardUnitSteps; // hazard exposure
    }

    /** @return first step casters ran dry, or -1 */
    public int getFirstManaEmptyStep() {
        return firstManaEmptyStep; // mana timeline
    }

    /** @return step of the biggest wave, or -1 */
    public int getBiggestWaveStep() {
        return biggestWaveStep; // wave timeline
    }

    /** @return size of the biggest wave */
    public int getBiggestWaveSize() {
        return biggestWaveSize; // wave size
    }
}
