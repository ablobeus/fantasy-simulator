package war.report;

import war.policies.PolicySet;
import war.sim.Scenario;
import war.sim.Simulation;

/**
 * Phase 2 analysis: runs the same starting battle (deep copies) with each policy change
 * alone and all together, and measures how much each one reduces Kingdom losses.
 *
 * @author Engineer 4
 */
public class FactorAnalysis {

    /** Baseline, each single fix, then all fixes together. */
    private static final PolicySet[] CONFIGS = {
            PolicySet.baseline(), // Phase 1
            new PolicySet(true, false, false), // triage only
            new PolicySet(false, true, false), // mana rationing only
            new PolicySet(false, false, true), // terrain-aware only
            PolicySet.improved() // Phase 2: all three
    };
    /** Index of the baseline in CONFIGS. */
    private static final int BASELINE = 0;
    /** Index of the full solution in CONFIGS. */
    private static final int FULL = CONFIGS.length - 1;
    /** Names of the three single factors, same order as CONFIGS 1..3. */
    private static final String[] FACTOR_NAMES = {"Triage healing", "Mana rationing", "Terrain-aware movement"};

    /** Battles per scenario in a campaign (single battles are too random to judge a policy). */
    public static final int BATTLES_PER_SCENARIO = 3;
    /** Gap between the seeds of the repeated battles. */
    private static final long SEED_STRIDE = 1000;
    /** Where the analysis goes. */
    private final ReportWriter out;

    /** @param out where the analysis goes */
    public FactorAnalysis(ReportWriter out) {
        this.out = out; // remember the writer
    }

    /**
     * Runs one scenario five ways from one deep-copied starting state.
     *
     * @param scenario the scenario
     * @param seed     the seed
     * @return one result per configuration, in CONFIGS order
     */
    public static RunResult[] compare(Scenario scenario, long seed) {
        PolicySet baseline = PolicySet.baseline(); // policies of the shared start
        Simulation template = new Simulation(scenario, seed, baseline); // the shared start
        RunResult[] results = new RunResult[CONFIGS.length]; // one per configuration
        for (int i = 0; i < CONFIGS.length; i++) { // every configuration
            Simulation run = template.deepCopy(CONFIGS[i]); // identical start, different Kingdom policies
            run.runToEnd(); // fight the battle
            results[i] = new RunResult(run, CONFIGS[i]); // keep the numbers
        }
        return results; // all five
    }

    /**
     * @param base     baseline loss %
     * @param improved new loss %
     * @return improvement percentage (positive = fewer losses)
     */
    public static double improvement(double base, double improved) {
        if (base == 0) { // no losses to improve on
            return 0.0; // avoid dividing by zero
        }
        return (base - improved) / base * 100.0; // relative reduction
    }

    /**
     * @param deaths  deaths
     * @param fielded units fielded
     * @return deaths as a percentage of fielded units
     */
    private static double lossPercent(int deaths, int fielded) {
        if (fielded == 0) { // no units
            return 0.0; // avoid dividing by zero
        }
        return 100.0 * deaths / fielded; // percentage lost
    }

    /**
     * Writes the five-way comparison table of one scenario.
     *
     * @param title   table title
     * @param results results from {@link #compare}
     */
    public void writeComparison(String title, RunResult[] results) {
        TextTable t = new TextTable(new String[]{"Kingdom policies", "Deaths", "Fielded", "Loss %", "Improvement %",
                "Died waiting", "Friendly fire HP", "Flood/quake HP", "Result"},
                new int[]{24, 6, 7, 6, 13, 12, 16, 14, 12}); // columns
        double base = results[BASELINE].getLossPercent(); // the Phase 1 value
        for (RunResult r : results) { // every configuration
            PolicySet policies = r.getPolicies(); // policies of this run
            double loss = r.getLossPercent(); // loss % of this run
            String[] row = new String[9]; // one text per column
            row[0] = policies.label(); // policy name
            row[1] = BattleReport.num(r.getDeaths()); // deaths
            row[2] = BattleReport.num(r.getFielded()); // fielded
            row[3] = BattleReport.fmt(loss); // loss %
            row[4] = BattleReport.fmt(improvement(base, loss)); // improvement %
            row[5] = BattleReport.num(r.getDiedWaiting()); // died waiting
            row[6] = BattleReport.num(r.getFriendlyFireHp()); // friendly fire
            row[7] = BattleReport.num(r.getEnvironmentHp()); // flood/quake
            row[8] = r.getOutcome(); // result
            t.addRow(row); // one row
        }
        out.line(title); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
    }

