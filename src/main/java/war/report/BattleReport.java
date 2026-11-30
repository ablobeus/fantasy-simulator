package war.report;

import war.army.Army;
import war.army.ArmyStats;
import war.army.Side;
import war.policies.HealingPolicy;
import war.policies.ManaPolicy;
import war.policies.MovementPolicy;
import war.policies.PolicySet;
import war.sim.Config;
import war.sim.Scenario;
import war.sim.Simulation;
import war.units.DeathCause;

import java.util.List;
import java.util.Locale;

/**
 * Writes the step table and the end-of-battle tables of one battle.
 * Phase 1 and Phase 2 battles use exactly the same format.
 *
 * @author Engineer 4
 */
public class BattleReport {

    /** A line of 78 '=' characters used above and below titles. */
    private static final String RULE =
            "==============================================================================";

    /** Columns of the step table. */
    private static final TextTable STEP_TABLE = new TextTable(
            new String[]{"Min", "K alive", "K in queue", "K died waiting", "K avg mana%", "K casters dry",
                    "K on hazard", "K deaths", "H alive", "H deaths"},
            new int[]{4, 7, 10, 14, 11, 13, 11, 8, 7, 8}); // one width per column

    /** Where the report goes. */
    private final ReportWriter out;

    /** @param out where the report goes */
    public BattleReport(ReportWriter out) {
        this.out = out; // remember the writer
    }

    /**
     * Writes the battle title, scenario, seed and policies.
     *
     * @param sim   the battle
     * @param title heading text
     */
    public void writeHeader(Simulation sim, String title) {
        Army k = sim.getArmy(Side.KINGDOM); // our army
        Army h = sim.getArmy(Side.HORDE); // the enemy
        ArmyStats kStats = k.getStats(); // Kingdom totals
        ArmyStats hStats = h.getStats(); // Horde totals
        PolicySet kPolicies = k.getPolicies(); // Kingdom policy choices
        PolicySet hPolicies = h.getPolicies(); // Horde policy choices
        HealingPolicy healing = k.getHealingPolicy(); // Kingdom healing order
        ManaPolicy mana = k.getManaPolicy(); // Kingdom mana use
        MovementPolicy moving = k.getMovementPolicy(); // Kingdom movement
        Scenario scenario = sim.getScenario(); // map and events
        out.line(RULE); // top rule
        out.line(title); // heading
        out.line(RULE); // rule
        out.line("Scenario : " + scenario.getDisplayName() + " - " + scenario.getDescription()); // map
        out.line("Seed     : " + sim.getSeed() + "   (same seed = same battle)"); // repeatability
        out.line("Kingdom  : " + kStats.getStartCount() + " units | policies: " + kPolicies.label()); // our side
        out.line("           healing = " + healing.getName()); // healing order
        out.line("           mana    = " + mana.getName()); // mana use
        out.line("           moving  = " + moving.getName()); // movement
        out.line("Horde    : " + hStats.getStartCount() + " units | policies: " + hPolicies.label()); // enemy
        out.line("1 step = 1 battle minute. A row is printed every " + Config.PRINT_INTERVAL + " minutes."); // legend
        out.blank(); // spacing
        out.line(STEP_TABLE.separator()); // table top
        out.line(STEP_TABLE.headerLine()); // column titles
        out.line(STEP_TABLE.separator()); // under the titles
    }

    /**
     * Writes this step's events, and a table row when the step is due.
     *
     * @param sim the battle (the step has just been recorded)
     */
    public void writeStep(Simulation sim) {
        StepRecord rec = sim.getLastRecord(); // latest numbers
        if (rec == null) { // nothing recorded yet
            return; // nothing to write
        }
        List<String> events = rec.getEvents(); // events of this step
        for (String event : events) { // one event at a time
            out.line("|   >> " + event); // shown between rows
        }
        if (rec.getStep() % Config.PRINT_INTERVAL == 0 || sim.isFinished()) { // row due
            String[] values = rowValues(rec); // the cell texts
            String row = STEP_TABLE.formatRow(values); // the formatted row
            out.line(row); // the row
        }
    }

    /**
     * @param rec a step record
     * @return the cell texts of its table row
     */
    private static String[] rowValues(StepRecord rec) {
        ArmySnapshot k = rec.getKingdom(); // Kingdom numbers
        ArmySnapshot h = rec.getHorde(); // Horde numbers
        String[] values = new String[10]; // one text per column
        values[0] = num(rec.getStep()); // minute
        values[1] = num(k.getAlive()); // Kingdom alive
        values[2] = num(k.getInQueue()); // waiting patients
        values[3] = num(k.getBledOut()); // queue deaths
        values[4] = fmt(k.getAvgManaPercent()); // caster mana
        values[5] = k.getCastersEmpty() + "/" + k.getCasters(); // dry casters
        values[6] = num(k.getOnHazard()); // units in floods/cracks
        values[7] = num(k.getDeaths()); // Kingdom deaths
        values[8] = num(h.getAlive()); // Horde alive
        values[9] = num(h.getDeaths()); // Horde deaths
        return values; // the row
    }

    /**
     * Writes all end-of-battle tables and the diagnosis.
     *
     * @param sim the finished battle
     */
    public void writeSummary(Simulation sim) {
        out.line(STEP_TABLE.separator()); // close the step table
        out.blank(); // spacing
        out.line("RESULT: " + sim.getOutcome()); // how it ended
        out.blank(); // spacing
        writeLossTable(sim); // table 1
        writeCauseTable(sim); // table 2
        writeHealingTable(sim); // table 3
        writeManaTable(sim); // table 4
        writeEnvironmentTable(sim); // table 5
        writeDiagnosis(sim); // plain-language finding
    }

    /** @param sim finished battle */
    private void writeLossTable(Simulation sim) {
        TextTable t = new TextTable(new String[]{"Army", "Started", "Reinforced", "Fielded", "Alive", "Deaths", "Loss %"},
                new int[]{8, 7, 10, 7, 5, 6, 6}); // columns
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both armies
            Army a = sim.getArmy(side); // the army
            ArmyStats s = a.getStats(); // its totals
            String[] row = new String[7]; // one text per column
            row[0] = side.getDisplayName(); // army name
            row[1] = num(s.getStartCount()); // started
            row[2] = num(s.getReinforcements()); // reinforced
            row[3] = num(s.getTotalFielded()); // fielded
            row[4] = num(a.getAliveCount()); // alive
            row[5] = num(s.getTotalDeaths()); // deaths
            row[6] = fmt(s.getLossPercent()); // loss %
            t.addRow(row); // one row
        }
        out.line("Table 1 - Losses"); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /** @param sim finished battle */
    private void writeCauseTable(Simulation sim) {
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        Army horde = sim.getArmy(Side.HORDE); // the enemy
        ArmyStats k = kingdom.getStats(); // Kingdom totals
        ArmyStats h = horde.getStats(); // Horde totals
        TextTable t = new TextTable(new String[]{"Cause of death", "Kingdom", "% of K deaths", "Horde", "% of H deaths"},
                new int[]{24, 7, 13, 5, 13}); // columns
        DeathCause[] causes = DeathCause.values(); // every cause
        for (DeathCause cause : causes) { // one cause at a time
            int kDeaths = k.getDeaths(cause); // Kingdom deaths of this cause
            int hDeaths = h.getDeaths(cause); // Horde deaths of this cause
            String[] row = new String[5]; // one text per column
            row[0] = cause.getLabel(); // cause name
            row[1] = num(kDeaths); // Kingdom count
            row[2] = share(kDeaths, k.getTotalDeaths()); // Kingdom share
            row[3] = num(hDeaths); // Horde count
            row[4] = share(hDeaths, h.getTotalDeaths()); // Horde share
            t.addRow(row); // one row
        }
        out.line("Table 2 - Where the losses come from"); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /** @param sim finished battle */
    private void writeHealingTable(Simulation sim) {
        TextTable t = new TextTable(new String[]{"Army", "Healing order", "Admitted", "Returned", "Heals",
                "Longest queue", "Avg wait (min)", "Died waiting"},
                new int[]{8, 31, 8, 8, 5, 13, 14, 12}); // columns
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both armies
            Army a = sim.getArmy(side); // the army
            ArmyStats s = a.getStats(); // its totals
            HealingPolicy healing = a.getHealingPolicy(); // its healing order
            String[] row = new String[8]; // one text per column
            row[0] = side.getDisplayName(); // army name
            row[1] = healing.getName(); // healing order
            row[2] = num(s.getAdmissions()); // admitted
            row[3] = num(s.getDischarged()); // returned
            row[4] = num(s.getHealsCast()); // heals
            row[5] = num(s.getMaxQueueLength()); // longest queue
            row[6] = fmt(s.getAverageWait()); // average wait
            row[7] = num(s.getDeaths(DeathCause.BLED_IN_QUEUE)); // died waiting
            t.addRow(row); // one row
        }
        out.line("Table 3 - Healer tent"); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /** @param sim finished battle */
    private void writeManaTable(Simulation sim) {
        TextTable t = new TextTable(new String[]{"Army", "Mana use", "Casters dry at min", "Biggest enemy wave",
                "Friendly fire HP", "Friendly fire deaths"},
                new int[]{8, 33, 18, 18, 16, 20}); // columns
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both armies
            Army a = sim.getArmy(side); // the army
            ArmyStats s = a.getStats(); // its totals
            Army enemyArmy = sim.getArmy(side.opponent()); // the other side
            ArmyStats enemy = enemyArmy.getStats(); // the other side's waves
            ManaPolicy mana = a.getManaPolicy(); // its mana use
            String dry = "never"; // mana timeline
            if (s.getFirstManaEmptyStep() >= 0) { // the casters did run dry
                dry = num(s.getFirstManaEmptyStep()); // the minute
            }
            String wave = "none"; // wave timeline
            if (enemy.getBiggestWaveStep() >= 0) { // the enemy got a wave
                wave = "+" + enemy.getBiggestWaveSize() + " at min " + enemy.getBiggestWaveStep(); // size and minute
            }
            String[] row = new String[6]; // one text per column
            row[0] = side.getDisplayName(); // army name
            row[1] = mana.getName(); // mana use
            row[2] = dry; // casters dry
            row[3] = wave; // biggest enemy wave
            row[4] = num(s.getFriendlyFireDamage()); // friendly fire HP
            row[5] = num(s.getDeaths(DeathCause.FRIENDLY_FIRE)); // friendly fire deaths
            t.addRow(row); // one row
        }
        out.line("Table 4 - Mana (casters dry = half or more of the fighting casters cannot cast)"); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /** @param sim finished battle */
    private void writeEnvironmentTable(Simulation sim) {
        TextTable t = new TextTable(new String[]{"Army", "Movement", "Unit-minutes on hazard", "HP lost to env.",
                "Killed by flood/quake"},
                new int[]{8, 30, 22, 15, 21}); // columns
        Side[] sides = Side.values(); // Kingdom, Horde
        for (Side side : sides) { // both armies
            Army a = sim.getArmy(side); // the army
            ArmyStats s = a.getStats(); // its totals
            MovementPolicy moving = a.getMovementPolicy(); // its movement
            String[] row = new String[5]; // one text per column
            row[0] = side.getDisplayName(); // army name
            row[1] = moving.getName(); // movement
            row[2] = num(s.getHazardUnitSteps()); // unit-minutes on hazards
            row[3] = num(s.getEnvironmentDamage()); // HP lost
            row[4] = num(s.getDeaths(DeathCause.ENVIRONMENT)); // killed
            t.addRow(row); // one row
        }
        out.line("Table 5 - Floods and earthquakes"); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /**
     * Explains the Kingdom's losses in plain words, computed from the numbers above.
     *
     * @param sim finished battle
     */
    private void writeDiagnosis(Simulation sim) {
        Army kingdom = sim.getArmy(Side.KINGDOM); // our army
        Army horde = sim.getArmy(Side.HORDE); // the enemy
        ArmyStats k = kingdom.getStats(); // Kingdom totals
        ArmyStats h = horde.getStats(); // Horde totals
        int deaths = k.getTotalDeaths(); // all Kingdom deaths
        int bled = k.getDeaths(DeathCause.BLED_IN_QUEUE); // died waiting for a healer
        String manaText = "casters never ran dry"; // mana timeline
        if (k.getFirstManaEmptyStep() >= 0) { // the casters did run dry
            manaText = "casters ran dry at minute " + k.getFirstManaEmptyStep(); // when
        }
        out.line("DIAGNOSIS (Kingdom)"); // title
        out.line(" 1. The Kingdom fielded " + k.getTotalFielded() + " soldiers and lost " + deaths
                + " (" + fmt(k.getLossPercent()) + "%). The Horde lost " + fmt(h.getLossPercent()) + "%."); // headline
        out.line(" 2. Died waiting in the healer tent: " + bled + " ("
                + share(bled, deaths) + " of deaths); longest queue "
                + k.getMaxQueueLength() + ". Source: the order in which healers treat patients."); // healing finding
        out.line(" 3. Own spells hit own soldiers for " + k.getFriendlyFireDamage() + " HP ("
                + k.getDeaths(DeathCause.FRIENDLY_FIRE) + " death(s)); "
                + manaText + ". Source: how mana is spent."); // mana finding
        out.line(" 4. Floods/quakes cost " + k.getEnvironmentDamage() + " HP and " + k.getDeaths(DeathCause.ENVIRONMENT)
                + " death(s) over " + k.getHazardUnitSteps() + " unit-minutes on hazards. Source: how units move."); // movement finding
        out.blank(); // spacing
    }

    /**
     * @param value a number
     * @return the number with one decimal
     */
    static String fmt(double value) {
        return String.format(Locale.US, "%.1f", value); // one decimal, dot separator
    }

    /**
     * @param value a whole number
     * @return its text
     */
    static String num(int value) {
        return String.valueOf(value); // plain text
    }

    /**
     * @param part  part count
     * @param total total count
     * @return part as a percentage of total, e.g. "25.0%"
     */
    static String share(int part, int total) {
        if (total == 0) { // avoid dividing by zero
            return "0.0%"; // nothing to share
        }
        double percent = 100.0 * part / total; // the share
        return fmt(percent) + "%"; // e.g. "25.0%"
    }
}