    /**
     * Runs every scenario five ways with one seed and writes the campaign tables and factor ranking.
     *
     * @param seed the seed
     * @return campaign totals (baseline vs full solution)
     */
    public CampaignResult writeCampaign(long seed) {
        int[] deaths = new int[CONFIGS.length]; // total deaths per configuration
        int[] fielded = new int[CONFIGS.length]; // total fielded per configuration
        TextTable t = new TextTable(new String[]{"Scenario", "Baseline loss %", "Triage %", "Mana %", "Terrain %",
                "All three %", "Improvement %"}, new int[]{14, 15, 8, 6, 9, 11, 13}); // columns
        Scenario[] scenarios = Scenario.values(); // every scenario
        for (Scenario sc : scenarios) { // one scenario at a time
            int[] scDeaths = new int[CONFIGS.length]; // this scenario's deaths per configuration
            int[] scFielded = new int[CONFIGS.length]; // this scenario's fielded per configuration
            for (int k = 0; k < BATTLES_PER_SCENARIO; k++) { // repeat with different seeds to average out luck
                long battleSeed = seed + k * SEED_STRIDE; // seed of this repeat
                RunResult[] r = compare(sc, battleSeed); // five runs from one shared start
                for (int i = 0; i < CONFIGS.length; i++) { // add to the totals
                    scDeaths[i] += r[i].getDeaths(); // deaths
                    scFielded[i] += r[i].getFielded(); // fielded
                }
            }
            double[] scLoss = new double[CONFIGS.length]; // this scenario's loss % per configuration
            for (int i = 0; i < CONFIGS.length; i++) { // every configuration
                deaths[i] += scDeaths[i]; // campaign totals
                fielded[i] += scFielded[i]; // campaign totals
                scLoss[i] = lossPercent(scDeaths[i], scFielded[i]); // scenario loss %
            }
            String[] row = new String[7]; // one text per column
            row[0] = sc.getDisplayName(); // scenario name
            row[1] = BattleReport.fmt(scLoss[0]); // baseline
            row[2] = BattleReport.fmt(scLoss[1]); // triage only
            row[3] = BattleReport.fmt(scLoss[2]); // mana only
            row[4] = BattleReport.fmt(scLoss[3]); // terrain only
            row[5] = BattleReport.fmt(scLoss[FULL]); // all three
            row[6] = BattleReport.fmt(improvement(scLoss[0], scLoss[FULL])); // improvement
            t.addRow(row); // one row
        }
        double[] loss = new double[CONFIGS.length]; // campaign loss % per configuration
        for (int i = 0; i < CONFIGS.length; i++) { // every configuration
            loss[i] = lossPercent(deaths[i], fielded[i]); // all scenarios together
        }
        String[] totals = new String[7]; // one text per column
        totals[0] = "ALL (campaign)"; // label
        totals[1] = BattleReport.fmt(loss[0]); // baseline
        totals[2] = BattleReport.fmt(loss[1]); // triage only
        totals[3] = BattleReport.fmt(loss[2]); // mana only
        totals[4] = BattleReport.fmt(loss[3]); // terrain only
        totals[5] = BattleReport.fmt(loss[FULL]); // all three
        totals[6] = BattleReport.fmt(improvement(loss[0], loss[FULL])); // improvement
        t.addRow(totals); // totals row
        out.line("Campaign: all 5 scenarios x " + BATTLES_PER_SCENARIO + " battles each (seeds " + seed + ", "
                + (seed + SEED_STRIDE) + ", " + (seed + 2 * SEED_STRIDE)
                + "). Kingdom loss % for each policy set, averaged so one lucky battle cannot decide it."); // title
        out.line(t.render()); // the table
        out.blank(); // spacing
        writeRanking(loss); // which factor matters most
        return new CampaignResult(loss[0], loss[FULL]); // the campaign totals
    }

    /**
     * Writes the single factors ordered by how much they reduce losses on their own.
     *
     * @param loss campaign loss % per configuration
     */
    private void writeRanking(double[] loss) {
        double[] gain = new double[3]; // improvement of each single factor
        for (int f = 0; f < 3; f++) { // the three factors
            gain[f] = improvement(loss[0], loss[f + 1]); // CONFIGS 1..3 hold the single factors
        }
        int[] order = {0, 1, 2}; // factor numbers, sorted below
        for (int pass = 0; pass < 2; pass++) { // bubble sort: biggest improvement first
            for (int i = 0; i < 2 - pass; i++) { // compare neighbours
                if (gain[order[i + 1]] > gain[order[i]]) { // the next one is better
                    int temp = order[i]; // swap the two
                    order[i] = order[i + 1]; // better one moves up
                    order[i + 1] = temp; // worse one moves down
                }
            }
        }
        out.line("FACTOR IMPACT RANKING (each change applied alone, campaign totals)"); // title
        for (int rank = 1; rank <= 3; rank++) { // best first
            int f = order[rank - 1]; // factor at this position
            out.line(" " + rank + ". " + FACTOR_NAMES[f] + ": " + BattleReport.fmt(gain[f])
                    + "% fewer losses"); // one line
        }
        double all = improvement(loss[0], loss[FULL]); // all three together
        out.line(" All three together: " + BattleReport.fmt(all) + "% fewer losses"); // combined
        out.blank(); // spacing
    }

    /**
     * Runs every scenario and writes one comparison table per scenario (menu option 3).
     *
     * @param seed the seed
     */
    public void writeAllScenarios(long seed) {
        Scenario[] scenarios = Scenario.values(); // every scenario
        for (Scenario sc : scenarios) { // one scenario at a time
            RunResult[] results = compare(sc, seed); // five runs
            writeComparison("Scenario: " + sc.getDisplayName() + " (seed " + seed + ")", results); // its table
        }
        writeCampaign(seed); // totals and ranking
    }
}
